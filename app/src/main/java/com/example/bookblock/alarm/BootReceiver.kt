package com.example.bookblock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 重启、应用被更新、时间/时区变化后，系统会把所有闹钟清掉。
 * 这里重新排一遍，否则手机会「安静地忘记」你的还书日期。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> ReminderScheduler.scheduleAll(context.applicationContext)
        }
    }
}
