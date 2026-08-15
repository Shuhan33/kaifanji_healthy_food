package com.healthyfood.app.ui

import com.healthyfood.app.domain.Nutrition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val clockFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dateFmt = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
private val shortDateFmt = DateTimeFormatter.ofPattern("M/d", Locale.CHINA)

fun Long.toClock(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalTime().format(clockFmt)

fun LocalDate.toCnDate(): String = format(dateFmt)
fun LocalDate.toShortDate(): String = format(shortDateFmt)

fun Double.pretty(decimals: Int = 1): String {
    val value = if (decimals == 0) roundToInt().toDouble() else this
    return if (decimals == 0 || kotlin.math.abs(this) >= 100) {
        roundToInt().toString()
    } else {
        String.format(Locale.CHINA, "%.${decimals}f", value)
    }
}

fun Nutrition.summaryLine(): String =
    "${energyKcal.pretty(0)} kcal · 蛋白 ${proteinG.pretty()}g · 脂肪 ${fatG.pretty()}g · 碳水 ${carbG.pretty()}g"

fun minutesToClock(minutes: Int): String {
    val h = (minutes / 60).toString().padStart(2, '0')
    val m = (minutes % 60).toString().padStart(2, '0')
    return "$h:$m"
}
