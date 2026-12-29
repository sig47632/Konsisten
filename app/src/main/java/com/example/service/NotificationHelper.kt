package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.util.PermissionUtils

object NotificationHelper {
    const val CHANNEL_TODO = "konsisten_todo_reminders"
    const val CHANNEL_LIMITS = "konsisten_app_limits"

    private const val NOTIF_ID_TODO_18 = 1800
    private const val NOTIF_ID_TODO_21 = 2100

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val todoChannel = NotificationChannel(
            CHANNEL_TODO,
            context.getString(R.string.todo_reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.todo_reminder_channel_desc)
        }

        val limitsChannel = NotificationChannel(
            CHANNEL_LIMITS,
            context.getString(R.string.limits_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.limits_channel_desc)
        }

        nm.createNotificationChannel(todoChannel)
        nm.createNotificationChannel(limitsChannel)
    }

    fun showTodoReminder(context: Context, remainingCount: Int, hour: Int) {
        if (!PermissionUtils.hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_screen", "TODOS")
        }
        val pi = PendingIntent.getActivity(
            context,
            hour,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (hour >= 21) {
            "Peringatan Terakhir! Streak Terancam"
        } else {
            "Waktunya Cek Todo Hari Ini"
        }
        val body = if (hour >= 21) {
            "Masih ada $remainingCount todo belum selesai. Selesaikan sebelum 00.00 agar streak tidak kembali ke 0!"
        } else {
            "Masih ada $remainingCount todo tersisa. Mulai pukul 18.00 todo terkunci dan tidak dapat dihapus."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_TODO)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                if (hour >= 21) NOTIF_ID_TODO_21 else NOTIF_ID_TODO_18,
                notif
            )
        }
    }

    fun showFiveMinuteWarning(context: Context, appLabel: String, remainingMinutes: Int, packageName: String) {
        if (!PermissionUtils.hasNotificationPermission(context)) return
        ensureChannels(context)

        val text = "Sisa waktu $appLabel tinggal $remainingMinutes menit lagi hari ini."
        val notif = NotificationCompat.Builder(context, CHANNEL_LIMITS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Sisa 5 Menit: $appLabel")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(packageName.hashCode() and 0x7FFF, notif)
        }
    }

    fun showAppBlockedNotification(context: Context, appLabel: String, packageName: String) {
        if (!PermissionUtils.hasNotificationPermission(context)) return
        ensureChannels(context)

        val text = "Batas waktu harian $appLabel sudah habis. Aplikasi diblokir sampai besok pukul 00.00."
        val notif = NotificationCompat.Builder(context, CHANNEL_LIMITS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$appLabel Diblokir")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify((packageName + "_blk").hashCode() and 0x7FFF, notif)
        }
    }
}
