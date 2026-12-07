package com.ilachatirlatici.app

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.ilachatirlatici.app.ui.MedApp
import com.ilachatirlatici.app.ui.MedTheme
import java.time.LocalDate

class MedViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()

    var meds by mutableStateOf<List<Medication>>(emptyList())
        private set
    var takenToday by mutableStateOf<Set<Int>>(emptySet())
        private set
    var exactAlarmOk by mutableStateOf(true)
        private set

    init { refresh() }

    fun refresh() {
        meds = MedStore.load(ctx)
        takenToday = MedStore.takenSet(ctx, LocalDate.now())
        exactAlarmOk = AlarmScheduler.canExact(ctx)
    }

    fun save(m: Medication): Medication {
        val id = if (m.id == 0) MedStore.nextId(ctx) else m.id
        val med = m.copy(id = id)
        MedStore.save(ctx, MedStore.load(ctx).filter { it.id != id } + med)
        AlarmScheduler.schedule(ctx, med)
        refresh()
        return med
    }

    fun delete(id: Int) {
        AlarmScheduler.cancel(ctx, id)
        MedStore.save(ctx, MedStore.load(ctx).filter { it.id != id })
        refresh()
    }

    fun setEnabled(m: Medication, on: Boolean) = save(m.copy(enabled = on))

    fun toggleTaken(id: Int) {
        MedStore.setTaken(ctx, id, LocalDate.now(), id !in takenToday)
        refresh()
    }
}

class MainActivity : ComponentActivity() {
    private val vm: MedViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifier.ensureChannel(this)
        AlarmScheduler.scheduleAll(this)
        setContent { MedTheme { MedApp(vm) } }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }
}
