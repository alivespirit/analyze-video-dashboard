package com.spoglyadayko.dashboard.ui.monitoring

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spoglyadayko.dashboard.data.api.CameraStatus
import com.spoglyadayko.dashboard.data.api.LedgerEntry
import com.spoglyadayko.dashboard.data.api.MasterStats
import com.spoglyadayko.dashboard.data.api.PowerNode
import com.spoglyadayko.dashboard.data.api.PowerSegment
import com.spoglyadayko.dashboard.data.api.PowerStatus
import com.spoglyadayko.dashboard.data.api.TeslaStats
import com.spoglyadayko.dashboard.data.api.WorkerStats
import com.spoglyadayko.dashboard.ui.components.AvailabilityStrip
import com.spoglyadayko.dashboard.ui.components.StripSpan
import com.spoglyadayko.dashboard.ui.components.formatDurationShort
import com.spoglyadayko.dashboard.ui.components.formatHhMm
import com.spoglyadayko.dashboard.ui.components.rememberNowSeconds
import com.spoglyadayko.dashboard.ui.components.secondsIn24h
import com.spoglyadayko.dashboard.ui.theme.OnPowerOnBattery
import com.spoglyadayko.dashboard.ui.theme.PowerOnBattery
import com.spoglyadayko.dashboard.ui.theme.fmt
import com.spoglyadayko.dashboard.ui.theme.mono
import com.spoglyadayko.dashboard.ui.theme.statusColor
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MonitoringScreen(viewModel: MonitoringViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()

    PullToRefreshBox(
        isRefreshing = state.loading,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.error != null && state.data == null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error ?: "Error", color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { viewModel.refresh() }) { Text("Retry") }
                    }
                }
            }
            state.data != null -> {
                val data = state.data!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // The camera feeds the whole pipeline, so it leads.
                    if (data.camera != null) {
                        item { CameraCard(data.camera, data.master, data.power) }
                    }
                    item { MasterCard(data.master, data.power?.master, data.power?.outageSinceTs) }
                    if (data.worker != null) {
                        item { WorkerCard(data.worker, data.power?.worker) }
                    }
                    if (data.tesla != null) {
                        item { TeslaCard(data.tesla) }
                    }
                    if (data.ledgerRecent.isNotEmpty()) {
                        // Whole section on one card panel so the title is anchored (not floating on
                        // the background texture) and the entries read as a grouped list.
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                                    Text(
                                        "Recent processing",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    data.ledgerRecent.forEach { entry ->
                                        LedgerEntryRow(entry)
                                    }
                                }
                            }
                        }
                    }

                    if (state.error != null) {
                        item {
                            Text(
                                "Update error: ${state.error}",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            else -> {
                // M3 Expressive shape-morphing loader.
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(
                        modifier = Modifier.size(56.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraCard(camera: CameraStatus, master: MasterStats, power: PowerStatus?) {
    val now = rememberNowSeconds()
    val downColor = MaterialTheme.colorScheme.error
    // The camera is on the master's power grid: master on battery = camera on battery power too.
    val onBattery = master.batteryPlugged == false
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when {
                camera.status == "offline" -> CardHeader("Camera", ChipKind.Offline, "offline", camera.sinceTs)
                camera.status == "online" && onBattery ->
                    CardHeader("Camera", ChipKind.OnBattery, "on battery", power?.outageSinceTs)
                camera.status == "online" -> CardHeader("Camera", ChipKind.Online, "online")
                else -> CardHeader("Camera", ChipKind.Unknown, camera.status)
            }
            Spacer(Modifier.height(8.dp))

            val reach = when {
                camera.status == "online" && camera.latencyMs != null ->
                    listOfNotNull("${camera.latencyMs} ms", camera.host).joinToString(" · ")
                camera.lanOk == false -> "router unreachable too — master LAN issue"
                camera.failingSinceTs != null -> "no answer for ${formatDurationShort(now - camera.failingSinceTs)}"
                camera.lastOkTs != null -> "last answer ${formatHhMm(camera.lastOkTs)}"
                else -> "—"
            }
            StatRow(
                icon = if (camera.status == "online") Icons.Default.Videocam else Icons.Default.VideocamOff,
                label = "LAN",
                value = reach,
                valueColor = if (camera.status != "online" && camera.failingSinceTs != null) downColor else null,
            )
            camera.lastRecordingTs?.let { ts ->
                StatRow(
                    icon = Icons.Default.Movie,
                    label = "Last recording",
                    value = "${formatDurationShort(now - ts)} ago (${formatHhMm(ts)})",
                )
            }

            // Master's battery periods (yellow) and its own off time (grey: camera unknown) under
            // the camera's outages (red).
            val masterSegs = power?.master?.segments24h.orEmpty()
            val unknownColor = MaterialTheme.colorScheme.outline
            val spans = powerSpans(masterSegs.filter { it.kind == "battery" }) +
                masterSegs.filter { it.kind == "off" }.map { StripSpan(it.start, it.end, unknownColor) } +
                camera.outages24h.map { StripSpan(it.start, it.end, downColor) }
            val downSecs = camera.outages24h.sumOf { secondsIn24h(it.start, it.end, now) }
            val batterySecs = masterSegs.filter { it.kind == "battery" }.sumOf { secondsIn24h(it.start, it.end, now) }
            StripWithFooter(spans, now, stripSummary(camera.outages24h.size, downSecs, batterySecs))
        }
    }
}

private enum class ChipKind { Online, OnBattery, Offline, Unknown }

@Composable
private fun StatusChip(kind: ChipKind, label: String) {
    val bg = when (kind) {
        ChipKind.Online -> MaterialTheme.colorScheme.secondary
        ChipKind.OnBattery -> PowerOnBattery
        ChipKind.Offline -> MaterialTheme.colorScheme.error
        ChipKind.Unknown -> MaterialTheme.colorScheme.outline
    }
    Surface(
        color = bg,
        contentColor = if (kind == ChipKind.OnBattery) OnPowerOnBattery else contentColorFor(bg),
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

// Card title + status chip + "since HH:MM" (shown for any non-online state).
@Composable
private fun CardHeader(title: String, kind: ChipKind, label: String, sinceTs: Double? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        StatusChip(kind, label)
        if (kind != ChipKind.Online && sinceTs != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                "since ${formatHhMm(sinceTs)}",
                style = MaterialTheme.typography.labelSmall.mono(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Power segments -> strip spans: on battery yellow, off red, unknown grey.
@Composable
private fun powerSpans(segments: List<PowerSegment>): List<StripSpan> {
    val off = MaterialTheme.colorScheme.error
    val unknown = MaterialTheme.colorScheme.outline
    return segments.map { s ->
        StripSpan(
            s.start, s.end,
            when (s.kind) {
                "battery" -> PowerOnBattery
                "off" -> off
                else -> unknown
            },
        )
    }
}

private fun powerSummary(node: PowerNode, now: Double): String {
    val off = node.segments24h.filter { it.kind == "off" }
    return stripSummary(
        off.size,
        off.sumOf { secondsIn24h(it.start, it.end, now) },
        node.segments24h.filter { it.kind == "battery" }.sumOf { secondsIn24h(it.start, it.end, now) },
    )
}

// "2 outages · 1 h 5 min down\n3 h on battery" / "no outages". Downtime and battery go on
// separate lines so a wrap never splits a group.
private fun stripSummary(outages: Int, downSecs: Double, batterySecs: Double): String {
    val parts = buildList {
        if (outages > 0) add("$outages outage${if (outages > 1) "s" else ""} · ${formatDurationShort(downSecs)} down")
        if (batterySecs > 0) add("${formatDurationShort(batterySecs)} on battery")
    }
    return if (parts.isEmpty()) "no outages" else parts.joinToString("\n")
}

// 24h availability strip with "24h · summary · now" under it.
@Composable
private fun StripWithFooter(spans: List<StripSpan>, now: Double, summary: String) {
    Spacer(Modifier.height(8.dp))
    AvailabilityStrip(spans, now, MaterialTheme.colorScheme.secondary)
    Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        Text(
            "24h",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Weighted, so "24h" and "now" are measured first and never squeezed; a long summary
        // wraps centered between them.
        Text(
            summary,
            style = MaterialTheme.typography.labelSmall.mono(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Text(
            "now",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MasterCard(master: MasterStats, power: PowerNode?, outageSinceTs: Double?) {
    val now = rememberNowSeconds()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // The API runs on the master, so it's never "offline" here; off periods show on the strip.
            if (master.batteryPlugged == false) {
                CardHeader("Master", ChipKind.OnBattery, "on battery", outageSinceTs ?: power?.sinceTs)
            } else {
                CardHeader("Master", ChipKind.Online, "online")
            }
            Spacer(Modifier.height(8.dp))

            StatRow(icon = Icons.Default.Memory, label = "CPU", value = "${master.cpuPercent.fmt("%.1f")}%")
            AnimatedBar((master.cpuPercent / 100.0).toFloat(), MaterialTheme.colorScheme.primary)

            StatRow(
                icon = Icons.Default.Storage,
                label = "RAM",
                value = "${master.memoryUsedMb}/${master.memoryTotalMb} MB (${master.memoryPercent.fmt("%.1f")}%)",
            )
            AnimatedBar((master.memoryPercent / 100.0).toFloat(), MaterialTheme.colorScheme.secondary)

            if (master.batteryPercent != null) {
                val batteryIcon = when {
                    master.batteryPlugged == true -> Icons.Default.BatteryChargingFull
                    master.batteryPercent > 50 -> Icons.Default.BatteryFull
                    master.batteryPercent > 20 -> Icons.Default.Battery3Bar
                    else -> Icons.Default.Battery1Bar
                }
                // Plugged: the BatteryChargingFull icon already shows the bolt, so no text suffix.
                // On battery: estimated time left.
                val batterySuffix = if (master.batteryPlugged == true) ""
                    else master.batteryTimeLeftS?.let {
                        val h = it / 3600
                        val m = (it % 3600) / 60
                        " — ${h}h${m}m left"
                    } ?: ""
                StatRow(
                    icon = batteryIcon,
                    label = "Battery",
                    value = "${master.batteryPercent.fmt("%.0f")}%$batterySuffix",
                )
                AnimatedBar((master.batteryPercent / 100.0).toFloat(), batteryColor(master.batteryPercent))
            }

            if (power != null) {
                StripWithFooter(powerSpans(power.segments24h), now, powerSummary(power, now))
            }
        }
    }
}

@Composable
private fun WorkerCard(worker: WorkerStats, power: PowerNode?) {
    val now = rememberNowSeconds()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when {
                // API says "ok"; shown as "online" to match the Camera card.
                worker.status == "ok" && worker.batteryPlugged == false -> CardHeader(
                    "Worker", ChipKind.OnBattery, "on battery",
                    power?.takeIf { it.status == "on_battery" }?.sinceTs,
                )
                worker.status == "ok" -> CardHeader("Worker", ChipKind.Online, "online")
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Worker", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    StatusChip(ChipKind.Offline, worker.status ?: "unknown")
                    if (worker.offlineSince != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "since ${worker.offlineSince.substringBeforeLast(":")}",
                            style = MaterialTheme.typography.labelSmall.mono(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // Master -> worker link. `route` is the last route that answered, so it's only
            // meaningful while the worker is online; hidden when no fallback route is configured.
            if (worker.status == "ok" && worker.fallbackConfigured == true && worker.route != null) {
                RouteRow(
                    label = "Link",
                    route = worker.route,
                    host = worker.routeUrl?.let { hostOfUrl(it) },
                )
            }
            // Worker -> NAS mount (worker-reported).
            if (worker.nasRoute != null) {
                RouteRow(
                    label = "NAS",
                    route = worker.nasRoute,
                    host = worker.nasSource?.removePrefix("//")?.substringBefore("/") ?: "not mounted",
                )
            }

            if (worker.status == "ok") GpuRow(worker)

            if (worker.activeTasks != null && worker.maxTasks != null) {
                StatRow(
                    icon = Icons.Default.PlayArrow,
                    label = "Tasks",
                    value = "${worker.activeTasks}/${worker.maxTasks}",
                )
            }

            if (worker.loadAvg1m != null) {
                StatRow(
                    icon = Icons.Default.Speed,
                    label = "Load avg",
                    value = "${worker.loadAvg1m.fmt("%.2f")} / ${(worker.loadAvg5m ?: 0.0).fmt("%.2f")} / ${(worker.loadAvg15m ?: 0.0).fmt("%.2f")}",
                )
            }

            if (worker.cpuTempC != null) {
                StatRow(
                    icon = Icons.Default.Thermostat,
                    label = "CPU temp",
                    value = "${worker.cpuTempC.fmt("%.1f")}°C",
                )
            }

            if (worker.memoryPercent != null) {
                StatRow(
                    icon = Icons.Default.Storage,
                    label = "RAM",
                    value = "${worker.memoryUsedMb ?: 0}/${worker.memoryTotalMb ?: 0} MB (${worker.memoryPercent.fmt("%.1f")}%)",
                )
                AnimatedBar((worker.memoryPercent / 100.0).toFloat(), MaterialTheme.colorScheme.secondary)
            }

            if (worker.batteryPercent != null) {
                val batteryIcon = when {
                    worker.batteryPlugged == true -> Icons.Default.BatteryChargingFull
                    worker.batteryPercent > 50 -> Icons.Default.BatteryFull
                    worker.batteryPercent > 20 -> Icons.Default.Battery3Bar
                    else -> Icons.Default.Battery1Bar
                }
                // Plugged: the BatteryChargingFull icon already shows the bolt, so no text suffix.
                // On battery: estimated time left.
                val batterySuffix = if (worker.batteryPlugged == true) ""
                    else worker.batteryTimeLeftS?.let {
                        val h = it / 3600
                        val m = (it % 3600) / 60
                        " — ${h}h${m}m left"
                    } ?: ""
                StatRow(
                    icon = batteryIcon,
                    label = "Battery",
                    value = "${worker.batteryPercent.fmt("%.0f")}%$batterySuffix",
                )
                AnimatedBar((worker.batteryPercent / 100.0).toFloat(), batteryColor(worker.batteryPercent))
            }

            if (power != null) {
                StripWithFooter(powerSpans(power.segments24h), now, powerSummary(power, now))
            }
        }
    }
}

@Composable
private fun TeslaCard(tesla: TeslaStats) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Tesla", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            val fetchedTime = tesla.fetchedTs.substringAfterLast(" ").substringBeforeLast(":")
            val fetchedDate = tesla.fetchedTs.substringBefore(" ")
            val todayStr = java.time.LocalDate.now().toString()
            val updatedStr = if (fetchedDate == todayStr) "updated at $fetchedTime"
                else "updated $fetchedDate $fetchedTime"
            StatRow(
                icon = Icons.Default.ElectricCar,
                label = "Battery",
                value = "${tesla.batteryPercent}% ($updatedStr)",
            )
            AnimatedBar(
                tesla.batteryPercent / 100f,
                when {
                    tesla.batteryPercent > 50 -> MaterialTheme.colorScheme.secondary
                    tesla.batteryPercent > 30 -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                },
            )
        }
    }
}

// Progress bar that glides from 0 to its value on first show, and eases between values on refresh
// (smooth tween — deliberately no spring overshoot).
@Composable
private fun AnimatedBar(target: Float, color: Color) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target.coerceIn(0f, 1f), animationSpec = tween(durationMillis = 700))
    }
    LinearProgressIndicator(
        progress = { anim.value },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        color = color,
        trackColor = MaterialTheme.colorScheme.outline,
    )
}

@Composable
private fun batteryColor(percent: Double) = when {
    percent > 50 -> MaterialTheme.colorScheme.secondary
    percent > 20 -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.error
}

// Direct ethernet ("primary") vs Wi-Fi ("fallback") route; fallback is tinted as a warning.
@Composable
private fun RouteRow(label: String, route: String, host: String?) {
    val isFallback = route == "fallback"
    val name = if (isFallback) "Wi-Fi fallback" else "direct"
    StatRow(
        icon = if (isFallback) Icons.Default.Wifi else Icons.Default.SettingsEthernet,
        label = label,
        value = if (host.isNullOrBlank()) name else "$name · $host",
        valueColor = if (isFallback) MaterialTheme.colorScheme.tertiary else null,
    )
}

// Worker CUDA health + live perf state ("ok · P8 · 1.0 W"). Hidden for an older worker / no GPU /
// checks off. While broken, detection runs on the master; the worker reboots itself unless
// blocked (reason shown). Idle should settle at P8 / ~1 W within ~30 s of the last video.
@Composable
private fun GpuRow(worker: WorkerStats) {
    val status = worker.gpuStatus ?: return
    if (status == "absent" || status == "disabled") return
    val value = when (status) {
        "rebooting" -> "rebooting" + (worker.gpuRebootAtTs?.let { " at ${formatHhMm(it)}" } ?: "")
        "error" -> "error" + when (worker.gpuRebootBlocked) {
            null -> ""
            "cooldown" -> " · rebooted at ${worker.gpuLastRebootTs?.let { formatHhMm(it) } ?: "?"}, no fix"
            "daily_limit" -> " · reboot limit reached"
            "command_failed" -> " · reboot failed"
            "disabled" -> " · auto-reboot off"
            else -> " · ${worker.gpuRebootBlocked}"
        }
        else -> status
    }
    val perf = listOfNotNull(worker.gpuPstate, worker.gpuPowerW?.let { "${it.fmt("%.1f")} W" })
    StatRow(
        icon = Icons.Default.DeveloperBoard,
        label = "GPU",
        value = (listOf(value) + perf).joinToString(" · "),
        valueColor = when (status) {
            "error" -> MaterialTheme.colorScheme.error
            "rebooting" -> MaterialTheme.colorScheme.tertiary
            else -> null
        },
    )
    if ((status == "error" || status == "rebooting") && !worker.gpuError.isNullOrBlank()) {
        Text(
            worker.gpuError,
            style = MaterialTheme.typography.labelSmall.mono(),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 26.dp, bottom = 2.dp),
        )
    }
}

private fun hostOfUrl(url: String): String? =
    runCatching { java.net.URI(url).host }.getOrNull()

@Composable
private fun StatRow(icon: ImageVector, label: String, value: String, valueColor: Color? = null) {
    Row(
        modifier = Modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = label,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "$label: ",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.mono(),
            color = valueColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LedgerEntryRow(entry: LedgerEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
            Surface(
                color = statusColor(entry.status),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier.size(8.dp),
            ) {}

            Spacer(Modifier.width(8.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    entry.file,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        entry.status ?: "?",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    entry.telegramStatus?.let {
                        Text(
                            "tg:$it",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val tsStr = entry.endTs?.let { formatTimestamp(it) }
                ?: entry.startTs?.let { formatTimestamp(it) }
            if (tsStr != null) {
                Text(
                    tsStr,
                    style = MaterialTheme.typography.labelSmall.mono(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
}

private fun formatTimestamp(ts: Double): String {
    return try {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        sdf.format(Date((ts * 1000).toLong()))
    } catch (e: Exception) {
        ""
    }
}
