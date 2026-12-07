package com.ilachatirlatici.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

object AlarmScheduler {

    fun canExact(c: Context): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun nextTrigger(m: Medication, from: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        if (!m.enabled || m.days.isEmpty()) return null
        for (i in 0..7) {
            val d = from.toLocalDate().plusDays(i.toLong())
            if (d.dayOfWeek.value in m.days) {
                val t = d.atTime(m.hour, m.minute).atZone(from.zone)
                if (t.isAfter(from)) return t
            }
        }
        return null
    }

    private fun pi(c: Context, code: Int, id: Int, snooze: Boolean): PendingIntent {
        val i = Intent(c, AlarmReceiver::class.java)
            .putExtra("id", id)
            .putExtra("snooze", snooze)
        return PendingIntent.getBroadcast(
            c, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setAlarm(c: Context, atMs: Long, p: PendingIntent) {
        val am = c.getSystemService(AlarmManager::class.java)
        if (canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, p)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, p)
    }

    fun schedule(c: Context, m: Medication, from: ZonedDateTime = ZonedDateTime.now()) {
        cancel(c, m.id)
        val t = nextTrigger(m, from) ?: return
        setAlarm(c, t.toInstant().toEpochMilli(), pi(c, m.id, m.id, false))
    }

    fun cancel(c: Context, id: Int) {
        c.getSystemService(AlarmManager::class.java).cancel(pi(c, id, id, false))
        cancelSnooze(c, id)
    }

    fun snooze(c: Context, id: Int, minutes: Int) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        setAlarm(c, at, pi(c, 100000 + id, id, true))
    }

    fun cancelSnooze(c: Context, id: Int) {
        c.getSystemService(AlarmManager::class.java).cancel(pi(c, 100000 + id, id, true))
    }

    fun scheduleAll(c: Context) {
        MedStore.load(c).forEach { schedule(c, it) }
    }
}
