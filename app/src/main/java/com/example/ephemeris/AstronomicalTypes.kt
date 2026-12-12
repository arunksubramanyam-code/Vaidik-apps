package com.example.ephemeris

import java.util.Locale
import kotlin.math.floor

/**
 * Pure-Kotlin calendar date representation compatible with Android minSdk 24
 * without requiring java.time desugaring.
 */
data class CivilDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<CivilDate> {

    override fun compareTo(other: CivilDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    /** Julian Day Number at 00:00 UTC of this civil date. */
    fun toJulianDay0h(): Double = julianDay(year, month, day, 0.0)

    /** 0 = Sunday, 1 = Monday, 2 = Tuesday, 3 = Wednesday, 4 = Thursday, 5 = Friday, 6 = Saturday. */
    fun dayOfWeek(): Int {
        val jd = toJulianDay0h()
        val dow = (floor(jd + 1.5).toLong() % 7 + 7) % 7
        return dow.toInt()
    }

    fun plusDays(days: Int): CivilDate = fromJulianDay(toJulianDay0h() + days)

    fun daysUntil(other: CivilDate): Int = (other.toJulianDay0h() - toJulianDay0h()).toInt()

    fun formatIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun formatShort(): String {
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = months[(month - 1).coerceIn(0, 11)]
        return String.format(Locale.US, "%02d %s %04d", day, m, year)
    }

    fun formatDayMonth(): String {
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return String.format(Locale.US, "%02d %s", day, months[(month - 1).coerceIn(0, 11)])
    }

    fun weekdayShort(): String = WEEKDAYS_SHORT[dayOfWeek()]
    fun weekdayFull(): String = WEEKDAYS_FULL[dayOfWeek()]
    fun varaSanskrit(): String = VARA_SANSKRIT[dayOfWeek()]

    companion object {
        private val WEEKDAYS_SHORT = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        private val WEEKDAYS_FULL = arrayOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        private val VARA_SANSKRIT = arrayOf("Ravivara", "Somavara", "Mangalavara", "Budhavara", "Guruvara", "Shukravara", "Shanivara")

        fun julianDay(year: Int, month: Int, day: Int, utHours: Double): Double {
            var y = year
            var m = month
            if (m <= 2) {
                y -= 1
                m += 12
            }
            val a = floor(y / 100.0)
            val b = 2.0 - a + floor(a / 4.0)
            return floor(365.25 * (y + 4716)) +
                floor(30.6001 * (m + 1)) +
                day + utHours / 24.0 + b - 1524.5
        }

        fun fromJulianDay(jd: Double): CivilDate {
            val z = floor(jd + 0.5)
            val alpha = floor((z - 1867216.25) / 36524.25)
            val a = if (z < 2299161.0) z else z + 1.0 + alpha - floor(alpha / 4.0)
            val b = a + 1524.0
            val c = floor((b - 122.1) / 365.25)
            val d = floor(365.25 * c)
            val e = floor((b - d) / 30.6001)

            val day = (b - d - floor(30.6001 * e)).toInt()
            val month = if (e < 14.0) (e - 1.0).toInt() else (e - 13.0).toInt()
            val year = if (month > 2) (c - 4716.0).toInt() else (c - 4715.0).toInt()
            return CivilDate(year, month, day)
        }

        fun fromEpochMillisUtc(millis: Long): CivilDate {
            val jd = 2440587.5 + millis / 86400000.0
            return fromJulianDay(jd)
        }

        fun toEpochMillisUtc(date: CivilDate): Long {
            val jd = date.toJulianDay0h()
            return ((jd - 2440587.5) * 86400000.0).toLong()
        }

        fun today(tzOffsetHours: Double = 5.5): CivilDate {
            val nowUtc = System.currentTimeMillis()
            val localMillis = nowUtc + (tzOffsetHours * 3600_000.0).toLong()
            return fromEpochMillisUtc(localMillis)
        }
    }
}

/**
 * Geographic location & timezone offset for Vedic calculations.
 */
data class GeoLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val tzOffsetHours: Double,
    val tzLabel: String
) {
    fun formatCoordinates(): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        val tzSign = if (tzOffsetHours >= 0) "+" else ""
        return String.format(
            Locale.US,
            "%.4f°%s, %.4f°%s (UTC%s%.1f %s)",
            kotlin.math.abs(latitude), latDir,
            kotlin.math.abs(longitude), lonDir,
            tzSign, tzOffsetHours, tzLabel
        )
    }

    companion object {
        val BENGALURU = GeoLocation("Bengaluru", 12.9716, 77.5946, 5.5, "IST")
        val PRESETS = listOf(
            BENGALURU,
            GeoLocation("Chennai", 13.0827, 80.2707, 5.5, "IST"),
            GeoLocation("Mumbai", 19.0760, 72.8777, 5.5, "IST"),
            GeoLocation("New Delhi", 28.6139, 77.2090, 5.5, "IST"),
            GeoLocation("Hyderabad", 17.3850, 78.4867, 5.5, "IST"),
            GeoLocation("Mysuru", 12.2958, 76.6394, 5.5, "IST"),
            GeoLocation("Varanasi", 25.3176, 82.9739, 5.5, "IST"),
            GeoLocation("Kolkata", 22.5726, 88.3639, 5.5, "IST"),
            GeoLocation("London", 51.5072, -0.1276, 0.0, "GMT"),
            GeoLocation("New York", 40.7128, -74.0060, -5.0, "EST"),
            GeoLocation("San Jose", 37.3382, -121.8863, -8.0, "PST"),
            GeoLocation("Singapore", 1.3521, 103.8198, 8.0, "SGT")
        )
    }
}

enum class AyanamshaType(val displayName: String, val shortName: String) {
    LAHIRI("Lahiri (Chitra Paksha)", "Lahiri"),
    KP("KP (Krishnamurti New)", "KP")
}

fun normalize360(deg: Double): Double {
    var d = deg % 360.0
    if (d < 0.0) d += 360.0
    return d
}

fun angularSeparation(deg1: Double, deg2: Double): Double {
    val diff = kotlin.math.abs(normalize360(deg1) - normalize360(deg2))
    return if (diff > 180.0) 360.0 - diff else diff
}

fun formatDegMin(deg: Double): String {
    val dNorm = normalize360(deg)
    val d = dNorm.toInt()
    val m = ((dNorm - d) * 60.0).toInt()
    return String.format(Locale.US, "%02d°%02d'", d, m)
}

fun formatTimeMinutes(totalMinutes: Int): String {
    val clamped = ((totalMinutes % 1440) + 1440) % 1440
    val h = clamped / 60
    val m = clamped % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun formatHoursToHHMM(hours: Double): String {
    val totalMins = kotlin.math.round(hours * 60.0).toInt()
    return formatTimeMinutes(totalMins)
}
