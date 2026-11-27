package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.protocol.DiscoveredTvBox
import com.example.protocol.Tx20Command
import com.example.protocol.Tx20ProtocolConstants
import com.example.protocol.Tx20ServerMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    PAIRING_REQUIRED,
    CONNECTED
}

data class ConnectionSnapshot(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val connectedHost: String? = null,
    val connectedPort: Int = Tx20ProtocolConstants.DEFAULT_TCP_PORT,
    val deviceName: String? = null,
    val androidSdk: Int? = null,
    val accessibilityEnabled: Boolean = false,
    val statusNotice: String? = null,
    val pairError: String? = null,
    val isScanning: Boolean = false,
    val discoveredDevices: List<DiscoveredTvBox> = emptyList(),
    val lastSavedHost: String? = null,
    val lastSavedPort: Int = Tx20ProtocolConstants.DEFAULT_TCP_PORT,
    val lastSavedName: String? = null
)

class RemoteConnectionManager(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("tx20_remote_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        ConnectionSnapshot(
            lastSavedHost = prefs.getString(KEY_LAST_HOST, null),
            lastSavedPort = prefs.getInt(KEY_LAST_PORT, Tx20ProtocolConstants.DEFAULT_TCP_PORT),
            lastSavedName = prefs.getString(KEY_LAST_NAME, null)
        )
    )
    val state: StateFlow<ConnectionSnapshot> = _state.asStateFlow()

    private val sendQueue = Channel<Tx20Command>(capacity = 256)

    @Volatile
    private var socket: Socket? = null
    private var connectionJob: Job? = null
    private var discoveryJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private val clientDeviceName: String = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
    private var lastAutoReconnectAttemptMs = 0L
    private var networkCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: android.net.Network) {
            val current = _state.value
            val targetHost = current.connectedHost ?: current.lastSavedHost
            val now = System.currentTimeMillis()
            if (current.status == ConnectionStatus.DISCONNECTED &&
                !targetHost.isNullOrBlank() &&
                now - lastAutoReconnectAttemptMs > 4_000L
            ) {
                lastAutoReconnectAttemptMs = now
                connect(
                    host = targetHost,
                    port = if (current.connectedHost != null) current.connectedPort else current.lastSavedPort,
                    friendlyName = current.deviceName ?: current.lastSavedName
                )
            }
        }
    }

    fun startAutoReconnectMonitor() {
        if (networkCallbackRegistered) return
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        }
    }

    fun stopAutoReconnectMonitor() {
        if (!networkCallbackRegistered) return
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.unregisterNetworkCallback(networkCallback)
        }
        networkCallbackRegistered = false
    }

    fun startDiscovery() {
        discoveryJob?.cancel()
        _state.update { it.copy(isScanning = true, statusNotice = null) }

        discoveryJob = scope.launch {
            acquireMulticastLock()
            startNsdDiscovery()
            val foundMap = linkedMapOf<String, DiscoveredTvBox>()

            // Run UDP broadcast probes across multiple rounds for reliable local Wi-Fi detection
            var udpSocket: DatagramSocket? = null
            try {
                udpSocket = DatagramSocket().apply {
                    broadcast = true
                    soTimeout = 700
                }
                val probeBytes = Tx20ProtocolConstants.DISCOVER_PROBE.toByteArray(Charsets.UTF_8)
                val broadcastTargets = resolveBroadcastAddresses()

                repeat(5) {
                    if (!isActive) return@repeat
                    for (target in broadcastTargets) {
                        runCatching {
                            val packet = DatagramPacket(
                                probeBytes,
                                probeBytes.size,
                                target,
                                Tx20ProtocolConstants.DISCOVERY_UDP_PORT
                            )
                            udpSocket.send(packet)
                        }
                    }

                    val deadline = System.currentTimeMillis() + 900L
                    val buf = ByteArray(2048)
                    while (System.currentTimeMillis() < deadline && isActive) {
                        val receivePacket = DatagramPacket(buf, buf.size)
                        try {
                            udpSocket.receive(receivePacket)
                            val payload = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
                            parseUdpDiscoveryResponse(
                                payload = payload,
                                senderIp = receivePacket.address.hostAddress ?: ""
                            )?.let { box ->
                                foundMap[box.host] = box
                                mergeDiscoveredDevice(box)
                            }
                        } catch (_: SocketTimeoutException) {
                            break
                        }
                    }
                }
            } catch (_: Exception) {
                // UDP broadcast may be restricted on some networks; NSD or Manual IP remains available
            } finally {
                runCatching { udpSocket?.close() }
                stopNsdDiscovery()
                releaseMulticastLock()
                _state.update { it.copy(isScanning = false) }
            }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        stopNsdDiscovery()
        releaseMulticastLock()
        _state.update { it.copy(isScanning = false) }
    }

    fun connect(host: String, port: Int = Tx20ProtocolConstants.DEFAULT_TCP_PORT, friendlyName: String? = null) {
        val cleanHost = host.trim()
        if (cleanHost.isBlank()) {
            _state.update { it.copy(statusNotice = "Enter a valid TV Box IP address") }
            return
        }

        disconnect(clearNotice = false)
        _state.update {
            it.copy(
                status = ConnectionStatus.CONNECTING,
                connectedHost = cleanHost,
                connectedPort = port,
                deviceName = friendlyName ?: it.lastSavedName ?: "TX20 Pro",
                pairError = null,
                statusNotice = "Connecting to $cleanHost:$port..."
            )
        }

        connectionJob = scope.launch {
            var localSocket: Socket? = null
            try {
                localSocket = Socket().apply {
                    tcpNoDelay = true
                    soTimeout = 10_000
                    connect(InetSocketAddress(cleanHost, port), 5_000)
                }
                socket = localSocket

                val writer = BufferedWriter(OutputStreamWriter(localSocket.getOutputStream(), Charsets.UTF_8))
                val reader = BufferedReader(InputStreamReader(localSocket.getInputStream(), Charsets.UTF_8))

                // Clear stale queued commands before handshake
                while (sendQueue.tryReceive().isSuccess) { /* drain */ }

                val savedToken = prefs.getString(tokenKey(cleanHost), null)
                sendRawLine(writer, Tx20Command.Hello(clientDeviceName, savedToken).toJsonLine())

                // Launch writer coroutine
                val writerJob = launch {
                    for (cmd in sendQueue) {
                        sendRawLine(writer, cmd.toJsonLine())
                    }
                }

                // Launch heartbeat coroutine
                val heartbeatJob = launch {
                    while (isActive) {
                        delay(3_000L)
                        if (_state.value.status == ConnectionStatus.CONNECTED) {
                            sendQueue.trySend(Tx20Command.Ping)
                        }
                    }
                }

                try {
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        handleServerMessage(line, cleanHost, port)
                    }
                } finally {
                    heartbeatJob.cancel()
                    writerJob.cancel()
                }

                if (_state.value.status != ConnectionStatus.DISCONNECTED) {
                    _state.update {
                        it.copy(
                            status = ConnectionStatus.DISCONNECTED,
                            statusNotice = "Disconnected from TV Box"
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        status = ConnectionStatus.DISCONNECTED,
                        statusNotice = "Connection failed: ${e.message ?: "Check Wi-Fi & Receiver app"}"
                    )
                }
            } finally {
                runCatching { localSocket?.close() }
                if (socket === localSocket) {
                    socket = null
                }
            }
        }
    }

    fun reconnectLastDevice() {
        val current = _state.value
        val host = current.connectedHost ?: current.lastSavedHost
        val port = if (current.connectedHost != null) current.connectedPort else current.lastSavedPort
        if (!host.isNullOrBlank()) {
            connect(host, port, current.deviceName ?: current.lastSavedName)
        } else {
            startDiscovery()
        }
    }

    fun submitPairingPin(pin: String) {
        val cleanPin = pin.trim()
        if (cleanPin.length != 4) {
            _state.update { it.copy(pairError = "Enter the 4-digit PIN shown on TV") }
            return
        }
        _state.update { it.copy(pairError = null) }
        sendQueue.trySend(Tx20Command.PairPin(cleanPin, clientDeviceName))
    }

    fun sendCommand(command: Tx20Command) {
        if (_state.value.status == ConnectionStatus.CONNECTED) {
            sendQueue.trySend(command)
        }
    }

    fun disconnect(clearNotice: Boolean = true) {
        connectionJob?.cancel()
        connectionJob = null
        runCatching { socket?.close() }
        socket = null
        _state.update {
            it.copy(
                status = ConnectionStatus.DISCONNECTED,
                pairError = null,
                statusNotice = if (clearNotice) "Disconnected" else it.statusNotice
            )
        }
    }

    fun clearNotice() {
        _state.update { it.copy(statusNotice = null) }
    }

    private fun handleServerMessage(line: String, host: String, port: Int) {
        when (val msg = Tx20ServerMessage.parse(line)) {
            is Tx20ServerMessage.AuthOk -> {
                prefs.edit()
                    .putString(KEY_LAST_HOST, host)
                    .putInt(KEY_LAST_PORT, port)
                    .putString(KEY_LAST_NAME, msg.deviceName)
                    .apply {
                        if (msg.token.isNotBlank()) {
                            putString(tokenKey(host), msg.token)
                        }
                    }
                    .apply()

                _state.update {
                    it.copy(
                        status = ConnectionStatus.CONNECTED,
                        connectedHost = host,
                        connectedPort = port,
                        deviceName = msg.deviceName,
                        androidSdk = msg.androidSdk,
                        accessibilityEnabled = msg.accessibilityEnabled,
                        lastSavedHost = host,
                        lastSavedPort = port,
                        lastSavedName = msg.deviceName,
                        pairError = null,
                        statusNotice = if (msg.accessibilityEnabled) {
                            "Connected to ${msg.deviceName}"
                        } else {
                            "Connected, but enable TX20 Accessibility on TV Box!"
                        }
                    )
                }
            }
            is Tx20ServerMessage.PairRequired -> {
                _state.update {
                    it.copy(
                        status = ConnectionStatus.PAIRING_REQUIRED,
                        deviceName = msg.deviceName,
                        pairError = null,
                        statusNotice = "Enter 4-digit PIN shown on TV screen"
                    )
                }
            }
            is Tx20ServerMessage.PairFailed -> {
                _state.update {
                    it.copy(
                        status = ConnectionStatus.PAIRING_REQUIRED,
                        pairError = msg.reason
                    )
                }
            }
            is Tx20ServerMessage.StatusUpdate -> {
                _state.update {
                    it.copy(
                        accessibilityEnabled = msg.accessibilityEnabled,
                        statusNotice = msg.message ?: it.statusNotice
                    )
                }
            }
            is Tx20ServerMessage.ActionFeedback -> {
                if (!msg.supported || msg.detail.isNotBlank()) {
                    _state.update { it.copy(statusNotice = msg.detail) }
                }
            }
            Tx20ServerMessage.Pong, null -> Unit
        }
    }

    private fun sendRawLine(writer: BufferedWriter, line: String) {
        synchronized(writer) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }

    private fun parseUdpDiscoveryResponse(payload: String, senderIp: String): DiscoveredTvBox? {
        return try {
            val obj = JSONObject(payload)
            if (obj.optString("type") != "TX20_ANNOUNCE") return null
            val host = obj.optString("ip").takeIf { it.isNotBlank() } ?: senderIp
            if (host.isBlank()) return null
            DiscoveredTvBox(
                id = "$host:${obj.optInt("port", Tx20ProtocolConstants.DEFAULT_TCP_PORT)}",
                name = obj.optString("deviceName", "TX20 Pro TV Box"),
                host = host,
                port = obj.optInt("port", Tx20ProtocolConstants.DEFAULT_TCP_PORT),
                androidSdk = obj.optInt("androidSdk", 24),
                accessibilityEnabled = obj.optBoolean("accessibilityEnabled", false),
                source = "UDP Wi-Fi"
            )
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun startNsdDiscovery() {
        try {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) = Unit
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!serviceInfo.serviceType.contains("_tx20pro")) return
                    manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val hostIp = resolved.host?.hostAddress ?: return
                            val box = DiscoveredTvBox(
                                id = "$hostIp:${resolved.port}",
                                name = resolved.serviceName.ifBlank { "TX20 Pro" },
                                host = hostIp,
                                port = resolved.port.takeIf { it > 0 } ?: Tx20ProtocolConstants.DEFAULT_TCP_PORT,
                                source = "mDNS/NSD"
                            )
                            mergeDiscoveredDevice(box)
                        }
                    })
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            }
            nsdDiscoveryListener = listener
            manager.discoverServices(Tx20ProtocolConstants.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
            // Ignore NSD errors; UDP & Manual IP continue working
        }
    }

    private fun stopNsdDiscovery() {
        val manager = nsdManager
        val listener = nsdDiscoveryListener
        if (manager != null && listener != null) {
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        nsdDiscoveryListener = null
    }

    private fun mergeDiscoveredDevice(box: DiscoveredTvBox) {
        _state.update { current ->
            val updated = current.discoveredDevices
                .filterNot { it.host == box.host && it.port == box.port }
                .plus(box)
            current.copy(discoveredDevices = updated)
        }
    }

    private fun resolveBroadcastAddresses(): List<InetAddress> {
        val addresses = linkedSetOf<InetAddress>()
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = cm?.activeNetwork
            val linkProps: LinkProperties? = cm?.getLinkProperties(activeNetwork)
            linkProps?.linkAddresses?.forEach { linkAddr ->
                val addr = linkAddr.address
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val prefix = linkAddr.prefixLength
                    val mask = if (prefix == 0) 0 else -1 shl (32 - prefix)
                    val ipInt = bytesToInt(addr.address)
                    val broadcastInt = ipInt or mask.inv()
                    addresses.add(InetAddress.getByAddress(intToBytes(broadcastInt)))
                }
            }
        }
        runCatching { addresses.add(InetAddress.getByName("255.255.255.255")) }
        return addresses.toList()
    }

    private fun bytesToInt(bytes: ByteArray): Int =
        ((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF)

    private fun intToBytes(value: Int): ByteArray = byteArrayOf(
        ((value ushr 24) and 0xFF).toByte(),
        ((value ushr 16) and 0xFF).toByte(),
        ((value ushr 8) and 0xFF).toByte(),
        (value and 0xFF).toByte()
    )

    private fun acquireMulticastLock() {
        runCatching {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("tx20pro_discovery")?.apply {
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

    private fun tokenKey(host: String): String = "token_$host"

    companion object {
        private const val KEY_LAST_HOST = "last_host"
        private const val KEY_LAST_PORT = "last_port"
        private const val KEY_LAST_NAME = "last_name"
    }
}
