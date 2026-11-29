package com.watch.hstimetable.domain

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class WatchClockInfo(
  val epochDay: Long,
  val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
  val minuteOfDay: Int,
  val secondOfMinute: Int,
  val year: Int,
  val month: Int, // 1..12
  val dayOfMonth: Int,
  val hour: Int,
  val minute: Int,
)

data class SimpleDate(
  val year: Int,
  val month: Int, // 1..12
  val dayOfMonth: Int,
)

object WatchTimeUtils {
  private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")
  private const val MILLIS_PER_DAY = 86_400_000L

  fun fromEpochMillis(
    epochMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): WatchClockInfo {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)
    val dow = calendarDowToIso(cal.get(Calendar.DAY_OF_WEEK))
    val epochDay = epochDayOf(year, month, day)
    return WatchClockInfo(
      epochDay = epochDay,
      dayOfWeek = dow,
      minuteOfDay = hour * 60 + minute,
      secondOfMinute = second,
      year = year,
      month = month,
      dayOfMonth = day,
      hour = hour,
      minute = minute,
    )
  }

  fun calendarDowToIso(calendarDow: Int): Int = when (calendarDow) {
    Calendar.MONDAY -> 1
    Calendar.TUESDAY -> 2
    Calendar.WEDNESDAY -> 3
    Calendar.THURSDAY -> 4
    Calendar.FRIDAY -> 5
    Calendar.SATURDAY -> 6
    else -> 7
  }

  fun epochDayOf(year: Int, month: Int, dayOfMonth: Int): Long {
    val utcCal = Calendar.getInstance(utcZone).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
      set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDaysInMonth(year, month)))
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return Math.floorDiv(utcCal.timeInMillis, MILLIS_PER_DAY)
  }

  fun dateFromEpochDay(epochDay: Long): SimpleDate {
    val utcCal = Calendar.getInstance(utcZone).apply {
      clear()
      timeInMillis = epochDay * MILLIS_PER_DAY
    }
    return SimpleDate(
      year = utcCal.get(Calendar.YEAR),
      month = utcCal.get(Calendar.MONTH) + 1,
      dayOfMonth = utcCal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun dayOfWeekFromEpochDay(epochDay: Long): Int {
    // 1970-01-01 was Thursday (4)
    val mod = Math.floorMod(epochDay + 3L, 7L).toInt()
    return mod + 1
  }

  fun maxDaysInMonth(year: Int, month: Int): Int {
    val cal = Calendar.getInstance(utcZone).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun computeWeekNumber(todayEpochDay: Long, semesterStartEpochDay: Long): Int {
    if (semesterStartEpochDay <= 0L) return 1
    val startDow = dayOfWeekFromEpochDay(semesterStartEpochDay)
    val startMondayEpoch = semesterStartEpochDay - (startDow - 1)
    val diffDays = todayEpochDay - startMondayEpoch
    val week = Math.floorDiv(diffDays, 7L).toInt() + 1
    return if (week < 1) 1 else week
  }

  fun semesterStartForCurrentWeek(todayEpochDay: Long, currentWeek: Int): Long {
    val safeWeek = currentWeek.coerceAtLeast(1)
    val dow = dayOfWeekFromEpochDay(todayEpochDay)
    val thisMonday = todayEpochDay - (dow - 1)
    return thisMonday - (safeWeek - 1) * 7L
  }

  fun isEvenWeek(weekNumber: Int): Boolean = weekNumber % 2 == 0

  fun daysUntilDate(todayEpochDay: Long, year: Int, month: Int, day: Int): Int {
    val target = epochDayOf(year, month, day)
    return (target - todayEpochDay).toInt()
  }

  fun formatMinuteOfDay(minuteOfDay: Int): String {
    val clamped = minuteOfDay.coerceIn(0, 24 * 60 - 1)
    val h = clamped / 60
    val m = clamped % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
  }

  fun formatClockTime(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour, minute)

  fun formatMmSs(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val m = safe / 60L
    val s = safe % 60L
    return String.format(Locale.US, "%02d:%02d", m, s)
  }

  fun formatCountdownSmart(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    return if (safe >= 100 * 60L) {
      val hours = safe / 3600L
      val mins = (safe % 3600L) / 60L
      "${hours}h ${mins}m"
    } else {
      formatMmSs(safe)
    }
  }

  fun dayOfWeekShort(day: Int): String = when (day) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    7 -> "周日"
    else -> "周$day"
  }

  fun dayOfWeekSingleChar(day: Int): String = when (day) {
    1 -> "一"
    2 -> "二"
    3 -> "三"
    4 -> "四"
    5 -> "五"
    6 -> "六"
    7 -> "日"
    else -> "$day"
  }
}
