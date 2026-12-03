package com.spoglyadayko.dashboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spoglyadayko.dashboard.data.api.CameraStatus
import com.spoglyadayko.dashboard.ui.theme.mono
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

/** Wall-clock seconds, ticking every [periodMs] so "offline for N min" stays current between refreshes. */
@Composable
fun rememberNowSeconds(periodMs: Long = 30_000): Double {
    val now by produceState(System.currentTimeMillis() / 1000.0) {
        while (true) {
            delay(periodMs)
            value = System.currentTimeMillis() / 1000.0
        }
    }
    return now
}

/** "47 min", "1 h 12 min", "2 d 3 h". */
fun formatDurationShort(seconds: Double): String {
    val minutes = maxOf(1L, Math.round(seconds / 60.0))
    val d = minutes / 1440
    val h = (minutes % 1440) / 60
    val m = minutes % 60
    return when {
        d > 0 -> if (h > 0) "$d d $h h" else "$d d"
        h > 0 -> if (m > 0) "$h h $m min" else "$h h"
        else -> "$m min"
    }
}

fun formatHhMm(ts: Double): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date((ts * 1000).toLong()))

/**
 * Slim banner for the Today list, shown only while the camera is offline — an empty video list
 * otherwise looks like a quiet day.
 */
@Composable
fun CameraOfflineBanner(camera: CameraStatus, modifier: Modifier = Modifier) {
    val now = rememberNowSeconds()
    val since = camera.sinceTs
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.VideocamOff, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "Camera offline",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
            )
            if (since != null) {
                Text(
                    " · ${formatDurationShort(now - since)}",
                    style = MaterialTheme.typography.labelLarge.mono(),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "since ${formatHhMm(since)}",
                    style = MaterialTheme.typography.labelMedium.mono(),
                )
            }
        }
    }
}

/** One coloured span on an [AvailabilityStrip]; `end == null` = still ongoing. */
data class StripSpan(val start: Double, val end: Double?, val color: Color)

/**
 * Last-24h availability: an [okColor] bar with a coloured span for every non-online period
 * (outage red, on battery yellow, unknown grey). Spans are drawn in list order, so later ones
 * paint over earlier ones; short blips are drawn at least 2 px wide so they stay visible.
 */
@Composable
fun AvailabilityStrip(
    spans: List<StripSpan>,
    nowTs: Double,
    okColor: Color,
    modifier: Modifier = Modifier,
) {
    val windowStart = nowTs - 86_400.0
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp)),
    ) {
        drawRect(okColor)
        val minW = 2.dp.toPx()
        spans.forEach { o ->
            val start = o.start.coerceAtLeast(windowStart)
            val end = (o.end ?: nowTs).coerceAtMost(nowTs)
            if (end <= windowStart || end < start) return@forEach
            val x0 = ((start - windowStart) / 86_400.0 * size.width).toFloat()
            val x1 = ((end - windowStart) / 86_400.0 * size.width).toFloat()
            val w = maxOf(x1 - x0, minW)
            drawRect(o.color, topLeft = Offset(minOf(x0, size.width - w), 0f), size = Size(w, size.height))
        }
    }
}

/** Seconds of [start, end ?: now] inside the last 24 h. */
fun secondsIn24h(start: Double, end: Double?, nowTs: Double): Double =
    ((end ?: nowTs) - maxOf(start, nowTs - 86_400.0)).coerceAtLeast(0.0)
