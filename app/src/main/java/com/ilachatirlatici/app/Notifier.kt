package com.ilachatirlatici.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon

object Notifier {
    const val CHANNEL = "med_reminders"
    const val ACTION_TAKEN = "com.ilachatirlatici.app.TAKEN"
    const val ACTION_SNOOZE = "com.ilachatirlatici.app.SNOOZE"

    fun ensureChannel(c: Context) {
        val ch = NotificationChannel(
            CHANNEL, "MediLuna Hatırlatmaları", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "İlaç saatlerinde hatırlatma bildirimleri"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 300, 200, 300)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun actionPi(c: Context, action: String, id: Int, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            c, code,
            Intent(c, ActionReceiver::class.java).setAction(action).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun show(c: Context, m: Medication) {
        ensureChannel(c)
        val open = PendingIntent.getActivity(
            c, m.id,
            Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val icon = Icon.createWithResource(c, R.drawable.ic_notification)
        val body = buildString {
            append("%02d:%02d".format(m.hour, m.minute))
            if (m.dosage.isNotBlank()) append(" • ${m.dosage}")
            if (m.note.isNotBlank()) append("\n${m.note}")
        }
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("💊 İlaç zamanı: ${m.name}")
            .setContentText(body.lines().first())
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setColor(0xFF00897B.toInt())
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(icon, "Aldım ✓", actionPi(c, Notifier.ACTION_TAKEN, m.id, m.id * 10 + 1)).build())
            .addAction(Notification.Action.Builder(icon, "10 dk ertele", actionPi(c, Notifier.ACTION_SNOOZE, m.id, m.id * 10 + 2)).build())
            .build()
        c.getSystemService(NotificationManager::class.java).notify(m.id, n)
    }

    fun showTest(c: Context) {
        ensureChannel(c)
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("✅ Bildirimler çalışıyor")
            .setContentText("İlaç saati geldiğinde böyle bir bildirim alacaksın.")
            .setColor(0xFF00897B.toInt())
            .setAutoCancel(true)
            .build()
        c.getSystemService(NotificationManager::class.java).notify(999_999, n)
    }
}
