package com.example.parihara

import java.net.InetAddress
import java.net.URI
import java.util.Locale
import java.util.UUID

object PariharaConstants {
    const val COLLECTION_PRACTITIONERS = "authorized_practitioners"
    const val COLLECTION_REPOSITORY = "parihara_repository"
    const val RESTRICTED_MESSAGE = "Practitioner access is restricted"

    val CATEGORIES = listOf(
        "Graha Shanti",
        "Dosha Nivarana",
        "Nakshatra",
        "Health",
        "Vivaha",
        "General"
    )

    val LANGUAGES = listOf(
        "en" to "English",
        "kn" to "ಕನ್ನಡ (Kannada)",
        "hi" to "हिन्दी (Hindi)",
        "te" to "తెలుగు (Telugu)",
        "ta" to "தமிழ் (Tamil)",
        "sa" to "संस्कृतम् (Sanskrit)"
    )

    fun allCategories(repository: List<PariharaItem>): List<String> {
        val set = LinkedHashSet<String>(CATEGORIES)
        repository.forEach { item ->
            val trimmed = item.category.trim()
            if (trimmed.isNotEmpty()) set.add(trimmed)
        }
        return set.toList()
    }

    fun languageShortLabel(code: String): String {
        val found = LANGUAGES.firstOrNull { it.first.equals(code, ignoreCase = true) }
        return found?.second?.substringBefore(' ') ?: code.uppercase(Locale.ROOT)
    }
}

enum class PariharaType(val wireValue: String, val label: String) {
    TEXT("text", "Text"),
    PDF("pdf", "PDF");

    companion object {
        fun fromWire(value: String?): PariharaType =
            if (value?.trim().equals("pdf", ignoreCase = true)) PDF else TEXT
    }
}

data class PariharaItem(
    val id: String = "",
    val title: String = "",
    val category: String = "Graha Shanti",
    val tags: List<String> = emptyList(),
    val language: String = "en",
    val type: PariharaType = PariharaType.TEXT,
    val textContent: String = "",
    val pdfUrl: String = "",
    val rawPdfKey: String = "",
    val source: String = "firestore",
    val fileSizeBytes: Long = 0L
)

data class PrescribedTextItem(
    val uid: String = UUID.randomUUID().toString(),
    val sourceId: String? = null,
    val title: String = "",
    val category: String = "General",
    val language: String = "en",
    val textContent: String = "",
    val sourceContent: String = "",
    val sourceScript: String = "",
    val customContent: String? = null,
    val repetitions: String = "",
    val durationDays: String = "",
    val notes: String = ""
) {
    val rawSourceContent: String
        get() = sourceContent.ifEmpty { textContent }

    val effectiveSourceScript: String
        get() = sourceScript.ifEmpty { language }

    fun resolvedText(targetAppLang: String): String =
        customContent ?: ScriptConverter.convertPariharaText(rawSourceContent, effectiveSourceScript, targetAppLang)

    fun conversionBadge(targetAppLang: String): String {
        if (customContent != null) return ""
        val detected = ScriptConverter.detectSourceScript(rawSourceContent)
        val src = detected ?: ScriptConverter.normalizeScriptCode(effectiveSourceScript)
        val tgt = ScriptConverter.normalizeScriptCode(targetAppLang).ifEmpty { "iso15919" }
        if (src.isEmpty() || src == "iso15919" || src == tgt) return ""
        return "${ScriptConverter.scriptShortLabel(src)} → ${ScriptConverter.scriptShortLabel(tgt)}"
    }
}

data class AttachedPdfItem(
    val uid: String = UUID.randomUUID().toString(),
    val sourceId: String? = null,
    val title: String = "",
    val category: String = "General",
    val language: String = "en",
    val pdfUrl: String = ""
)

object PariharaHelpers {
    fun parseTags(raw: String): List<String> {
        val seen = LinkedHashSet<String>()
        raw.split(",").forEach { part ->
            val trimmed = part.trim()
            if (trimmed.isNotEmpty()) seen.add(trimmed)
        }
        return seen.toList()
    }

    private val PDF_URL_EXT_REGEX = Regex("^https?://.+\\.pdf([?#].*)?$", RegexOption.IGNORE_CASE)
    private val R2_URL_REGEX = Regex("^https?://[^/]*\\.(?:r2\\.dev|r2\\.cloudflarestorage\\.com)/.+", RegexOption.IGNORE_CASE)
    private val HTTP_URL_REGEX = Regex("^https?://", RegexOption.IGNORE_CASE)
    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
    private val PDF_WORD_REGEX = Regex("\\bpdf\\b", RegexOption.IGNORE_CASE)

    private val PDF_TYPE_SET = setOf(
        "pdf",
        "pdf link",
        "pdf link (r2)",
        "pdf link (cloudflare r2)",
        "pdf_link",
        "r2",
        "r2 pdf",
        "r2_pdf",
        "cloudflare r2",
        "document",
        "application/pdf"
    )

    private val PDF_FIELD_ALIASES = listOf(
        "pdfUrl", "pdf_url", "fileUrl", "file_url", "url",
        "pdfLink", "pdf_link", "link", "href",
        "r2Url", "r2_url", "downloadUrl", "download_url",
        "storageUrl", "storage_url",
        "r2Key", "r2_key", "objectKey", "object_key",
        "storagePath", "storage_path", "filePath", "file_path",
        "fileName", "filename", "key", "path",
        "content", "text_content"
    )

    fun isPdfTypeValue(rawType: String?): Boolean {
        val s = rawType?.trim()?.lowercase(Locale.ROOT)?.replace(Regex("\\s+"), " ").orEmpty()
        if (s.isEmpty()) return false
        return s in PDF_TYPE_SET || PDF_WORD_REGEX.containsMatchIn(s)
    }

    fun isPdfUrlLike(raw: String?): Boolean {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return false
        return PDF_URL_EXT_REGEX.matches(s) || R2_URL_REGEX.matches(s)
    }

    fun isBarePdfKey(raw: String?): Boolean {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty() || s.any(Char::isWhitespace)) return false
        if (SCHEME_REGEX.containsMatchIn(s)) return false
        if (s.contains("..") || s.contains("\\")) return false
        return Regex("\\.pdf([?#].*)?$", RegexOption.IGNORE_CASE).containsMatchIn(s)
    }

    fun joinR2Key(baseUrl: String, rawKey: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cleanKey = rawKey.trim().trimStart('/')
        if (cleanBase.isEmpty() || cleanKey.isEmpty() || !isSafePdfUrl(cleanBase)) return ""
        if (cleanKey.contains("..") || cleanKey.contains("\\")) return ""
        return "$cleanBase/$cleanKey"
    }

    fun resolveR2BaseUrl(explicitBase: String, urls: List<String>): String {
        val candidate = explicitBase.trim().trimEnd('/')
        if (candidate.isNotEmpty() && isSafePdfUrl(candidate)) return candidate
        for (u in urls) {
            val s = u.trim()
            if (R2_URL_REGEX.matches(s) && isSafePdfUrl(s)) {
                val uri = runCatching { URI(s) }.getOrNull() ?: continue
                if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                    return "${uri.scheme}://${uri.host}"
                }
            }
        }
        return ""
    }

    fun getRawPdfKeyFromMap(data: Map<String, Any?>): String {
        for (k in PDF_FIELD_ALIASES) {
            val s = (data[k] as? String)?.trim().orEmpty()
            if (s.isNotEmpty() && isBarePdfKey(s)) return s
        }
        return ""
    }

    fun isPdfRemedyFromMap(data: Map<String, Any?>): Boolean {
        if (isPdfTypeValue(data["type"] as? String)) return true
        if (data["isPdf"] == true) return true
        val mime = ((data["mimeType"] ?: data["contentType"]) as? String)?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (mime == "application/pdf") return true
        if (isPdfUrlLike(getPdfUrlFromMap(data, ""))) return true
        if (getRawPdfKeyFromMap(data).isNotEmpty()) return true
        return false
    }

    fun getPdfUrlFromMap(data: Map<String, Any?>, r2BaseUrl: String = ""): String {
        val mime = ((data["mimeType"] ?: data["contentType"]) as? String)?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val typeIsPdf = isPdfTypeValue(data["type"] as? String) || data["isPdf"] == true || mime == "application/pdf"
        for (k in PDF_FIELD_ALIASES) {
            val s = (data[k] as? String)?.trim().orEmpty()
            if (s.isEmpty()) continue
            if (isPdfUrlLike(s) || (typeIsPdf && HTTP_URL_REGEX.containsMatchIn(s))) {
                return s
            }
        }
        val bareKey = getRawPdfKeyFromMap(data)
        if (bareKey.isNotEmpty() && r2BaseUrl.isNotBlank()) {
            return joinR2Key(r2BaseUrl, bareKey)
        }
        return ""
    }

    fun getPdfUrlFromFields(
        type: String?,
        pdfUrl: String? = null,
        pdfUrlCamel: String? = null,
        fileUrl: String? = null,
        url: String? = null,
        content: String? = null,
        textContent: String? = null,
        r2BaseUrl: String = ""
    ): String {
        val typeIsPdf = isPdfTypeValue(type)
        val candidates = listOf(pdfUrlCamel, fileUrl, url, pdfUrl, content, textContent)
        for (c in candidates) {
            val s = c?.trim().orEmpty()
            if (s.isEmpty()) continue
            if (isPdfUrlLike(s) || (typeIsPdf && HTTP_URL_REGEX.containsMatchIn(s))) {
                return s
            }
        }
        if (r2BaseUrl.isNotBlank()) {
            for (c in candidates) {
                val s = c?.trim().orEmpty()
                if (s.isNotEmpty() && isBarePdfKey(s)) {
                    return joinR2Key(r2BaseUrl, s)
                }
            }
        }
        return ""
    }

    fun isPdfRemedyFromFields(
        type: String?,
        pdfUrl: String? = null,
        pdfUrlCamel: String? = null,
        fileUrl: String? = null,
        url: String? = null,
        content: String? = null,
        textContent: String? = null
    ): Boolean {
        if (isPdfTypeValue(type)) return true
        val resolved = getPdfUrlFromFields(type, pdfUrl, pdfUrlCamel, fileUrl, url, content, textContent)
        if (isPdfUrlLike(resolved)) return true
        return listOf(pdfUrlCamel, fileUrl, url, pdfUrl, content, textContent).any { isBarePdfKey(it) }
    }

    fun isPdfRemedy(item: PariharaItem): Boolean =
        item.type == PariharaType.PDF ||
            isPdfUrlLike(item.pdfUrl) ||
            isPdfUrlLike(item.textContent) ||
            isBarePdfKey(item.rawPdfKey)

    fun getPdfUrl(item: PariharaItem, r2BaseUrl: String = ""): String {
        val direct = getPdfUrlFromFields(
            type = item.type.wireValue,
            pdfUrl = item.pdfUrl,
            textContent = item.textContent,
            r2BaseUrl = r2BaseUrl
        )
        if (direct.isNotEmpty()) return direct
        return if (item.rawPdfKey.isNotBlank() && r2BaseUrl.isNotBlank()) {
            joinR2Key(r2BaseUrl, item.rawPdfKey)
        } else ""
    }

    data class RemedyTypeCounts(val all: Int, val text: Int, val pdf: Int)

    fun countRemedyTypes(items: List<PariharaItem>): RemedyTypeCounts {
        val pdfCount = items.count { isPdfRemedy(it) }
        return RemedyTypeCounts(all = items.size, text = items.size - pdfCount, pdf = pdfCount)
    }

    fun filterRepository(
        items: List<PariharaItem>,
        query: String,
        categoryFilter: String,
        typeFilter: String = "ALL"
    ): List<PariharaItem> {
        val q = query.trim().lowercase(Locale.ROOT)
        val tf = typeFilter.trim().lowercase(Locale.ROOT)
        return items.filter { item ->
            val itemIsPdf = isPdfRemedy(item)
            if (tf == "pdf" && !itemIsPdf) return@filter false
            if (tf == "text" && itemIsPdf) return@filter false
            if (categoryFilter != "ALL" && item.category != categoryFilter) return@filter false
            if (q.isEmpty()) return@filter true
            item.title.lowercase(Locale.ROOT).contains(q) ||
                item.category.lowercase(Locale.ROOT).contains(q) ||
                item.language.lowercase(Locale.ROOT).contains(q) ||
                item.tags.any { it.lowercase(Locale.ROOT).contains(q) }
        }
    }

    fun sanitizeFilename(rawName: String): String {
        val cleaned = rawName.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]+"), " ")
            .replace(Regex("\\s+"), "_")
            .trim('_')
            .take(60)
        return if (cleaned.isNotEmpty()) "Parihara_${cleaned}.pdf" else "Parihara_Prescription.pdf"
    }

    /**
     * Allow only public HTTPS URLs without embedded credentials, blocking
     * loopback, link-local, private, and multicast addresses.
     */
    fun isSafePdfUrl(raw: String): Boolean {
        val s = raw.trim()
        if (s.isEmpty()) return false
        val uri = runCatching { URI(s) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (host.isEmpty()) return false
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return false

        // Reject IPv4 / IPv6 literals pointing to private, loopback, or link-local ranges
        val unbracketed = host.removePrefix("[").removeSuffix("]")
        val ipv4Match = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(unbracketed)
        if (ipv4Match != null) {
            val a = ipv4Match.groupValues[1].toIntOrNull() ?: return false
            val b = ipv4Match.groupValues[2].toIntOrNull() ?: return false
            if (a == 0 || a == 10 || a == 127) return false
            if (a == 169 && b == 254) return false
            if (a == 172 && b in 16..31) return false
            if (a == 192 && b == 168) return false
            if (a >= 224) return false
            return true
        }
        if (unbracketed.contains(":")) {
            if (unbracketed == "::1" ||
                unbracketed.startsWith("fc") ||
                unbracketed.startsWith("fd") ||
                unbracketed.startsWith("fe80") ||
                unbracketed.startsWith("::ffff:127.") ||
                unbracketed.startsWith("::ffff:10.") ||
                unbracketed.startsWith("::ffff:192.168.") ||
                unbracketed.startsWith("::ffff:169.254.")
            ) return false
            val addr = runCatching { InetAddress.getByName(unbracketed) }.getOrNull()
            if (addr != null && (addr.isLoopbackAddress || addr.isAnyLocalAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isMulticastAddress)) {
                return false
            }
        }
        return true
    }
}
