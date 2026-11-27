package com.example.viewmodel

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.ConnectionSnapshot
import com.example.network.RemoteConnectionManager
import com.example.protocol.DiscoveredTvBox
import com.example.protocol.RemoteAction
import com.example.protocol.Tx20Command
import com.example.protocol.Tx20ProtocolConstants
import com.example.receiver.ReceiverServerService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LaunchStage {
    SPLASH_LOGO,
    DEVELOPER_INTRO,
    MODE_SELECTION,
    REMOTE_MODE,
    RECEIVER_MODE
}

enum class OperatingMode(val key: String) {
    REMOTE("REMOTE"),
    RECEIVER("RECEIVER");

    companion object {
        fun fromKey(key: String?): OperatingMode? = entries.firstOrNull { it.key == key }
    }
}

enum class RemotePanelMode {
    AIR_MOUSE,
    DPAD_REMOTE
}

data class RemoteUiState(
    val launchStage: LaunchStage = LaunchStage.SPLASH_LOGO,
    val savedMode: OperatingMode? = null,
    val detectedIsTvBox: Boolean = false,
    val panelMode: RemotePanelMode = RemotePanelMode.AIR_MOUSE,
    val mouseSensitivity: Float = 1.6f,
    val keyboardText: String = "",
    val showDeviceSheet: Boolean = false,
    val showKeyboardSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showGuideSheet: Boolean = false,
    val manualIp: String = "",
    val manualPort: String = Tx20ProtocolConstants.DEFAULT_TCP_PORT.toString(),
    val pairingPinInput: String = "",
    val connection: ConnectionSnapshot = ConnectionSnapshot()
)

class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val appPrefs = appContext.getSharedPreferences("tx20_app_prefs", Context.MODE_PRIVATE)
    private val connectionManager = RemoteConnectionManager(appContext)

    private val initialSavedMode: OperatingMode? =
        OperatingMode.fromKey(appPrefs.getString(KEY_OPERATING_MODE, null))

    private val initialIsTv: Boolean = detectTvDevice(appContext)

    private val _uiState = MutableStateFlow(
        RemoteUiState(
            savedMode = initialSavedMode,
            detectedIsTvBox = initialIsTv,
            manualIp = connectionManager.state.value.lastSavedHost.orEmpty(),
            connection = connectionManager.state.value
        )
    )
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private var pendingDx = 0f
    private var pendingDy = 0f
    private var lastMouseFlushMs = 0L

    init {
        viewModelScope.launch {
            connectionManager.state.collect { snapshot ->
                _uiState.update { state ->
                    state.copy(
                        connection = snapshot,
                        manualIp = if (state.manualIp.isBlank() && !snapshot.lastSavedHost.isNullOrBlank()) {
                            snapshot.lastSavedHost
                        } else {
                            state.manualIp
                        }
                    )
                }
            }
        }

        // Launch choreography: Animated Logo -> Developer Intro -> Saved Mode or First-Launch Mode Selection
        viewModelScope.launch {
            delay(2200L)
            if (_uiState.value.launchStage == LaunchStage.SPLASH_LOGO) {
                _uiState.update { it.copy(launchStage = LaunchStage.DEVELOPER_INTRO) }
            }
            delay(3000L)
            if (_uiState.value.launchStage == LaunchStage.DEVELOPER_INTRO) {
                proceedFromDeveloperIntro()
            }
        }
    }

    fun advanceFromSplash() {
        _uiState.update { it.copy(launchStage = LaunchStage.DEVELOPER_INTRO) }
    }

    fun proceedFromDeveloperIntro() {
        val remembered = _uiState.value.savedMode
        if (remembered != null) {
            activateOperatingMode(remembered, savePreference = false)
        } else {
            _uiState.update { it.copy(launchStage = LaunchStage.MODE_SELECTION) }
        }
    }

    fun reopenDeveloperIntro() {
        _uiState.update { it.copy(showSettingsSheet = false, launchStage = LaunchStage.DEVELOPER_INTRO) }
    }

    fun selectOperatingMode(mode: OperatingMode) {
        activateOperatingMode(mode, savePreference = true)
    }

    private fun activateOperatingMode(mode: OperatingMode, savePreference: Boolean) {
        if (savePreference) {
            appPrefs.edit().putString(KEY_OPERATING_MODE, mode.key).apply()
        }
        when (mode) {
            OperatingMode.REMOTE -> {
                ReceiverServerService.stopService(appContext)
                _uiState.update {
                    it.copy(
                        savedMode = OperatingMode.REMOTE,
                        showSettingsSheet = false,
                        launchStage = LaunchStage.REMOTE_MODE
                    )
                }
                connectionManager.startAutoReconnectMonitor()
                connectionManager.startDiscovery()
            }
            OperatingMode.RECEIVER -> {
                connectionManager.stopAutoReconnectMonitor()
                connectionManager.stopDiscovery()
                connectionManager.disconnect(clearNotice = true)
                ReceiverServerService.ensureStarted(appContext)
                _uiState.update {
                    it.copy(
                        savedMode = OperatingMode.RECEIVER,
                        showSettingsSheet = false,
                        launchStage = LaunchStage.RECEIVER_MODE
                    )
                }
            }
        }
    }

    fun setPanelMode(mode: RemotePanelMode) {
        _uiState.update { it.copy(panelMode = mode) }
    }

    fun setMouseSensitivity(value: Float) {
        _uiState.update { it.copy(mouseSensitivity = value.coerceIn(0.6f, 3.5f)) }
    }

    fun openDeviceSheet(open: Boolean) {
        _uiState.update { it.copy(showDeviceSheet = open) }
        if (open) {
            connectionManager.startDiscovery()
        }
    }

    fun openKeyboardSheet(open: Boolean) {
        _uiState.update { it.copy(showKeyboardSheet = open) }
    }

    fun openSettingsSheet(open: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = open) }
    }

    fun openGuideSheet(open: Boolean) {
        _uiState.update { it.copy(showGuideSheet = open) }
    }

    fun updateManualIp(value: String) {
        _uiState.update { it.copy(manualIp = value) }
    }

    fun updateManualPort(value: String) {
        _uiState.update { it.copy(manualPort = value.filter { ch -> ch.isDigit() }) }
    }

    fun updatePairingPin(value: String) {
        _uiState.update { it.copy(pairingPinInput = value.filter { ch -> ch.isDigit() }.take(4)) }
    }

    fun updateKeyboardText(value: String) {
        _uiState.update { it.copy(keyboardText = value) }
    }

    fun startScan() {
        connectionManager.startDiscovery()
    }

    fun connectToBox(box: DiscoveredTvBox) {
        _uiState.update { it.copy(showDeviceSheet = false, pairingPinInput = "") }
        connectionManager.connect(box.host, box.port, box.name)
    }

    fun connectManual() {
        val ip = _uiState.value.manualIp.trim()
        val port = _uiState.value.manualPort.toIntOrNull() ?: Tx20ProtocolConstants.DEFAULT_TCP_PORT
        _uiState.update { it.copy(showDeviceSheet = false, pairingPinInput = "") }
        connectionManager.connect(ip, port, "TX20 Pro ($ip)")
    }

    fun reconnect() {
        connectionManager.reconnectLastDevice()
    }

    fun disconnect() {
        connectionManager.disconnect()
    }

    fun submitPin() {
        connectionManager.submitPairingPin(_uiState.value.pairingPinInput)
    }

    fun sendKeyAction(action: RemoteAction) {
        connectionManager.sendCommand(Tx20Command.KeyAction(action))
    }

    fun onMouseMove(rawDx: Float, rawDy: Float) {
        val factor = _uiState.value.mouseSensitivity
        pendingDx += rawDx * factor
        pendingDy += rawDy * factor
        val now = System.currentTimeMillis()
        if (now - lastMouseFlushMs >= 16L) {
            flushMouseDelta(now)
        }
    }

    fun flushMouseMoveEnd() {
        flushMouseDelta(System.currentTimeMillis())
    }

    private fun flushMouseDelta(now: Long) {
        if (kotlin.math.abs(pendingDx) >= 0.4f || kotlin.math.abs(pendingDy) >= 0.4f) {
            connectionManager.sendCommand(Tx20Command.MouseMove(pendingDx, pendingDy))
            pendingDx = 0f
            pendingDy = 0f
            lastMouseFlushMs = now
        }
    }

    fun onMouseClick() {
        connectionManager.sendCommand(Tx20Command.MouseClick)
    }

    fun onMouseDoubleClick() {
        connectionManager.sendCommand(Tx20Command.MouseDoubleClick)
    }

    fun onMouseScroll(dx: Float, dy: Float) {
        connectionManager.sendCommand(Tx20Command.MouseScroll(dx, dy))
    }

    fun sendKeyboardText(append: Boolean = true) {
        val text = _uiState.value.keyboardText
        if (text.isNotEmpty()) {
            _uiState.update { it.copy(keyboardText = "") }
            connectionManager.sendCommand(Tx20Command.TextInput(text = text, append = append))
        }
    }

    fun clearNotice() {
        connectionManager.clearNotice()
    }

    override fun onCleared() {
        super.onCleared()
        connectionManager.stopAutoReconnectMonitor()
        connectionManager.stopDiscovery()
        connectionManager.disconnect()
    }

    companion object {
        private const val KEY_OPERATING_MODE = "operating_mode"

        fun detectTvDevice(context: Context): Boolean {
            val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            val isTelevisionUi = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
            val pm = context.packageManager
            val hasLeanback = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            val hasTouchscreen = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
            return isTelevisionUi || hasLeanback || !hasTouchscreen
        }
    }
}
