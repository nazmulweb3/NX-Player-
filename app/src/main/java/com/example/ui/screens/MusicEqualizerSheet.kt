package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioDspSettings
import com.example.model.AudioTrack
import com.example.model.MusicEqPreset
import com.example.ui.theme.LocalNxTheme
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicEqualizerSheet(
    dsp: AudioDspSettings,
    currentTrack: AudioTrack?,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (MusicEqPreset) -> Unit,
    onSetBand: (Int, Float) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetTreble: (Int) -> Unit,
    onSetStereoExpand: (Int) -> Unit,
    onSetPreampDb: (Float) -> Unit,
    onSetTempo: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onSetGapless: (Boolean) -> Unit,
    onSetCrossfadeSeconds: (Int) -> Unit,
    onSetHeadphoneAuto: (Boolean) -> Unit,
    onSaveTagOverride: (String, String, String, String, String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalNxTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = EQ, 1 = Tone & Tempo, 2 = MP3 Settings
    var showId3Editor by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isLight) Color(0xFFF3F8FE) else tokens.glassStrongSurface,
        modifier = Modifier.testTag("music_equalizer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pro DSP Equalizer & Tone",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (dsp.eqEnabled) "Preset: ${dsp.preset.label}" else "Audio processor bypassed",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                IconButton(onClick = onResetDefaults) {
                    Icon(Icons.Rounded.RestartAlt, "Reset DSP", tint = tokens.textSecondary)
                }
                Switch(
                    checked = dsp.eqEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF1E88E5)
                    )
                )
            }

            Spacer(Modifier.height(10.dp))

            // Mode Tabs
            val tabs = listOf("10-Band EQ", "Tone & Tempo", "MP3 Settings")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (tokens.isLight) Color(0xFFE2EEFA) else Color.White.copy(alpha = 0.08f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) Color(0xFF1E88E5) else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            when (activeTab) {
                0 -> {
                    // Presets strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(MusicEqPreset.entries) { preset ->
                            val selected = dsp.preset == preset
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) Brush.horizontalGradient(
                                            listOf(Color(0xFF1E88E5), Color(0xFF00B8D4))
                                        ) else Brush.horizontalGradient(
                                            listOf(
                                                if (tokens.isLight) Color.White else tokens.glassSurfaceTop,
                                                if (tokens.isLight) Color(0xFFEAF4FF) else tokens.glassSurfaceBottom
                                            )
                                        )
                                    )
                                    .border(
                                        0.8.dp,
                                        if (selected) Color.Transparent else tokens.glassBorder,
                                        CircleShape
                                    )
                                    .clickable { onSelectPreset(preset) }
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else tokens.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // 10-Band Vertical Graphic Equalizer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (tokens.isLight) Color.White.copy(alpha = 0.78f) else tokens.glassSurfaceTop)
                            .border(1.dp, if (tokens.isLight) Color.White else tokens.glassBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dsp.bands10.forEachIndexed { idx, value ->
                                val db = value * 15f
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (db >= 0f) "+${"%.0f".format(db)}" else "${"%.0f".format(db)}",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (dsp.eqEnabled) Color(0xFF1E88E5) else tokens.textTertiary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    VerticalEqSlider(
                                        value = value,
                                        enabled = dsp.eqEnabled,
                                        onValueChange = { onSetBand(idx, it) },
                                        modifier = Modifier
                                            .width(26.dp)
                                            .height(155.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = MusicEqPreset.BAND_LABELS_10[idx],
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Preamp Slider
                    Text(
                        text = "Preamp Gain: ${if (dsp.preampDb >= 0f) "+" else ""}${"%.1f".format(dsp.preampDb)} dB",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = dsp.preampDb,
                        onValueChange = onSetPreampDb,
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF1E88E5),
                            activeTrackColor = Color(0xFF1E88E5)
                        )
                    )
                }

                1 -> {
                    // 3 Rotary Tone Knobs: Bass Boost, Treble, Stereo Expand
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (tokens.isLight) Color.White.copy(alpha = 0.78f) else tokens.glassSurfaceTop)
                            .border(1.dp, if (tokens.isLight) Color.White else tokens.glassBorder, RoundedCornerShape(20.dp))
                            .padding(vertical = 18.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RotaryToneKnob(
                            label = "Bass Boost",
                            valuePercent = dsp.bassBoostPercent,
                            accentColor = Color(0xFF1E88E5),
                            onChange = onSetBassBoost
                        )
                        RotaryToneKnob(
                            label = "Treble",
                            valuePercent = dsp.treblePercent,
                            accentColor = Color(0xFF00B8D4),
                            onChange = onSetTreble
                        )
                        RotaryToneKnob(
                            label = "Stereo Expand",
                            valuePercent = dsp.stereoExpandPercent,
                            accentColor = Color(0xFF6366F1),
                            onChange = onSetStereoExpand
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Preamp
                    Text(
                        text = "Preamp: ${if (dsp.preampDb >= 0f) "+" else ""}${"%.1f".format(dsp.preampDb)} dB",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = dsp.preampDb,
                        onValueChange = onSetPreampDb,
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF1E88E5), activeTrackColor = Color(0xFF1E88E5))
                    )

                    // Tempo (Speed)
                    Text(
                        text = "Tempo (Speed): ${"%.2f".format(dsp.tempo)}×",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = dsp.tempo,
                        onValueChange = onSetTempo,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF00B8D4), activeTrackColor = Color(0xFF00B8D4))
                    )

                    // Pitch
                    Text(
                        text = "Pitch: ${"%.2f".format(dsp.pitch)}×",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Slider(
                        value = dsp.pitch,
                        onValueChange = onSetPitch,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF6366F1), activeTrackColor = Color(0xFF6366F1))
                    )
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (tokens.isLight) Color.White.copy(alpha = 0.78f) else tokens.glassSurfaceTop)
                            .border(1.dp, if (tokens.isLight) Color.White else tokens.glassBorder, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DspSwitchRow(
                            title = "Gapless Playback",
                            subtitle = "Eliminate silence between consecutive tracks",
                            checked = dsp.gaplessPlayback,
                            onCheckedChange = onSetGapless
                        )
                        DspSwitchRow(
                            title = "Headphone Auto-Play / Pause",
                            subtitle = "Pause when unplugged, resume when reconnected",
                            checked = dsp.headphoneAutoPlayPause,
                            onCheckedChange = onSetHeadphoneAuto
                        )
                        Column {
                            Text(
                                text = "Crossfade: ${if (dsp.crossfadeSeconds == 0) "Off" else "${dsp.crossfadeSeconds}s"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Slider(
                                value = dsp.crossfadeSeconds.toFloat(),
                                onValueChange = { onSetCrossfadeSeconds(it.toInt()) },
                                valueRange = 0f..10f,
                                steps = 9,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF1E88E5), activeTrackColor = Color(0xFF1E88E5))
                            )
                        }
                        if (currentTrack != null) {
                            OutlinedButton(
                                onClick = { showId3Editor = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Edit ID3 Tags (${currentTrack.title.take(18)})")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showId3Editor && currentTrack != null) {
        Id3TagEditorDialog(
            track = currentTrack,
            onSave = { t, a, al, y ->
                onSaveTagOverride(currentTrack.uriString, t, a, al, y)
                showId3Editor = false
            },
            onDismiss = { showId3Editor = false }
        )
    }
}

@Composable
private fun DspSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalNxTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF1E88E5))
        )
    }
}

@Composable
private fun VerticalEqSlider(
    value: Float, // -1f..1f
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalNxTheme.current
    val activeColor = if (enabled) Color(0xFF1E88E5) else tokens.textTertiary.copy(alpha = 0.4f)
    val trackColor = if (tokens.isLight) Color(0xFFCBD5E1).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)

    Canvas(
        modifier = modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectVerticalDragGestures { change, _ ->
                change.consume()
                val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                onValueChange((frac * 2f - 1f).coerceIn(-1f, 1f))
            }
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val trackW = 4.dp.toPx()

        // Base track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(cx - trackW / 2f, 6.dp.toPx()),
            size = Size(trackW, size.height - 12.dp.toPx()),
            cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
        )
        // 0dB center line
        drawLine(
            color = tokens.textTertiary.copy(alpha = 0.45f),
            start = Offset(cx - 8.dp.toPx(), cy),
            end = Offset(cx + 8.dp.toPx(), cy),
            strokeWidth = 1.dp.toPx()
        )
        // Active fill from center to value
        val usableH = size.height - 12.dp.toPx()
        val thumbY = 6.dp.toPx() + usableH * (1f - (value + 1f) / 2f)
        val topY = minOf(cy, thumbY)
        val barH = kotlin.math.abs(thumbY - cy)
        if (barH > 1f) {
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(cx - trackW / 2f, topY),
                size = Size(trackW, barH),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
            )
        }
        // Thumb circle
        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = Offset(cx, thumbY))
        drawCircle(color = activeColor, radius = 4.5.dp.toPx(), center = Offset(cx, thumbY))
    }
}

@Composable
private fun RotaryToneKnob(
    label: String,
    valuePercent: Int,
    accentColor: Color,
    onChange: (Int) -> Unit
) {
    val tokens = LocalNxTheme.current
    val frac = (valuePercent / 100f).coerceIn(0f, 1f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angle = atan2(change.position.y - cy, change.position.x - cx) * (180f / PI.toFloat())
                        // Map -225..+45 deg (270 deg sweep) to 0..100
                        val normalized = ((angle + 225f) % 360f).let { if (it > 300f) it - 360f else it }
                        val pct = ((normalized / 270f).coerceIn(0f, 1f) * 100f).toInt()
                        onChange(pct)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(82.dp)) {
                val strokeW = 7.dp.toPx()
                val pad = strokeW
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)

                // Background arc
                drawArc(
                    color = if (tokens.isLight) Color(0xFFCBD5E1).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Active glowing arc
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * frac,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                // Inner dial circle
                val radius = size.minDimension / 2f - strokeW - 5.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = if (tokens.isLight) Color.White else Color(0xFF1E293B),
                    radius = radius,
                    center = center
                )
                // Indicator tick dot on inner dial
                val theta = ((135f + 270f * frac) * PI / 180.0)
                val dotX = center.x + (radius * 0.65f) * cos(theta).toFloat()
                val dotY = center.y + (radius * 0.65f) * sin(theta).toFloat()
                drawCircle(color = accentColor, radius = 3.5.dp.toPx(), center = Offset(dotX, dotY))
            }
            Text(
                text = "$valuePercent%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.textSecondary
        )
    }
}
