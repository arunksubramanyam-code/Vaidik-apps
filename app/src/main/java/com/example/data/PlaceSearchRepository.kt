package com.example.data

import com.example.ephemeris.GeoLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.TimeZone
import kotlin.math.round

data class PlaceSearchResult(
    val displayName: String,
    val subtitle: String,
    val location: GeoLocation
)

/**
 * Live worldwide city/place geocoding using the zero-key Open-Meteo Geocoding API.
 * Resolves exact latitude, longitude, and IANA timezone offset (including DST rules).
 */
object PlaceSearchRepository {

    suspend fun searchPlaces(query: String): Result<List<PlaceSearchResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext Result.success(emptyList())
        }

        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Search service returned HTTP $code"))
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val resultsArray = json.optJSONArray("results")
                ?: return@withContext Result.success(emptyList())

            val parsed = mutableListOf<PlaceSearchResult>()
            val nowMillis = System.currentTimeMillis()
            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.getJSONObject(i)
                val name = item.optString("name").ifBlank { continue }
                val admin1 = item.optString("admin1")
                val country = item.optString("country")
                val lat = item.optDouble("latitude", Double.NaN)
                val lon = item.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN() || lat !in -66.0..66.0) continue

                val tzId = item.optString("timezone").ifBlank { "UTC" }
                val tz = TimeZone.getTimeZone(tzId)
                val rawOffsetHours = tz.getOffset(nowMillis) / 3600_000.0
                val roundedOffsetHours = round(rawOffsetHours * 2.0) / 2.0
                val tzLabel = abbreviateTz(tzId, roundedOffsetHours)

                val subtitleParts = listOfNotNull(
                    admin1.takeIf { it.isNotBlank() },
                    country.takeIf { it.isNotBlank() }
                )
                val subtitle = subtitleParts.joinToString(", ")

                parsed += PlaceSearchResult(
                    displayName = name,
                    subtitle = subtitle,
                    location = GeoLocation(
                        name = name,
                        latitude = lat,
                        longitude = lon,
                        tzOffsetHours = roundedOffsetHours,
                        tzLabel = tzLabel
                    )
                )
            }
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun abbreviateTz(tzId: String, offsetHours: Double): String {
        return when {
            tzId.equals("Asia/Kolkata", true) || tzId.equals("Asia/Calcutta", true) -> "IST"
            tzId.equals("Asia/Singapore", true) -> "SGT"
            tzId.equals("Asia/Dubai", true) -> "GST"
            tzId.equals("Europe/London", true) -> "GMT/BST"
            tzId.startsWith("America/New_York", true) -> "ET"
            tzId.startsWith("America/Chicago", true) -> "CT"
            tzId.startsWith("America/Denver", true) -> "MT"
            tzId.startsWith("America/Los_Angeles", true) -> "PT"
            offsetHours == 0.0 -> "UTC"
            else -> {
                val sign = if (offsetHours > 0) "+" else ""
                "UTC$sign${if (offsetHours % 1.0 == 0.0) offsetHours.toInt() else offsetHours}"
            }
        }
    }
}
