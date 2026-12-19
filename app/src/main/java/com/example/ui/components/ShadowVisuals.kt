package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.VoiceState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ShadowBlueGlow
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.ShadowObsidian
import com.example.ui.theme.ShadowPurpleGlow
import com.example.ui.theme.ShadowSurfaceBorder
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ShadowAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ShadowObsidian)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x282979FF), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x248B5CF6), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.34f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.92f, size.height * 0.34f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x1600E5FF), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.95f),
                        radius = size.width * 0.7f
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.5f, size.height * 0.95f)
                )
            }
    ) {
        content()
    }
}

@Composable
fun ShadowLogoMark(size: Dp = 40.dp) {
    Image(
        painter = painterResource(R.drawable.shadow_launcher_fg),
        contentDescription = "Shadow Assistant Logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(ElectricCyan.copy(alpha = 0.7f), NeonPurple.copy(alpha = 0.7f))),
                shape = RoundedCornerShape(12.dp)
            )
    )
}

@Composable
fun ShadowBrandTitle() {
    Column {
        Text(
            text = "SHADOW",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            letterSpacing = 1.6.sp,
            color = TextPrimary,
            lineHeight = 20.sp
        )
        Text(
            text = "ASSISTANT",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 2.4.sp,
            color = NeonPurpleBright,
            lineHeight = 13.sp
        )
    }
}

@Composable
fun ShadowCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ShadowSurfaceBorder,
    glowAccent: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val brush = if (glowAccent != null) {
        Brush.linearGradient(listOf(glowAccent.copy(alpha = 0.55f), borderColor.copy(alpha = 0.6f)))
    } else {
        Brush.linearGradient(listOf(borderColor.copy(alpha = 0.75f), borderColor.copy(alpha = 0.35f)))
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, brush, RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = ShadowGraphite.copy(alpha = 0.86f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun ShadowStatusChip(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = ShadowGraphite.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun ShadowScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("screen_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
        } else {
            Spacer(modifier = Modifier.width(6.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ShadowVoiceOrbWithWaveform(
    voiceState: VoiceState,
    rmsLevel: Float,
    isBusy: Boolean,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING || isBusy
    val transition = rememberInfiniteTransition(label = "orb_pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1100 else 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val glowScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (active) 1.09f else 1.01f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 900 else 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    val ringColor by animateColorAsState(
        targetValue = when {
            voiceState == VoiceState.LISTENING -> ElectricCyan
            voiceState == VoiceState.SPEAKING -> NeonPurpleBright
            voiceState == VoiceState.ERROR -> StatusError
            isBusy -> ElectricBlue
            else -> ElectricBlue
        },
        label = "ring_color"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Left Waveform
            WaveformSideBars(
                barCount = 9,
                phase = phase,
                intensity = if (voiceState == VoiceState.LISTENING) (0.35f + rmsLevel * 0.65f)
                else if (voiceState == VoiceState.SPEAKING || isBusy) 0.52f else 0.14f,
                accentStart = ElectricBlue,
                accentEnd = ElectricCyan,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .padding(end = 10.dp)
            )

            // Center Glowing Voice Orb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(144.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = (size.minDimension / 2f) * glowScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ringColor.copy(alpha = if (active) 0.48f else 0.25f), Color.Transparent),
                            radius = r
                        ),
                        radius = r
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.46f
                    )
                }

                Surface(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.5.dp,
                            brush = Brush.sweepGradient(
                                listOf(ElectricCyan, ElectricBlue, NeonPurple, ElectricCyan)
                            ),
                            shape = CircleShape
                        )
                        .clickable(onClick = onClick)
                        .testTag("central_voice_orb"),
                    shape = CircleShape,
                    color = Color(0xFF0A1228)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val icon = when (voiceState) {
                            VoiceState.LISTENING -> Icons.Rounded.Stop
                            VoiceState.SPEAKING -> Icons.Rounded.GraphicEq
                            else -> Icons.Rounded.Mic
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = statusLabel,
                            tint = if (voiceState == VoiceState.ERROR) StatusError else TextPrimary,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
            }

            // Right Waveform
            WaveformSideBars(
                barCount = 9,
                phase = phase + 0.9f,
                intensity = if (voiceState == VoiceState.LISTENING) (0.35f + rmsLevel * 0.65f)
                else if (voiceState == VoiceState.SPEAKING || isBusy) 0.52f else 0.14f,
                accentStart = ElectricCyan,
                accentEnd = NeonPurple,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .padding(start = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.titleMedium,
            color = if (voiceState == VoiceState.ERROR) StatusError else TextPrimary
        )
    }
}

@Composable
private fun WaveformSideBars(
    barCount: Int,
    phase: Float,
    intensity: Float,
    accentStart: Color,
    accentEnd: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val gap = size.width / (barCount * 2f)
        val barWidth = (gap * 0.95f).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f
        val maxHalfH = size.height * 0.44f

        for (i in 0 until barCount) {
            val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val wave = abs(sin(phase + i * 0.65f))
            val envelope = 0.35f + 0.65f * sin(t * Math.PI.toFloat())
            val halfH = (maxHalfH * (0.14f + wave * intensity) * envelope).coerceAtLeast(3.dp.toPx())
            val x = i * (size.width / barCount) + (size.width / barCount - barWidth) / 2f
            val color = androidx.compose.ui.graphics.lerp(accentStart, accentEnd, t)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - halfH),
                size = Size(barWidth, halfH * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ShadowGraphite,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) StatusError else ElectricBlue
                ),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(confirmText, color = TextPrimary)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, ShadowSurfaceBorder),
                modifier = Modifier.testTag("dialog_cancel_button")
            ) {
                Text(cancelText, color = TextSecondary)
            }
        }
    )
}
