package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure API-24-compatible date representation using year, 1-based month (1..12), and day (1..31).
 * Avoids java.time API 26+ desugaring requirements while staying timezone-safe via UTC epoch days.
 */
data class VaultDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<VaultDate> {

    fun toEpochDay(): Long {
        val cal = utcCalendar(year, month - 1, day)
        return Math.floorDiv(cal.timeInMillis, MILLIS_PER_DAY)
    }

    fun toUtcMillis(): Long = utcCalendar(year, month - 1, day).timeInMillis

    override fun compareTo(other: VaultDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L

        fun today(): VaultDate {
            val cal = Calendar.getInstance()
            return VaultDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromEpochDay(epochDay: Long): VaultDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = epochDay * MILLIS_PER_DAY
            }
            return VaultDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromUtcMillis(millis: Long): VaultDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = millis
            }
            return VaultDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        private fun utcCalendar(year: Int, zeroBasedMonth: Int, day: Int): Calendar {
            return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(year, zeroBasedMonth, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
    }
}

data class VaultYearMonth(
    val year: Int,
    val month: Int // 1..12
) {
    fun previousMonth(): VaultYearMonth =
        if (month == 1) VaultYearMonth(year - 1, 12) else VaultYearMonth(year, month - 1)

    fun nextMonth(): VaultYearMonth =
        if (month == 12) VaultYearMonth(year + 1, 1) else VaultYearMonth(year, month + 1)

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Returns 0 for Sunday, 1 for Monday, ..., 6 for Saturday.
     */
    fun firstDayOfWeekOffset(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun atDay(day: Int): VaultDate = VaultDate(year, month, day)

    companion object {
        fun current(): VaultYearMonth {
            val today = VaultDate.today()
            return VaultYearMonth(today.year, today.month)
        }
    }
}

object VaultFormatters {
    private val MONTH_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val SHORT_MONTH_NAMES = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun formatDateMedium(epochDay: Long): String {
        val d = VaultDate.fromEpochDay(epochDay)
        return "${SHORT_MONTH_NAMES[(d.month - 1).coerceIn(0, 11)]} ${d.day}, ${d.year}"
    }

    fun formatDateFull(epochDay: Long): String {
        val d = VaultDate.fromEpochDay(epochDay)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(d.year, d.month - 1, d.day)
        }
        val weekday = SimpleDateFormat("EEEE", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(cal.time)
        return "$weekday, ${MONTH_NAMES[(d.month - 1).coerceIn(0, 11)]} ${d.day}, ${d.year}"
    }

    fun formatYearMonth(ym: VaultYearMonth): String {
        return "${MONTH_NAMES[(ym.month - 1).coerceIn(0, 11)]} ${ym.year}"
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatFileTimestamp(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun timeOfDayGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet hours"
        }
    }
}
