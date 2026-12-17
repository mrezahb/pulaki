package com.example.core

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int, // 1..31
) : Comparable<JalaliDate> {
  override fun compareTo(other: JalaliDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  fun formatNumeric(persianDigits: Boolean = true): String {
    val raw = "%04d/%02d/%02d".format(year, month, day)
    return if (persianDigits) raw.toPersianDigits() else raw
  }

  fun formatLong(persianDigits: Boolean = true): String {
    val monthName = JalaliCalendar.monthName(month)
    val d = if (persianDigits) day.toString().toPersianDigits() else day.toString()
    val y = if (persianDigits) year.toString().toPersianDigits() else year.toString()
    return "$d $monthName $y"
  }

  fun formatFullWithWeekday(persianDigits: Boolean = true): String {
    val weekday = JalaliCalendar.weekdayName(this)
    return "$weekday، ${formatLong(persianDigits)}"
  }
}

object JalaliCalendar {

  private val monthNames =
    listOf(
      "فروردین",
      "اردیبهشت",
      "خرداد",
      "تیر",
      "مرداد",
      "شهریور",
      "مهر",
      "آبان",
      "آذر",
      "دی",
      "بهمن",
      "اسفند",
    )

  // 0 = Saturday .. 6 = Friday
  private val weekdayNames =
    listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه")

  val weekdayShortNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

  fun monthName(month: Int): String = monthNames.getOrElse(month - 1) { "" }

  fun isLeapYear(jy: Int): Boolean {
    val breaks =
      intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324,
        2394, 2456, 3178,
      )
    var bl = breaks.size
    var gy = jy + 621
    var leapJ = -14
    var jp = breaks[0]
    var jump = 0
    for (i in 1 until bl) {
      val jm = breaks[i]
      jump = jm - jp
      if (jy < jm) break
      leapJ += (jump / 33) * 8 + ((jump % 33) / 4)
      jp = jm
    }
    var n = jy - jp
    leapJ += (n / 33) * 8 + ((n % 33 + 3) / 4)
    if (jump % 33 == 4 && jump - n == 4) leapJ++
    val leapG = gy / 4 - ((gy / 100 + 1) * 3) / 4 - 150
    val march = 20 + leapJ - leapG
    if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
    var leap = (((n + 1) % 33) - 1) % 4
    if (leap == -1) leap = 4
    return leap == 0
  }

  fun daysInMonth(year: Int, month: Int): Int =
    when {
      month <= 6 -> 31
      month <= 11 -> 30
      isLeapYear(year) -> 30
      else -> 29
    }

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days =
      355666 +
        (365 * gy) +
        ((gy2 + 3) / 4) -
        ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) +
        gd +
        gDaysInMonth[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      jy += (days - 1) / 365
      days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
      jm = 1 + (days / 31)
      jd = 1 + (days % 31)
    } else {
      jm = 7 + ((days - 186) / 30)
      jd = 1 + ((days - 186) % 30)
    }
    return JalaliDate(jy, jm, jd)
  }

  fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
    val jy1 = jy + 1595
    var days =
      -355668 +
        (365 * jy1) +
        ((jy1 / 33) * 8) +
        (((jy1 % 33) + 3) / 4) +
        jd +
        if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
      gy += 100 * (--days / 36524)
      days %= 36524
      if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      gy += (days - 1) / 365
      days = (days - 1) % 365
    }
    var gd = days + 1
    val salA =
      intArrayOf(
        0,
        31,
        if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
        31,
        30,
        31,
        30,
        31,
        31,
        30,
        31,
        30,
        31,
      )
    var gm = 0
    while (gm < 13 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return Triple(gy, gm, gd)
  }

  fun toJalali(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
    val cal = Calendar.getInstance(timeZone)
    cal.timeInMillis = epochMillis
    return gregorianToJalali(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun toEpochMillis(
    jalaliDate: JalaliDate,
    hour: Int = 12,
    minute: Int = 0,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    val (gy, gm, gd) = jalaliToGregorian(jalaliDate.year, jalaliDate.month, jalaliDate.day)
    val cal = Calendar.getInstance(timeZone)
    cal.set(gy, gm - 1, gd, hour, minute, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  fun today(): JalaliDate = toJalali(System.currentTimeMillis())

  /** Returns 0 for Saturday (شنبه) .. 6 for Friday (جمعه) */
  fun dayOfWeekIndex(jalaliDate: JalaliDate): Int {
    val (gy, gm, gd) = jalaliToGregorian(jalaliDate.year, jalaliDate.month, jalaliDate.day)
    val cal = Calendar.getInstance()
    cal.set(gy, gm - 1, gd, 12, 0, 0)
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.SATURDAY -> 0
      Calendar.SUNDAY -> 1
      Calendar.MONDAY -> 2
      Calendar.TUESDAY -> 3
      Calendar.WEDNESDAY -> 4
      Calendar.THURSDAY -> 5
      Calendar.FRIDAY -> 6
      else -> 0
    }
  }

  fun weekdayName(jalaliDate: JalaliDate): String = weekdayNames[dayOfWeekIndex(jalaliDate)]

  fun addMonths(year: Int, month: Int, delta: Int): Pair<Int, Int> {
    val totalMonths = (year * 12) + (month - 1) + delta
    val newYear = Math.floorDiv(totalMonths, 12)
    val newMonth = Math.floorMod(totalMonths, 12) + 1
    return newYear to newMonth
  }

  fun addMonths(date: JalaliDate, delta: Int): JalaliDate {
    val (ny, nm) = addMonths(date.year, date.month, delta)
    val maxDay = daysInMonth(ny, nm)
    return JalaliDate(ny, nm, date.day.coerceAtMost(maxDay))
  }

  fun addDays(date: JalaliDate, deltaDays: Int): JalaliDate {
    val millis = toEpochMillis(date, hour = 12) + deltaDays * 86_400_000L
    return toJalali(millis)
  }

  fun monthRangeMillis(
    year: Int,
    month: Int,
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Pair<Long, Long> {
    val start = toEpochMillis(JalaliDate(year, month, 1), hour = 0, minute = 0, timeZone = timeZone)
    val lastDay = daysInMonth(year, month)
    val (gy, gm, gd) = jalaliToGregorian(year, month, lastDay)
    val cal = Calendar.getInstance(timeZone)
    cal.set(gy, gm - 1, gd, 23, 59, 59)
    cal.set(Calendar.MILLISECOND, 999)
    return start to cal.timeInMillis
  }

  fun dayRangeMillis(date: JalaliDate, timeZone: TimeZone = TimeZone.getDefault()): Pair<Long, Long> {
    val start = toEpochMillis(date, hour = 0, minute = 0, timeZone = timeZone)
    val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
    val cal = Calendar.getInstance(timeZone)
    cal.set(gy, gm - 1, gd, 23, 59, 59)
    cal.set(Calendar.MILLISECOND, 999)
    return start to cal.timeInMillis
  }

  fun daysRemainingInMonth(today: JalaliDate = today()): Int {
    val total = daysInMonth(today.year, today.month)
    return (total - today.day + 1).coerceAtLeast(1)
  }

  fun relativeDayLabel(epochMillis: Long, persianDigits: Boolean = true): String {
    val date = toJalali(epochMillis)
    val t = today()
    val y = addDays(t, -1)
    return when (date) {
      t -> "امروز • ${date.formatLong(persianDigits)}"
      y -> "دیروز • ${date.formatLong(persianDigits)}"
      else -> date.formatFullWithWeekday(persianDigits)
    }
  }
}
