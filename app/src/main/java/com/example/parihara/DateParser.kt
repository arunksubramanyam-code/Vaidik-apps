package com.example.parihara

import java.time.LocalDate
import java.util.Locale

/**
 * Flexible local-calendar date parser for Date of Birth and Visit Date entries.
 * Never shifts through UTC instants — canonical storage strings are always formatted
 * manually as YYYY-MM-DD.
 */
object DateParser {
    private val MONTHS_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val MONTH_MAP = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val REGEX_ISO = Regex("^(\\d{4})[-/.:\\s]+(\\d{1,2})[-/.:\\s]+(\\d{1,2})$")
    private val REGEX_MONTH_NAME = Regex("^(\\d{1,2})[-/.:\\s]*([a-zA-Z]{3,9})[-/.:\\s]*(\\d{2}|\\d{4})$")
    private val REGEX_NUMERIC_SEP = Regex("^(\\d{1,2})[-/.:\\s]+(\\d{1,2})[-/.:\\s]+(\\d{2}|\\d{4})$")
    private val REGEX_COMPACT_8 = Regex("^(\\d{2})(\\d{2})(\\d{4})$")
    private val REGEX_COMPACT_6 = Regex("^(\\d{2})(\\d{2})(\\d{2})$")
    private val REGEX_ORDINAL_BOUNDARY = Regex("\\b(\\d{1,2})(?:st|nd|rd|th)\\b", RegexOption.IGNORE_CASE)
    private val REGEX_ORDINAL_ALPHA = Regex("\\b(\\d{1,2})(?:st|nd|rd|th)(?=[a-zA-Z])", RegexOption.IGNORE_CASE)

    const val INVALID_HINT = "Invalid date — try 25/Dec/1980, 25:dec:80, or 25dec80"

    data class ParsedDate(
        val valid: Boolean,
        val empty: Boolean = false,
        val year: Int = 0,
        val month: Int = 0,
        val day: Int = 0,
        val iso: String = "",
        val display: String = "",
        val slashDisplay: String = "",
        val error: String = ""
    )

    private fun pad2(n: Int): String = n.toString().padStart(2, '0')

    fun formatIsoManual(year: Int, month: Int, day: Int): String =
        "${year.toString().padStart(4, '0')}-${pad2(month)}-${pad2(day)}"

    fun resolveTwoDigitYear(yy: Int, referenceYear: Int = LocalDate.now().year): Int {
        val curYY = referenceYear % 100
        return if (yy <= curYY) 2000 + yy else 1900 + yy
    }

    fun isValidCalendarDate(year: Int, month: Int, day: Int): Boolean {
        if (month !in 1..12 || day !in 1..31) return false
        return runCatching { LocalDate.of(year, month, day) }.isSuccess
    }

    fun parseFlexibleDate(
        raw: String,
        rejectFuture: Boolean = true,
        minYear: Int = 1900,
        referenceDate: LocalDate = LocalDate.now()
    ): ParsedDate {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) {
            return ParsedDate(valid = false, empty = true)
        }

        val normalized = cleaned
            .replace(REGEX_ORDINAL_BOUNDARY, "$1")
            .replace(REGEX_ORDINAL_ALPHA, "$1")

        val refYear = referenceDate.year
        val refIso = formatIsoManual(refYear, referenceDate.monthValue, referenceDate.dayOfMonth)

        var year = 0
        var month = 0
        var day = 0
        var matched = false

        // 1. ISO: YYYY[-/.:\s]+MM[-/.:\s]+DD
        REGEX_ISO.matchEntire(normalized)?.let { m ->
            year = m.groupValues[1].toIntOrNull() ?: 0
            month = m.groupValues[2].toIntOrNull() ?: 0
            day = m.groupValues[3].toIntOrNull() ?: 0
            matched = true
        }

        // 2. Month-name with optional separators
        if (!matched) {
            REGEX_MONTH_NAME.matchEntire(normalized)?.let { m ->
                val mNum = MONTH_MAP[m.groupValues[2].lowercase(Locale.ROOT)]
                if (mNum != null) {
                    day = m.groupValues[1].toIntOrNull() ?: 0
                    month = mNum
                    val yRaw = m.groupValues[3]
                    val yInt = yRaw.toIntOrNull() ?: 0
                    year = if (yRaw.length == 2) resolveTwoDigitYear(yInt, refYear) else yInt
                    matched = true
                }
            }
        }

        // 3. Numeric with separators
        if (!matched) {
            REGEX_NUMERIC_SEP.matchEntire(normalized)?.let { m ->
                day = m.groupValues[1].toIntOrNull() ?: 0
                month = m.groupValues[2].toIntOrNull() ?: 0
                val yRaw = m.groupValues[3]
                val yInt = yRaw.toIntOrNull() ?: 0
                year = if (yRaw.length == 2) resolveTwoDigitYear(yInt, refYear) else yInt
                matched = true
            }
        }

        // 4. Compact numeric: DDMMYYYY or DDMMYY
        if (!matched) {
            REGEX_COMPACT_8.matchEntire(normalized)?.let { m ->
                day = m.groupValues[1].toIntOrNull() ?: 0
                month = m.groupValues[2].toIntOrNull() ?: 0
                year = m.groupValues[3].toIntOrNull() ?: 0
                matched = true
            } ?: REGEX_COMPACT_6.matchEntire(normalized)?.let { m ->
                day = m.groupValues[1].toIntOrNull() ?: 0
                month = m.groupValues[2].toIntOrNull() ?: 0
                val yInt = m.groupValues[3].toIntOrNull() ?: 0
                year = resolveTwoDigitYear(yInt, refYear)
                matched = true
            }
        }

        if (!matched || !isValidCalendarDate(year, month, day) || year < minYear) {
            return ParsedDate(valid = false, error = INVALID_HINT)
        }

        val iso = formatIsoManual(year, month, day)
        if (rejectFuture && iso > refIso) {
            return ParsedDate(valid = false, error = "Date cannot be in the future — check year")
        }

        val monShort = MONTHS_SHORT[month - 1]
        return ParsedDate(
            valid = true,
            year = year,
            month = month,
            day = day,
            iso = iso,
            display = "${pad2(day)} $monShort $year",
            slashDisplay = "${pad2(day)}/$monShort/$year"
        )
    }

    /** Formats canonical YYYY-MM-DD as "25/Dec/1980" for form prefill. */
    fun isoToDobDisplay(iso: String): String {
        val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(iso.trim()) ?: return ""
        val y = m.groupValues[1].toIntOrNull() ?: return ""
        val mo = m.groupValues[2].toIntOrNull() ?: return ""
        val d = m.groupValues[3].toIntOrNull() ?: return ""
        if (!isValidCalendarDate(y, mo, d)) return ""
        return "${pad2(d)}/${MONTHS_SHORT[mo - 1]}/$y"
    }

    /** Formats canonical YYYY-MM-DD as "25 Dec 1980" for compact confirmation text. */
    fun isoToDobReadable(iso: String): String {
        val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(iso.trim()) ?: return ""
        val y = m.groupValues[1].toIntOrNull() ?: return ""
        val mo = m.groupValues[2].toIntOrNull() ?: return ""
        val d = m.groupValues[3].toIntOrNull() ?: return ""
        if (!isValidCalendarDate(y, mo, d)) return ""
        return "${pad2(d)} ${MONTHS_SHORT[mo - 1]} $y"
    }
}
