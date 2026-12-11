package com.montazh.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.util.Calendar

private const val CHANNEL_ID = "meetings"

fun ensureChannel(ctx: Context) {
    val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
    if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, L.t("calendar"), NotificationManager.IMPORTANCE_DEFAULT)
        )
    }
}

private fun requestCode(key: String): Int = (key.hashCode() and 0x7FFFFFFF) % 900000 + 1000

/**
 * Ставит напоминание на дату и время (или снимает его, если date пустая).
 * key — постоянный идентификатор записи, по нему напоминание потом снимается.
 */
fun scheduleReminder(ctx: Context, key: String, title: String, body: String, date: String, time: String) {
    val am = ctx.getSystemService(AlarmManager::class.java) ?: return
    val code = requestCode(key)
    val intent = Intent(ctx, DueReceiver::class.java).apply {
        putExtra("title", title)
        putExtra("body", body)
        putExtra("id", code)
        // По этим данным при срабатывании проверяем, что встреча ещё актуальна.
        if (key.startsWith("meet:")) {
            putExtra("appt", key.removePrefix("meet:"))
            putExtra("date", date)
            putExtra("time", time)
        }
    }
    val pi = PendingIntent.getBroadcast(
        ctx, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    am.cancel(pi)
    if (date.isBlank()) return
    val d = date.split("-")
    if (d.size != 3) return
    val t = time.split(":")
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, d[0].toIntOrNull() ?: return)
        set(Calendar.MONTH, (d[1].toIntOrNull() ?: return) - 1)
        set(Calendar.DAY_OF_MONTH, d[2].toIntOrNull() ?: return)
        set(Calendar.HOUR_OF_DAY, t.getOrNull(0)?.toIntOrNull() ?: 8)
        set(Calendar.MINUTE, t.getOrNull(1)?.toIntOrNull() ?: 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.MINUTE, -60)
    }
    if (cal.timeInMillis <= System.currentTimeMillis()) return
    try {
        am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    } catch (e: Exception) {
        // Напоминание не критично: встреча всё равно видна на экране «Сегодня».
    }
}

class DueReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val apptId = intent.getStringExtra("appt")
        if (apptId == null) {
            show(ctx, intent)
            return
        }
        // Встречу могли удалить, отменить, провести или перенести — тогда напоминание не нужно.
        val pending = goAsync()
        Thread {
            try {
                val a = kotlinx.coroutines.runBlocking {
                    com.montazh.app.data.AppDb.get(ctx).dao().appointmentNow(apptId)
                }
                val actual = a != null && a.status == 0 &&
                    a.date == (intent.getStringExtra("date") ?: a.date) &&
                    a.start == (intent.getStringExtra("time") ?: a.start)
                if (actual) show(ctx, intent)
            } catch (e: Exception) {
                // База недоступна — лучше промолчать, чем напомнить о несуществующей встрече.
            } finally {
                pending.finish()
            }
        }.start()
    }

    private fun show(ctx: Context, intent: Intent) {
        L.load(ctx)
        ensureChannel(ctx)
        val id = intent.getIntExtra("id", 1)
        val open = PendingIntent.getActivity(
            ctx, id,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(intent.getStringExtra("title") ?: L.t("calendar"))
            .setContentText(intent.getStringExtra("body") ?: "")
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            ctx.getSystemService(NotificationManager::class.java)?.notify(id, n)
        } catch (e: SecurityException) {
            // Разрешение на уведомления не выдано.
        }
    }
}
