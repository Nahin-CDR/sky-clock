package com.bynahin.skyclock

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal object Bangla {
    private val months = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val weekdays = listOf("সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার")
    fun digits(value: String): String = value.map { if (it in '0'..'9') ('০'.code + (it - '0')).toChar() else it }.joinToString("")
    fun date(date: LocalDate): String = digits("${date.dayOfMonth} ${months[date.monthValue - 1]} ${date.year} · ${weekdays[date.dayOfWeek.value - 1]}")
    fun time(instant: Instant?, zone: ZoneId): String {
        if (instant == null) return "আজ নেই"
        val t = instant.atZone(zone)
        val period = when (t.hour) { in 0..3 -> "রাত"; in 4..11 -> "সকাল"; in 12..15 -> "দুপুর"; in 16..17 -> "বিকাল"; in 18..19 -> "সন্ধ্যা"; else -> "রাত" }
        val hour = (t.hour % 12).let { if (it == 0) 12 else it }
        return "$period ${digits(String.format(Locale.ROOT, "%02d:%02d", hour, t.minute))}"
    }
}
