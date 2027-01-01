package com.example.astrology.panchanga

import com.example.ephemeris.AyanamshaType
import com.example.ephemeris.CivilDate
import com.example.ephemeris.GeoLocation
import kotlin.math.*

enum class PanchangaEngineId(
    val key: String,
    val displayName: String,
    val kannadaName: String,
    val shortBadge: String
) {
    DRIG("drig", "Dṛg Gaṇita", "ದೃಗ್ಗಣಿತ", "Default"),
    SIDDHANTA("siddhanta", "Sūrya Siddhānta", "ಸೂರ್ಯ ಸಿದ್ಧಾಂತ", "Classical"),
    VAKYA("vakya", "Vākya", "ವಾಕ್ಯ", "Pending Table");

    companion object {
        fun fromKey(key: String?): PanchangaEngineId = when (key?.trim()?.lowercase()) {
            "siddhanta", "surya_siddhanta", "surya" -> SIDDHANTA
            "vakya", "vaakya" -> VAKYA
            else -> DRIG
        }
    }
}

enum class PanchangaMonthSystem(
    val key: String,
    val displayName: String,
    val kannadaName: String
) {
    AMANTA("amanta", "Amānta", "ಅಮಾಂತ"),
    SAURAMANA("sauramana", "Sauramāna", "ಸೌರಮಾನ");

    companion object {
        fun fromKey(key: String?): PanchangaMonthSystem =
            if (key?.trim()?.lowercase() == "sauramana") SAURAMANA else AMANTA
    }
}

enum class JanmashtamiTradition(
    val key: String,
    val displayName: String
) {
    SMARTA("smarta", "Smārta"),
    VAISHNAVA("vaishnava", "Vaiṣṇava"),
    MADHVA_UDUPI("madhva_udupi", "Mādhva–Udupi");

    companion object {
        fun fromKey(key: String?): JanmashtamiTradition = when (key?.trim()?.lowercase()) {
            "vaishnava" -> VAISHNAVA
            "madhva_udupi", "madhva", "udupi" -> MADHVA_UDUPI
            else -> SMARTA
        }
    }
}

data class PanchangaInstant(
    val engineId: PanchangaEngineId,
    val jdUt: Double,
    val sunLon: Double,
    val moonLon: Double,
    val rahuLon: Double,
    val ayanamsha: Double,
    val isAvailable: Boolean = true,
    val isVerified: Boolean = true,
    val notice: String? = null
)

data class PanchangaSolarTimes(
    val sunriseLocalHours: Double,
    val sunsetLocalHours: Double
)

data class PanchangaLunarTimes(
    val moonriseJd: Double?,
    val moonsetJd: Double?,
    val nextMoonriseJd: Double?,
    val moonriseLocalHours: Double?,
    val moonsetLocalHours: Double?,
    val nextMoonriseLocalHours: Double?,
    val nextMoonriseDateIso: String?,
    val horizontalParallaxArcmin: Double,
    val semiDiameterArcmin: Double,
    val refractionArcmin: Double = 34.0,
    val sightingLabel: String = "Local sighting time"
)

interface PanchangaEngineProvider {
    val id: PanchangaEngineId
    val isVerified: Boolean
    val isAvailable: Boolean
    val notice: String?

    fun computeInstant(jdUt: Double, location: GeoLocation, ayanamsha: AyanamshaType = AyanamshaType.LAHIRI): PanchangaInstant
    fun computeSolarTimes(date: CivilDate, location: GeoLocation): PanchangaSolarTimes
    fun computeLunarTimes(date: CivilDate, location: GeoLocation): PanchangaLunarTimes
}

object PanchangaMath {
    const val DEG2RAD = PI / 180.0
    const val RAD2DEG = 180.0 / PI

    val SAURAMANA_MONTHS_KN = arrayOf(
        "ಮೇಷ", "ವೃಷಭ", "ಮಿಥುನ", "ಕರ್ಕಾಟಕ", "ಸಿಂಹ", "ಕನ್ಯಾ",
        "ತುಲಾ", "ವೃಶ್ಚಿಕ", "ಧನು", "ಮಕರ", "ಕುಂಭ", "ಮೀನ"
    )
    val SAURAMANA_MONTHS_EN = arrayOf(
        "Meṣa", "Vṛṣabha", "Mithuna", "Karkaṭaka", "Siṁha", "Kanyā",
        "Tulā", "Vṛścika", "Dhanus", "Makara", "Kumbha", "Mīna"
    )

    fun norm360(deg: Double): Double {
        var x = deg % 360.0
        if (x < 0.0) x += 360.0
        return x
    }

    fun norm180(deg: Double): Double {
        var x = norm360(deg)
        if (x > 180.0) x -= 360.0
        return x
    }

    fun sinDeg(deg: Double): Double = sin(deg * DEG2RAD)
    fun cosDeg(deg: Double): Double = cos(deg * DEG2RAD)
    fun asinDeg(v: Double): Double = asin(v.coerceIn(-1.0, 1.0)) * RAD2DEG
    fun acosDeg(v: Double): Double = acos(v.coerceIn(-1.0, 1.0)) * RAD2DEG
    fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * RAD2DEG
}
