package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {
  private val indianLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()

  fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(indianLocale)
    formatter.maximumFractionDigits = 0
    return "₹${formatter.format(amount.roundToLong())}"
  }

  fun todayIso(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  }

  fun currentMonthKey(): String {
    return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
  }

  fun currentTimeLabel(): String {
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date())
  }

  fun readableToday(): String {
    return SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
  }

  fun formatMonthTitle(monthKey: String): String {
    return try {
      val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: return monthKey
      SimpleDateFormat("MMMM yyyy", Locale.US).format(parsed)
    } catch (_: Exception) {
      monthKey
    }
  }

  fun recentMonths(count: Int = 6): List<String> {
    val cal = Calendar.getInstance()
    val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
    return (0 until count).map { offset ->
      val copy = cal.clone() as Calendar
      copy.add(Calendar.MONTH, -offset)
      fmt.format(copy.time)
    }
  }

  fun dateDaysAgoIso(daysAgo: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }

  fun dateDaysAheadIso(daysAhead: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, daysAhead)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }
}
