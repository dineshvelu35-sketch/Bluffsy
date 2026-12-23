package com.bluffsy.game.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bluffsy.game.MainActivity
import com.bluffsy.game.R
import com.bluffsy.game.data.Game
import com.bluffsy.game.data.Store
import java.util.Calendar

/** One nudge a day at about 7 pm with tonight's word pack. Off until the player says yes. */
object Nudge {
    private const val CHANNEL = "evening"
    const val EXTRA_PICK = "pick"

    fun canPost(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun pending(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 7, Intent(ctx, NudgeReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 19); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        try {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, at.timeInMillis, AlarmManager.INTERVAL_DAY, pending(ctx))
        } catch (_: Exception) {
        }
    }

    fun cancel(ctx: Context) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.cancel(pending(ctx))
    }

    fun today(): Long {
        val c = Calendar.getInstance()
        return Game.dayIndex(c.timeInMillis, c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET))
    }

    private val lines = listOf(
        "Get the gang together for a quick round.",
        "Someone at dinner tonight is a bluffer. Find out who.",
        "One phone, everyone around it. Ten minutes of fun.",
        "Pass the phone after dinner. The impostor won't see it coming.",
        "New words are waiting. Who's bluffing first?",
    )

    fun post(ctx: Context) {
        if (!Store(ctx).nudge || !canPost(ctx)) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.nudge_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = ctx.getString(R.string.nudge_channel_desc)
            })
        }
        val day = today()
        val pick = Game.tonight(day)
        val open = PendingIntent.getActivity(
            ctx, 8, Intent(ctx, MainActivity::class.java).putExtra(EXTRA_PICK, pick.id).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF0F2240.toInt())
            .setContentTitle("Tonight's pick: ${pick.name}")
            .setContentText(lines[Math.floorMod(day, lines.size.toLong()).toInt()])
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(1, n)
        } catch (_: SecurityException) {
        }
    }
}

class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = Nudge.post(ctx)
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && Store(ctx).nudge) Nudge.schedule(ctx)
    }
}
