package com.ilachatirlatici.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** days: 1 = Pazartesi ... 7 = Pazar (java.time.DayOfWeek.value) */
data class Medication(
    val id: Int,
    val name: String,
    val dosage: String,
    val hour: Int,
    val minute: Int,
    val days: Set<Int>,
    val colorIndex: Int,
    val enabled: Boolean = true,
    val note: String = ""
)

object MedStore {
    private fun p(c: Context) =
        c.applicationContext.getSharedPreferences("med_store", Context.MODE_PRIVATE)

    fun load(c: Context): List<Medication> {
        val arr = JSONArray(p(c).getString("meds", "[]") ?: "[]")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val d = o.getJSONArray("days")
            Medication(
                id = o.getInt("id"),
                name = o.getString("name"),
                dosage = o.optString("dosage"),
                hour = o.getInt("hour"),
                minute = o.getInt("minute"),
                days = (0 until d.length()).map { d.getInt(it) }.toSet(),
                colorIndex = o.optInt("color"),
                enabled = o.optBoolean("enabled", true),
                note = o.optString("note")
            )
        }
    }

    fun find(c: Context, id: Int): Medication? = load(c).firstOrNull { it.id == id }

    fun save(c: Context, list: List<Medication>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("dosage", m.dosage)
                put("hour", m.hour)
                put("minute", m.minute)
                put("days", JSONArray(m.days.toList()))
                put("color", m.colorIndex)
                put("enabled", m.enabled)
                put("note", m.note)
            })
        }
        p(c).edit().putString("meds", arr.toString()).apply()
    }

    fun nextId(c: Context): Int {
        val id = p(c).getInt("next_id", 1)
        p(c).edit().putInt("next_id", id + 1).apply()
        return id
    }

    private fun key(d: LocalDate) = "taken_$d"

    fun takenSet(c: Context, d: LocalDate): Set<Int> =
        (p(c).getStringSet(key(d), emptySet()) ?: emptySet()).mapNotNull { it.toIntOrNull() }.toSet()

    fun isTaken(c: Context, id: Int, d: LocalDate) = id in takenSet(c, d)

    fun setTaken(c: Context, id: Int, d: LocalDate, taken: Boolean) {
        val set = takenSet(c, d).toMutableSet()
        if (taken) set.add(id) else set.remove(id)
        val e = p(c).edit()
        // eski günlerin kayıtlarını temizle
        p(c).all.keys.filter { it.startsWith("taken_") && it != key(d) }.forEach { e.remove(it) }
        e.putStringSet(key(d), set.map { it.toString() }.toSet())
        e.apply()
    }
}
