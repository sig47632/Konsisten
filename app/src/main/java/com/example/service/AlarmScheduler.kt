package com.example.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.receiver.DailyResetReceiver
import com.example.receiver.TodoReminderReceiver
import com.example.util.DateUtils

object AlarmScheduler {
    const val EXTRA_REMINDER_HOUR = "extra_reminder_hour"
    private const val REQ_TODO_18 = 1018
    private const val REQ_TODO_21 = 1021
    private const val REQ_MIDNIGHT = 1000

    fun scheduleAll(context: Context) {
        scheduleTodoReminder(context, 18, REQ_TODO_18)
        scheduleTodoReminder(context, 21, REQ_TODO_21)
        scheduleMidnightReset(context)
    }

    fun scheduleTodoReminder(context: Context, hour: Int, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TodoReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_HOUR, hour)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(am, DateUtils.nextOccurrenceMillis(hour, 0), pi)
    }

    fun scheduleMidnightReset(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyResetReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(am, DateUtils.nextOccurrenceMillis(0, 1), pi)
    }

    private fun scheduleExactOrFallback(am: AlarmManager, triggerAtMillis: Long, pi: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }.onFailure {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}
