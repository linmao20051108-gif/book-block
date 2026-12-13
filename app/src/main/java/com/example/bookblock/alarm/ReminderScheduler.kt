package com.example.bookblock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.bookblock.BookBlockApp
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan

/**
 * 闹钟排程：一条借阅记录 × 一个提醒档位 = 一个独立精确闹钟。
 *
 * 任何会影响日程的操作（新增/编辑/已还/续借/改档位/开机/改时区）都重新全量排一遍，
 * 逻辑简单、结果可预期，好过做增量维护然后漏掉一条。
 */
object ReminderScheduler {

    private const val MAX_OFFSETS = 16

    fun scheduleAll(context: Context) {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val loans = BookBlockApp.store.active()
        val offsets = BookBlockApp.prefs.offsets

        // 先全部清掉，再按当前数据重排
        loans.forEach { cancelFor(appContext, it.id) }
        // 已还/已删的记录也可能残留闹钟，按偏移槽位兜底清理一遍
        loans.forEach { loan ->
            offsets.forEach { scheduleOne(appContext, am, loan, it) }
        }
    }

    /** 设置页的“测试提醒”：5 秒后走完全同一条通道发一条通知，用来确认权限和通知音都通 */
    fun scheduleTest(context: Context, delaySeconds: Int = 5) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_TEST, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            TEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val at = System.currentTimeMillis() + delaySeconds * 1000L
        try {
            if (canScheduleExact(am)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancelFor(context: Context, loanId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (index in 0 until MAX_OFFSETS) {
            val pi = pendingIntent(context, loanId, index, mutable = false)
            am.cancel(pi)
            pi.cancel()
        }
    }

    /** 某个精确闹钟时间点：到期日 09:00 减去提前天数 */
    fun triggerAt(loan: Loan, offsetDays: Int): Long =
        Dates.reminderTimeOf(loan.dueAt) - offsetDays.toLong() * DAY_MS

    private fun scheduleOne(context: Context, am: AlarmManager, loan: Loan, offsetDays: Int) {
        val index = offsetIndex(offsetDays)
        if (index < 0) return
        val triggerAt = triggerAt(loan, offsetDays)
        if (triggerAt <= System.currentTimeMillis()) return
        val pi = pendingIntent(context, loan.id, index, mutable = true)

        val canExact = canScheduleExact(am)
        try {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                // 没有精确闹钟授权时退化为不精确闹钟，至少不会静默丢失
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun canScheduleExact(am: AlarmManager): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true

    fun needsExactPermission(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return !canScheduleExact(am)
    }

    private fun pendingIntent(context: Context, loanId: Long, index: Int, mutable: Boolean): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_LOAN_ID, loanId)
            putExtra(AlarmReceiver.EXTRA_OFFSET_INDEX, index)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(loanId, index),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** 稳定且够唯一的 requestCode：同一 loanId + 槽位恒定不变 */
    private fun requestCode(loanId: Long, index: Int): Int =
        ((loanId % 100_000L) * MAX_OFFSETS + index).toInt()

    private fun offsetIndex(offsetDays: Int): Int =
        if (offsetDays < 0 || offsetDays >= MAX_OFFSETS) -1 else offsetDays

    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val TEST_REQUEST_CODE = 999_999
}
