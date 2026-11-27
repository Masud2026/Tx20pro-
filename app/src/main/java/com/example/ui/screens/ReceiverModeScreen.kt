package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.receiver.ReceiverServerService
import com.example.receiver.Tx20AccessibilityService
import com.example.ui.components.DeveloperContactFooter
import com.example.ui.components.SettingsAndAboutSheet
import com.example.ui.components.SetupCompatibilitySheet
import com.example.ui.components.Tx20FuturisticBackground
import com.example.ui.components.Tx20LogoMark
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
import com.example.viewmodel.RemoteUiState
import com.example.viewmodel.RemoteViewModel

@Composable
fun ReceiverModeScreen(
    uiState: RemoteUiState,
    viewModel: RemoteViewModel
) {
    val context = LocalContext.current
    val serverState by ReceiverServerService.serverState.collectAsStateWithLifecycle()
    val accessibilityEnabled by Tx20AccessibilityService.isServiceEnabled.collectAsStateWithLifecycle()

    Tx20FuturisticBackground(
        modifier = Modifier.testTag("receiver_mode_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tx20LogoMark(size = 40.dp, animateGlow = false)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "TX20 PRO • RECEIVER MODE",
                                style = MaterialTheme.typography.titleLarge,
                                color = TxTextPrimary
                            )
                            Text(
                                text = "ANDROID ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • LOCAL WI-FI",
                                style = MaterialTheme.typography.labelSmall,
                                color = TxCyan
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = {
                            context.startService(
                                Intent(context, ReceiverServerService::class.java).apply {
                                    action = ReceiverServerService.ACTION_REFRESH_NETWORK
                                }
                            )
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh IP", tint = TxCyan)
                        }
                        IconButton(
                            onClick = { viewModel.openSettingsSheet(true) },
                            modifier = Modifier.testTag("btn_receiver_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings_button),
                                tint = TxCyan
                            )
                        }
                    }
                }

                // Network & Pairing PIN Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TxNavySurface,
                    border = BorderStroke(
                        1.5.dp,
                        if (serverState.isRunning) TxCyan.copy(alpha = 0.7f) else TxRedGlow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "TV BOX WI-FI IP & PORT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RxLabelColor
                                )
                                Text(
                                    text = "${serverState.localIp}:${serverState.tcpPort}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TxCyan,
                                    modifier = Modifier.testTag("receiver_ip_text")
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TxNavyCard,
                                border = BorderStroke(1.dp, TxElectricBlue)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "PAIRING PIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TxTextSecondary
                                    )
                                    Text(
                                        text = serverState.pairingPin,
                                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 4.sp),
                                        color = Color.White,
                                        modifier = Modifier.testTag("receiver_pin_text")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (serverState.connectedClientName != null) {
                                    "Connected: ${serverState.connectedClientName} (${serverState.connectedClientIp})"
                                } else {
                                    "Status: ${serverState.lastCommandLog}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (serverState.connectedClientName != null) TxEmerald else TxTextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    context.startService(
                                        Intent(context, ReceiverServerService::class.java).apply {
                                            action = ReceiverServerService.ACTION_REGENERATE_PIN
                                        }
                                    )
                                },
                                border = BorderStroke(1.dp, TxBorderBlue)
                            ) {
                                Text("NEW PIN", color = TxCyan)
                            }
                        }
                    }
                }

                // Accessibility Setup Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TxNavySurface,
                    border = BorderStroke(1.5.dp, if (accessibilityEnabled) TxEmerald else TxAmber),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (accessibilityEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (accessibilityEnabled) TxEmerald else TxAmber
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (accessibilityEnabled) {
                                    "ACCESSIBILITY SERVICE ACTIVE"
                                } else {
                                    "ENABLE ACCESSIBILITY ON TV BOX"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (accessibilityEnabled) TxEmerald else TxAmber
                            )
                        }

                        Text(
                            text = "১. নিচের বাটনে ক্লিক করে TV Box Settings > Accessibility খুলুন।\n" +
                                "২. 'TX20 PRO Air Mouse & Remote' সিলেক্ট করে ON করুন।\n" +
                                "৩. এটি ON থাকলে Air Mouse কার্সর, ক্লিক, ডাবল-ক্লিক, স্ক্রল, Home, Back এবং টেক্সট ইনপুট কাজ করবে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TxTextSecondary
                        )

                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TxElectricBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_accessibility_settings_btn")
                        ) {
                            Icon(Icons.Rounded.AccessibilityNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("OPEN ACCESSIBILITY SETTINGS", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Honest Android 7 Capabilities & ADB Guide
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TxNavyCard,
                    border = BorderStroke(1.dp, TxBorderBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = TxCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ANDROID 7 (API 24) LIMITATIONS & ADB INFO",
                                style = MaterialTheme.typography.titleMedium,
                                color = TxTextPrimary
                            )
                        }
                        Text(
                            text = "• সরাসরি কাজ করে (No Root/ADB): Air Mouse Cursor, Click, Double-Click, Scroll, Home, Back, Power Menu (Dialog), Volume Up/Down/Mute, Focus D-Pad, ও EditText-এ Text Input।\n" +
                                "• যেগুলো Android 7 ব্লক করে: সরাসরি হার্ডওয়্যার Power Off/Sleep, এবং কিছু গেম বা YouTube TV-এর মতো কাস্টম অ্যাপে hardware KeyEvent (MENU/ENTER/DPAD)। এগুলোর জন্য ADB over Wi-Fi (adb tcpip 5555) অথবা Root প্রয়োজন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TxTextSecondary
                        )
                    }
                }
            }

            DeveloperContactFooter()
        }
    }

    if (uiState.showSettingsSheet) {
        SettingsAndAboutSheet(
            currentMode = OperatingMode.RECEIVER,
            sensitivity = uiState.mouseSensitivity,
            onSensitivityChange = { viewModel.setMouseSensitivity(it) },
            onSwitchMode = { viewModel.selectOperatingMode(it) },
            onViewDeveloperIntro = { viewModel.reopenDeveloperIntro() },
            onOpenGuide = { viewModel.openGuideSheet(true) },
            onDismiss = { viewModel.openSettingsSheet(false) }
        )
    }

    if (uiState.showGuideSheet) {
        SetupCompatibilitySheet(
            onDismiss = { viewModel.openGuideSheet(false) }
        )
    }
}

private val RxLabelColor = TxTextSecondary
