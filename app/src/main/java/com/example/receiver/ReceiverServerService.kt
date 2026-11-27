package com.example.receiver

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.protocol.RemoteAction
import com.example.protocol.Tx20Command
import com.example.protocol.Tx20ProtocolConstants
import com.example.protocol.Tx20ServerMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.UUID

data class ReceiverServerState(
    val isRunning: Boolean = false,
    val localIp: String = "Checking Wi-Fi...",
    val tcpPort: Int = Tx20ProtocolConstants.DEFAULT_TCP_PORT,
    val pairingPin: String = "0000",
    val connectedClientName: String? = null,
    val connectedClientIp: String? = null,
    val lastCommandLog: String = "Waiting for smartphone connection..."
)

class ReceiverServerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tcpServerSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var activeClientSocket: Socket? = null
    private var activeClientWriter: BufferedWriter? = null
    private var nsdManager: NsdManager? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var accessibilityObserverJob: Job? = null

    private val secureRandom = SecureRandom()
    private val prefs by lazy {
        getSharedPreferences("tx20_receiver_prefs", Context.MODE_PRIVATE)
    }

    private val tvBoxName: String
        get() = "TX20 Pro (${Build.MODEL})"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        acquireMulticastLock()
        regeneratePairingPin()
        startUdpDiscoveryResponder()
        startTcpServer()
        registerNsdService()
        observeAccessibilityChanges()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_REGENERATE_PIN -> regeneratePairingPin()
            ACTION_REFRESH_NETWORK -> updateLocalIp()
            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        accessibilityObserverJob?.cancel()
        unregisterNsdService()
        releaseMulticastLock()
        runCatching { activeClientSocket?.close() }
        runCatching { tcpServerSocket?.close() }
        runCatching { udpSocket?.close() }
        _serverState.update { it.copy(isRunning = false, connectedClientName = null, connectedClientIp = null) }
        serviceScope.cancel()
    }

    private fun startAsForeground() {
        val channelId = "tx20_receiver_channel"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "TX20 PRO Receiver Mode",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val notification = builder
            .setContentTitle("TX20 PRO Receiver Active")
            .setContentText("Listening on local Wi-Fi port ${Tx20ProtocolConstants.DEFAULT_TCP_PORT}")
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun regeneratePairingPin() {
        val pin = (1000 + secureRandom.nextInt(9000)).toString()
        _serverState.update { it.copy(pairingPin = pin, localIp = findLocalWifiIpv4()) }
    }

    private fun updateLocalIp() {
        _serverState.update { it.copy(localIp = findLocalWifiIpv4()) }
    }

    private fun observeAccessibilityChanges() {
        accessibilityObserverJob = serviceScope.launch {
            Tx20AccessibilityService.isServiceEnabled.collect { enabled ->
                val writer = activeClientWriter ?: return@collect
                val msg = Tx20ServerMessage.statusUpdateJson(
                    accessibilityEnabled = enabled,
                    message = if (enabled) {
                        "TV Box Accessibility active"
                    } else {
                        "TV Box Accessibility disabled!"
                    }
                )
                sendLineSafe(writer, msg)
            }
        }
    }

    private fun startUdpDiscoveryResponder() {
        serviceScope.launch {
            try {
                val sock = DatagramSocket(Tx20ProtocolConstants.DISCOVERY_UDP_PORT).apply {
                    broadcast = true
                }
                udpSocket = sock
                val buf = ByteArray(1024)
                while (isActive) {
                    val packet = DatagramPacket(buf, buf.size)
                    sock.receive(packet)
                    val message = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                    if (message == Tx20ProtocolConstants.DISCOVER_PROBE) {
                        val ip = findLocalWifiIpv4()
                        val responseJson = Tx20ServerMessage.udpAnnounceJson(
                            deviceName = tvBoxName,
                            ip = ip,
                            port = Tx20ProtocolConstants.DEFAULT_TCP_PORT,
                            androidSdk = Build.VERSION.SDK_INT,
                            accessibilityEnabled = Tx20AccessibilityService.isServiceEnabled.value
                        ).toByteArray(Charsets.UTF_8)
                        val reply = DatagramPacket(
                            responseJson,
                            responseJson.size,
                            packet.address,
                            packet.port
                        )
                        sock.send(reply)
                    }
                }
            } catch (_: Exception) {
                // Socket closed on service stop
            }
        }
    }

    private fun startTcpServer() {
        serviceScope.launch {
            try {
                val server = ServerSocket(Tx20ProtocolConstants.DEFAULT_TCP_PORT)
                tcpServerSocket = server
                _serverState.update {
                    it.copy(
                        isRunning = true,
                        localIp = findLocalWifiIpv4(),
                        tcpPort = Tx20ProtocolConstants.DEFAULT_TCP_PORT
                    )
                }

                while (isActive) {
                    val client = server.accept()
                    runCatching { activeClientSocket?.close() }
                    activeClientSocket = client
                    launch { handleClient(client) }
                }
            } catch (e: Exception) {
                _serverState.update {
                    it.copy(
                        isRunning = false,
                        lastCommandLog = "Server error: ${e.message ?: "Port busy"}"
                    )
                }
            }
        }
    }

    private fun handleClient(client: Socket) {
        val remoteIp = client.inetAddress.hostAddress ?: "Unknown"
        try {
            client.tcpNoDelay = true
            client.soTimeout = 15_000
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))
            activeClientWriter = writer

            var authenticated = false
            var clientDisplayName = "Smartphone"

            while (true) {
                val line = reader.readLine() ?: break
                val cmd = Tx20Command.parseIncoming(line) ?: continue

                if (!authenticated) {
                    when (cmd) {
                        is Tx20Command.Hello -> {
                            clientDisplayName = cmd.clientName
                            val savedTokens = prefs.getStringSet(KEY_TRUSTED_TOKENS, emptySet()).orEmpty()
                            if (!cmd.token.isNullOrBlank() && savedTokens.contains(cmd.token)) {
                                authenticated = true
                                sendAuthSuccess(writer, clientDisplayName, remoteIp, cmd.token)
                            } else {
                                regeneratePairingPin()
                                sendLineSafe(writer, Tx20ServerMessage.pairRequiredJson(tvBoxName))
                                _serverState.update {
                                    it.copy(lastCommandLog = "Pairing requested by $clientDisplayName ($remoteIp)")
                                }
                            }
                        }
                        is Tx20Command.PairPin -> {
                            clientDisplayName = cmd.clientName
                            if (cmd.pin == _serverState.value.pairingPin) {
                                val newToken = UUID.randomUUID().toString()
                                val updated = prefs.getStringSet(KEY_TRUSTED_TOKENS, emptySet())
                                    .orEmpty()
                                    .toMutableSet()
                                    .apply { add(newToken) }
                                prefs.edit().putStringSet(KEY_TRUSTED_TOKENS, updated).apply()

                                authenticated = true
                                regeneratePairingPin()
                                sendAuthSuccess(writer, clientDisplayName, remoteIp, newToken)
                            } else {
                                sendLineSafe(writer, Tx20ServerMessage.pairFailedJson("Wrong PIN. Check TV Box screen."))
                            }
                        }
                        Tx20Command.Ping -> sendLineSafe(writer, Tx20ServerMessage.pongJson())
                        else -> Unit
                    }
                    continue
                }

                // Authenticated command handling
                when (cmd) {
                    Tx20Command.Ping -> sendLineSafe(writer, Tx20ServerMessage.pongJson())
                    is Tx20Command.MouseMove -> {
                        Tx20AccessibilityService.instance?.moveCursor(cmd.dx, cmd.dy)
                    }
                    Tx20Command.MouseClick -> {
                        executeAccessibilityOrWarn(writer, "MOUSE_CLICK") { it.clickAtCursor() }
                    }
                    Tx20Command.MouseDoubleClick -> {
                        executeAccessibilityOrWarn(writer, "MOUSE_DOUBLE_CLICK") { it.doubleClickAtCursor() }
                    }
                    is Tx20Command.MouseScroll -> {
                        executeAccessibilityOrWarn(writer, "MOUSE_SCROLL") { it.scrollAtCursor(cmd.dx, cmd.dy) }
                    }
                    is Tx20Command.KeyAction -> handleKeyAction(writer, cmd.action)
                    is Tx20Command.TextInput -> {
                        executeAccessibilityOrWarn(writer, "TEXT_INPUT") {
                            it.inputText(cmd.text, cmd.append)
                        }
                        _serverState.update { it.copy(lastCommandLog = "Text input received (${cmd.text.length} chars)") }
                    }
                    is Tx20Command.Hello, is Tx20Command.PairPin -> Unit
                }
            }
        } catch (_: Exception) {
            // Client disconnected
        } finally {
            if (activeClientSocket === client) {
                activeClientWriter = null
                activeClientSocket = null
                _serverState.update {
                    it.copy(
                        connectedClientName = null,
                        connectedClientIp = null,
                        lastCommandLog = "Smartphone disconnected"
                    )
                }
            }
            runCatching { client.close() }
        }
    }

    private fun sendAuthSuccess(
        writer: BufferedWriter,
        clientName: String,
        remoteIp: String,
        token: String
    ) {
        sendLineSafe(
            writer,
            Tx20ServerMessage.authOkJson(
                deviceName = tvBoxName,
                token = token,
                androidSdk = Build.VERSION.SDK_INT,
                accessibilityEnabled = Tx20AccessibilityService.isServiceEnabled.value
            )
        )
        _serverState.update {
            it.copy(
                connectedClientName = clientName,
                connectedClientIp = remoteIp,
                lastCommandLog = "Connected to $clientName ($remoteIp)"
            )
        }
    }

    private fun handleKeyAction(writer: BufferedWriter, action: RemoteAction) {
        _serverState.update { it.copy(lastCommandLog = "Command: ${action.code}") }
        when (action) {
            RemoteAction.VOL_UP -> adjustMediaVolume(AudioManager.ADJUST_RAISE, "Volume Up")
            RemoteAction.VOL_DOWN -> adjustMediaVolume(AudioManager.ADJUST_LOWER, "Volume Down")
            RemoteAction.MUTE -> adjustMediaVolume(AudioManager.ADJUST_TOGGLE_MUTE, "Mute Toggle")
            else -> {
                executeAccessibilityOrWarn(writer, action.code) { acc ->
                    acc.performRemoteAction(action)
                }
            }
        }
    }

    private fun adjustMediaVolume(direction: Int, label: String) {
        runCatching {
            val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audio?.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            _serverState.update { it.copy(lastCommandLog = label) }
        }
    }

    private inline fun executeAccessibilityOrWarn(
        writer: BufferedWriter,
        actionName: String,
        block: (Tx20AccessibilityService) -> ActionExecutionResult
    ) {
        val acc = Tx20AccessibilityService.instance
        if (acc == null) {
            sendLineSafe(
                writer,
                Tx20ServerMessage.actionFeedbackJson(
                    action = actionName,
                    supported = false,
                    detail = "Enable TX20 PRO Accessibility on TV Box first!"
                )
            )
            return
        }
        val result = block(acc)
        if (!result.supported || result.detail.isNotBlank()) {
            sendLineSafe(
                writer,
                Tx20ServerMessage.actionFeedbackJson(
                    action = actionName,
                    supported = result.supported,
                    detail = result.detail
                )
            )
        }
    }

    private fun sendLineSafe(writer: BufferedWriter, line: String) {
        runCatching {
            synchronized(writer) {
                writer.write(line)
                writer.newLine()
                writer.flush()
            }
        }
    }

    private fun registerNsdService() {
        runCatching {
            val manager = getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val info = NsdServiceInfo().apply {
                serviceName = "${Tx20ProtocolConstants.SERVICE_NAME_PREFIX}-${Build.MODEL.take(10)}"
                serviceType = Tx20ProtocolConstants.SERVICE_TYPE
                port = Tx20ProtocolConstants.DEFAULT_TCP_PORT
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) = Unit
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            }
            nsdRegistrationListener = listener
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager
        val listener = nsdRegistrationListener
        if (manager != null && listener != null) {
            runCatching { manager.unregisterService(listener) }
        }
        nsdRegistrationListener = null
    }

    private fun acquireMulticastLock() {
        runCatching {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("tx20pro_receiver")?.apply {
                    setReferenceCounted(false)
                }
            }
            multicastLock?.acquire()
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    private fun findLocalWifiIpv4(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "Not Connected"
            val candidates = mutableListOf<Pair<String, String>>()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        candidates.add(intf.name to ip)
                    }
                }
            }
            candidates.firstOrNull { it.first.startsWith("wlan") }?.second
                ?: candidates.firstOrNull { it.first.startsWith("eth") }?.second
                ?: candidates.firstOrNull()?.second
                ?: "Check Wi-Fi"
        }.getOrDefault("Check Wi-Fi")
    }

    companion object {
        private const val NOTIFICATION_ID = 2001
        private const val KEY_TRUSTED_TOKENS = "trusted_tokens"
        const val ACTION_REGENERATE_PIN = "com.example.receiver.REGENERATE_PIN"
        const val ACTION_REFRESH_NETWORK = "com.example.receiver.REFRESH_NETWORK"
        const val ACTION_STOP_SERVICE = "com.example.receiver.STOP_SERVICE"

        private val _serverState = MutableStateFlow(ReceiverServerState())
        val serverState: StateFlow<ReceiverServerState> = _serverState.asStateFlow()

        fun ensureStarted(context: Context) {
            val intent = Intent(context, ReceiverServerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, ReceiverServerService::class.java))
        }
    }
}
