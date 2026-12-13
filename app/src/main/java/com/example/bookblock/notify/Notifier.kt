package com.example.bookblock.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.bookblock.BookBlockApp
import com.example.bookblock.MainActivity
import com.example.bookblock.R
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan

object Notifier {

    private const val CHANNEL_BASE = "due_reminder"

    /**
     * 提醒要在「响铃 / 震动」两个开关的四种组合下都表现正确。
     * Android 8 之后声音和震动由 channel 决定且创建后不可改，
     * 所以按组合建四个 channel，发送时按设置选一个。
     */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        listOf(
            true to true,
            true to false,
            false to true,
            false to false
        ).forEach { (sound, vibrate) ->
            val id = channelId(sound, vibrate)
            if (nm.getNotificationChannel(id) != null) return@forEach
            val channelName = when {
                sound && vibrate -> "还书提醒（响铃+震动）"
                sound -> "还书提醒（响铃）"
                vibrate -> "还书提醒（震动）"
                else -> "还书提醒（静音）"
            }
            val channel = NotificationChannel(id, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "到期前几天提醒你还书"
                enableLights(true)
                enableVibration(vibrate)
                if (vibrate) vibrationPattern = longArrayOf(0, 400, 200, 400)
                if (sound) {
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                } else {
                    setSound(null, null)
                }
                setShowBadge(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun show(context: Context, loan: Loan, offsetDays: Int) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = NotificationManagerCompat.from(context).areNotificationsEnabled()
            if (!granted) return
        }

        val sound = BookBlockApp.prefs.soundEnabled
        val vibrate = BookBlockApp.prefs.vibrateEnabled

        val dueText = Dates.formatShort(loan.dueAt)
        val body = when {
            offsetDays == 0 -> "今天（$dueText）到期，记得还书"
            offsetDays == 1 -> "明天（$dueText）就到期了"
            else -> "还有 $offsetDays 天到期（$dueText）"
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_FROM_REMINDER, loan.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId(sound, vibrate))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("《${loan.title}》")
            .setContentText(if (loan.library.isBlank()) body else "$body · ${loan.library}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            if (sound) builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            if (vibrate) builder.setVibrate(longArrayOf(0, 400, 200, 400))
            builder.setDefaults(if (sound) NotificationCompat.DEFAULT_SOUND else 0)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(loan.id.toInt(), builder.build())
        }
    }

    /** 设置页的测试提醒：用真实通道发一条“立刻可见”的通知 */
    fun showTest(context: Context) {
        ensureChannel(context)
        val sound = BookBlockApp.prefs.soundEnabled
        val vibrate = BookBlockApp.prefs.vibrateEnabled
        val builder = NotificationCompat.Builder(context, channelId(sound, vibrate))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("测试提醒")
            .setContentText("能看到这条、听到响声，说明提醒通道正常。")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            if (sound) builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            if (vibrate) builder.setVibrate(longArrayOf(0, 400, 200, 400))
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(TEST_ID, builder.build())
        }
    }

    private fun channelId(sound: Boolean, vibrate: Boolean): String =
        "${CHANNEL_BASE}_s${if (sound) 1 else 0}_v${if (vibrate) 1 else 0}"

    private const val TEST_ID = 999_999
}
