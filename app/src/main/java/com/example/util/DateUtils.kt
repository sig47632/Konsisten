package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val indonesiaLocale = Locale("id", "ID")

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun yesterdayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return todayKey(cal.timeInMillis)
    }

    fun lastSevenDaysKeys(nowMillis: Long = System.currentTimeMillis()): List<String> {
        val result = mutableListOf<String>()
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -i)
            }
            result.add(todayKey(cal.timeInMillis))
        }
        return result
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateKey) ?: return ""
            val formatter = SimpleDateFormat("EEEEE", indonesiaLocale)
            formatter.format(date).uppercase(indonesiaLocale)
        } catch (_: Exception) {
            ""
        }
    }

    fun formatClock(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun formatFullDate(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("EEEE, d MMMM yyyy", indonesiaLocale)
        return sdf.format(Date(nowMillis))
    }

    fun formatFileDate(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy, HH:mm", indonesiaLocale)
        return sdf.format(Date(millis))
    }

    fun isAfter18(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) >= 18
    }

    fun startOfDayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun nextOccurrenceMillis(hour: Int, minute: Int = 0): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 1000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun formatMinutes(minutes: Int): String {
        if (minutes <= 0) return "0 mnt"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}j ${m}m"
            h > 0 -> "${h}j"
            else -> "${m} mnt"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun countdownTo(hour: Int, minute: Int = 0, nowMillis: Long = System.currentTimeMillis()): String {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        val diffMin = ((target.timeInMillis - now.timeInMillis) / 60_000L).toInt()
        val h = diffMin / 60
        val m = diffMin % 60
        return if (h > 0) "${h}j ${m}m" else "${m}m"
    }
}
