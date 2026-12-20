package com.masar.portal.ui.screens

import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

fun fmtNum(v: Number?): String = if (v == null) "—" else NumberFormat.getIntegerInstance(Locale.US).format(v)
fun fmt1(v: Double?): String = if (v == null) "—" else (if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.1f", v))

/** عدد الأيام المتبقية حتى تاريخ (yyyy-MM-dd) — سالب إذا انتهى */
fun daysUntil(date: String?): Long? = try {
    if (date.isNullOrBlank() || date.startsWith("0000")) null
    else ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date.take(10)))
} catch (_: Exception) { null }

fun maskTail(v: String?, keep: Int = 4): String? =
    if (v.isNullOrBlank()) null else if (v.length <= keep) v else "•".repeat(minOf(8, v.length - keep)) + v.takeLast(keep)

/** وقت الرسالة HH:mm */
fun hhmm(ts: String?): String = ts?.let { if (it.length >= 16) it.substring(11, 16) else it } ?: ""
fun dayOf(ts: String?): String = ts?.take(10) ?: ""
