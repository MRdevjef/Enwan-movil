package com.example.feature.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.SyncRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var syncRepository: SyncRepository

    @Inject
    lateinit var alarmScheduler: ExactAlarmScheduler

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                syncRepository.getEnabledAlarmsOnce().forEach { alarm ->
                    alarmScheduler.scheduleAlarm(alarm)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
