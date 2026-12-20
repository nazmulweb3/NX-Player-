package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransferDirection
import com.example.data.TransferEngineState
import com.example.data.TransferItemState
import com.example.data.TransferItemStatus
import com.example.model.TransferPayloadType
import com.example.ui.theme.DangerColor
import com.example.ui.theme.LocalNxTheme
import com.example.util.FormatUtils
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val NeonCyan = Color(0xFF00E5FF)
private val ElectricOcean = Color(0xFF0284C7)
private val ElectricTeal = Color(0xFF0D9488)
private val SuccessEmerald = Color(0xFF10B981)

/**
 * Futuristic Crystal Light Glass Speedometer Gauge, Sender↔Receiver flowing particle beam,
 * live neon-cyan speed badge (MB/s or GB/s), ETA countdown, and Stop/Done controls.
 */
@Composable
fun FuturisticSpeedometerCard(
    state: TransferEngineState,
    onStop: () -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val animatedProgress by animateFloatAsState(
        targetValue = state.overallProgress.coerceIn(0f, 1f),
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "speedometer_progress"
    )
    val isSending = state.direction == TransferDirection.SENDING
    val infinite = rememberInfiniteTransition(label = "beam_motion")
    val beamPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "beam_phase"
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_glow"
    )

    val allDone = !state.isActive && state.items.isNotEmpty() &&
        state.items.all { it.status == TransferItemStatus.COMPLETED || it.status == TransferItemStatus.FAILED }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = NeonCyan.copy(alpha = if (state.isActive) 0.42f else 0.18f),
                spotColor = ElectricOcean.copy(alpha = if (state.isActive) 0.38f else 0.16f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (tokens.isLight) 0.86f else 0.13f),
                        Color.White.copy(alpha = if (tokens.isLight) 0.68f else 0.08f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.9f),
                        NeonCyan.copy(alpha = if (state.isActive) 0.72f else 0.35f),
                        ElectricOcean.copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Status Row: Active link badge + Parallel NIO pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NeonCyan.copy(alpha = 0.16f))
                        .border(0.7.dp, NeonCyan.copy(alpha = 0.55f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, null, tint = ElectricOcean, modifier = Modifier.size(13.dp))
                    Text(
                        text = if (allDone) "Transfer Complete" else if (isSending) "Turbo Sending" else "Turbo Receiving",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ElectricOcean
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.iconContainerBg.copy(alpha = 0.8f))
                        .border(0.6.dp, tokens.glassBorder, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${state.activeStreams.coerceAtLeast(if (allDone) 0 else 1)}× NIO · 1MB Zero-Copy",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textSecondary
                    )
                }
            }

            // Glowing Circular/Arc Speedometer Gauge
            Box(
                modifier = Modifier
                    .size(198.dp)
                    .testTag("transfer_speedometer_gauge"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(198.dp)) {
                    val strokePx = 14.dp.toPx()
                    val pad = strokePx + 10.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    val topLeft = Offset(pad, pad)
                    val startAngle = 145f
                    val sweepTotal = 250f

                    // Subtle outer halo glow
                    if (state.isActive) {
                        drawArc(
                            color = NeonCyan.copy(alpha = 0.16f * pulseGlow),
                            startAngle = startAngle,
                            sweepAngle = sweepTotal,
                            useCenter = false,
                            topLeft = Offset(pad - 6.dp.toPx(), pad - 6.dp.toPx()),
                            size = Size(arcSize.width + 12.dp.toPx(), arcSize.height + 12.dp.toPx()),
                            style = Stroke(width = strokePx + 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Frosted track arc
                    drawArc(
                        color = Color(0xFF0F172A).copy(alpha = if (tokens.isLight) 0.08f else 0.25f),
                        startAngle = startAngle,
                        sweepAngle = sweepTotal,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Perimeter speedometer ticks
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val tickOuter = (size.minDimension / 2f) - 2.dp.toPx()
                    val tickInner = tickOuter - 5.dp.toPx()
                    for (i in 0..20) {
                        val deg = startAngle + (sweepTotal * i / 20f)
                        val rad = Math.toRadians(deg.toDouble())
                        val lit = i / 20f <= animatedProgress
                        drawLine(
                            color = if (lit) NeonCyan else Color(0xFF64748B).copy(alpha = 0.35f),
                            start = Offset(
                                center.x + cos(rad).toFloat() * tickInner,
                                center.y + sin(rad).toFloat() * tickInner
                            ),
                            end = Offset(
                                center.x + cos(rad).toFloat() * tickOuter,
                                center.y + sin(rad).toFloat() * tickOuter
                            ),
                            strokeWidth = if (i % 5 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Active neon-cyan sweep arc
                    val sweepActive = (animatedProgress * sweepTotal).coerceAtLeast(if (state.isActive) 8f else 0f)
                    if (sweepActive > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(ElectricOcean, NeonCyan, SuccessEmerald, ElectricOcean),
                                center = center
                            ),
                            startAngle = startAngle,
                            sweepAngle = sweepActive,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                // Center live neon-cyan speed readout + percent + ETA
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${(animatedProgress * 100f).roundToInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (allDone) SuccessEmerald else ElectricOcean
                    )
                    Box(
                        modifier = Modifier
                            .shadow(
                                elevation = if (state.isActive) 10.dp else 2.dp,
                                shape = CircleShape,
                                ambientColor = NeonCyan.copy(alpha = 0.55f),
                                spotColor = NeonCyan.copy(alpha = 0.55f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    if (allDone) listOf(ElectricTeal, SuccessEmerald)
                                    else listOf(ElectricOcean, NeonCyan)
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .testTag("transfer_live_speed_pill")
                    ) {
                        Text(
                            text = if (allDone) state.formattedPeakSpeed else state.formattedLiveSpeed,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = if (allDone) "Peak Speed" else "Peak ${state.formattedPeakSpeed}",
                        fontSize = 9.5.sp,
                        color = tokens.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    // ETA Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, null, tint = tokens.textSecondary, modifier = Modifier.size(12.dp))
                        Text(
                            text = if (allDone) "ETA: 00:00s" else "ETA: ${state.formattedEta}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            // Total Transferred Size
            Text(
                text = "${FormatUtils.formatFileSize(state.transferredBytes)} / ${FormatUtils.formatFileSize(state.totalBytes)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary
            )

            // Animated Flowing Particle / Wave Beam between Sender & Receiver device avatars
            val senderLabel = if (isSending) state.radio.deviceName else state.connectedPeerName.ifBlank { "Sender" }
            val receiverLabel = if (isSending) state.connectedPeerName.ifBlank { "Receiver" } else state.radio.deviceName
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeviceAvatarChip(label = senderLabel, accent = ElectricOcean, isSource = true)
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    val midY = size.height / 2f
                    // Base subtle wave track
                    drawLine(
                        color = ElectricOcean.copy(alpha = 0.22f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    if (state.isActive) {
                        // Flowing glowing particles moving along the beam
                        for (i in 0 until 5) {
                            val raw = (beamPhase + i * 0.2f) % 1f
                            val x = raw * size.width
                            val waveY = midY + sin(raw * Math.PI * 2.0).toFloat() * 4.dp.toPx()
                            val alpha = (1f - kotlin.math.abs(raw - 0.5f) * 1.6f).coerceIn(0.25f, 1f)
                            drawCircle(
                                color = NeonCyan.copy(alpha = alpha),
                                radius = 4.5.dp.toPx(),
                                center = Offset(x, waveY)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = alpha * 0.85f),
                                radius = 2.dp.toPx(),
                                center = Offset(x, waveY)
                            )
                        }
                    } else if (allDone) {
                        drawLine(
                            color = SuccessEmerald.copy(alpha = 0.75f),
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                DeviceAvatarChip(label = receiverLabel, accent = SuccessEmerald, isSource = false)
            }

            // Action button: Stop Transfer / Done
            if (state.isActive) {
                OutlinedButton(
                    onClick = onStop,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(42.dp).testTag("transfer_stop_btn")
                ) {
                    Icon(Icons.Rounded.Close, null, tint = DangerColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stop Transfer", color = DangerColor, fontWeight = FontWeight.Bold)
                }
            } else if (allDone) {
                Button(
                    onClick = onClearCompleted,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(42.dp).testTag("transfer_done_btn")
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeviceAvatarChip(label: String, accent: Color, isSource: Boolean) {
    val tokens = LocalNxTheme.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(74.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (isSource) listOf(ElectricOcean, NeonCyan)
                        else listOf(ElectricTeal, SuccessEmerald)
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.PhoneAndroid, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Sleek translucent white frosted glass file queue card (18.dp radius) showing:
 * icon halo, filename, live linear gradient progress bar, percentage,
 * green checkmark on completion, and one-tap Play / Install / Open button.
 */
@Composable
fun FrostedTransferQueueCard(
    item: TransferItemState,
    onPlay: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val (typeIcon, tint) = when (item.payloadType) {
        TransferPayloadType.VIDEO -> Icons.Rounded.VideoLibrary to ElectricOcean
        TransferPayloadType.PHOTO -> Icons.Rounded.Image to Color(0xFFEC4899)
        TransferPayloadType.AUDIO -> Icons.Rounded.MusicNote to Color(0xFF8B5CF6)
        TransferPayloadType.APP -> Icons.Rounded.Android to SuccessEmerald
        TransferPayloadType.FILE -> Icons.AutoMirrored.Rounded.InsertDriveFile to Color(0xFFF59E0B)
    }
    val pct = (item.progress * 100f).roundToInt().coerceIn(0, 100)
    val animBar by animateFloatAsState(
        targetValue = item.progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "file_progress_${item.id}"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (tokens.isLight) 0.72f else 0.10f))
            .border(
                width = 0.9.dp,
                color = when (item.status) {
                    TransferItemStatus.COMPLETED -> SuccessEmerald.copy(alpha = 0.55f)
                    TransferItemStatus.TRANSFERRING -> NeonCyan.copy(alpha = 0.65f)
                    TransferItemStatus.FAILED -> DangerColor.copy(alpha = 0.5f)
                    TransferItemStatus.QUEUED -> tokens.glassBorder
                },
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // File category icon badge
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tint.copy(alpha = 0.14f))
                .border(0.7.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(typeIcon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                if (item.status == TransferItemStatus.COMPLETED) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Done",
                        tint = SuccessEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "$pct%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.status == TransferItemStatus.FAILED) DangerColor else ElectricOcean
                    )
                }
            }

            // Sleek live linear progress bar with neon-cyan gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0F172A).copy(alpha = if (tokens.isLight) 0.08f else 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = if (item.status == TransferItemStatus.COMPLETED) 1f else animBar)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                if (item.status == TransferItemStatus.COMPLETED) listOf(ElectricTeal, SuccessEmerald)
                                else if (item.status == TransferItemStatus.FAILED) listOf(DangerColor, DangerColor)
                                else listOf(ElectricOcean, NeonCyan)
                            )
                        )
                )
            }

            Text(
                text = when {
                    item.status == TransferItemStatus.FAILED && item.error != null -> item.error
                    item.status == TransferItemStatus.COMPLETED && item.avgSpeedMbps > 0.0 ->
                        "${FormatUtils.formatFileSize(item.totalBytes)} · Avg ${
                            if (item.avgSpeedMbps >= 1024.0) "%.2f GB/s".format(item.avgSpeedMbps / 1024.0)
                            else "%.1f MB/s".format(item.avgSpeedMbps)
                        }"
                    else -> "${FormatUtils.formatFileSize(item.transferredBytes)} / ${FormatUtils.formatFileSize(item.totalBytes)}"
                },
                fontSize = 10.sp,
                color = if (item.status == TransferItemStatus.FAILED) DangerColor else tokens.textSecondary
            )
        }

        if (item.status == TransferItemStatus.COMPLETED) {
            Spacer(Modifier.width(8.dp))
            when (item.payloadType) {
                TransferPayloadType.APP -> {
                    Button(
                        onClick = onInstallApk,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("queue_install_${item.id}")
                    ) {
                        Text("Install", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                TransferPayloadType.VIDEO, TransferPayloadType.AUDIO -> {
                    Button(
                        onClick = onPlay,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricOcean,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("queue_play_${item.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Play", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = onOpenFile,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("Open", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
