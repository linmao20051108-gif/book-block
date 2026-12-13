package com.example.bookblock

import com.example.bookblock.alarm.ReminderScheduler
import com.example.bookblock.data.Dates
import com.example.bookblock.data.Loan
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 闹钟最容易错的地方是日期算术：跨月、提前档位、以及“09:00”这个触发点。
 * 这里把纯计算部分钉死，免得真机上一响就是错的。
 */
class ReminderMathTest {

    @Test
    fun 默认到期日是三十天后() {
        val today = Dates.today()
        assertEquals(30, Dates.daysBetween(today, Dates.defaultDue()))
    }

    @Test
    fun 剩余天数按日历天计算() {
        val due = Dates.plusDays(Dates.today(), 5)
        val loan = Loan(title = "测试", dueAt = due)
        assertEquals(5, loan.daysLeft())
    }

    @Test
    fun 逾期返回负数() {
        val due = Dates.plusDays(Dates.today(), -3)
        val loan = Loan(title = "测试", dueAt = due)
        assertEquals(-3, loan.daysLeft())
    }

    @Test
    fun 提前档位每次正好提前一天() {
        val due = Dates.plusDays(Dates.today(), 10)
        val loan = Loan(title = "测试", dueAt = due)
        val day0 = ReminderScheduler.triggerAt(loan, 0)
        val day1 = ReminderScheduler.triggerAt(loan, 1)
        val day3 = ReminderScheduler.triggerAt(loan, 3)
        assertEquals(24L * 60 * 60 * 1000, day0 - day1)
        assertEquals(3L * 24 * 60 * 60 * 1000, day0 - day3)
    }

    @Test
    fun 触发时刻是当天上午九点() {
        val due = Dates.plusDays(Dates.today(), 7)
        val loan = Loan(title = "测试", dueAt = due)
        val cal = Calendar.getInstance().apply { timeInMillis = ReminderScheduler.triggerAt(loan, 1) }
        assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
    }

    @Test
    fun 跨月加天数不越界() {
        val jan31 = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 31, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val mar2 = Dates.plusDays(jan31, 30)
        val cal = Calendar.getInstance().apply { timeInMillis = mar2 }
        assertEquals(Calendar.MARCH, cal.get(Calendar.MONTH))
        assertEquals(2, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun 选择器毫秒值与本地日期互转() {
        val day = Dates.plusDays(Dates.today(), 12)
        val picker = Dates.toPickerMillis(day)
        assertEquals(day, Dates.fromPickerMillis(picker))
    }
}
