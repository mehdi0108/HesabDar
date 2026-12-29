package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

data class JalaliDate(
  val year: Int,
  val month: Int,
  val day: Int,
) : Comparable<JalaliDate> {
  override fun compareTo(other: JalaliDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  fun monthName(): String = JalaliCalendar.MONTH_NAMES.getOrElse(month - 1) { "" }

  fun formatShort(): String = "${JalaliCalendar.toPersianDigits(day)} ${monthName()}"

  fun formatFull(): String =
    "${JalaliCalendar.toPersianDigits(day)} ${monthName()} ${JalaliCalendar.toPersianDigits(year)}"

  fun formatMonthYear(): String = "${monthName()} ${JalaliCalendar.toPersianDigits(year)}"

  fun shiftMonths(delta: Int): JalaliDate {
    var totalMonths = year * 12 + (month - 1) + delta
    val newYear = totalMonths / 12
    val newMonth = (totalMonths % 12) + 1
    val clampedDay = day.coerceAtMost(JalaliCalendar.daysInMonth(newYear, newMonth))
    return JalaliDate(newYear, newMonth, clampedDay)
  }
}

object JalaliCalendar {
  val MONTH_NAMES = listOf(
    "فروردین", "اردیبهشت", "خرداد",
    "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر",
    "دی", "بهمن", "اسفند",
  )

  private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
  private val GROUP_FORMAT = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))

  fun toPersianDigits(value: Any): String {
    val s = value.toString()
    val sb = StringBuilder(s.length)
    for (ch in s) {
      if (ch in '0'..'9') sb.append(PERSIAN_DIGITS[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
  }

  fun formatAmount(amount: Long, showCurrency: Boolean = false, currency: String = "تومان"): String {
    val absFormatted = toPersianDigits(GROUP_FORMAT.format(kotlin.math.abs(amount)))
    val signed = if (amount < 0) "−$absFormatted" else absFormatted
    return if (showCurrency) "$signed $currency" else signed
  }

  fun formatCompactAmount(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val sign = if (amount < 0) "−" else ""
    return when {
      abs >= 1_000_000_000L -> "${sign}${toPersianDigits(String.format(Locale.US, "%.1f", abs / 1_000_000_000.0))} میلیارد"
      abs >= 1_000_000L -> {
        val m = abs / 1_000_000.0
        val txt = if (m % 1.0 == 0.0) m.toInt().toString() else String.format(Locale.US, "%.1f", m)
        "${sign}${toPersianDigits(txt)} م"
      }
      abs >= 1_000L -> "${sign}${toPersianDigits(abs / 1_000)} هـ"
      else -> "${sign}${toPersianDigits(abs)}"
    }
  }

  fun today(): JalaliDate = fromMillis(System.currentTimeMillis())

  fun fromMillis(epochMillis: Long): JalaliDate {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return gregorianToJalali(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun toMillis(date: JalaliDate): Long {
    val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, gy)
      set(Calendar.MONTH, gm - 1)
      set(Calendar.DAY_OF_MONTH, gd)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun isLeapYear(jy: Int): Boolean {
    val breaks = intArrayOf(
      -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
      1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
    )
    var jp = breaks[0]
    var jump = 0
    for (i in 1 until breaks.size) {
      val jm = breaks[i]
      jump = jm - jp
      if (jy < jm) break
      jp = jm
    }
    var n = jy - jp
    if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
    val leap = (((n + 1) % 33) - 1) % 4
    return if (leap == -1) false else leap == 0
  }

  fun daysInMonth(jy: Int, jm: Int): Int = when {
    jm <= 6 -> 31
    jm <= 11 -> 30
    else -> if (isLeapYear(jy)) 30 else 29
  }

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
      ((gy2 + 399) / 400) + gd + gdm[gm - 1]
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
    val jyAdj = jy + 1595
    var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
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
    val salA = intArrayOf(
      0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0) 29 else 28,
      31, 30, 31, 30, 31, 31, 30, 31, 30, 31,
    )
    var gm = 0
    while (gm < 13 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return Triple(gy, gm, gd)
  }

  fun normalizeDigitsToAscii(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
        in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
        in '0'..'9' -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun formatGregorianDate(epochMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return "%04d/%02d/%02d".format(Locale.US, y, m, d)
  }

  fun formatDisplayDate(epochMillis: Long, useGregorian: Boolean): String =
    if (useGregorian) formatGregorianDate(epochMillis) else fromMillis(epochMillis).formatFull()

  fun formatAmountMasked(
    amount: Long,
    showCurrency: Boolean = true,
    currency: String = "تومان",
    hideAmounts: Boolean = false,
  ): String {
    if (hideAmounts) return if (showCurrency) "•••••• $currency" else "••••••"
    return formatAmount(amount, showCurrency, currency)
  }
}

