package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.network.ConnectionStatus
import com.example.protocol.RemoteAction
import com.example.ui.components.AirMouseTouchpadPanel
import com.example.ui.components.DPadNavigationPanel
import com.example.ui.components.DeveloperContactFooter
import com.example.ui.components.DeviceDiscoverySheet
import com.example.ui.components.KeyboardInputSheet
import com.example.ui.components.PairingPinDialog
import com.example.ui.components.SettingsAndAboutSheet
import com.example.ui.components.SetupCompatibilitySheet
import com.example.ui.components.SystemActionRow
import com.example.ui.components.Tx20FuturisticBackground
import com.example.ui.components.Tx20LogoMark
import com.example.ui.components.VolumeControlBar
import com.example.ui.theme.TxAmber
import com.example.ui.theme.TxBorderBlue
import com.example.ui.theme.TxCyan
import com.example.ui.theme.TxElectricBlue
import com.example.ui.theme.TxEmerald
import com.example.ui.theme.TxNavyCard
import com.example.ui.theme.TxNavySurface
import com.example.ui.theme.TxRedGlow
import com.example.ui.theme.TxTextPrimary
import com.example.ui.theme.TxTextSecondary
import com.example.viewmodel.OperatingMode
import com.example.viewmodel.RemotePanelMode
import com.example.viewmodel.RemoteUiState
import com.example.viewmodel.RemoteViewModel

@Composable
fun RemoteMainScreen(
    uiState: RemoteUiState,
    viewModel: RemoteViewModel
) {
    val conn = uiState.connection
    val isConnected = conn.status == ConnectionStatus.CONNECTED

    Tx20FuturisticBackground(
        modifier = Modifier.testTag("remote_main_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Top Header & Connection Status Bar
            RemoteTopHeader(
                uiState = uiState,
                onOpenDevices = { viewModel.openDeviceSheet(true) },
                onReconnect = { viewModel.reconnect() },
                onOpenSettings = { viewModel.openSettingsSheet(true) },
                onOpenDeveloper = { viewModel.reopenDeveloperIntro() }
            )

            // Main Interactive Remote Content
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                val isWide = maxWidth >= 660.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Notice / Accessibility Warning Banner
                    AnimatedVisibility(
                        visible = !conn.statusNotice.isNullOrBlank() || (isConnected && !conn.accessibilityEnabled),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val isWarning = isConnected && !conn.accessibilityEnabled
                        val message = if (isWarning) {
                            "TV Box Accessibility is OFF — enable TX20 PRO in TV Box Settings > Accessibility."
                        } else {
                            conn.statusNotice.orEmpty()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isWarning) TxAmber.copy(alpha = 0.14f) else TxNavySurface,
                            border = BorderStroke(1.dp, if (isWarning) TxAmber else TxBorderBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.clearNotice() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = if (isWarning) TxAmber else TxCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TxTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Power / Home / Back / Menu / Keyboard Row
                    SystemActionRow(
                        enabled = isConnected,
                        onAction = { viewModel.sendKeyAction(it) },
                        onOpenKeyboard = { viewModel.openKeyboardSheet(true) }
                    )

                    if (!isWide) {
                        PanelModeSwitcher(
                            mode = uiState.panelMode,
                            onModeSelect = { viewModel.setPanelMode(it) }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (uiState.panelMode) {
                                RemotePanelMode.AIR_MOUSE -> {
                                    AirMouseTouchpadPanel(
                                        enabled = isConnected,
                                        sensitivity = uiState.mouseSensitivity,
                                        onSensitivityChange = { viewModel.setMouseSensitivity(it) },
                                        onMouseMove = { dx, dy -> viewModel.onMouseMove(dx, dy) },
                                        onMouseMoveEnd = { viewModel.flushMouseMoveEnd() },
                                        onMouseClick = { viewModel.onMouseClick() },
                                        onMouseDoubleClick = { viewModel.onMouseDoubleClick() },
                                        onMouseScroll = { dx, dy -> viewModel.onMouseScroll(dx, dy) }
                                    )
                                }
                                RemotePanelMode.DPAD_REMOTE -> {
                                    DPadNavigationPanel(
                                        enabled = isConnected,
                                        onAction = { viewModel.sendKeyAction(it) }
                                    )
                                }
                            }
                        }
                    } else {
                        // Tablet / Foldable Expanded Split Pane
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AirMouseTouchpadPanel(
                                enabled = isConnected,
                                sensitivity = uiState.mouseSensitivity,
                                onSensitivityChange = { viewModel.setMouseSensitivity(it) },
                                onMouseMove = { dx, dy -> viewModel.onMouseMove(dx, dy) },
                                onMouseMoveEnd = { viewModel.flushMouseMoveEnd() },
                                onMouseClick = { viewModel.onMouseClick() },
                                onMouseDoubleClick = { viewModel.onMouseDoubleClick() },
                                onMouseScroll = { dx, dy -> viewModel.onMouseScroll(dx, dy) },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .fillMaxHeight()
                            )
                            DPadNavigationPanel(
                                enabled = isConnected,
                                onAction = { viewModel.sendKeyAction(it) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    // Volume Bar (Vol-, Mute, Vol+)
                    VolumeControlBar(
                        enabled = isConnected,
                        onAction = { viewModel.sendKeyAction(it) }
                    )
                }
            }

            // Developer Contact Footer (always visible at bottom)
            DeveloperContactFooter()
        }
    }

    // Pairing PIN Dialog
    if (conn.status == ConnectionStatus.PAIRING_REQUIRED) {
        PairingPinDialog(
            deviceName = conn.deviceName ?: "TX20 Pro",
            pinInput = uiState.pairingPinInput,
            errorText = conn.pairError,
            onPinChange = { viewModel.updatePairingPin(it) },
            onSubmit = { viewModel.submitPin() },
            onCancel = { viewModel.disconnect() }
        )
    }

    // Discovery & Manual IP Sheet
    if (uiState.showDeviceSheet) {
        DeviceDiscoverySheet(
            snapshot = conn,
            manualIp = uiState.manualIp,
            manualPort = uiState.manualPort,
            onManualIpChange = { viewModel.updateManualIp(it) },
            onManualPortChange = { viewModel.updateManualPort(it) },
            onScanClick = { viewModel.startScan() },
            onSelectDevice = { viewModel.connectToBox(it) },
            onConnectManual = { viewModel.connectManual() },
            onDismiss = { viewModel.openDeviceSheet(false) }
        )
    }

    // TV Keyboard Input Sheet
    if (uiState.showKeyboardSheet) {
        KeyboardInputSheet(
            text = uiState.keyboardText,
            connected = isConnected,
            onTextChange = { viewModel.updateKeyboardText(it) },
            onSendText = { viewModel.sendKeyboardText(append = true) },
            onBackspace = { viewModel.sendKeyAction(RemoteAction.BACKSPACE) },
            onEnter = { viewModel.sendKeyAction(RemoteAction.ENTER) },
            onDismiss = { viewModel.openKeyboardSheet(false) }
        )
    }

    // Settings & Mode Switcher + About Sheet
    if (uiState.showSettingsSheet) {
        SettingsAndAboutSheet(
            currentMode = OperatingMode.REMOTE,
            sensitivity = uiState.mouseSensitivity,
            onSensitivityChange = { viewModel.setMouseSensitivity(it) },
            onSwitchMode = { viewModel.selectOperatingMode(it) },
            onViewDeveloperIntro = { viewModel.reopenDeveloperIntro() },
            onOpenGuide = { viewModel.openGuideSheet(true) },
            onDismiss = { viewModel.openSettingsSheet(false) }
        )
    }

    // Compatibility & Setup Guide Sheet
    if (uiState.showGuideSheet) {
        SetupCompatibilitySheet(
            onDismiss = { viewModel.openGuideSheet(false) }
        )
    }
}

@Composable
private fun RemoteTopHeader(
    uiState: RemoteUiState,
    onOpenDevices: () -> Unit,
    onReconnect: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDeveloper: () -> Unit
) {
    val conn = uiState.connection
    val (statusLabel, statusColor) = when (conn.status) {
        ConnectionStatus.CONNECTED -> (conn.deviceName ?: "CONNECTED") to TxEmerald
        ConnectionStatus.CONNECTING -> "CONNECTING..." to TxCyan
        ConnectionStatus.PAIRING_REQUIRED -> "ENTER PIN" to TxAmber
        ConnectionStatus.DISCONNECTED -> if (conn.isScanning) "SCANNING..." to TxCyan else "DISCONNECTED" to TxRedGlow
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = TxNavySurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, TxBorderBlue)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenDeveloper() }
                        .padding(end = 6.dp)
                ) {
                    Tx20LogoMark(size = 36.dp, animateGlow = false)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TxTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = TxCyan
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReconnect,
                        modifier = Modifier.testTag("btn_reconnect")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reconnect_button),
                            tint = TxCyan
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("btn_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings_button),
                            tint = TxCyan
                        )
                    }
                }
            }

            // Connection Status & Pair Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TxNavyCard)
                    .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDevices)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("connection_status_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = if (conn.status == ConnectionStatus.CONNECTED && conn.connectedHost != null) {
                            "$statusLabel (${conn.connectedHost})"
                        } else {
                            statusLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TxTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CastConnected,
                        contentDescription = stringResource(R.string.cd_devices_button),
                        tint = TxCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (conn.status == ConnectionStatus.CONNECTED) "SWITCH" else "PAIR / SCAN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TxCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelModeSwitcher(
    mode: RemotePanelMode,
    onModeSelect: (RemotePanelMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TxNavySurface,
        border = BorderStroke(1.dp, TxBorderBlue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeTabButton(
                selected = mode == RemotePanelMode.AIR_MOUSE,
                label = "AIR MOUSE",
                icon = Icons.Rounded.Mouse,
                onClick = { onModeSelect(RemotePanelMode.AIR_MOUSE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_air_mouse")
            )
            ModeTabButton(
                selected = mode == RemotePanelMode.DPAD_REMOTE,
                label = "D-PAD REMOTE",
                icon = Icons.Rounded.Gamepad,
                onClick = { onModeSelect(RemotePanelMode.DPAD_REMOTE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_dpad_remote")
            )
        }
    }
}

@Composable
private fun ModeTabButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) TxElectricBlue else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, TxCyan.copy(alpha = 0.7f)) else null
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else TxTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TxTextSecondary
            )
        }
    }
}
