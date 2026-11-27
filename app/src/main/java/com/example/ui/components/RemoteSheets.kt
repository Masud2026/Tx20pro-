package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.network.ConnectionSnapshot
import com.example.protocol.DiscoveredTvBox
import com.example.protocol.RemoteAction
import com.example.ui.theme.TxBorderBlue
import com.example.ui.theme.TxCyan
import com.example.ui.theme.TxElectricBlue
import com.example.ui.theme.TxEmerald
import com.example.ui.theme.TxNavyCard
import com.example.ui.theme.TxNavyDeep
import com.example.ui.theme.TxNavySurface
import com.example.ui.theme.TxRedGlow
import com.example.ui.theme.TxTextPrimary
import com.example.ui.theme.TxTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDiscoverySheet(
    snapshot: ConnectionSnapshot,
    manualIp: String,
    manualPort: String,
    onManualIpChange: (String) -> Unit,
    onManualPortChange: (String) -> Unit,
    onScanClick: () -> Unit,
    onSelectDevice: (DiscoveredTvBox) -> Unit,
    onConnectManual: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TxNavyDeep,
        contentColor = TxTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CONNECT TO TX20 PRO",
                        style = MaterialTheme.typography.titleLarge,
                        color = TxTextPrimary
                    )
                    Text(
                        text = "Same Wi-Fi • No Internet Required",
                        style = MaterialTheme.typography.labelSmall,
                        color = TxCyan
                    )
                }
                IconButton(onClick = onScanClick, modifier = Modifier.testTag("sheet_scan_button")) {
                    if (snapshot.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = TxCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan Wi-Fi",
                            tint = TxCyan
                        )
                    }
                }
            }

            // Discovered TV Boxes
            if (snapshot.discoveredDevices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TxNavySurface,
                    border = BorderStroke(1.dp, TxBorderBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = TxCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (snapshot.isScanning) {
                                "Scanning local Wi-Fi for TX20 PRO Receiver..."
                            } else {
                                "No TV Box auto-detected yet. Open TX20 PRO Receiver on your TV Box or enter its IP below."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TxTextSecondary
                        )
                    }
                }
            } else {
                snapshot.discoveredDevices.forEach { box ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDevice(box) },
                        shape = RoundedCornerShape(16.dp),
                        color = TxNavyCard,
                        border = BorderStroke(1.dp, TxCyan.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Tv,
                                    contentDescription = null,
                                    tint = TxCyan
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = box.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TxTextPrimary
                                    )
                                    Text(
                                        text = "${box.host}:${box.port} • ${box.source}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TxTextSecondary
                                    )
                                }
                            }
                            Text(
                                text = "CONNECT",
                                style = MaterialTheme.typography.labelMedium,
                                color = TxEmerald
                            )
                        }
                    }
                }
            }

            // Manual IP Connect
            Text(
                text = "MANUAL WI-FI IP CONNECTION",
                style = MaterialTheme.typography.labelMedium,
                color = TxCyan
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualIp,
                    onValueChange = onManualIpChange,
                    label = { Text("TV Box IP (e.g. 192.168.1.105)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TxCyan,
                        unfocusedBorderColor = TxBorderBlue,
                        focusedLabelColor = TxCyan,
                        unfocusedLabelColor = TxTextSecondary,
                        focusedTextColor = TxTextPrimary,
                        unfocusedTextColor = TxTextPrimary
                    ),
                    modifier = Modifier
                        .weight(2f)
                        .testTag("manual_ip_input")
                )
                OutlinedTextField(
                    value = manualPort,
                    onValueChange = onManualPortChange,
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TxCyan,
                        unfocusedBorderColor = TxBorderBlue,
                        focusedLabelColor = TxCyan,
                        unfocusedLabelColor = TxTextSecondary,
                        focusedTextColor = TxTextPrimary,
                        unfocusedTextColor = TxTextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_port_input")
                )
            }

            Button(
                onClick = onConnectManual,
                colors = ButtonDefaults.buttonColors(containerColor = TxElectricBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("connect_manual_button")
            ) {
                Icon(imageVector = Icons.Rounded.Link, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CONNECT VIA IP", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardInputSheet(
    text: String,
    connected: Boolean,
    onTextChange: (String) -> Unit,
    onSendText: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TxNavyDeep,
        contentColor = TxTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TV BOX KEYBOARD INPUT",
                style = MaterialTheme.typography.titleLarge,
                color = TxTextPrimary
            )
            Text(
                text = if (connected) {
                    "Click a text box on the TV first, then type and tap Send."
                } else {
                    "Connect to TX20 PRO Receiver first to send text."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TxTextSecondary
            )

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                label = { Text("Type text for TV Box...") },
                singleLine = false,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendText() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TxCyan,
                    unfocusedBorderColor = TxBorderBlue,
                    focusedTextColor = TxTextPrimary,
                    unfocusedTextColor = TxTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tv_keyboard_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBackspace,
                    border = BorderStroke(1.dp, TxBorderBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = TxCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("DEL", color = TxTextPrimary)
                }
                OutlinedButton(
                    onClick = onEnter,
                    border = BorderStroke(1.dp, TxBorderBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ENTER", color = TxCyan)
                }
                Button(
                    onClick = onSendText,
                    colors = ButtonDefaults.buttonColors(containerColor = TxElectricBlue),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("send_tv_text_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SEND")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun PairingPinDialog(
    deviceName: String,
    pinInput: String,
    errorText: String?,
    onPinChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = TxNavyDeep,
        titleContentColor = TxTextPrimary,
        textContentColor = TxTextSecondary,
        title = {
            Text("PAIR WITH $deviceName", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Look at your TV screen inside TX20 PRO Receiver and enter the 4-digit pairing PIN:",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = onPinChange,
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TxCyan,
                        unfocusedBorderColor = TxBorderBlue,
                        focusedTextColor = TxTextPrimary,
                        unfocusedTextColor = TxTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pairing_pin_input")
                )
                if (!errorText.isNullOrBlank()) {
                    Text(errorText, color = TxRedGlow, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = TxElectricBlue),
                modifier = Modifier.testTag("pairing_submit_button")
            ) {
                Text("PAIR NOW", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("CANCEL", color = TxTextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupCompatibilitySheet(
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TxNavyDeep,
        contentColor = TxTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TX20 PRO SETUP & ANDROID 7 GUIDE",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TxCyan
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TxTextSecondary)
                }
            }

            GuideCard(
                title = "১. টিভি বক্সে কী করতে হবে (TV Box Receiver)",
                body = "আপনার TX20 Pro (Android 7) টিভি বক্সে TX20 PRO Receiver অ্যাপটি ইনস্টল করে ওপেন করুন। ফোনের সাথে একই Wi-Fi এ রাখুন এবং Settings > Accessibility থেকে TX20 PRO Air Mouse & Remote সার্ভিসটি ON করুন।"
            )
            GuideCard(
                title = "২. কোন ফিচারগুলো সরাসরি কাজ করে (No Root/ADB)",
                body = "• Air Mouse কার্সর, Single Click, Double Click, Scroll (Android 7 dispatchGesture + Accessibility Overlay)\n• Back, Home, Volume Up/Down/Mute\n• Power (Android 7-এর Power Menu ওপেন করে)\n• D-Pad ফোকাস নেভিগেশন ও EditText-এ টেক্সট ইনপুট।"
            )
            GuideCard(
                title = "৩. Android 7-এর সীমাবদ্ধতা (Honest Limitations)",
                body = "Android 7 নিরাপত্তা নিয়মের কারণে কোনো সাধারণ অ্যাপ রুট বা ADB ছাড়া সরাসরি টিভি বক্স হার্ডওয়্যার স্লিপ/পাওয়ার-অফ করতে পারে না, এবং কিছু গেম বা কাস্টম অ্যাপ (যেমন YouTube TV) Accessibility D-Pad/SetText ব্লক করলে সেখানে Air Mouse ব্যবহার করতে হবে বা ADB Wi-Fi (`adb tcpip 5555`) লাগবে।"
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndAboutSheet(
    currentMode: com.example.viewmodel.OperatingMode,
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    onSwitchMode: (com.example.viewmodel.OperatingMode) -> Unit,
    onViewDeveloperIntro: () -> Unit,
    onOpenGuide: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = TxNavyDeep,
        contentColor = TxTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SETTINGS & ABOUT",
                    style = MaterialTheme.typography.titleLarge,
                    color = TxCyan
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TxTextSecondary)
                }
            }

            // Operating Mode Switcher
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TxNavySurface,
                border = BorderStroke(1.dp, TxBorderBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "OPERATING MODE (একই APK-তে ২টি মোড)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TxCyan
                    )
                    Text(
                        text = "আপনার ফোনে Smartphone Remote Mode এবং TX20 Pro টিভি বক্সে TV Box Receiver Mode সিলেক্ট করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TxTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSwitchMode(com.example.viewmodel.OperatingMode.REMOTE) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (currentMode == com.example.viewmodel.OperatingMode.REMOTE) {
                                    TxElectricBlue
                                } else {
                                    TxNavyCard
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_switch_remote")
                        ) {
                            Text("Remote Mode", color = Color.White)
                        }
                        Button(
                            onClick = { onSwitchMode(com.example.viewmodel.OperatingMode.RECEIVER) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (currentMode == com.example.viewmodel.OperatingMode.RECEIVER) {
                                    TxElectricBlue
                                } else {
                                    TxNavyCard
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_switch_receiver")
                        ) {
                            Text("Receiver Mode", color = Color.White)
                        }
                    }
                }
            }

            if (currentMode == com.example.viewmodel.OperatingMode.REMOTE) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TxNavySurface,
                    border = BorderStroke(1.dp, TxBorderBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "AIR MOUSE SENSITIVITY (${String.format("%.1fx", sensitivity)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = TxCyan
                        )
                        androidx.compose.material3.Slider(
                            value = sensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.6f..3.2f
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenGuide()
                },
                border = BorderStroke(1.dp, TxBorderBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ANDROID 7 & ADB COMPATIBILITY GUIDE", color = TxCyan)
            }

            OutlinedButton(
                onClick = onViewDeveloperIntro,
                border = BorderStroke(1.dp, TxBorderBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("VIEW DEVELOPER PROFILE INTRO", color = TxTextPrimary)
            }

            // About Section with Exact Developer Contact Links
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TxNavyCard,
                border = BorderStroke(1.dp, TxCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ABOUT TX20 PRO",
                        style = MaterialTheme.typography.labelLarge,
                        color = TxCyan
                    )
                    Text(
                        text = "TX20 PRO • SMART REMOTE & AIR MOUSE (Unified Dual-Mode App)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TxTextSecondary
                    )
                    DeveloperContactFooter()
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TxNavySurface,
        border = BorderStroke(1.dp, TxBorderBlue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TxTextPrimary)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = TxTextSecondary)
        }
    }
}
