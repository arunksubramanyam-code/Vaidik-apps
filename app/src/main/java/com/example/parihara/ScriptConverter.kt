package com.example.parihara

import java.util.Locale

/**
 * Offline Indic Script Converter (Devanagari Pivot)
 * Telugu (U+0C00–U+0C7F) <-> Kannada (U+0C80–U+0CFF) <-> Devanagari (U+0900–U+097F) -> ISO 15919
 * Preserves dandas (।, ॥), digits, punctuation, and line breaks.
 * Skips prose lines (Japa:, Vidhi:, Note:) from Sanskrit normalization rules.
 */
object ScriptConverter {
    private val SCRIPT_ALIASES = mapOf(
        // Kannada
        "kn" to "kn", "ka" to "kn", "kannada" to "kn", "kn-in" to "kn", "ಕನ್ನಡ" to "kn",
        // Telugu
        "te" to "te", "telugu" to "te", "te-in" to "te", "తెలుగు" to "te",
        // Devanagari / Sanskrit / Hindi / Marathi
        "sa" to "sa_deva", "hi" to "sa_deva", "mr" to "sa_deva",
        "sa_deva" to "sa_deva", "sa-deva" to "sa_deva", "sa_dev" to "sa_deva",
        "sanskrit" to "sa_deva", "devanagari" to "sa_deva", "deva" to "sa_deva",
        "hindi" to "sa_deva", "marathi" to "sa_deva",
        "देवनागरी" to "sa_deva", "संस्कृत" to "sa_deva", "संस्कृतम्" to "sa_deva",
        "हिंदी" to "sa_deva", "हिन्दी" to "sa_deva",
        // English / ISO 15919
        "en" to "iso15919", "english" to "iso15919", "iso" to "iso15919",
        "iso15919" to "iso15919", "iso-15919" to "iso15919", "iast" to "iso15919", "latin" to "iso15919"
    )

    private val PROSE_LINE_REGEX = Regex("^\\s*(japa|vidhi|note|notes|phala|count|duration)\\s*:", RegexOption.IGNORE_CASE)

    private val DEVA_VOWELS_ISO = mapOf(
        0x0905 to "a", 0x0906 to "ā", 0x0907 to "i", 0x0908 to "ī",
        0x0909 to "u", 0x090A to "ū", 0x090B to "r̥", 0x090C to "l̥",
        0x090E to "e", 0x090F to "ē", 0x0910 to "ai",
        0x0912 to "o", 0x0913 to "ō", 0x0914 to "au",
        0x0960 to "r̥̄", 0x0961 to "l̥̄"
    )

    private val DEVA_MATRAS_ISO = mapOf(
        0x093E to "ā", 0x093F to "i", 0x0940 to "ī",
        0x0941 to "u", 0x0942 to "ū", 0x0943 to "r̥", 0x0944 to "r̥̄",
        0x0946 to "e", 0x0947 to "ē", 0x0948 to "ai",
        0x094A to "o", 0x094B to "ō", 0x094C to "au",
        0x0962 to "l̥", 0x0963 to "l̥̄"
    )

    private val DEVA_CONSONANTS_ISO = mapOf(
        0x0915 to "k", 0x0916 to "kh", 0x0917 to "g", 0x0918 to "gh", 0x0919 to "ṅ",
        0x091A to "c", 0x091B to "ch", 0x091C to "j", 0x091D to "jh", 0x091E to "ñ",
        0x091F to "ṭ", 0x0920 to "ṭh", 0x0921 to "ḍ", 0x0922 to "ḍh", 0x0923 to "ṇ",
        0x0924 to "t", 0x0925 to "th", 0x0926 to "d", 0x0927 to "dh", 0x0928 to "n",
        0x0929 to "ṉ", 0x092A to "p", 0x092B to "ph", 0x092C to "b", 0x092D to "bh",
        0x092E to "m", 0x092F to "y", 0x0930 to "r", 0x0931 to "ṟ", 0x0932 to "l",
        0x0933 to "ḷ", 0x0934 to "ḻ", 0x0935 to "v", 0x0936 to "ś", 0x0937 to "ṣ",
        0x0938 to "s", 0x0939 to "h"
    )

    fun normalizeScriptCode(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return ""
        return SCRIPT_ALIASES[cleaned.lowercase(Locale.ROOT)] ?: SCRIPT_ALIASES[cleaned].orEmpty()
    }

    fun scriptShortLabel(code: String?): String = when (normalizeScriptCode(code)) {
        "kn" -> "KN"
        "te" -> "TE"
        "sa_deva" -> "DEVA"
        "iso15919" -> "ISO"
        else -> code.orEmpty().uppercase(Locale.ROOT)
    }

    private fun isProseLine(line: String): Boolean = PROSE_LINE_REGEX.containsMatchIn(line)

    private fun countIndic(line: String): Triple<Int, Int, Int> {
        var te = 0
        var kn = 0
        var deva = 0
        for (ch in line) {
            val cp = ch.code
            when {
                cp in 0x0C00..0x0C7F -> te += 1
                cp in 0x0C80..0x0CFF -> kn += 1
                cp in 0x0900..0x097F && cp != 0x0964 && cp != 0x0965 -> deva += 1
            }
        }
        return Triple(te, kn, deva)
    }

    fun detectSourceScript(text: String?): String? {
        if (text.isNullOrEmpty()) return null
        var te = 0
        var kn = 0
        var deva = 0
        for (line in text.replace("\r\n", "\n").replace("\r", "\n").split('\n')) {
            if (line.isBlank() || isProseLine(line)) continue
            val (lte, lkn, ldeva) = countIndic(line)
            te += lte
            kn += lkn
            deva += ldeva
        }
        val best = maxOf(te, kn, deva)
        if (best == 0) return null
        return when (best) {
            te -> "te"
            kn -> "kn"
            else -> "sa_deva"
        }
    }

    private fun isTransferableOffset(off: Int): Boolean =
        off in 0x01..0x03 ||
            off in 0x05..0x14 ||
            off in 0x15..0x39 ||
            off == 0x3D ||
            off in 0x3E..0x4D ||
            off in 0x60..0x63 ||
            off in 0x66..0x6F

    private fun charToDevanagari(ch: Char, srcBase: Int): Char {
        val cp = ch.code
        if (cp == 0x0964 || cp == 0x0965) return ch
        if (srcBase == 0x0900) return ch
        if (srcBase == 0x0C80 && cp == 0x0CDE) return '\u0934'
        if (srcBase == 0x0C00 && cp == 0x0C58) return '\u091A'
        if (srcBase == 0x0C00 && cp == 0x0C59) return '\u091C'
        if (cp in srcBase..(srcBase + 0x7F)) {
            val off = cp - srcBase
            if (isTransferableOffset(off)) return (0x0900 + off).toChar()
        }
        return ch
    }

    private fun lineToDevanagari(line: String, fallbackScript: String): String {
        val (te, kn, deva) = countIndic(line)
        val script = if (te > 0 || kn > 0 || deva > 0) {
            when {
                te >= kn && te >= deva -> "te"
                kn >= te && kn >= deva -> "kn"
                else -> "sa_deva"
            }
        } else {
            fallbackScript
        }
        val srcBase = when (script) {
            "te" -> 0x0C00
            "kn" -> 0x0C80
            else -> 0x0900
        }
        val sb = StringBuilder(line.length)
        for (ch in line) {
            sb.append(charToDevanagari(ch, srcBase))
        }
        return sb.toString()
    }

    private fun devanagariToTargetBase(text: String, tgtBase: Int): String {
        if (tgtBase == 0x0900) return text
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val cp = ch.code
            when {
                cp == 0x0964 || cp == 0x0965 -> sb.append(ch)
                cp == 0x0950 -> sb.append(if (tgtBase == 0x0C00) "ఓం" else "ಓಂ")
                cp == 0x0934 -> sb.append(if (tgtBase == 0x0C80) '\u0CDE' else '\u0C33')
                cp == 0x0929 -> sb.append((tgtBase + 0x28).toChar())
                cp == 0x0931 -> sb.append((tgtBase + 0x30).toChar())
                cp in 0x0900..0x097F -> {
                    val off = cp - 0x0900
                    if (isTransferableOffset(off)) sb.append((tgtBase + off).toChar()) else sb.append(ch)
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isDevaLetter(cp: Int): Boolean =
        cp in 0x0904..0x0939 || cp in 0x093E..0x094D || cp in 0x0960..0x0963 || cp == 0x093D

    private fun homorganicNasal(cp: Int): Char? = when (cp) {
        in 0x0915..0x0918 -> '\u0919'
        in 0x091A..0x091D -> '\u091E'
        in 0x091F..0x0922 -> '\u0923'
        in 0x0924..0x0927 -> '\u0928'
        in 0x092A..0x092D -> '\u092E'
        else -> null
    }

    private fun normalizeSanskritDevaLine(line: String): String {
        val vowelFixed = line
            .replace('\u090E', '\u090F')
            .replace('\u0946', '\u0947')
            .replace('\u0912', '\u0913')
            .replace('\u094A', '\u094B')

        val withAvagraha = StringBuilder(vowelFixed.length)
        for (i in vowelFixed.indices) {
            val ch = vowelFixed[i]
            if (ch == '\'' || ch == '’' || ch == 'ʼ') {
                val prev = if (i > 0) vowelFixed[i - 1].code else 0
                val next = if (i + 1 < vowelFixed.length) vowelFixed[i + 1].code else 0
                if (isDevaLetter(prev) || isDevaLetter(next)) {
                    withAvagraha.append('\u093D')
                    continue
                }
            }
            withAvagraha.append(ch)
        }

        val s = withAvagraha.toString()
        val out = StringBuilder(s.length)
        for (i in s.indices) {
            val cp = s[i].code
            if (cp == 0x0902 && i + 1 < s.length) {
                val nasal = homorganicNasal(s[i + 1].code)
                if (nasal != null) {
                    out.append(nasal).append('\u094D')
                    continue
                }
            }
            out.append(s[i])
        }
        return out.toString()
    }

    private fun devanagariToIso15919(text: String): String {
        val out = StringBuilder(text.length * 2)
        var i = 0
        while (i < text.length) {
            val cp = text[i].code
            when {
                cp == 0x0964 || cp == 0x0965 -> out.append(text[i])
                cp == 0x0950 -> out.append("ōṁ")
                cp == 0x093D -> out.append('’')
                cp == 0x0901 -> out.append("m̐")
                cp == 0x0902 -> out.append('ṁ')
                cp == 0x0903 -> out.append('ḥ')
                cp in 0x0966..0x096F -> out.append((cp - 0x0966).toString())
                DEVA_VOWELS_ISO.containsKey(cp) -> out.append(DEVA_VOWELS_ISO[cp])
                DEVA_CONSONANTS_ISO.containsKey(cp) -> {
                    out.append(DEVA_CONSONANTS_ISO[cp])
                    val next = if (i + 1 < text.length) text[i + 1].code else 0
                    when {
                        next == 0x094D -> i += 1
                        DEVA_MATRAS_ISO.containsKey(next) -> {
                            out.append(DEVA_MATRAS_ISO[next])
                            i += 1
                        }
                        else -> out.append('a')
                    }
                }
                DEVA_MATRAS_ISO.containsKey(cp) -> out.append(DEVA_MATRAS_ISO[cp])
                cp == 0x094D -> Unit
                else -> out.append(text[i])
            }
            i += 1
        }
        return out.toString()
    }

    fun convertPariharaText(
        text: String?,
        sourceScript: String?,
        targetAppLang: String?
    ): String {
        val raw = text.orEmpty()
        if (raw.isEmpty()) return ""

        val target = normalizeScriptCode(targetAppLang).ifEmpty { "iso15919" }
        val normalizedMeta = normalizeScriptCode(sourceScript)
        val detected = detectSourceScript(raw)
        val effectiveSource = detected ?: normalizedMeta

        if (effectiveSource.isEmpty() || effectiveSource == target || effectiveSource == "iso15919") {
            return raw
        }

        val lines = raw.replace("\r\n", "\n").replace("\r", "\n").split('\n')
        return lines.joinToString("\n") { line ->
            if (line.isBlank()) return@joinToString line
            val (te, kn, devaCount) = countIndic(line)
            if (te == 0 && kn == 0 && devaCount == 0) return@joinToString line

            val devaRaw = lineToDevanagari(line, effectiveSource)
            val deva = if (isProseLine(line)) devaRaw else normalizeSanskritDevaLine(devaRaw)
            when (target) {
                "iso15919" -> devanagariToIso15919(deva)
                "sa_deva" -> deva
                "te" -> devanagariToTargetBase(deva, 0x0C00)
                else -> devanagariToTargetBase(deva, 0x0C80)
            }
        }
    }
}
