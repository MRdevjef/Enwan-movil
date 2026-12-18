package com.example.feature.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.repository.SyncRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var syncRepository: SyncRepository

    @Inject
    lateinit var alarmScheduler: ExactAlarmScheduler

    override fun onReceive(context: Context, intent: Intent?) {
        val alarmId = intent?.getStringExtra(ExactAlarmScheduler.EXTRA_ALARM_ID) ?: "preview"
        val snoozeCount = intent?.getIntExtra(ExactAlarmScheduler.EXTRA_SNOOZE_COUNT, 0) ?: 0

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "enwan:alarm_wakelock"
            )?.apply { acquire(15_000L) }
        }.getOrNull()

        alarmScheduler.ensureNotificationChannel()

        val fullScreenIntent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ExactAlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(ExactAlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ExactAlarmScheduler.ALARM_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("¡Hora de entrenar en EnWan!")
            .setContentText("Toca para activar tu sesión o elegir Rescate de 10 min.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(alarmId.hashCode(), notification)

        runCatching {
            context.startActivity(fullScreenIntent)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarm = syncRepository.getAlarmOnce(alarmId)
                if (alarm != null && alarm.enabled) {
                    alarmScheduler.scheduleAlarm(alarm)
                }
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }
}
