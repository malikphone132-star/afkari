package com.afkari.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Deterministic stylized waveform derived from an item seed so each voice note
 * keeps a consistent, organic visual silhouette with live playback progress coloring.
 */
@Composable
fun StaticWaveformView(
    seed: Long,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 34,
    height: Dp = 32.dp
) {
    val bars = remember(seed, barCount) {
        List(barCount) { idx ->
            val raw = abs(((seed * 31L + idx * 17L + idx * idx * 7L) % 100L)).toFloat() / 100f
            val waveEnvelope = kotlin.math.sin((idx.toFloat() / barCount) * Math.PI).toFloat().coerceAtLeast(0.25f)
            (0.22f + raw * 0.78f) * waveEnvelope
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (bars.isEmpty()) return@Canvas
        val totalBars = bars.size
        val step = size.width / totalBars
        val barWidth = (step * 0.52f).coerceAtLeast(2.dp.toPx())
        val clampedProgress = progress.coerceIn(0f, 1f)
        bars.forEachIndexed { i, amp ->
            val barH = (size.height * amp).coerceAtLeast(4.dp.toPx())
            val x = i * step + (step - barWidth) / 2f
            val y = (size.height - barH) / 2f
            val filled = (i.toFloat() / totalBars) <= clampedProgress
            drawRoundRect(
                color = if (filled) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun LiveRecordingWaveform(
    amplitudes: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val slots = 28
        val padded = if (amplitudes.size >= slots) {
            amplitudes.takeLast(slots)
        } else {
            List(slots - amplitudes.size) { 0.1f } + amplitudes
        }
        val step = size.width / slots
        val barWidth = (step * 0.54f).coerceAtLeast(2.dp.toPx())
        padded.forEachIndexed { i, amp ->
            val barH = (size.height * amp.coerceIn(0.1f, 1f)).coerceAtLeast(3.dp.toPx())
            val x = i * step + (step - barWidth) / 2f
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
