package com.example.parihara

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Fetches live PDF listings from a read-only Cloudflare Worker bound to an R2 bucket.
 * Keeps Text Remedies (Firestore) and PDFs (Cloudflare R2) cleanly separated.
 * Zero secrets or R2 API keys are stored in the client app.
 */
object R2PdfLibraryClient {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    fun normalizeWorkerBaseUrl(raw: String): String {
        var cleaned = raw.trim().trimEnd('/')
        if (cleaned.endsWith("/pdfs", ignoreCase = true)) {
            cleaned = cleaned.dropLast(5).trimEnd('/')
        }
        return cleaned
    }

    suspend fun fetchPdfList(rawWorkerUrl: String): Result<List<PariharaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeWorkerBaseUrl(rawWorkerUrl)
            require(PariharaHelpers.isSafePdfUrl(baseUrl)) {
                "R2 Worker URL must be a valid public https:// URL (e.g. https://arunodaya-r2-pdf-library.workers.dev)."
            }
            val listUrl = URL("$baseUrl/pdfs")
            val conn = (listUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.use {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText()
                }.orEmpty()
                if (code !in 200..299) {
                    val detail = extractErrorMessage(body).ifBlank { conn.responseMessage.orEmpty() }
                    throw IllegalStateException("HTTP $code${if (detail.isNotBlank()) ": $detail" else ""}")
                }
                parsePdfListJson(body, baseUrl)
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun extractErrorMessage(body: String): String = runCatching {
        JSONObject(body).optString("error").trim()
    }.getOrDefault("")

    fun parsePdfListJson(rawJson: String, workerBaseUrl: String): List<PariharaItem> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val array: JSONArray
        val fallbackBase: String
        if (trimmed.startsWith("[")) {
            array = JSONArray(trimmed)
            fallbackBase = "$workerBaseUrl/files"
        } else {
            val root = JSONObject(trimmed)
            if (root.has("ok") && !root.optBoolean("ok", true)) {
                throw IllegalStateException(root.optString("error").ifBlank { "Worker returned ok=false" })
            }
            array = root.optJSONArray("items")
                ?: root.optJSONArray("pdfs")
                ?: root.optJSONArray("files")
                ?: JSONArray()
            fallbackBase = root.optString("baseUrl").trim().trimEnd('/').ifBlank { "$workerBaseUrl/files" }
        }

        val out = mutableListOf<PariharaItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val key = obj.optString("key").trim().ifBlank { obj.optString("name").trim() }
            val explicitUrl = listOf("url", "pdfUrl", "pdf_url", "downloadUrl")
                .firstNotNullOfOrNull { k -> obj.optString(k).trim().takeIf(String::isNotEmpty) }
                .orEmpty()
            val resolvedUrl = when {
                explicitUrl.isNotBlank() -> explicitUrl
                key.isNotBlank() && PariharaHelpers.isBarePdfKey(key) ->
                    PariharaHelpers.joinR2Key(fallbackBase, key)
                else -> ""
            }
            if (resolvedUrl.isBlank() && key.isBlank()) continue
            val title = obj.optString("title").trim().ifBlank {
                humanizeTitle(key.ifBlank { resolvedUrl })
            }
            val category = obj.optString("category").trim().ifBlank {
                inferCategory(key)
            }
            val language = obj.optString("language").trim().ifBlank { "en" }
            val tags = mutableListOf<String>()
            val tagsArr = obj.optJSONArray("tags")
            if (tagsArr != null) {
                for (j in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(j).trim().lowercase(Locale.ROOT)
                    if (t.isNotEmpty() && t !in tags) tags.add(t)
                }
            }
            val stableId = "r2:${key.ifBlank { resolvedUrl }}"
            out.add(
                PariharaItem(
                    id = stableId,
                    title = title,
                    category = category,
                    tags = tags,
                    language = language,
                    type = PariharaType.PDF,
                    textContent = "",
                    pdfUrl = resolvedUrl,
                    rawPdfKey = key,
                    source = "r2",
                    fileSizeBytes = obj.optLong("size", 0L)
                )
            )
        }
        return out.sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    private fun humanizeTitle(key: String): String {
        val file = key.substringAfterLast('/').substringBefore('?').substringBefore('#')
        return file.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[_-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Untitled PDF" }
    }

    private fun inferCategory(key: String): String {
        val parts = key.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return "General"
        return parts.first()
            .replace(Regex("[_-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "General" }
    }
}
