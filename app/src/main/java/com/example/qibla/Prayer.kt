package com.example.qibla

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

val cities = listOf(Triple("Lalamusa", 32.70, 73.96), Triple("Dinga", 32.64, 73.72))

private fun rad(d: Double) = Math.toRadians(d)

fun prayerTimes(lat: Double, lon: Double, hanafi: Boolean): String {
    val today = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi"))
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(today[Calendar.YEAR], today[Calendar.MONTH], today[Calendar.DAY_OF_MONTH], 12, 0)
    }
    // days since J2000 at local solar noon
    val d = utc.timeInMillis / 86400000.0 + 2440587.5 - 2451545.0 - lon / 360
    val g = rad(357.529 + 0.98560028 * d)
    val q = (280.459 + 0.98564736 * d) % 360
    val l = rad(q + 1.915 * sin(g) + 0.020 * sin(2 * g))
    val e = rad(23.439 - 0.00000036 * d)
    val ra = (Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) + 360) % 360
    val eqt = ((q - ra + 540) % 360 - 180) / 15
    val dec = asin(sin(e) * sin(l))
    val noon = 12 + 5 - lon / 15 - eqt
    // hours from noon until the sun is at this altitude (degrees)
    fun span(alt: Double) = Math.toDegrees(acos(
        (sin(rad(alt)) - sin(rad(lat)) * sin(dec)) / (cos(rad(lat)) * cos(dec)))) / 15
    val asrAlt = Math.toDegrees(atan(1 / ((if (hanafi) 2 else 1) + tan(abs(rad(lat) - dec)))))

    fun fmt(t: Double): String {
        val m = (t * 60).roundToInt()
        return "%d:%02d %s".format((m / 60 + 11) % 12 + 1, m % 60, if (m < 720) "AM" else "PM")
    }
    return listOf("Fajr" to noon - span(-18.0), "Sunrise" to noon - span(-0.833), "Dhuhr" to noon,
        "Asr" to noon + span(asrAlt), "Maghrib" to noon + span(-0.833), "Isha" to noon + span(-18.0))
        .joinToString("\n") { "${it.first}:  ${fmt(it.second)}" }
}
