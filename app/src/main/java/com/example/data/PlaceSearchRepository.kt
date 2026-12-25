package com.example.data

import com.example.ephemeris.GeoLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.TimeZone
import kotlin.math.round

data class PlaceSearchResult(
    val displayName: String,
    val subtitle: String,
    val location: GeoLocation,
    val ianaTz: String = ""
)

/**
 * Unrestricted worldwide city, town, and village geocoding using OpenStreetMap Nominatim,
 * backed by a rich instant-suggestion list of major Indian cities & global hubs.
 */
object PlaceSearchRepository {

    val MAJOR_INDIAN_CITIES: List<PlaceSearchResult> = listOf(
        city("Bengaluru", "Karnataka", "India", 12.9716, 77.5946, 5.5, "IST", "Asia/Kolkata"),
        city("Mysuru", "Karnataka", "India", 12.2958, 76.6394, 5.5, "IST", "Asia/Kolkata"),
        city("Mangaluru", "Karnataka", "India", 12.9141, 74.8560, 5.5, "IST", "Asia/Kolkata"),
        city("Udupi", "Karnataka", "India", 13.3409, 74.7421, 5.5, "IST", "Asia/Kolkata"),
        city("Hubballi", "Karnataka", "India", 15.3647, 75.1240, 5.5, "IST", "Asia/Kolkata"),
        city("Belagavi", "Karnataka", "India", 15.8497, 74.4977, 5.5, "IST", "Asia/Kolkata"),
        city("Shivamogga", "Karnataka", "India", 13.9299, 75.5681, 5.5, "IST", "Asia/Kolkata"),
        city("Davanagere", "Karnataka", "India", 14.4644, 75.9218, 5.5, "IST", "Asia/Kolkata"),
        city("Tumakuru", "Karnataka", "India", 13.3379, 77.1173, 5.5, "IST", "Asia/Kolkata"),
        city("Kalaburagi", "Karnataka", "India", 17.3297, 76.8343, 5.5, "IST", "Asia/Kolkata"),
        city("Hassan", "Karnataka", "India", 13.0033, 76.1004, 5.5, "IST", "Asia/Kolkata"),
        city("Chennai", "Tamil Nadu", "India", 13.0827, 80.2707, 5.5, "IST", "Asia/Kolkata"),
        city("Coimbatore", "Tamil Nadu", "India", 11.0168, 76.9558, 5.5, "IST", "Asia/Kolkata"),
        city("Madurai", "Tamil Nadu", "India", 9.9252, 78.1198, 5.5, "IST", "Asia/Kolkata"),
        city("Hyderabad", "Telangana", "India", 17.3850, 78.4867, 5.5, "IST", "Asia/Kolkata"),
        city("Visakhapatnam", "Andhra Pradesh", "India", 17.6868, 83.2185, 5.5, "IST", "Asia/Kolkata"),
        city("Vijayawada", "Andhra Pradesh", "India", 16.5062, 80.6480, 5.5, "IST", "Asia/Kolkata"),
        city("Tirupati", "Andhra Pradesh", "India", 13.6288, 79.4192, 5.5, "IST", "Asia/Kolkata"),
        city("Mumbai", "Maharashtra", "India", 19.0760, 72.8777, 5.5, "IST", "Asia/Kolkata"),
        city("Pune", "Maharashtra", "India", 18.5204, 73.8567, 5.5, "IST", "Asia/Kolkata"),
        city("Nagpur", "Maharashtra", "India", 21.1458, 79.0882, 5.5, "IST", "Asia/Kolkata"),
        city("Ahmedabad", "Gujarat", "India", 23.0225, 72.5714, 5.5, "IST", "Asia/Kolkata"),
        city("Surat", "Gujarat", "India", 21.1702, 72.8311, 5.5, "IST", "Asia/Kolkata"),
        city("New Delhi", "Delhi", "India", 28.6139, 77.2090, 5.5, "IST", "Asia/Kolkata"),
        city("Jaipur", "Rajasthan", "India", 26.9124, 75.7873, 5.5, "IST", "Asia/Kolkata"),
        city("Udaipur", "Rajasthan", "India", 24.5854, 73.7125, 5.5, "IST", "Asia/Kolkata"),
        city("Lucknow", "Uttar Pradesh", "India", 26.8467, 80.9462, 5.5, "IST", "Asia/Kolkata"),
        city("Varanasi", "Uttar Pradesh", "India", 25.3176, 82.9739, 5.5, "IST", "Asia/Kolkata"),
        city("Prayagraj", "Uttar Pradesh", "India", 25.4358, 81.8463, 5.5, "IST", "Asia/Kolkata"),
        city("Kolkata", "West Bengal", "India", 22.5726, 88.3639, 5.5, "IST", "Asia/Kolkata"),
        city("Kochi", "Kerala", "India", 9.9312, 76.2673, 5.5, "IST", "Asia/Kolkata"),
        city("Thiruvananthapuram", "Kerala", "India", 8.5241, 76.9366, 5.5, "IST", "Asia/Kolkata"),
        city("Kozhikode", "Kerala", "India", 11.2588, 75.7804, 5.5, "IST", "Asia/Kolkata"),
        city("Bhopal", "Madhya Pradesh", "India", 23.2599, 77.4126, 5.5, "IST", "Asia/Kolkata"),
        city("Indore", "Madhya Pradesh", "India", 22.7196, 75.8577, 5.5, "IST", "Asia/Kolkata"),
        city("Ujjain", "Madhya Pradesh", "India", 23.1765, 75.7885, 5.5, "IST", "Asia/Kolkata"),
        city("Patna", "Bihar", "India", 25.5941, 85.1376, 5.5, "IST", "Asia/Kolkata"),
        city("Bhubaneswar", "Odisha", "India", 20.2961, 85.8245, 5.5, "IST", "Asia/Kolkata"),
        city("Puri", "Odisha", "India", 19.8135, 85.8312, 5.5, "IST", "Asia/Kolkata"),
        city("Chandigarh", "Chandigarh", "India", 30.7333, 76.7794, 5.5, "IST", "Asia/Kolkata"),
        city("Amritsar", "Punjab", "India", 31.6340, 74.8723, 5.5, "IST", "Asia/Kolkata"),
        city("Guwahati", "Assam", "India", 26.1445, 91.7362, 5.5, "IST", "Asia/Kolkata"),
        city("Srinagar", "Jammu & Kashmir", "India", 34.0837, 74.7973, 5.5, "IST", "Asia/Kolkata"),
        city("Panaji", "Goa", "India", 15.4909, 73.8278, 5.5, "IST", "Asia/Kolkata"),
        city("London", "England", "United Kingdom", 51.5072, -0.1276, 0.0, "GMT", "Europe/London"),
        city("New York", "New York", "United States", 40.7128, -74.0060, -5.0, "EST", "America/New_York"),
        city("San Jose", "California", "United States", 37.3382, -121.8863, -8.0, "PST", "America/Los_Angeles"),
        city("Toronto", "Ontario", "Canada", 43.6532, -79.3832, -5.0, "EST", "America/Toronto"),
        city("Singapore", "Singapore", "Singapore", 1.3521, 103.8198, 8.0, "SGT", "Asia/Singapore"),
        city("Dubai", "Dubai", "UAE", 25.2048, 55.2708, 4.0, "GST", "Asia/Dubai"),
        city("Sydney", "New South Wales", "Australia", -33.8688, 151.2093, 10.0, "AEST", "Australia/Sydney")
    )

    private fun city(
        name: String,
        state: String,
        country: String,
        lat: Double,
        lon: Double,
        tzOffset: Double,
        tzLabel: String,
        ianaTz: String
    ) = PlaceSearchResult(
        displayName = name,
        subtitle = "$state, $country",
        location = GeoLocation(name, lat, lon, tzOffset, tzLabel),
        ianaTz = ianaTz
    )

    fun filterLocalCities(query: String, limit: Int = 8): List<PlaceSearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return MAJOR_INDIAN_CITIES.take(limit)
        return MAJOR_INDIAN_CITIES.filter {
            it.displayName.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }.take(limit)
    }

    suspend fun searchPlaces(query: String): Result<List<PlaceSearchResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext Result.success(filterLocalCities(trimmed))
        }

        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=8&q=$encoded")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "ArunodayaDarpana/1.0")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Search service returned HTTP $code"))
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val resultsArray = JSONArray(body)
            val parsed = mutableListOf<PlaceSearchResult>()
            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.getJSONObject(i)
                val lat = item.optString("lat").toDoubleOrNull() ?: continue
                val lon = item.optString("lon").toDoubleOrNull() ?: continue
                if (lat !in -66.0..66.0 || lon !in -180.0..180.0) continue

                val addr = item.optJSONObject("address")
                val shortName = item.optString("name").takeIf { it.isNotBlank() }
                    ?: addr?.optString("city")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("village")?.takeIf { it.isNotBlank() }
                    ?: addr?.optString("hamlet")?.takeIf { it.isNotBlank() }
                    ?: item.optString("display_name").substringBefore(',').trim().ifBlank { continue }

                val state = addr?.optString("state").orEmpty().ifBlank { addr?.optString("county").orEmpty() }
                val country = addr?.optString("country").orEmpty()
                val countryCode = addr?.optString("country_code").orEmpty().lowercase()
                val subtitle = listOfNotNull(
                    state.takeIf { it.isNotBlank() },
                    country.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank { item.optString("display_name") }

                val (ianaTz, offsetHours, tzLabel) = resolveTimezone(countryCode, lon)
                parsed += PlaceSearchResult(
                    displayName = shortName,
                    subtitle = subtitle,
                    location = GeoLocation(
                        name = shortName,
                        latitude = lat,
                        longitude = lon,
                        tzOffsetHours = offsetHours,
                        tzLabel = tzLabel
                    ),
                    ianaTz = ianaTz
                )
            }
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun resolveTimezone(countryCode: String, lon: Double): Triple<String, Double, String> {
        val nowMillis = System.currentTimeMillis()
        fun fromIana(id: String, fallbackLabel: String): Triple<String, Double, String> {
            val tz = TimeZone.getTimeZone(id)
            val offset = round((tz.getOffset(nowMillis) / 3600_000.0) * 2.0) / 2.0
            return Triple(id, offset, fallbackLabel)
        }

        return when (countryCode) {
            "in" -> Triple("Asia/Kolkata", 5.5, "IST")
            "lk" -> Triple("Asia/Colombo", 5.5, "IST")
            "np" -> Triple("Asia/Kathmandu", 5.75, "NPT")
            "sg" -> Triple("Asia/Singapore", 8.0, "SGT")
            "my" -> Triple("Asia/Kuala_Lumpur", 8.0, "MYT")
            "ae" -> Triple("Asia/Dubai", 4.0, "GST")
            "gb" -> fromIana("Europe/London", "GMT/BST")
            "de", "fr", "it", "es", "nl", "ch" -> fromIana("Europe/Berlin", "CET/CEST")
            "jp" -> Triple("Asia/Tokyo", 9.0, "JST")
            "us", "ca" -> when {
                lon < -115.0 -> fromIana("America/Los_Angeles", "PT")
                lon < -102.0 -> fromIana("America/Denver", "MT")
                lon < -86.0 -> fromIana("America/Chicago", "CT")
                else -> fromIana("America/New_York", "ET")
            }
            "au" -> when {
                lon < 129.0 -> Triple("Australia/Perth", 8.0, "AWST")
                lon < 141.0 -> fromIana("Australia/Adelaide", "ACST")
                else -> fromIana("Australia/Sydney", "AEST")
            }
            else -> {
                val est = round((lon / 15.0) * 2.0) / 2.0
                val sign = if (est > 0) "+" else ""
                val label = if (est == 0.0) "UTC" else "UTC$sign${if (est % 1.0 == 0.0) est.toInt() else est}"
                Triple(label, est, label)
            }
        }
    }
}
