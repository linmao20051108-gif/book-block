package com.example.bookblock.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 日期工具。全部用 Calendar 实现，不依赖 java.time，
 * 这样 minSdk 24 上不用开 core library desugaring。
 */
object Dates {

    /** 提醒统一在到期日当天上午 9:00 触发 */
    const val REMINDER_HOUR = 9

    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun startOfDay(millis: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = millis
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun today(): Long = startOfDay(System.currentTimeMillis())

    fun daysBetween(fromDayStart: Long, toDayStart: Long): Int =
        Math.round((toDayStart - fromDayStart).toDouble() / DAY_MS.toDouble()).toInt()

    fun plusDays(dayStart: Long, days: Int): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = startOfDay(dayStart)
        c.add(Calendar.DAY_OF_MONTH, days)
        return startOfDay(c.timeInMillis)
    }

    /** 到期日默认值：今天 + 30 天 */
    fun defaultDue(): Long = plusDays(today(), 30)

    /** 到期日当天的提醒时刻（09:00） */
    fun reminderTimeOf(dueAt: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = startOfDay(dueAt)
        c.set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
        return c.timeInMillis
    }

    fun formatDate(dayStart: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(dayStart))

    /** 9月3日 */
    fun formatShort(dayStart: Long): String =
        SimpleDateFormat("M月d日", Locale.CHINA).format(Date(dayStart))

    /** 2026年12月13日 星期日 */
    fun formatLong(millis: Long): String =
        SimpleDateFormat("yyyy年M月d日 EEEE", Locale.CHINA).format(Date(millis))

    /**
     * Material3 DatePicker 交出的是「所选日期在 UTC 00:00」的毫秒值，
     * 这里把它还原成本地时区的当天 00:00。
     */
    fun fromPickerMillis(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = utcMillis
        val local = Calendar.getInstance()
        local.clear()
        local.set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        local.set(Calendar.MILLISECOND, 0)
        return local.timeInMillis
    }

    /** 本地当天 00:00 反过来喂给 DatePicker */
    fun toPickerMillis(dayStart: Long): Long {
        val local = Calendar.getInstance()
        local.timeInMillis = dayStart
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        return utc.timeInMillis
    }
}
