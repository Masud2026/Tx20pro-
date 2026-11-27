package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.DeveloperContactFooter
import com.example.ui.components.Tx20FuturisticBackground
import com.example.ui.components.Tx20LogoMark
import com.example.ui.theme.TxBorderBlue
import com.example.ui.theme.TxCyan
import com.example.ui.theme.TxElectricBlue
import com.example.ui.theme.TxEmerald
import com.example.ui.theme.TxNavyCard
import com.example.ui.theme.TxNavySurface
import com.example.ui.theme.TxTextPrimary
import com.example.ui.theme.TxTextSecondary
import com.example.viewmodel.OperatingMode

@Composable
fun ModeSelectionScreen(
    detectedIsTvBox: Boolean,
    onSelectMode: (OperatingMode) -> Unit
) {
    Tx20FuturisticBackground(
        modifier = Modifier.testTag("mode_selection_screen")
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
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Tx20LogoMark(size = 64.dp, animateGlow = true)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "CHOOSE DEVICE MODE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TxTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (detectedIsTvBox) {
                        "Detected TV / Box device — TV Box Receiver Mode recommended"
                    } else {
                        "Detected Smartphone — Smartphone Remote Mode recommended"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TxCyan,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "আপনি পরে Settings থেকে যেকোনো সময় মোড পরিবর্তন করতে পারবেন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TxTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                ModeChoiceCard(
                    badge = "OPTION A",
                    title = "Smartphone Remote Mode",
                    subtitle = "ফোন থেকে টিভি বক্স কন্ট্রোল করার জন্য (Redmi Note 11)",
                    recommended = !detectedIsTvBox,
                    icon = Icons.Rounded.PhoneAndroid,
                    onClick = { onSelectMode(OperatingMode.REMOTE) },
                    modifier = Modifier.testTag("select_remote_mode_card")
                )

                Spacer(modifier = Modifier.height(14.dp))

                ModeChoiceCard(
                    badge = "OPTION B",
                    title = "TV Box Receiver Mode",
                    subtitle = "TX20 Pro Android TV Box-এ রিমোট কমান্ড রিসিভ করার জন্য",
                    recommended = detectedIsTvBox,
                    icon = Icons.Rounded.Tv,
                    onClick = { onSelectMode(OperatingMode.RECEIVER) },
                    modifier = Modifier.testTag("select_receiver_mode_card")
                )
            }

            DeveloperContactFooter()
        }
    }
}

@Composable
private fun ModeChoiceCard(
    badge: String,
    title: String,
    subtitle: String,
    recommended: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = if (recommended) TxNavyCard else TxNavySurface,
        border = BorderStroke(
            width = if (recommended) 1.8.dp else 1.dp,
            color = if (recommended) TxCyan else TxBorderBlue
        )
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (recommended) TxElectricBlue.copy(alpha = 0.32f) else TxNavyCard,
                border = BorderStroke(1.dp, if (recommended) TxCyan else TxBorderBlue),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TxCyan,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TxCyan
                    )
                    if (recommended) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = TxEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, TxEmerald.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "RECOMMENDED",
                                style = MaterialTheme.typography.labelSmall,
                                color = TxEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TxTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TxTextSecondary
                )
            }
        }
    }
}
