package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class SimpleDate(val year: Int, val month: Int, val day: Int) : Comparable<SimpleDate> {
    fun toDateInt(): Int = year * 10000 + month * 100 + day

    fun toMonthKey(): String = "%04d-%02d".format(Locale.US, year, month)

    override fun compareTo(other: SimpleDate): Int = toDateInt().compareTo(other.toDateInt())
}

object DateUtil {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val monthNamesEn = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val shortMonthNamesEn = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val monthNamesBn = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val shortMonthNamesBn = arrayOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )
    private val weekdayShortEn = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val weekdayShortBn = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")

    fun today(): SimpleDate {
        val cal = Calendar.getInstance()
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayInt(): Int = today().toDateInt()

    fun nowTimeMinutes(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /** Milliseconds until 00:00:01 local time tomorrow so daily metrics refresh cleanly at midnight. */
    fun millisUntilNextMidnight(): Long {
        val now = Calendar.getInstance()
        val nextMidnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 1)
            set(Calendar.MILLISECOND, 0)
        }
        return (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
    }

    fun fromDateInt(dateInt: Int): SimpleDate {
        val year = dateInt / 10000
        val month = (dateInt % 10000) / 100
        val day = dateInt % 100
        return SimpleDate(year, month.coerceIn(1, 12), day.coerceIn(1, 31))
    }

    fun fromMillis(millis: Long): SimpleDate {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toCalendar(date: SimpleDate): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, date.year)
            set(Calendar.MONTH, date.month - 1)
            set(Calendar.DAY_OF_MONTH, date.day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun toMillis(date: SimpleDate): Long = toCalendar(date).timeInMillis

    fun addDays(date: SimpleDate, days: Int): SimpleDate {
        val cal = toCalendar(date)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun addDays(dateInt: Int, days: Int): Int = addDays(fromDateInt(dateInt), days).toDateInt()

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun clampDay(year: Int, month: Int, day: Int): SimpleDate {
        val maxDay = daysInMonth(year, month)
        return SimpleDate(year, month, day.coerceIn(1, maxDay))
    }

    fun parseMonthKey(monthKey: String): Pair<Int, Int> {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: today().year
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: today().month
        return y to m
    }

    fun formatMonthKey(year: Int, month: Int): String = "%04d-%02d".format(Locale.US, year, month)

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val (y, m) = parseMonthKey(monthKey)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return formatMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun daysBetweenInclusive(start: SimpleDate, end: SimpleDate): Int {
        if (end < start) return 0
        val startMillis = toCalendar(start).timeInMillis
        val endMillis = toCalendar(end).timeInMillis
        val diffDays = ((endMillis - startMillis).toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).roundToLong().toInt()
        return diffDays + 1
    }

    fun daysBetweenInclusive(startInt: Int, endInt: Int): Int =
        daysBetweenInclusive(fromDateInt(startInt), fromDateInt(endInt))

    /** Returns 0 for Sunday .. 6 for Saturday */
    fun dayOfWeekIndex(date: SimpleDate): Int {
        val cal = toCalendar(date)
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun weekdayHeaders(isBangla: Boolean): List<String> =
        if (isBangla) weekdayShortBn.toList() else weekdayShortEn.toList()

    fun monthLabel(monthKey: String, isBangla: Boolean, useBanglaNumerals: Boolean): String {
        val (y, m) = parseMonthKey(monthKey)
        val name = if (isBangla) monthNamesBn[m - 1] else monthNamesEn[m - 1]
        val yearStr = toLocalizedDigits(y.toString(), useBanglaNumerals)
        return "$name $yearStr"
    }

    fun shortMonthLabel(monthKey: String, isBangla: Boolean): String {
        val (_, m) = parseMonthKey(monthKey)
        return if (isBangla) shortMonthNamesBn[m - 1] else shortMonthNamesEn[m - 1]
    }

    fun formatShortDate(dateInt: Int, isBangla: Boolean, useBanglaNumerals: Boolean): String {
        val d = fromDateInt(dateInt)
        val mName = if (isBangla) shortMonthNamesBn[d.month - 1] else shortMonthNamesEn[d.month - 1]
        val dayStr = toLocalizedDigits(d.day.toString(), useBanglaNumerals)
        return if (isBangla) "$dayStr $mName" else "$mName $dayStr"
    }

    fun formatFullDate(dateInt: Int, isBangla: Boolean, useBanglaNumerals: Boolean): String {
        val d = fromDateInt(dateInt)
        val mName = if (isBangla) monthNamesBn[d.month - 1] else monthNamesEn[d.month - 1]
        val dayStr = toLocalizedDigits(d.day.toString(), useBanglaNumerals)
        val yearStr = toLocalizedDigits(d.year.toString(), useBanglaNumerals)
        return if (isBangla) "$dayStr $mName, $yearStr" else "$mName $dayStr, $yearStr"
    }

    fun formatDateRange(
        startInt: Int,
        endInt: Int,
        isBangla: Boolean,
        useBanglaNumerals: Boolean
    ): String {
        return "${formatShortDate(startInt, isBangla, useBanglaNumerals)} – ${formatShortDate(endInt, isBangla, useBanglaNumerals)}"
    }

    fun formatTime(timeMinutes: Int, isBangla: Boolean, useBanglaNumerals: Boolean): String {
        val safe = timeMinutes.coerceIn(0, 1439)
        val hour24 = safe / 60
        val min = safe % 60
        val isPm = hour24 >= 12
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (isBangla) {
            if (isPm) "অপরাহ্ণ" else "পূর্বাহ্ণ"
        } else {
            if (isPm) "PM" else "AM"
        }
        val raw = "%d:%02d".format(Locale.US, hour12, min)
        return "${toLocalizedDigits(raw, useBanglaNumerals)} $period"
    }

    fun toLocalizedDigits(input: String, useBanglaNumerals: Boolean): String {
        if (!useBanglaNumerals) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(value: Double, useBanglaNumerals: Boolean): String {
        val rounded = abs(value)
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = if (rounded % 1.0 == 0.0 || rounded >= 1000.0) "#,##0" else "#,##0.##"
        val formatted = DecimalFormat(pattern, symbols).format(rounded)
        val signed = if (value < 0) "-$formatted" else formatted
        return toLocalizedDigits(signed, useBanglaNumerals)
    }

    fun formatCompactAmount(value: Double, useBanglaNumerals: Boolean): String {
        val v = abs(value)
        val raw = when {
            v >= 100000.0 -> "%.1fL".format(Locale.US, v / 100000.0)
            v >= 1000.0 -> {
                val k = v / 1000.0
                if (k % 1.0 == 0.0) "${k.toInt()}k" else "%.1fk".format(Locale.US, k)
            }
            else -> v.roundToLong().toString()
        }
        return toLocalizedDigits(raw, useBanglaNumerals)
    }

    fun formatCurrency(
        amount: Double,
        currencySymbol: String,
        useBanglaNumerals: Boolean
    ): String {
        val num = formatNumber(amount, useBanglaNumerals)
        return if (currencySymbol.length > 1) {
            "$num $currencySymbol"
        } else {
            "$currencySymbol$num"
        }
    }

    fun enumerateDates(startInt: Int, endInt: Int): List<Int> {
        val start = fromDateInt(startInt)
        val end = fromDateInt(endInt)
        if (end < start) return emptyList()
        val result = ArrayList<Int>(35)
        var cursor = start
        var guard = 0
        while (cursor <= end && guard < 65) {
            result.add(cursor.toDateInt())
            cursor = addDays(cursor, 1)
            guard++
        }
        return result
    }

    fun formatRelativeAgo(
        createdAtMillis: Long,
        isBangla: Boolean,
        useBanglaNumerals: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diffSec = ((nowMillis - createdAtMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> if (isBangla) "এখনই" else "just now"
            diffSec < 3600L -> {
                val mins = (diffSec / 60L).toInt()
                val num = toLocalizedDigits(mins.toString(), useBanglaNumerals)
                if (isBangla) "$num মি. আগে" else "$num min ago"
            }
            diffSec < 86400L -> {
                val hrs = (diffSec / 3600L).toInt()
                val num = toLocalizedDigits(hrs.toString(), useBanglaNumerals)
                if (isBangla) "$num ঘ. আগে" else "$num hr ago"
            }
            else -> {
                val days = (diffSec / 86400L).toInt()
                val num = toLocalizedDigits(days.toString(), useBanglaNumerals)
                if (isBangla) "$num দিন আগে" else "${num}d ago"
            }
        }
    }
}
