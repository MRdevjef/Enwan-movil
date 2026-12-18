package com.example.feature.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.entity.CustomAlarmEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExactAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(ALARM_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    ALARM_CHANNEL_ID,
                    "Alarmas de Entrenamiento EnWan",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alertas de pantalla completa para activar tu entrenamiento"
                    enableVibration(true)
                    setSound(null, null) // El audio personalizado lo reproduce AlarmAudioManager
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleAlarm(alarm: CustomAlarmEntity): Long? {
        if (!alarm.enabled) {
            cancelAlarm(alarm.alarmId)
            return null
        }
        ensureNotificationChannel()
        val triggerMillis = computeNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            daysOfWeekMask = alarm.daysOfWeekMask,
            nowMillis = System.currentTimeMillis()
        )
        scheduleAtMillis(alarm.alarmId, triggerMillis, snoozeCount = 0)
        return triggerMillis
    }

    fun scheduleSnooze(alarmId: String, minutes: Int, nextSnoozeCount: Int): Long {
        ensureNotificationChannel()
        val triggerMillis = System.currentTimeMillis() + minutes.coerceIn(1, 30) * 60_000L
        scheduleAtMillis(alarmId, triggerMillis, snoozeCount = nextSnoozeCount)
        return triggerMillis
    }

    fun cancelAlarm(alarmId: String) {
        val pendingIntent = buildReceiverPendingIntent(alarmId, snoozeCount = 0)
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun scheduleAtMillis(alarmId: String, triggerMillis: Long, snoozeCount: Int) {
        val operation = buildReceiverPendingIntent(alarmId, snoozeCount)
        val showIntent = PendingIntent.getActivity(
            context,
            alarmId.hashCode(),
            Intent(context, AlarmRingingActivity::class.java).apply {
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val info = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
        runCatching {
            alarmManager?.setAlarmClock(info, operation)
        }.onFailure {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
        }
    }

    private fun buildReceiverPendingIntent(alarmId: String, snoozeCount: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ALARM_CHANNEL_ID = "enwan_alarm_channel"
        const val ACTION_TRIGGER_ALARM = "com.example.enwan.ACTION_TRIGGER_ALARM"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"

        /**
         * Bitmask de días: bit 0 = Domingo, 1 = Lunes, ..., 6 = Sábado.
         * Si mask == 0, programa la siguiente ocurrencia dentro de las próximas 24 horas.
         */
        fun computeNextTriggerMillis(
            hour: Int,
            minute: Int,
            daysOfWeekMask: Int,
            nowMillis: Long
        ): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (daysOfWeekMask == 0) {
                if (cal.timeInMillis <= nowMillis) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
                return cal.timeInMillis
            }

            for (offset in 0..7) {
                val candidate = (cal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, offset)
                }
                // Calendar.DAY_OF_WEEK: SUNDAY=1..SATURDAY=7 -> bit 0..6
                val dayBit = 1 shl (candidate.get(Calendar.DAY_OF_WEEK) - 1)
                if ((daysOfWeekMask and dayBit) != 0 && candidate.timeInMillis > nowMillis) {
                    return candidate.timeInMillis
                }
            }

            cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }

        fun formatDaysMask(mask: Int): String {
            if (mask == 0b1111111) return "Todos los días"
            if (mask == 0b0111110) return "Lun a Vie"
            val labels = listOf(
                1 shl 1 to "L",
                1 shl 2 to "M",
                1 shl 3 to "X",
                1 shl 4 to "J",
                1 shl 5 to "V",
                1 shl 6 to "S",
                1 shl 0 to "D"
            )
            val active = labels.filter { (bit, _) -> (mask and bit) != 0 }.map { it.second }
            return if (active.isEmpty()) "Una sola vez" else active.joinToString(" · ")
        }
    }
}
