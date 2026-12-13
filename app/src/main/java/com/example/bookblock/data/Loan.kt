package com.example.bookblock.data

/**
 * 一条借阅记录。
 *
 * dueAt / borrowedAt 存的是“日期”本身：当天本地 00:00 的毫秒时间戳，
 * 这样剩余天数、提醒时间点都能从日期稳定推出来，不受用户创建记录的具体时刻影响。
 */
data class Loan(
    val id: Long = 0L,
    val title: String,
    val library: String = "",
    val note: String = "",
    val borrowedAt: Long? = null,
    val dueAt: Long,
    val returnedAt: Long? = null,
    val createdAt: Long = 0L
) {
    val isReturned: Boolean get() = returnedAt != null

    /** 正数=还剩几天，0=今天到期，负数=逾期几天 */
    fun daysLeft(today: Long = Dates.today()): Int =
        Dates.daysBetween(today, Dates.startOfDay(dueAt))
}
