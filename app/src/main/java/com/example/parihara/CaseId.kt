package com.example.parihara

import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

/**
 * 3-Part Readable Case Identifier & Date/Slug Helpers (exact mirror of web/case-id.js).
 * Format: {YAJAMANA}-{OPEN_YYYYMM}-V{NN}_{REV_YYYYMM}
 *   Initial visit (Dec 2026):    RAMESH-202612-V01_202612
 *   Amend (Mar 2027):            RAMESH-202612-V02_202703
 *   Same-month amend (Mar 2027): RAMESH-202612-V03_202703
 */
object CaseId {
    const val SLUG_MAX_LEN = 12
    const val FALLBACK_SLUG = "YAJAMANA"

    private val HONORIFICS = setOf(
        "sri", "shri", "smt", "mr", "mrs", "ms", "dr", "kum", "kumari",
        "chi", "pt", "pandit", "prof"
    )

    private val SPECIAL_ASCII_MAP = mapOf(
        'ā' to 'a', 'Ā' to 'A',
        'ī' to 'i', 'Ī' to 'I',
        'ū' to 'u', 'Ū' to 'U',
        'ē' to 'e', 'Ē' to 'E',
        'ō' to 'o', 'Ō' to 'O',
        'ś' to 's', 'Ś' to 'S',
        'ṣ' to 's', 'Ṣ' to 'S',
        'ṇ' to 'n', 'Ṇ' to 'N',
        'ṅ' to 'n', 'Ṅ' to 'N',
        'ñ' to 'n', 'Ñ' to 'N',
        'ṉ' to 'n', 'Ṉ' to 'N',
        'ṭ' to 't', 'Ṭ' to 'T',
        'ḍ' to 'd', 'Ḍ' to 'D',
        'ḷ' to 'l', 'Ḷ' to 'L',
        'ḻ' to 'l', 'Ḻ' to 'L',
        'ṟ' to 'r', 'Ṟ' to 'R',
        'ṛ' to 'r', 'Ṛ' to 'R',
        'ṝ' to 'r', 'Ṝ' to 'R',
        'ṁ' to 'm', 'Ṁ' to 'M',
        'ṃ' to 'm', 'Ṃ' to 'M',
        'ḥ' to 'h', 'Ḥ' to 'H'
    )

    private val ISO_DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val DMY_DATE_REGEX = Regex("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})$")
    private val COMBINING_MARKS_REGEX = Regex("[\\u0300-\\u036f]+")
    private val NON_ALNUM_REGEX = Regex("[^A-Z0-9]")

    fun foldDiacritics(input: String): String {
        if (input.isEmpty()) return ""
        val pre = input
            .replace(Regex("r\\u0325\\u0304?", RegexOption.IGNORE_CASE), "r")
            .replace(Regex("l\\u0325\\u0304?", RegexOption.IGNORE_CASE), "l")
        val sb = StringBuilder(pre.length)
        for (ch in pre) {
            sb.append(SPECIAL_ASCII_MAP[ch] ?: ch)
        }
        return Normalizer.normalize(sb.toString(), Normalizer.Form.NFD)
            .replace(COMBINING_MARKS_REGEX, "")
    }

    fun transliterateNameToAscii(rawName: String): String {
        val s = rawName.trim()
        if (s.isEmpty()) return ""
        val detected = ScriptConverter.detectSourceScript(s)
        val iso = if (detected != null) ScriptConverter.convertPariharaText(s, detected, "iso15919") else s
        return foldDiacritics(iso)
    }

    fun normalizeHonorifics(asciiText: String): List<String> {
        val tokens = asciiText
            .replace(Regex("[^A-Za-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        var start = 0
        while (start < tokens.size && tokens[start].lowercase(Locale.ROOT) in HONORIFICS) {
            start += 1
        }
        return tokens.subList(start, tokens.size)
    }

    fun buildYajamanaSlug(rawName: String): String {
        val ascii = transliterateNameToAscii(rawName)
        val words = normalizeHonorifics(ascii)
            .map { it.uppercase(Locale.ROOT).replace(NON_ALNUM_REGEX, "") }
            .filter { it.isNotEmpty() }
        if (words.isEmpty()) return FALLBACK_SLUG
        val first = words[0]
        val combined = if (words.size >= 2 && first.length <= 7 && words[1].isNotEmpty()) {
            first + words[1][0]
        } else {
            first
        }
        return combined.take(SLUG_MAX_LEN).ifEmpty { FALLBACK_SLUG }
    }

    fun sanitizePart1Override(raw: String): String =
        transliterateNameToAscii(raw)
            .uppercase(Locale.ROOT)
            .replace(NON_ALNUM_REGEX, "")
            .take(SLUG_MAX_LEN)

    fun applyCollisionSuffix(rawSlug: String, seq: Int): String {
        val base = sanitizePart1Override(rawSlug).ifEmpty { FALLBACK_SLUG }
        if (seq <= 1) return base
        val suffix = seq.toString()
        val maxBaseLen = (SLUG_MAX_LEN - suffix.length).coerceAtLeast(1)
        return base.take(maxBaseLen) + suffix
    }

    fun isValidIsoDate(iso: String): Boolean {
        val match = ISO_DATE_REGEX.matchEntire(iso.trim()) ?: return false
        val y = match.groupValues[1].toIntOrNull() ?: return false
        val m = match.groupValues[2].toIntOrNull() ?: return false
        val d = match.groupValues[3].toIntOrNull() ?: return false
        if (y !in 1900..2150 || m !in 1..12 || d !in 1..31) return false
        val cal = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(y, m - 1, d)
        }
        return runCatching {
            cal.get(Calendar.YEAR) == y && (cal.get(Calendar.MONTH) + 1) == m && cal.get(Calendar.DAY_OF_MONTH) == d
        }.getOrDefault(false)
    }

    fun parseDdMmYyyyToIso(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        if (isValidIsoDate(s)) return s
        val match = DMY_DATE_REGEX.matchEntire(s) ?: return ""
        val d = match.groupValues[1].toIntOrNull() ?: return ""
        val m = match.groupValues[2].toIntOrNull() ?: return ""
        val y = match.groupValues[3].toIntOrNull() ?: return ""
        val iso = String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
        return if (isValidIsoDate(iso)) iso else ""
    }

    fun isoToDdMmYyyy(iso: String): String {
        val match = ISO_DATE_REGEX.matchEntire(iso.trim()) ?: return iso.trim()
        return "${match.groupValues[3]}/${match.groupValues[2]}/${match.groupValues[1]}"
    }

    fun isoToYm(isoDate: String): String {
        val match = ISO_DATE_REGEX.matchEntire(isoDate.trim())
        if (match != null) return match.groupValues[1] + match.groupValues[2]
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%04d%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun formatVersionKey(version: Int, revYm: String): String {
        val v = version.coerceAtLeast(1)
        val ym = revYm.filter { it.isDigit() }.take(6).ifEmpty { isoToYm("") }
        return String.format(Locale.US, "V%02d_%s", v, ym)
    }

    fun formatBaseCaseKey(yajamanaSlug: String, openYm: String): String {
        val slug = sanitizePart1Override(yajamanaSlug).ifEmpty { FALLBACK_SLUG }
        val ym = openYm.filter { it.isDigit() }.take(6).ifEmpty { isoToYm("") }
        return "$slug-$ym"
    }

    fun formatDisplayId(yajamanaSlug: String, openYm: String, version: Int, revYm: String): String =
        "${formatBaseCaseKey(yajamanaSlug, openYm)}-${formatVersionKey(version, revYm)}"

    fun sanitizePhoneLast4(raw: String): String =
        raw.filter { it.isDigit() }.takeLast(4)
}
