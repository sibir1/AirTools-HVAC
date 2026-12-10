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

private const val CHANNEL_ID = "due"

fun ensureChannel(ctx: Context) {
    val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
    if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, L.t("can_continue"), NotificationManager.IMPORTANCE_DEFAULT)
        )
    }
}

private fun requestCode(workId: String): Int = (workId.hashCode() and 0x7FFFFFFF) % 900000 + 1000

private fun intentFor(ctx: Context, work: Work, project: Project): Intent =
    Intent(ctx, DueReceiver::class.java).apply {
        putExtra("title", work.n)
        putExtra("body", project.title)
        putExtra("id", requestCode(work.id))
    }

/** Ставит или снимает напоминание на 8 утра того дня, когда работу можно продолжить. */
fun syncDue(ctx: Context, project: Project, work: Work) {
    val am = ctx.getSystemService(AlarmManager::class.java) ?: return
    val code = requestCode(work.id)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val pi = PendingIntent.getBroadcast(ctx, code, intentFor(ctx, work, project), flags)
    am.cancel(pi)
    if (work.s != 2 || work.due.isBlank()) return
    val parts = work.due.split("-")
    if (parts.size != 3) return
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, parts[0].toIntOrNull() ?: return)
        set(Calendar.MONTH, (parts[1].toIntOrNull() ?: return) - 1)
        set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: return)
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (cal.timeInMillis <= System.currentTimeMillis()) return
    try {
        am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    } catch (e: Exception) {
        // Напоминание не критично: приложение всё равно покажет работу на главной.
    }
}

class DueReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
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
            .setContentTitle(L.t("can_continue"))
            .setContentText(
                listOf(intent.getStringExtra("title"), intent.getStringExtra("body"))
                    .filter { !it.isNullOrBlank() }.joinToString(" — ")
            )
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
