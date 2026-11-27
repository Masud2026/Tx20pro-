package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.protocol.RemoteAction
import com.example.ui.theme.TxBlack
import com.example.ui.theme.TxBlueBright
import com.example.ui.theme.TxBorderBlue
import com.example.ui.theme.TxCyan
import com.example.ui.theme.TxElectricBlue
import com.example.ui.theme.TxNavyCard
import com.example.ui.theme.TxNavyDeep
import com.example.ui.theme.TxNavyElevated
import com.example.ui.theme.TxNavySurface
import com.example.ui.theme.TxRedGlow
import com.example.ui.theme.TxTextMuted
import com.example.ui.theme.TxTextPrimary
import com.example.ui.theme.TxTextSecondary

@Composable
fun SystemActionRow(
    enabled: Boolean,
    onAction: (RemoteAction) -> Unit,
    onOpenKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlowPillButton(
            label = "POWER",
            icon = Icons.Rounded.PowerSettingsNew,
            accentColor = TxRedGlow,
            contentDescription = stringResource(R.string.cd_power_button),
            enabled = enabled,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onAction(RemoteAction.POWER)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("btn_power")
        )
        GlowPillButton(
            label = "HOME",
            icon = Icons.Rounded.Home,
            accentColor = TxElectricBlue,
            contentDescription = stringResource(R.string.cd_home_button),
            enabled = enabled,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAction(RemoteAction.HOME)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("btn_home")
        )
        GlowPillButton(
            label = "BACK",
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            accentColor = TxCyan,
            contentDescription = stringResource(R.string.cd_back_button),
            enabled = enabled,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAction(RemoteAction.BACK)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("btn_back")
        )
        GlowPillButton(
            label = "MENU",
            icon = Icons.Rounded.Menu,
            accentColor = TxBlueBright,
            contentDescription = stringResource(R.string.cd_menu_button),
            enabled = enabled,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAction(RemoteAction.MENU)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("btn_menu")
        )
        GlowPillButton(
            label = "KEYS",
            icon = Icons.Rounded.Keyboard,
            accentColor = TxCyan,
            contentDescription = stringResource(R.string.cd_keyboard_button),
            enabled = true,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenKeyboard()
            },
            modifier = Modifier
                .weight(1f)
                .testTag("btn_keyboard")
        )
    }
}

@Composable
fun VolumeControlBar(
    enabled: Boolean,
    onAction: (RemoteAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TxNavySurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, TxBorderBlue)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VolumeButton(
                icon = Icons.AutoMirrored.Rounded.VolumeDown,
                label = "VOL -",
                contentDescription = stringResource(R.string.cd_volume_down),
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAction(RemoteAction.VOL_DOWN)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_vol_down")
            )
            VolumeButton(
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                label = "MUTE",
                contentDescription = stringResource(R.string.cd_volume_mute),
                enabled = enabled,
                accentColor = TxRedGlow,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAction(RemoteAction.MUTE)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_mute")
            )
            VolumeButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = "VOL +",
                contentDescription = stringResource(R.string.cd_volume_up),
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAction(RemoteAction.VOL_UP)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_vol_up")
            )
        }
    }
}

@Composable
fun AirMouseTouchpadPanel(
    enabled: Boolean,
    sensitivity: Float,
    onSensitivityChange: (Float) -> Unit,
    onMouseMove: (Float, Float) -> Unit,
    onMouseMoveEnd: () -> Unit,
    onMouseClick: () -> Unit,
    onMouseDoubleClick: () -> Unit,
    onMouseScroll: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var pointerPos by remember { mutableStateOf<Offset?>(null) }
    var tapPulseTarget by remember { mutableFloatStateOf(0f) }
    val tapPulse by animateFloatAsState(
        targetValue = tapPulseTarget,
        animationSpec = tween(220),
        finishedListener = { tapPulseTarget = 0f },
        label = "tap_pulse"
    )
    var scrollAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Large Touchpad + Edge Scroll Rail
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main Air Mouse Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(TxNavyElevated.copy(alpha = 0.72f), TxNavyDeep)
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            if (enabled) listOf(TxCyan.copy(alpha = 0.75f), TxElectricBlue)
                            else listOf(TxBorderBlue, TxBorderBlue)
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .pointerInput(enabled) {
                        detectTapGestures(
                            onTap = { offset ->
                                pointerPos = offset
                                tapPulseTarget = 1f
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMouseClick()
                            },
                            onDoubleTap = { offset ->
                                pointerPos = offset
                                tapPulseTarget = 1.4f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onMouseDoubleClick()
                            }
                        )
                    }
                    .pointerInput(enabled) {
                        detectDragGestures(
                            onDragStart = { start -> pointerPos = start },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                pointerPos = change.position
                                onMouseMove(dragAmount.x, dragAmount.y)
                            },
                            onDragEnd = {
                                pointerPos = null
                                onMouseMoveEnd()
                            },
                            onDragCancel = {
                                pointerPos = null
                                onMouseMoveEnd()
                            }
                        )
                    }
                    .testTag("air_mouse_touchpad")
            ) {
                // Touchpad Grid & Glow Pointer Feedback
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 28.dp.toPx()
                    val dotColor = TxCyan.copy(alpha = 0.08f)
                    var gx = step
                    while (gx < size.width) {
                        var gy = step
                        while (gy < size.height) {
                            drawCircle(dotColor, radius = 1.5.dp.toPx(), center = Offset(gx, gy))
                            gy += step
                        }
                        gx += step
                    }

                    pointerPos?.let { pos ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(TxCyan.copy(alpha = 0.42f), Color.Transparent),
                                center = pos,
                                radius = 56.dp.toPx()
                            ),
                            radius = 56.dp.toPx(),
                            center = pos
                        )
                        drawCircle(
                            color = TxCyan,
                            radius = 6.dp.toPx() + (tapPulse * 10.dp.toPx()),
                            center = pos
                        )
                    }
                }

                // Watermark hint
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mouse,
                        contentDescription = null,
                        tint = TxCyan.copy(alpha = 0.35f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AIR MOUSE TOUCHPAD",
                        style = MaterialTheme.typography.labelLarge,
                        color = TxTextSecondary.copy(alpha = 0.65f)
                    )
                    Text(
                        text = "Slide to move • Tap = Click • 2x Tap = Double Click",
                        style = MaterialTheme.typography.labelSmall,
                        color = TxTextMuted
                    )
                }
            }

            // Dedicated Vertical Scroll Rail
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(TxNavyCard)
                    .border(1.dp, TxBorderBlue, RoundedCornerShape(22.dp))
                    .pointerInput(enabled) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                scrollAccum += dragAmount.y
                                if (kotlin.math.abs(scrollAccum) >= 24f) {
                                    onMouseScroll(0f, scrollAccum)
                                    scrollAccum = 0f
                                }
                            },
                            onDragEnd = {
                                if (kotlin.math.abs(scrollAccum) > 6f) {
                                    onMouseScroll(0f, scrollAccum)
                                }
                                scrollAccum = 0f
                            }
                        )
                    }
                    .testTag("air_mouse_scroll_rail"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMouseScroll(0f, -180f)
                            }
                            .padding(top = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Scroll Up",
                            tint = TxCyan
                        )
                    }

                    Text(
                        text = "S\nC\nR\nO\nL\nL",
                        style = MaterialTheme.typography.labelSmall,
                        color = TxTextMuted,
                        lineHeight = 12.sp
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMouseScroll(0f, 180f)
                            }
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Scroll Down",
                            tint = TxCyan
                        )
                    }
                }
            }
        }

        // Quick Click Buttons + Sensitivity
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlowPillButton(
                label = "CLICK",
                icon = Icons.Rounded.TouchApp,
                accentColor = TxElectricBlue,
                contentDescription = "Left Click",
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMouseClick()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_mouse_click")
            )
            GlowPillButton(
                label = "2X CLICK",
                icon = Icons.Rounded.AdsClick,
                accentColor = TxCyan,
                contentDescription = "Double Click",
                enabled = enabled,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMouseDoubleClick()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_mouse_double_click")
            )
            Surface(
                modifier = Modifier.weight(1.3f),
                shape = RoundedCornerShape(16.dp),
                color = TxNavySurface,
                border = BorderStroke(1.dp, TxBorderBlue)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "SPEED ${String.format("%.1fx", sensitivity)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TxCyan
                    )
                    Slider(
                        value = sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.6f..3.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = TxCyan,
                            activeTrackColor = TxElectricBlue,
                            inactiveTrackColor = TxBorderBlue
                        ),
                        modifier = Modifier.height(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DPadNavigationPanel(
    enabled: Boolean,
    onAction: (RemoteAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(264.dp),
            shape = CircleShape,
            color = TxNavySurface,
            border = BorderStroke(2.dp, Brush.linearGradient(listOf(TxCyan.copy(alpha = 0.8f), TxElectricBlue)))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // UP
                DPadDirectionButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.cd_dpad_up),
                    enabled = enabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction(RemoteAction.UP)
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .testTag("btn_dpad_up")
                )
                // DOWN
                DPadDirectionButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_dpad_down),
                    enabled = enabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction(RemoteAction.DOWN)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .testTag("btn_dpad_down")
                )
                // LEFT
                DPadDirectionButton(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_dpad_left),
                    enabled = enabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction(RemoteAction.LEFT)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .testTag("btn_dpad_left")
                )
                // RIGHT
                DPadDirectionButton(
                    icon = Icons.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_dpad_right),
                    enabled = enabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction(RemoteAction.RIGHT)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .testTag("btn_dpad_right")
                )

                // OK Center Button
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(92.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAction(RemoteAction.OK)
                        }
                        .testTag("btn_dpad_ok"),
                    shape = CircleShape,
                    color = TxElectricBlue.copy(alpha = if (enabled) 0.9f else 0.45f),
                    border = BorderStroke(2.dp, TxCyan)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DPadDirectionButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(64.dp)
            .clip(CircleShape)
            .background(TxNavyCard.copy(alpha = 0.85f))
            .border(1.dp, TxBorderBlue, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) TxCyan else TxTextMuted,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun GlowPillButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = TxNavyCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (enabled) 0.72f else 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) accentColor else TxTextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) TxTextPrimary else TxTextSecondary
            )
        }
    }
}

@Composable
private fun VolumeButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    accentColor: Color = TxCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = TxNavyCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (enabled) 0.55f else 0.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) accentColor else TxTextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) TxTextPrimary else TxTextSecondary
            )
        }
    }
}
