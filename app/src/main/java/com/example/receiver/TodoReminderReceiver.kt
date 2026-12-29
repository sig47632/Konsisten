package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.KonsistenApp
import com.example.service.AlarmScheduler
import com.example.service.NotificationHelper
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TodoReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hour = intent.getIntExtra(AlarmScheduler.EXTRA_REMINDER_HOUR, 18)
        val reqCode = if (hour >= 21) 1021 else 1018
        AlarmScheduler.scheduleTodoReminder(context, hour, reqCode)

        val pendingResult = goAsync()
        val app = context.applicationContext as? KonsistenApp ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val remaining = app.container.todoRepository.getIncompleteCount(DateUtils.todayKey())
                if (remaining > 0) {
                    NotificationHelper.showTodoReminder(context, remaining, hour)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
