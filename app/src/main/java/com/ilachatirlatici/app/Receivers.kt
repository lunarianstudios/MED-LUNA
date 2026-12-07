package com.ilachatirlatici.app

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZonedDateTime

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        val snooze = intent.getBooleanExtra("snooze", false)
        val med = MedStore.find(context, id) ?: return
        if (!med.enabled) return
        // Sonraki hatırlatmayı hemen kur
        if (!snooze) AlarmScheduler.schedule(context, med, ZonedDateTime.now().plusSeconds(30))
        if (!MedStore.isTaken(context, id, LocalDate.now())) Notifier.show(context, med)
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        val nm = context.getSystemService(NotificationManager::class.java)
        when (intent.action) {
            Notifier.ACTION_TAKEN -> {
                MedStore.setTaken(context, id, LocalDate.now(), true)
                AlarmScheduler.cancelSnooze(context, id)
                nm.cancel(id)
            }
            Notifier.ACTION_SNOOZE -> {
                nm.cancel(id)
                AlarmScheduler.snooze(context, id, 10)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmScheduler.scheduleAll(context)
    }
}
