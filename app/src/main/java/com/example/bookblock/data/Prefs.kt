package com.example.bookblock.data

import android.content.Context

/** 全局提醒档位与开关 */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("book_block_prefs", Context.MODE_PRIVATE)

    /** 提前几天提醒，默认 3 / 1 / 0；存成字符串，逗号分隔 */
    var offsets: List<Int>
        get() = sp.getString(KEY_OFFSETS, DEFAULT_OFFSETS)
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.distinct()
            ?.sortedDescending()
            ?: listOf(3, 1, 0)
        set(value) {
            sp.edit().putString(KEY_OFFSETS, value.distinct().sortedDescending().joinToString(",")).apply()
        }

    var soundEnabled: Boolean
        get() = sp.getBoolean(KEY_SOUND, true)
        set(value) = sp.edit().putBoolean(KEY_SOUND, value).apply()

    var vibrateEnabled: Boolean
        get() = sp.getBoolean(KEY_VIBRATE, true)
        set(value) = sp.edit().putBoolean(KEY_VIBRATE, value).apply()

    fun addOffset(days: Int) {
        if (days < 0) return
        offsets = offsets + days
    }

    fun removeOffset(days: Int) {
        val next = offsets - days
        offsets = if (next.isEmpty()) listOf(0) else next
    }

    private companion object {
        const val KEY_OFFSETS = "offsets"
        const val KEY_SOUND = "sound"
        const val KEY_VIBRATE = "vibrate"
        const val DEFAULT_OFFSETS = "3,1,0"
    }
}
