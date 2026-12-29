package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.example.KonsistenApp
import com.example.ui.limits.BlockedAppActivity
import com.example.util.DateUtils

/**
 * Monitors foreground window changes (including launches from notifications or recents)
 * and enforces per-app daily limits until 00:00.
 */
class AppBlockAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var currentForegroundPkg: String? = null
    private var lastBlockLaunchTime: Long = 0L

    private val periodicCheck = object : Runnable {
        override fun run() {
            val pkg = currentForegroundPkg
            if (!pkg.isNullOrBlank()) {
                evaluatePackage(pkg)
            }
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(periodicCheck)
        handler.postDelayed(periodicCheck, CHECK_INTERVAL_MS)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (isIgnoredSystemPackage(pkg)) return

        currentForegroundPkg = pkg
        evaluatePackage(pkg)
    }

    private fun evaluatePackage(pkg: String) {
        if (isIgnoredSystemPackage(pkg)) return
        val app = applicationContext as? KonsistenApp ?: return
        val prefs = app.container.prefs
        val limits = prefs.loadLimitsMirror()
        val limitMinutes = limits[pkg] ?: return

        val usedMinutes = app.container.usageLimitRepository.getTodayUsageMinutesForPackageSync(pkg)
        val remaining = limitMinutes - usedMinutes
        val today = DateUtils.todayKey()
        val appLabel = app.container.appsRepository.getAppLabel(pkg)

        when {
            remaining <= 0 -> {
                val now = System.currentTimeMillis()
                if (now - lastBlockLaunchTime > 1200L) {
                    lastBlockLaunchTime = now
                    if (!prefs.wasBlockedNotifSent(pkg, today)) {
                        prefs.markBlockedNotifSent(pkg, today)
                        NotificationHelper.showAppBlockedNotification(this, appLabel, pkg)
                    }
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    val blockIntent = Intent(this, BlockedAppActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                        putExtra(BlockedAppActivity.EXTRA_APP_LABEL, appLabel)
                        putExtra(BlockedAppActivity.EXTRA_LIMIT_MINUTES, limitMinutes)
                    }
                    runCatching { startActivity(blockIntent) }
                }
            }
            remaining in 1..5 -> {
                if (!prefs.wasFiveMinuteWarningSent(pkg, today)) {
                    prefs.markFiveMinuteWarningSent(pkg, today)
                    NotificationHelper.showFiveMinuteWarning(this, appLabel, remaining, pkg)
                }
            }
        }
    }

    private fun isIgnoredSystemPackage(pkg: String): Boolean {
        if (pkg == packageName) return true
        val lower = pkg.lowercase()
        return lower == "com.android.systemui" ||
            lower == "com.android.settings" ||
            lower == "com.android.packageinstaller" ||
            lower == "com.google.android.packageinstaller" ||
            lower == "com.android.phone" ||
            lower == "com.android.dialer" ||
            lower == "com.google.android.dialer" ||
            lower == "com.android.emergency" ||
            lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard")
    }

    override fun onInterrupt() {
        handler.removeCallbacks(periodicCheck)
    }

    override fun onDestroy() {
        handler.removeCallbacks(periodicCheck)
        super.onDestroy()
    }

    companion object {
        private const val CHECK_INTERVAL_MS = 15_000L
    }
}
