package com.example.data.repository

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.example.data.local.AppLimitDao
import com.example.data.local.AppLimitEntity
import com.example.data.local.PreferencesManager
import com.example.util.DateUtils
import com.example.util.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class AppUsageEntry(
    val packageName: String,
    val label: String,
    val usedMinutes: Int,
    val usedMillis: Long,
    val limitMinutes: Int?
) {
    val isBlocked: Boolean
        get() = limitMinutes != null && usedMinutes >= limitMinutes

    val remainingMinutes: Int?
        get() = limitMinutes?.let { (it - usedMinutes).coerceAtLeast(0) }

    val isWarningZone: Boolean
        get() = limitMinutes != null && !isBlocked && (remainingMinutes ?: 99) in 1..5
}

class UsageLimitRepository(
    private val context: Context,
    private val appLimitDao: AppLimitDao,
    private val prefs: PreferencesManager,
    private val appsRepository: AppsRepository
) {
    val limitsMapFlow: Flow<Map<String, Int>> = appLimitDao.observeAll()
        .map { list ->
            val map = list.associate { it.packageName to it.limitMinutes }
            prefs.saveLimitsMirror(map)
            map
        }

    suspend fun setLimit(packageName: String, label: String, limitMinutes: Int) =
        withContext(Dispatchers.IO) {
            appLimitDao.upsert(
                AppLimitEntity(
                    packageName = packageName,
                    appLabel = label,
                    limitMinutes = limitMinutes.coerceIn(1, 720)
                )
            )
            syncMirrorNow()
        }

    suspend fun removeLimit(packageName: String) = withContext(Dispatchers.IO) {
        appLimitDao.delete(packageName)
        syncMirrorNow()
    }

    private suspend fun syncMirrorNow() {
        val all = appLimitDao.getAll().associate { it.packageName to it.limitMinutes }
        prefs.saveLimitsMirror(all)
    }

    /**
     * Queries today's foreground usage duration per package using UsageEvents (more accurate
     * than bucketed UsageStats for daily midnight reset boundaries).
     */
    fun queryTodayUsageMillisSync(): Map<String, Long> {
        if (!PermissionUtils.hasUsageStatsPermission(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()

        val start = DateUtils.startOfDayMillis()
        val end = System.currentTimeMillis()
        if (end <= start) return emptyMap()

        val totals = mutableMapOf<String, Long>()
        val openStarts = mutableMapOf<String, Long>()

        val resumedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }
        val pausedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_PAUSED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_BACKGROUND
        }

        runCatching {
            val events = usm.queryEvents(start, end)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    resumedType -> openStarts[pkg] = event.timeStamp
                    pausedType -> {
                        val startedAt = openStarts.remove(pkg)
                        if (startedAt != null && event.timeStamp > startedAt) {
                            totals[pkg] = (totals[pkg] ?: 0L) + (event.timeStamp - startedAt)
                        }
                    }
                }
            }
            // Account for app currently in foreground
            for ((pkg, startedAt) in openStarts) {
                if (end > startedAt) {
                    totals[pkg] = (totals[pkg] ?: 0L) + (end - startedAt)
                }
            }
        }

        if (totals.isEmpty()) {
            // Fallback to aggregated daily stats on OEMs where queryEvents is throttled
            runCatching {
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                stats?.forEach { st ->
                    if (st.totalTimeInForeground > 0) {
                        totals[st.packageName] = maxOf(totals[st.packageName] ?: 0L, st.totalTimeInForeground)
                    }
                }
            }
        }

        return totals
    }

    fun getTodayUsageMinutesForPackageSync(packageName: String): Int {
        val millis = queryTodayUsageMillisSync()[packageName] ?: 0L
        return (millis / 60_000L).toInt()
    }

    suspend fun loadUsageReport(installedApps: List<InstalledApp>): List<AppUsageEntry> =
        withContext(Dispatchers.IO) {
            val usageMillis = queryTodayUsageMillisSync()
            val limits = appLimitDao.getAll().associate { it.packageName to it.limitMinutes }
            prefs.saveLimitsMirror(limits)

            val labelMap = installedApps.associate { it.packageName to it.label }
            val allPackages = (labelMap.keys + usageMillis.keys + limits.keys)
                .filter { it != context.packageName }
                .distinct()

            allPackages.map { pkg ->
                val ms = usageMillis[pkg] ?: 0L
                val label = labelMap[pkg] ?: appsRepository.getAppLabel(pkg)
                AppUsageEntry(
                    packageName = pkg,
                    label = label,
                    usedMinutes = (ms / 60_000L).toInt(),
                    usedMillis = ms,
                    limitMinutes = limits[pkg]
                )
            }.filter { it.usedMillis >= 15_000L || it.limitMinutes != null || labelMap.containsKey(it.packageName) }
                .sortedWith(
                    compareByDescending<AppUsageEntry> { it.isBlocked }
                        .thenByDescending { it.limitMinutes != null }
                        .thenByDescending { it.usedMillis }
                        .thenBy { it.label.lowercase() }
                )
        }
}
