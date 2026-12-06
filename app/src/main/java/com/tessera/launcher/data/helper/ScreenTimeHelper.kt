package com.tessera.launcher.data.helper

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class AppUsageStat(
    val packageName: String,
    val appName: String,
    val timeMillis: Long,
    val formattedTime: String,
    val percent: Float
)

data class ScreenTimeInfo(
    val totalTimeMillis: Long = 0L,
    val formattedTotalTime: String = "0m",
    val topApps: List<AppUsageStat> = emptyList(),
    val hasPermission: Boolean = false
)

internal data class UsageEventRecord(
    val packageName: String,
    val className: String?,
    val eventType: Int,
    val timeStamp: Long
)

internal data class UsageInterval(
    val start: Long,
    val end: Long
)

internal data class CalculatedScreenTime(
    val totalTimeMillis: Long,
    val perPackageMillis: Map<String, Long>
)

internal object ScreenTimeCalculator {

    private const val EVENT_ACTIVITY_RESUMED = 1 // UsageEvents.Event.ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
    private const val EVENT_ACTIVITY_PAUSED = 2 // UsageEvents.Event.ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
    private const val EVENT_SCREEN_NON_INTERACTIVE = 16 // UsageEvents.Event.SCREEN_NON_INTERACTIVE
    private const val EVENT_KEYGUARD_SHOWN = 17 // UsageEvents.Event.KEYGUARD_SHOWN
    private const val EVENT_KEYGUARD_HIDDEN = 18 // UsageEvents.Event.KEYGUARD_HIDDEN
    private const val EVENT_ACTIVITY_STOPPED = 23 // UsageEvents.Event.ACTIVITY_STOPPED
    private const val EVENT_DEVICE_SHUTDOWN = 26 // UsageEvents.Event.DEVICE_SHUTDOWN
    private const val DEFAULT_COMPONENT_KEY = "__default__"

    fun isIgnoredPackage(pkg: String, ownPackage: String): Boolean {
        return pkg == ownPackage || pkg == "android" || pkg.startsWith("com.android.systemui")
    }

    fun calculate(
        events: Sequence<UsageEventRecord>,
        dayStartMillis: Long,
        endTimeMillis: Long,
        ownPackage: String,
        isScreenCurrentlyInteractive: Boolean = true
    ): CalculatedScreenTime {
        if (endTimeMillis <= dayStartMillis) {
            return CalculatedScreenTime(totalTimeMillis = 0L, perPackageMillis = emptyMap())
        }

        val activeComponentsByPkg = mutableMapOf<String, MutableSet<String>>()
        val pkgSessionStart = mutableMapOf<String, Long>()
        val intervalsByPkg = mutableMapOf<String, MutableList<UsageInterval>>()
        val allIntervals = mutableListOf<UsageInterval>()

        fun closePackageSession(pkg: String, closedAt: Long) {
            val startedAt = pkgSessionStart.remove(pkg) ?: return
            activeComponentsByPkg.remove(pkg)
            val clippedStart = startedAt.coerceAtLeast(dayStartMillis)
            val clippedEnd = closedAt.coerceAtMost(endTimeMillis)
            if (clippedEnd > clippedStart) {
                val interval = UsageInterval(clippedStart, clippedEnd)
                intervalsByPkg.getOrPut(pkg) { mutableListOf() }.add(interval)
                allIntervals.add(interval)
            }
        }

        fun closeAllSessions(closedAt: Long, onlyStartedBeforeDayStart: Boolean = false) {
            val openPackages = pkgSessionStart.keys.toList()
            for (pkg in openPackages) {
                val startedAt = pkgSessionStart[pkg] ?: continue
                if (!onlyStartedBeforeDayStart || startedAt < dayStartMillis) {
                    closePackageSession(pkg, closedAt)
                }
            }
        }

        for (event in events) {
            val pkg = event.packageName
            if (pkg.isBlank()) continue
            val ts = event.timeStamp

            when (event.eventType) {
                EVENT_SCREEN_NON_INTERACTIVE,
                EVENT_KEYGUARD_SHOWN,
                EVENT_DEVICE_SHUTDOWN -> {
                    closeAllSessions(ts)
                }
                EVENT_KEYGUARD_HIDDEN -> {
                    // Sessões pré-meia-noite sem evento de pausa não devem atravessar um desbloqueio
                    closeAllSessions(ts, onlyStartedBeforeDayStart = true)
                }
                EVENT_ACTIVITY_RESUMED -> {
                    if (isIgnoredPackage(pkg, ownPackage)) {
                        if (pkg == ownPackage) {
                            closeAllSessions(ts, onlyStartedBeforeDayStart = true)
                        }
                        continue
                    }
                    val compKey = event.className?.takeIf { it.isNotBlank() } ?: DEFAULT_COMPONENT_KEY
                    val activeSet = activeComponentsByPkg.getOrPut(pkg) { mutableSetOf() }
                    activeSet.add(compKey)
                    if (!pkgSessionStart.containsKey(pkg)) {
                        pkgSessionStart[pkg] = ts
                    }
                }
                EVENT_ACTIVITY_PAUSED,
                EVENT_ACTIVITY_STOPPED -> {
                    if (isIgnoredPackage(pkg, ownPackage)) continue
                    val activeSet = activeComponentsByPkg[pkg] ?: continue
                    val compKey = event.className?.takeIf { it.isNotBlank() }
                    if (compKey != null) {
                        if (!activeSet.remove(compKey)) {
                            activeSet.remove(DEFAULT_COMPONENT_KEY)
                        }
                    } else {
                        activeSet.clear()
                    }
                    if (activeSet.isEmpty()) {
                        closePackageSession(pkg, ts)
                    }
                }
            }
        }

        if (isScreenCurrentlyInteractive) {
            val openPackages = pkgSessionStart.keys.toList()
            for (pkg in openPackages) {
                closePackageSession(pkg, endTimeMillis)
            }
        }

        val perPackageMillis = intervalsByPkg.mapValues { (_, intervals) ->
            sumMergedIntervals(intervals)
        }.filterValues { it > 0L }

        val totalMillis = sumMergedIntervals(allIntervals)

        return CalculatedScreenTime(
            totalTimeMillis = totalMillis,
            perPackageMillis = perPackageMillis
        )
    }

    internal fun sumMergedIntervals(intervals: List<UsageInterval>): Long {
        if (intervals.isEmpty()) return 0L
        val sorted = intervals.sortedBy { it.start }
        var total = 0L
        var curStart = sorted[0].start
        var curEnd = sorted[0].end
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.start <= curEnd) {
                if (next.end > curEnd) curEnd = next.end
            } else {
                total += (curEnd - curStart)
                curStart = next.start
                curEnd = next.end
            }
        }
        total += (curEnd - curStart)
        return total
    }
}

class ScreenTimeHelper(private val context: Context) {

    fun hasUsagePermission(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun getUsageAccessIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getDailyScreenTime(): ScreenTimeInfo {
        if (!hasUsagePermission()) {
            return ScreenTimeInfo(hasPermission = false)
        }

        return try {
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return ScreenTimeInfo(hasPermission = true)

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startTime = calendar.timeInMillis
            val lookbackStart = startTime - TimeUnit.HOURS.toMillis(6)
            val endTime = System.currentTimeMillis()
            val ownPackage = context.packageName

            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isScreenInteractive = powerManager?.isInteractive ?: true

            // 1. Cálculo preciso via UsageEvents (rastreamento por Activity e janela pré-meia-noite como no Bem-Estar Digital)
            val usageEvents = usageStatsManager.queryEvents(lookbackStart, endTime)
            val event = UsageEvents.Event()
            val eventRecords = sequence {
                while (usageEvents != null && usageEvents.hasNextEvent()) {
                    usageEvents.getNextEvent(event)
                    val pkg = event.packageName ?: continue
                    yield(
                        UsageEventRecord(
                            packageName = pkg,
                            className = event.className,
                            eventType = event.eventType,
                            timeStamp = event.timeStamp
                        )
                    )
                }
            }

            val calculated = ScreenTimeCalculator.calculate(
                events = eventRecords,
                dayStartMillis = startTime,
                endTimeMillis = endTime,
                ownPackage = ownPackage,
                isScreenCurrentlyInteractive = isScreenInteractive
            )

            var totalTime = calculated.totalTimeMillis
            val aggregated = calculated.perPackageMillis.toMutableMap()

            // 2. Fallback para aparelhos/OEMs que suprimem UsageEvents recentes
            if (aggregated.isEmpty()) {
                val stats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    startTime,
                    endTime
                ) ?: emptyList()

                val maxDayElapsed = (endTime - startTime).coerceAtLeast(0L)
                for (stat in stats) {
                    val pkg = stat.packageName ?: continue
                    if (ScreenTimeCalculator.isIgnoredPackage(pkg, ownPackage)) continue
                    if (stat.lastTimeStamp < startTime) continue
                    val clamped = stat.totalTimeInForeground.coerceIn(0L, maxDayElapsed)
                    if (clamped > 0L) {
                        aggregated[pkg] = maxOf(aggregated[pkg] ?: 0L, clamped)
                    }
                }
                totalTime = aggregated.values.sum()
            }

            val pm = context.packageManager

            val topStats = aggregated.entries
                .filter { it.value >= 1_000L }
                .sortedByDescending { it.value }
                .take(3)
                .map { (pkg, time) ->
                    val appLabel = runCatching {
                        val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getApplicationInfo(pkg, 0)
                        }
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrDefault(pkg.substringAfterLast("."))

                    val percent = if (totalTime > 0) (time.toFloat() / totalTime).coerceIn(0f, 1f) else 0f
                    AppUsageStat(
                        packageName = pkg,
                        appName = appLabel,
                        timeMillis = time,
                        formattedTime = formatDuration(time),
                        percent = percent
                    )
                }

            ScreenTimeInfo(
                totalTimeMillis = totalTime,
                formattedTotalTime = formatDuration(totalTime),
                topApps = topStats,
                hasPermission = true
            )
        } catch (_: Exception) {
            ScreenTimeInfo(hasPermission = true)
        }
    }

    private fun formatDuration(millis: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(millis)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m"
            else -> "< 1m"
        }
    }
}

