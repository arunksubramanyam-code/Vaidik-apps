package com.example.parihara

import java.util.Locale

data class CsvParseResult(
    val fields: List<String>,
    val rows: List<Map<String, String>>,
    val parseErrors: List<String>
)

data class CsvPreviewRow(
    val rowNumber: Int,
    val id: String,
    val idDerived: Boolean,
    val title: String,
    val rawCategory: String,
    val category: String,
    val isCustomCategory: Boolean,
    val language: String,
    val rawLanguage: String,
    val type: PariharaType,
    val tags: List<String>,
    val content: String,
    val snippet: String,
    val errors: List<String>,
    val warnings: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty()
}

data class CsvPreviewSummary(
    val total: Int,
    val valid: Int,
    val errors: Int,
    val warnings: Int
)

data class CsvPreviewData(
    val rows: List<CsvPreviewRow>,
    val summary: CsvPreviewSummary,
    val unmappedCategories: List<String>
)

object PariharaCsv {
    const val BATCH_LIMIT = 400
    const val KEEP_CATEGORY_TOKEN = "__KEEP__"
    val EXPECTED_HEADERS = listOf("id", "title", "category", "language", "type", "tags", "content")

    private val LANGUAGE_ALIASES = mapOf(
        "en" to "en", "english" to "en", "eng" to "en",
        "kn" to "kn", "kannada" to "kn", "kan" to "kn", "ಕನ್ನಡ" to "kn",
        "hi" to "hi", "hindi" to "hi", "hin" to "hi", "हिन्दी" to "hi", "हिंदी" to "hi",
        "te" to "te", "telugu" to "te", "tel" to "te", "తెలుగు" to "te",
        "ta" to "ta", "tamil" to "ta", "tam" to "ta", "தமிழ்" to "ta",
        "sa" to "sa", "sa_deva" to "sa", "sa-deva" to "sa", "sa_dev" to "sa",
        "sanskrit" to "sa", "devanagari" to "sa", "deva" to "sa", "san" to "sa",
        "देवनागरी" to "sa", "संस्कृत" to "sa", "संस्कृतम्" to "sa"
    )

    private val PROSE_LINE_REGEX = Regex("^\\s*(japa|vidhi|note|notes|phala|count|duration)\\s*:", RegexOption.IGNORE_CASE)

    fun normalizeHeader(header: String): String =
        header.removePrefix("\uFEFF").trim().lowercase(Locale.ROOT)

    /**
     * Pure-Kotlin RFC-4180 CSV parser preserving internal newlines inside quoted cells,
     * handling escaped double-quotes (""), CRLF/CR/LF, UTF-8 BOM, and skipping empty rows.
     */
    fun parseCsv(rawText: String): CsvParseResult {
        val text = rawText.removePrefix("\uFEFF")
        val records = mutableListOf<List<String>>()
        val parseErrors = mutableListOf<String>()

        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length
        var lineNumber = 1

        while (i < len) {
            val ch = text[i]
            if (inQuotes) {
                when (ch) {
                    '"' -> {
                        if (i + 1 < len && text[i + 1] == '"') {
                            field.append('"')
                            i += 1
                        } else {
                            inQuotes = false
                        }
                    }
                    '\r' -> {
                        field.append('\n')
                        if (i + 1 < len && text[i + 1] == '\n') i += 1
                        lineNumber += 1
                    }
                    '\n' -> {
                        field.append('\n')
                        lineNumber += 1
                    }
                    else -> field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> {
                        if (field.isEmpty()) {
                            inQuotes = true
                        } else {
                            field.append(ch)
                        }
                    }
                    ',' -> {
                        row.add(field.toString())
                        field.setLength(0)
                    }
                    '\r', '\n' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        if (row.any { it.isNotBlank() }) {
                            records.add(row)
                        }
                        row = mutableListOf()
                        if (ch == '\r' && i + 1 < len && text[i + 1] == '\n') i += 1
                        lineNumber += 1
                    }
                    else -> field.append(ch)
                }
            }
            i += 1
        }

        if (inQuotes) {
            parseErrors.add("Line $lineNumber: Unclosed quoted field at end of file.")
        }

        row.add(field.toString())
        if (row.any { it.isNotBlank() }) {
            records.add(row)
        }

        if (records.isEmpty()) {
            return CsvParseResult(emptyList(), emptyList(), parseErrors)
        }

        val fields = records.first().map { normalizeHeader(it) }
        val dataRows = records.drop(1).mapIndexedNotNull { idx, cols ->
            if (cols.all { it.isBlank() }) return@mapIndexedNotNull null
            if (cols.size != fields.size && parseErrors.size < 5) {
                parseErrors.add("Row ${idx + 2}: Expected ${fields.size} columns, found ${cols.size}.")
            }
            val map = LinkedHashMap<String, String>()
            fields.forEachIndexed { colIdx, key ->
                if (key.isNotEmpty()) {
                    map[key] = cols.getOrNull(colIdx).orEmpty()
                }
            }
            map
        }

        return CsvParseResult(fields, dataRows, parseErrors)
    }

    fun normalizeLanguage(raw: String): Pair<String, Boolean> {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return "en" to false
        val mapped = LANGUAGE_ALIASES[cleaned.lowercase(Locale.ROOT)] ?: LANGUAGE_ALIASES[cleaned]
        return if (mapped != null) mapped to true else "en" to false
    }

    fun normalizeType(raw: String): Pair<PariharaType?, String> {
        val cleaned = raw.trim().lowercase(Locale.ROOT)
        return when (cleaned) {
            "", "text", "text remedy" -> PariharaType.TEXT to ""
            "pdf", "pdf link", "pdf link (r2)", "pdf link (cloudflare r2)", "r2" -> PariharaType.PDF to ""
            else -> null to "Unknown type \"$raw\" (expected \"text\" or \"pdf\")."
        }
    }

    fun parseCsvTags(raw: String): List<String> {
        val seen = LinkedHashSet<String>()
        raw.split(",").forEach { part ->
            val cleaned = part.trim().lowercase(Locale.ROOT)
            if (cleaned.isNotEmpty()) seen.add(cleaned)
        }
        return seen.toList()
    }

    private fun fnv1aHex(str: String): String {
        var h = 0x811c9dc5.toInt()
        for (ch in str) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return String.format(Locale.US, "%08x", h)
    }

    fun slugifyTitle(title: String): String {
        val raw = title.trim()
        val ascii = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_-]+"), "-")
            .replace(Regex("-+"), "-")
            .trim('-', '_')
            .take(80)
        return if (ascii.isNotEmpty() && ascii != "." && ascii != "..") ascii else "remedy-${fnv1aHex(raw)}"
    }

    data class IdValidationResult(
        val id: String,
        val error: String,
        val derived: Boolean,
        val sanitized: Boolean
    )

    fun validateOrSanitizeId(rawId: String, title: String): IdValidationResult {
        val trimmed = rawId.trim()
        if (trimmed.isEmpty()) {
            return IdValidationResult(
                id = slugifyTitle(title),
                error = "",
                derived = true,
                sanitized = false
            )
        }
        if (trimmed == "." || trimmed == ".." || trimmed.contains('/') || trimmed.contains('\\')) {
            return IdValidationResult(
                id = "",
                error = "Invalid id \"$trimmed\" (cannot contain \"/\", \"\\\", or be \".\" / \"..\").",
                derived = false,
                sanitized = false
            )
        }
        val slug = trimmed.lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), "-")
            .replace(Regex("[^a-z0-9_-]+"), "-")
            .replace(Regex("-+"), "-")
            .trim('-', '_')
            .take(120)
        if (slug.isEmpty() || slug == "." || slug == "..") {
            return IdValidationResult(
                id = "",
                error = "Invalid id \"$trimmed\" (must contain at least one letter or digit).",
                derived = false,
                sanitized = false
            )
        }
        return IdValidationResult(
            id = slug,
            error = "",
            derived = false,
            sanitized = slug != trimmed
        )
    }

    fun detectScriptWarnings(content: String, langCode: String): List<String> {
        val warnings = mutableListOf<String>()
        val shlokaLines = content
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split('\n')
            .filter { it.isNotBlank() && !PROSE_LINE_REGEX.containsMatchIn(it) }
        val text = shlokaLines.joinToString("\n")
        if (text.isEmpty()) return warnings

        var deva = 0
        var kn = 0
        var te = 0
        var ta = 0
        var ascii = 0
        var vedicSwaras = 0

        for (ch in text) {
            val cp = ch.code
            when {
                cp in 0x0900..0x097F -> deva += 1
                cp in 0x0C80..0x0CFF -> kn += 1
                cp in 0x0C00..0x0C7F -> te += 1
                cp in 0x0B80..0x0BFF -> ta += 1
                cp in 0x1CD0..0x1CFF || cp in 0xA8E0..0xA8FF -> vedicSwaras += 1
                cp in 0x41..0x5A || cp in 0x61..0x7A -> ascii += 1
            }
        }

        if (vedicSwaras > 0 && langCode != "sa" && langCode != "hi") {
            warnings.add("Contains Vedic swara marks (U+1CD0–1CFF / A8E0–A8FF) under a non-Devanagari language.")
        }

        val totalAlpha = deva + kn + te + ta + ascii
        if (totalAlpha == 0) return warnings

        val expected = when (langCode) {
            "kn" -> "kn"
            "te" -> "te"
            "sa", "hi" -> "deva"
            "ta" -> "ta"
            else -> return warnings
        }

        val counts = mapOf("deva" to deva, "kn" to kn, "te" to te, "ta" to ta, "ascii" to ascii)
        val labels = mapOf("deva" to "Devanagari", "kn" to "Kannada", "te" to "Telugu", "ta" to "Tamil", "ascii" to "ASCII/Latin")
        val targetCount = counts[expected] ?: 0
        val dominant = counts.maxByOrNull { it.value } ?: return warnings

        if (ascii.toDouble() / totalAlpha > 0.65 && targetCount < 5) {
            warnings.add("Mostly ASCII text under \"$langCode\" (possible Baraha ANSI encoding).")
        } else if (dominant.key != expected && dominant.value >= 6 && dominant.value > targetCount * 2) {
            warnings.add("Script mismatch: language \"$langCode\" expects ${labels[expected]}, detected mostly ${labels[dominant.key]}.")
        }

        return warnings
    }

    fun validateAndBuildPreview(
        parsedRows: List<Map<String, String>>,
        knownCategories: List<String>
    ): CsvPreviewData {
        val knownLower = knownCategories.associateBy { it.lowercase(Locale.ROOT) }
        val unmappedSet = LinkedHashSet<String>()
        val seenIds = mutableMapOf<String, Int>()
        val rows = mutableListOf<CsvPreviewRow>()

        var validCount = 0
        var errorCount = 0
        var warningRowsCount = 0

        parsedRows.forEachIndexed { idx, raw ->
            val rowNumber = idx + 2
            val errors = mutableListOf<String>()
            val warnings = mutableListOf<String>()

            val title = raw["title"].orEmpty().trim()
            val rawCategory = raw["category"].orEmpty().trim()
            val matchedKnown = if (rawCategory.isNotEmpty()) knownLower[rawCategory.lowercase(Locale.ROOT)] else null
            val category = matchedKnown ?: rawCategory.ifEmpty { "General" }
            val isCustomCategory = rawCategory.isNotEmpty() && matchedKnown == null
            if (isCustomCategory) unmappedSet.add(rawCategory)

            val rawLanguage = raw["language"].orEmpty().trim()
            val (langCode, recognizedLang) = normalizeLanguage(rawLanguage)
            if (!recognizedLang && rawLanguage.isNotEmpty()) {
                warnings.add("Unrecognized language \"$rawLanguage\"; mapped to \"en\".")
            }

            val (parsedType, typeError) = normalizeType(raw["type"].orEmpty())
            if (typeError.isNotEmpty()) errors.add(typeError)
            val type = parsedType ?: PariharaType.TEXT

            val tags = parseCsvTags(raw["tags"].orEmpty())
            val content = raw["content"].orEmpty()
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .trim()

            if (title.isEmpty()) errors.add("Missing title.")
            if (content.isEmpty()) {
                errors.add(if (type == PariharaType.PDF) "Missing PDF URL in content column." else "Missing remedy text in content column.")
            }

            if (type == PariharaType.PDF && content.isNotEmpty()) {
                val lower = content.lowercase(Locale.ROOT)
                when {
                    !lower.startsWith("https://") && !lower.startsWith("http://") -> {
                        errors.add("PDF content must start with https:// or http://.")
                    }
                    lower.startsWith("http://") -> {
                        warnings.add("Uses http:// instead of https:// (PDF preview/merge requires public https:// URLs).")
                    }
                    !PariharaHelpers.isSafePdfUrl(content) -> {
                        errors.add("PDF URL is invalid or points to a private/local address.")
                    }
                }
            }

            val idRes = validateOrSanitizeId(raw["id"].orEmpty(), title)
            if (idRes.error.isNotEmpty()) {
                errors.add(idRes.error)
            } else if (idRes.sanitized) {
                warnings.add("ID sanitized to \"${idRes.id}\".")
            }

            if (idRes.id.isNotEmpty()) {
                val prev = seenIds[idRes.id]
                if (prev != null) {
                    warnings.add("Duplicate ID \"${idRes.id}\" (also in row $prev); later row will overwrite.")
                } else {
                    seenIds[idRes.id] = rowNumber
                }
            }

            if (type == PariharaType.TEXT && content.isNotEmpty()) {
                warnings.addAll(detectScriptWarnings(content, langCode))
            }

            if (errors.isEmpty()) validCount += 1 else errorCount += 1
            if (warnings.isNotEmpty()) warningRowsCount += 1

            val singleLine = content.replace(Regex("\\s+"), " ").trim()
            val snippet = if (singleLine.length > 90) singleLine.take(90) + "…" else singleLine

            rows.add(
                CsvPreviewRow(
                    rowNumber = rowNumber,
                    id = idRes.id,
                    idDerived = idRes.derived,
                    title = title,
                    rawCategory = rawCategory,
                    category = category,
                    isCustomCategory = isCustomCategory,
                    language = langCode,
                    rawLanguage = rawLanguage,
                    type = type,
                    tags = tags,
                    content = content,
                    snippet = snippet,
                    errors = errors,
                    warnings = warnings
                )
            )
        }

        return CsvPreviewData(
            rows = rows,
            summary = CsvPreviewSummary(
                total = rows.size,
                valid = validCount,
                errors = errorCount,
                warnings = warningRowsCount
            ),
            unmappedCategories = unmappedSet.toList()
        )
    }

    fun resolveFinalCategory(row: CsvPreviewRow, categoryMap: Map<String, String>): String {
        if (row.rawCategory.isEmpty()) return "General"
        if (!row.isCustomCategory) return row.category
        val choice = categoryMap[row.rawCategory]
        return if (choice.isNullOrBlank() || choice == KEEP_CATEGORY_TOKEN) row.rawCategory else choice
    }

    private fun csvEscape(value: String): String =
        if (value.any { it == '"' || it == ',' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    fun generateTemplateCsv(): String {
        val header = EXPECTED_HEADERS.joinToString(",")
        val sampleRow = listOf(
            "surya-namaskara-te",
            "శ్రీ సూర్య అష్టోత్తర నామావళి (నమూనా)",
            "Graha Shanti",
            "te",
            "text",
            "surya, sunday, health, graha shanti",
            "ఓం సూర్యాయ నమః\nఓం ఆదిత్యాయ నమః\nJapa: 108 times every Sunday morning\nVidhi: Offer Arghya facing East after sunrise."
        ).joinToString(",") { csvEscape(it) }
        return "\uFEFF$header\n$sampleRow\n"
    }
}
