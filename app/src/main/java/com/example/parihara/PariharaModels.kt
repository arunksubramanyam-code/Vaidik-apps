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
            if (value.equals("pdf", ignoreCase = true)) PDF else TEXT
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
    val pdfUrl: String = ""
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

    fun filterRepository(
        items: List<PariharaItem>,
        query: String,
        categoryFilter: String
    ): List<PariharaItem> {
        val q = query.trim().lowercase(Locale.ROOT)
        return items.filter { item ->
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
