package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Represents a local calendar date without a time-of-day component.
 * Uses [Calendar] so it works cleanly on minSdk 24+ without extra desugaring.
 */
data class LocalDay(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..31
) : Comparable<LocalDay> {

  /** Stable ISO-style key such as "2026-12-31" used for JSON storage. */
  val isoKey: String
    get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

  override fun compareTo(other: LocalDay): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  /** Returns a new [LocalDay] offset by [days] in the local calendar. */
  fun plusDays(days: Int): LocalDay {
    val cal = toCalendar()
    cal.add(Calendar.DAY_OF_MONTH, days)
    return fromCalendar(cal)
  }

  /** Returns the last 7 calendar days ending on this day (oldest first). */
  fun lastSevenDays(): List<LocalDay> = (6 downTo 0).map { offset -> plusDays(-offset) }

  /** Display format for headers, e.g. "Thu, Dec 31". */
  fun formatHeaderDate(locale: Locale = Locale.getDefault()): String {
    val formatter = SimpleDateFormat("EEE, MMM d", locale)
    return formatter.format(toCalendar().time)
  }

  /** Short weekday label for chart bars, e.g. "Thu". */
  fun formatShortWeekday(locale: Locale = Locale.getDefault()): String {
    val formatter = SimpleDateFormat("EEE", locale)
    return formatter.format(toCalendar().time)
  }

  /** Short month + day label, e.g. "Dec 31". */
  fun formatMonthDay(locale: Locale = Locale.getDefault()): String {
    val formatter = SimpleDateFormat("MMM d", locale)
    return formatter.format(toCalendar().time)
  }

  /** Day-of-month number label, e.g. "31". */
  fun formatDayNumber(): String = day.toString()

  private fun toCalendar(): Calendar =
    Calendar.getInstance().apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12) // Noon avoids DST boundary shifts during date math.
    }

  companion object {
    fun today(): LocalDay = fromCalendar(Calendar.getInstance())

    fun fromCalendar(calendar: Calendar): LocalDay =
      LocalDay(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        day = calendar.get(Calendar.DAY_OF_MONTH),
      )

    fun parseIso(value: String): LocalDay? {
      val parts = value.split("-")
      if (parts.size != 3) return null
      val y = parts[0].toIntOrNull() ?: return null
      val m = parts[1].toIntOrNull() ?: return null
      val d = parts[2].toIntOrNull() ?: return null
      if (m !in 1..12 || d !in 1..31) return null
      return LocalDay(y, m, d)
    }

    /** Computes milliseconds remaining until the next local midnight (+250ms buffer). */
    fun millisUntilNextMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
      val next = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 250)
      }
      return (next.timeInMillis - nowMillis).coerceAtLeast(1_000L)
    }
  }
}
