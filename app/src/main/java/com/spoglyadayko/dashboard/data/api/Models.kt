package com.spoglyadayko.dashboard.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DaysResponse(
    val days: List<String>,
)

@Serializable
data class TodayVideosResponse(
    val day: String,
    val videos: List<VideoSummary>,
)

@Serializable
data class VideoSummary(
    val basename: String,
    val time: String? = null,
    val status: String? = null,
    @SerialName("gate_direction") val gateDirection: String? = null,
    @SerialName("processing_time_s") val processingTimeS: Double? = null,
    @SerialName("raw_events") val rawEvents: Int? = null,
    @SerialName("fast_processing") val fastProcessing: Boolean = false,
    val worker: Boolean = false,
    @SerialName("reid_matched") val reidMatched: Boolean? = null,
    @SerialName("reid_score") val reidScore: Double? = null,
    @SerialName("reid_neg") val reidNeg: Double? = null,
    @SerialName("away_back") val awayBack: String? = null,
    @SerialName("has_frames") val hasFrames: Boolean = false,
    @SerialName("speed_kmh") val speedKmh: Int? = null,
    @SerialName("pipeline_error") val pipelineError: Boolean = false,
)

@Serializable
data class VideoLogsResponse(
    val basename: String,
    val entries: List<LogEntry>,
)

@Serializable
data class LogEntry(
    val ts: String,
    val level: String,
    val content: String,
    val worker: Boolean = false,
)

@Serializable
data class VideoHighlightResponse(
    val basename: String,
    @SerialName("highlight_url") val highlightUrl: String? = null,
)

@Serializable
data class VideoFullResponse(
    val basename: String,
    @SerialName("video_url") val videoUrl: String? = null,
)

@Serializable
data class VideoFramesResponse(
    val basename: String,
    val frames: List<String>,
)

@Serializable
data class ReidCropsResponse(
    val basename: String,
    val crops: List<String>,
)

@Serializable
data class VideoPoseClipsResponse(
    val basename: String,
    val clips: List<String>,
)

@Serializable
data class TodayStatsResponse(
    val day: String,
    @SerialName("videos_total") val videosTotal: Int,
    @SerialName("status_counts") val statusCounts: Map<String, Int>,
    @SerialName("gate_counts") val gateCounts: Map<String, Int>,
    @SerialName("processing_stats") val processingStats: Map<String, Double>,
    @SerialName("processing_chart") val processingChart: List<ChartEntry>,
    @SerialName("away_intervals") val awayIntervals: List<AwayInterval>,
)

@Serializable
data class ChartEntry(
    val basename: String,
    val time: String? = null,
    val seconds: Double,
    val status: String? = null,
)

@Serializable
data class AwayInterval(
    val start: String? = null,
    val end: String? = null,
    val dur: String? = null,
    // The "back" wasn't recorded (a new "away" came first): end stays null and the bar fades out
    // towards endBefore (HH:MM of that next away = the latest possible return time).
    @SerialName("missed_end") val missedEnd: Boolean = false,
    @SerialName("end_before") val endBefore: String? = null,
    // The "away" wasn't recorded (a second "back" in a row): start stays null and the bar fades in
    // from startAfter (HH:MM of the previous back = the earliest possible leave time).
    @SerialName("missed_start") val missedStart: Boolean = false,
    @SerialName("start_after") val startAfter: String? = null,
    // Videos that opened/closed the interval and their first ReID crop (relative /api/image/... URL;
    // resolved to a full URL in TodayStatsViewModel).
    @SerialName("start_video") val startVideo: String? = null,
    @SerialName("end_video") val endVideo: String? = null,
    @SerialName("start_crop") val startCrop: String? = null,
    @SerialName("end_crop") val endCrop: String? = null,
)

@Serializable
data class OverallStatsResponse(
    @SerialName("per_day") val perDay: List<DayStats>,
    @SerialName("events_heatmap") val eventsHeatmap: EventsHeatmap,
    @SerialName("weekday_heatmap") val weekdayHeatmap: WeekdayHeatmap,
)

@Serializable
data class DayStats(
    val day: String,
    @SerialName("videos_total") val videosTotal: Int,
    @SerialName("status_counts") val statusCounts: Map<String, Int>,
    @SerialName("md_avg") val mdAvg: Double? = null,
    @SerialName("full_avg") val fullAvg: Double? = null,
)

@Serializable
data class EventsHeatmap(
    @SerialName("start_offset") val startOffset: Int,
    @SerialName("bin_minutes") val binMinutes: Int,
    val bins: Int,
    @SerialName("days_count") val daysCount: Int,
    @SerialName("away_days") val awayDays: List<Int>,
    @SerialName("back_days") val backDays: List<Int>,
)

@Serializable
data class WeekdayHeatmap(
    @SerialName("start_offset") val startOffset: Int,
    @SerialName("bin_minutes") val binMinutes: Int,
    val bins: Int,
    @SerialName("weekday_labels") val weekdayLabels: List<String>,
    @SerialName("weekday_day_counts") val weekdayDayCounts: List<Int>,
    @SerialName("away_counts") val awayCounts: List<List<Int>>,
    @SerialName("back_counts") val backCounts: List<List<Int>>,
    @SerialName("away_occurrences") val awayOccurrences: List<List<List<HeatmapOccurrence>>> = emptyList(),
    @SerialName("back_occurrences") val backOccurrences: List<List<List<HeatmapOccurrence>>> = emptyList(),
)

@Serializable
data class HeatmapOccurrence(
    val date: String,
    val hhmmss: String = "",
)

@Serializable
data class MonitoringResponse(
    val master: MasterStats,
    val worker: WorkerStats? = null,
    val tesla: TeslaStats? = null,
    val camera: CameraStatus? = null,
    // Mains power + master/worker power history (master's power monitor). null = not monitored.
    val power: PowerStatus? = null,
    @SerialName("ledger_recent") val ledgerRecent: List<LedgerEntry>,
)

@Serializable
data class PowerStatus(
    val grid: String = "unknown", // "on" | "off" (master on battery = blackout) | "unknown"
    @SerialName("outage_since_ts") val outageSinceTs: Double? = null,
    val master: PowerNode? = null,
    val worker: PowerNode? = null, // null when the worker isn't configured
)

@Serializable
data class PowerNode(
    // master: "online" | "on_battery" | "off" | "unknown"; worker: also "offline"
    val status: String = "unknown",
    @SerialName("since_ts") val sinceTs: Double? = null,
    @SerialName("segments_24h") val segments24h: List<PowerSegment> = emptyList(),
)

// A non-online span on the availability strip (online = the strip's base colour).
@Serializable
data class PowerSegment(
    val start: Double,
    val end: Double? = null, // null = ongoing
    val kind: String = "off", // "battery" (yellow) | "off" (red) | "unknown" (grey)
)

// Camera LAN reachability probed by the master (TCP + TLS handshake). null = not monitored.
@Serializable
data class CameraStatus(
    val status: String = "unknown", // "online" | "offline" | "unknown" (no data / master-side LAN fault)
    @SerialName("since_ts") val sinceTs: Double? = null,
    @SerialName("failing_since_ts") val failingSinceTs: Double? = null,
    @SerialName("last_ok_ts") val lastOkTs: Double? = null,
    @SerialName("last_check_ts") val lastCheckTs: Double? = null,
    @SerialName("latency_ms") val latencyMs: Int? = null,
    @SerialName("lan_ok") val lanOk: Boolean? = null,
    val detail: String? = null,
    val host: String? = null,
    val probe: String? = null,
    @SerialName("offline_after_s") val offlineAfterS: Double? = null,
    @SerialName("outages_24h") val outages24h: List<CameraOutage> = emptyList(),
    @SerialName("last_recording_ts") val lastRecordingTs: Double? = null,
)

@Serializable
data class CameraOutage(
    val start: Double,
    val end: Double? = null, // null = ongoing
)

@Serializable
data class CameraResponse(
    val camera: CameraStatus? = null,
)

@Serializable
data class TeslaStats(
    @SerialName("battery_percent") val batteryPercent: Int,
    @SerialName("fetched_ts") val fetchedTs: String,
)

@Serializable
data class MasterStats(
    @SerialName("cpu_percent") val cpuPercent: Double,
    @SerialName("memory_percent") val memoryPercent: Double,
    @SerialName("memory_used_mb") val memoryUsedMb: Long,
    @SerialName("memory_total_mb") val memoryTotalMb: Long,
    @SerialName("battery_percent") val batteryPercent: Double? = null,
    @SerialName("battery_plugged") val batteryPlugged: Boolean? = null,
    @SerialName("battery_time_left_s") val batteryTimeLeftS: Long? = null,
)

@Serializable
data class WorkerStats(
    val status: String? = null,
    @SerialName("active_tasks") val activeTasks: Int? = null,
    @SerialName("max_tasks") val maxTasks: Int? = null,
    @SerialName("battery_percent") val batteryPercent: Double? = null,
    @SerialName("battery_plugged") val batteryPlugged: Boolean? = null,
    @SerialName("battery_time_left_s") val batteryTimeLeftS: Long? = null,
    @SerialName("load_avg_1m") val loadAvg1m: Double? = null,
    @SerialName("load_avg_5m") val loadAvg5m: Double? = null,
    @SerialName("load_avg_15m") val loadAvg15m: Double? = null,
    @SerialName("memory_percent") val memoryPercent: Double? = null,
    @SerialName("memory_used_mb") val memoryUsedMb: Long? = null,
    @SerialName("memory_total_mb") val memoryTotalMb: Long? = null,
    @SerialName("cpu_temp_c") val cpuTempC: Double? = null,
    @SerialName("offline_since") val offlineSince: String? = null,
    // Worker -> NAS: "primary" (direct ethernet) / "fallback" (Wi-Fi), reported by the worker.
    @SerialName("nas_route") val nasRoute: String? = null,
    // CIFS source currently mounted, e.g. "//10.0.0.1/NAS"; null when not mounted (automount idle).
    @SerialName("nas_source") val nasSource: String? = null,
    // Master -> worker HTTP route: "primary" / "fallback" (last route that answered; added by the master).
    val route: String? = null,
    @SerialName("route_url") val routeUrl: String? = null,
    @SerialName("fallback_configured") val fallbackConfigured: Boolean? = null,
    // CUDA health (worker/gpu_health.py): "ok" / "error" / "rebooting" / "unknown" / "absent" /
    // "disabled"; null from an older worker. status stays "ok" while the GPU is broken.
    @SerialName("gpu_status") val gpuStatus: String? = null,
    @SerialName("gpu_error") val gpuError: String? = null,
    @SerialName("gpu_reboot_at_ts") val gpuRebootAtTs: Double? = null,
    // Why no self-heal reboot: "disabled" / "cooldown" / "daily_limit" / "command_failed".
    @SerialName("gpu_reboot_blocked") val gpuRebootBlocked: String? = null,
    @SerialName("gpu_last_reboot_ts") val gpuLastRebootTs: Double? = null,
    // Live perf state from nvidia-smi: "P0" (full clocks) .. "P8" (idle), and power draw in W.
    @SerialName("gpu_pstate") val gpuPstate: String? = null,
    @SerialName("gpu_power_w") val gpuPowerW: Double? = null,
)

@Serializable
data class LedgerEntry(
    val file: String,
    val status: String? = null,
    @SerialName("detected_ts") val detectedTs: Double? = null,
    @SerialName("start_ts") val startTs: Double? = null,
    @SerialName("end_ts") val endTs: Double? = null,
    @SerialName("fast_processing") val fastProcessing: Boolean? = null,
    @SerialName("telegram_status") val telegramStatus: String? = null,
)

@Serializable
data class EventsLatestResponse(
    val events: List<EventEntry>,
    @SerialName("current_status") val currentStatus: String? = null,
    @SerialName("current_status_since") val currentStatusSince: String? = null,
    @SerialName("next_prediction") val nextPrediction: NextPrediction? = null,
    @SerialName("camera_status") val cameraStatus: String? = null,
    @SerialName("camera_offline_since") val cameraOfflineSince: String? = null, // "HH:MM" while offline
    @SerialName("server_ts") val serverTs: String,
)

@Serializable
data class NextPrediction(
    val kind: String, // "away" | "back"
    @SerialName("predicted_hhmm") val predictedHhmm: String,
    val confidence: Double,
    @SerialName("basis_count") val basisCount: Int,
    @SerialName("basis_total") val basisTotal: Int,
    val imminent: Boolean = false,
)

@Serializable
data class EventEntry(
    val type: String,
    val video: String,
    val ts: String? = null,
    val hhmmss: String? = null,
)

@Serializable
data class ReidCopyRequest(
    @SerialName("image_path") val imagePath: String,
    val target: String,
)

@Serializable
data class ReidCopyResponse(
    val status: String,
    val destination: String? = null,
)

@Serializable
data class ReIDStatsResponse(
    val totals: ReIDTotals,
    @SerialName("per_day") val perDay: List<ReIDDayStats>,
    @SerialName("moving_avg_7d") val movingAvg7d: List<ReIDMovingAvgPoint>,
)

@Serializable
data class ReIDTotals(
    val tp: Int,
    val fp: Int,
    val fn: Int,
    val videos: Int,
    val precision: Double? = null,
    val recall: Double? = null,
    val f1: Double? = null,
    @SerialName("score_avg") val scoreAvg: Double? = null,
)

@Serializable
data class ReIDDayStats(
    val date: String,
    val tp: Int,
    val fp: Int,
    val fn: Int,
    val videos: Int,
    val precision: Double? = null,
    val recall: Double? = null,
    val f1: Double? = null,
    @SerialName("score_avg") val scoreAvg: Double? = null,
    val events: List<ReIDEvent> = emptyList(),
)

@Serializable
data class ReIDEvent(
    val video: String,
    val hhmmss: String = "",
    val kind: String, // "TP" | "FP" | "FN" | "FPFN"
    val score: Double? = null,
    @SerialName("crop_url") val cropUrl: String? = null,
)

@Serializable
data class ReIDMovingAvgPoint(
    val date: String,
    val precision: Double? = null,
    val recall: Double? = null,
    val f1: Double? = null,
    @SerialName("score_avg") val scoreAvg: Double? = null,
)

@Serializable
data class GateCrossingsResponse(
    val day: String,
    @SerialName("gate_crossings") val gateCrossings: List<GateCrossingEntry>,
)

@Serializable
data class GateCrossingEntry(
    val basename: String,
    val time: String? = null,
    val direction: String? = null,
    @SerialName("persons_up") val personsUp: Int? = null,
    @SerialName("persons_down") val personsDown: Int? = null,
    val status: String? = null,
    @SerialName("reid_matched") val reidMatched: Boolean? = null,
    @SerialName("reid_score") val reidScore: Double? = null,
    @SerialName("reid_neg") val reidNeg: Double? = null,
    @SerialName("away_back") val awayBack: String? = null,
    val crops: List<String> = emptyList(),
)
