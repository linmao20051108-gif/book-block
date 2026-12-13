package com.example.bookblock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.bookblock.BookBlockApp
import com.example.bookblock.notify.Notifier

/** 闹钟到点：读记录、判断是否还有效、发通知 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext

        if (intent.getBooleanExtra(EXTRA_TEST, false)) {
            Notifier.showTest(appContext)
            return
        }

        val loanId = intent.getLongExtra(EXTRA_LOAN_ID, -1L)
        val offsetIndex = intent.getIntExtra(EXTRA_OFFSET_INDEX, -1)
        if (loanId <= 0 || offsetIndex < 0) return

        val loan = runCatching { BookBlockApp.store.get(loanId) }.getOrNull() ?: return
        if (loan.isReturned) return
        // 到期日被改过（续借/编辑）后，旧闹钟可能已经过时，这里再核一次
        val currentOffsets = BookBlockApp.prefs.offsets
        if (offsetIndex !in currentOffsets) return

        Notifier.show(appContext, loan, offsetIndex)

        // 下次开机前若记录仍在，靠启动时全量重排；这里不续约，避免逾期后无限响
    }

    companion object {
        const val EXTRA_LOAN_ID = "loan_id"
        const val EXTRA_OFFSET_INDEX = "offset_index"
        const val EXTRA_TEST = "test"
    }
}
