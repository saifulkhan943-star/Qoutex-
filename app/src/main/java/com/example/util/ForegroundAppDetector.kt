package com.example.util

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

class ForegroundAppDetector(
    context: Context,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val usageStatsManager: UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    private var cachedForegroundPackage: String? = null

    fun detectForegroundPackage(): String? {
        val manager = usageStatsManager ?: return cachedForegroundPackage
        val now = clock()
        val lookbackMs = if (cachedForegroundPackage == null) COLD_LOOKBACK_MS else WARM_LOOKBACK_MS

        var latestTimestamp = -1L
        var latestPackage: String? = null

        val events = runCatching {
            manager.queryEvents(now - lookbackMs, now)
        }.getOrNull()

        if (events != null) {
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (isForegroundEvent(event.eventType) && !event.packageName.isNullOrBlank()) {
                    if (event.timeStamp >= latestTimestamp) {
                        latestTimestamp = event.timeStamp
                        latestPackage = event.packageName
                    }
                }
            }
        }

        if (latestPackage != null) {
            cachedForegroundPackage = latestPackage
            return latestPackage
        }

        if (cachedForegroundPackage == null) {
            val stats = runCatching {
                manager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    now - STATS_FALLBACK_WINDOW_MS,
                    now
                )
            }.getOrNull()

            val recent = stats
                ?.filter { !it.packageName.isNullOrBlank() && it.lastTimeUsed > 0L }
                ?.maxByOrNull { it.lastTimeUsed }

            if (recent != null) {
                cachedForegroundPackage = recent.packageName
            }
        }

        return cachedForegroundPackage
    }

    fun resetCache() {
        cachedForegroundPackage = null
    }

    companion object {
        private const val WARM_LOOKBACK_MS = 15_000L
        private const val COLD_LOOKBACK_MS = 300_000L
        private const val STATS_FALLBACK_WINDOW_MS = 3_600_000L

        @Suppress("DEPRECATION")
        internal fun isForegroundEvent(eventType: Int): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            } else {
                eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
        }
    }
}
