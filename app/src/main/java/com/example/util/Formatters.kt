package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale("id", "ID")

    private val rupiahSymbols = DecimalFormatSymbols(indonesiaLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val rupiahFormat = DecimalFormat("#,###", rupiahSymbols)

    fun formatRupiah(amount: Long, showPlus: Boolean = false): String {
        val absValue = abs(amount)
        val formatted = "Rp${rupiahFormat.format(absValue)}"
        return when {
            amount < 0 -> "-$formatted"
            showPlus && amount > 0 -> "+$formatted"
            else -> formatted
        }
    }

    fun formatRupiahInput(rawDigits: String): String {
        val clean = rawDigits.filter { it.isDigit() }.take(13)
        if (clean.isEmpty()) return ""
        val value = clean.toLongOrNull() ?: return ""
        return rupiahFormat.format(value)
    }

    fun parseRupiahDigits(input: String): Long? {
        val digits = input.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return digits.toLongOrNull()
    }

    fun formatHours(hours: Float): String {
        return if (hours % 1f == 0f) {
            "${hours.toInt()} jam"
        } else {
            String.format(indonesiaLocale, "%.1f jam", hours)
        }
    }

    fun formatTime(minutesFromMidnight: Int): String {
        val h = (minutesFromMidnight / 60).coerceIn(0, 23)
        val m = (minutesFromMidnight % 60).coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun todayEpochDay(): Long {
        return calendarToEpochDay(Calendar.getInstance())
    }

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun epochDayToYearMonth(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun calendarToEpochDay(calendar: Calendar): Long {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayToCalendar(epochDay: Long, hour: Int = 0, minute: Int = 0): Calendar {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Calendar.getInstance().apply {
            clear()
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                hour,
                minute,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun epochDayToMillis(epochDay: Long, hour: Int = 0, minute: Int = 0): Long {
        return epochDayToCalendar(epochDay, hour, minute).timeInMillis
    }

    fun daysInCurrentMonth(todayEpochDay: Long = todayEpochDay()): Int {
        val cal = epochDayToCalendar(todayEpochDay)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun remainingDaysInMonthInclusive(todayEpochDay: Long = todayEpochDay()): Int {
        val cal = epochDayToCalendar(todayEpochDay)
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        return (totalDays - dayOfMonth + 1).coerceAtLeast(1)
    }

    fun formatDateShort(epochDay: Long): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Hari ini"
            today + 1 -> "Besok"
            today - 1 -> "Kemarin"
            else -> {
                val cal = epochDayToCalendar(epochDay)
                val fmt = SimpleDateFormat("d MMM yyyy", indonesiaLocale)
                fmt.format(cal.time)
            }
        }
    }

    fun formatDateHeader(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", indonesiaLocale)
        return fmt.format(cal.time)
    }

    fun formatMonthLabel(yearMonth: String): String {
        val parts = yearMonth.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return yearMonth
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return yearMonth
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", indonesiaLocale)
        return fmt.format(cal.time)
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Belum pernah"
        val fmt = SimpleDateFormat("d MMM yyyy, HH:mm", indonesiaLocale)
        return fmt.format(java.util.Date(millis))
    }

    fun monthsBetweenInclusive(fromEpochDay: Long, toEpochDay: Long): Int {
        if (toEpochDay <= fromEpochDay) return 1
        val from = epochDayToCalendar(fromEpochDay)
        val to = epochDayToCalendar(toEpochDay)
        val yearDiff = to.get(Calendar.YEAR) - from.get(Calendar.YEAR)
        val monthDiff = to.get(Calendar.MONTH) - from.get(Calendar.MONTH)
        val totalMonths = yearDiff * 12 + monthDiff + if (to.get(Calendar.DAY_OF_MONTH) > from.get(Calendar.DAY_OF_MONTH)) 1 else 0
        return totalMonths.coerceAtLeast(1)
    }

    fun dueEpochDayForMonth(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
        }
        return calendarToEpochDay(cal)
    }

    private const val MILLIS_PER_DAY = 86_400_000L
}
