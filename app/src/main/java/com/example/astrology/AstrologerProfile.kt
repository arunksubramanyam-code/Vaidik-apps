package com.example.astrology

import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Shared Astrologer / Purohit default profile persisted under the single
 * cross-feature key [PREFS_KEY] so both Muhurtha Patrika and One-Page Horoscope
 * PDFs auto-populate the same branding details.
 */
data class AstrologerProfile(
    val name: String = "",
    val title: String = "",
    val phone: String = "",
    val city: String = ""
) {
    val hasAnyDetails: Boolean
        get() = name.isNotBlank() || title.isNotBlank() || phone.isNotBlank() || city.isNotBlank()

    fun normalized(): AstrologerProfile = AstrologerProfile(
        name = name.trim(),
        title = title.trim(),
        phone = phone.trim(),
        city = city.trim()
    )

    fun displayHeadline(): String = listOfNotNull(
        name.trim().takeIf { it.isNotEmpty() },
        title.trim().takeIf { it.isNotEmpty() }
    ).joinToString(", ")

    fun displayContactLine(): String = listOfNotNull(
        phone.trim().takeIf { it.isNotEmpty() },
        city.trim().takeIf { it.isNotEmpty() }
    ).joinToString(" · ")

    fun formattedSignature(): String = listOfNotNull(
        displayHeadline().takeIf { it.isNotEmpty() },
        displayContactLine().takeIf { it.isNotEmpty() }
    ).joinToString(" · ")

    fun toJsonString(): String = JSONObject().apply {
        put("name", name.trim())
        put("title", title.trim())
        put("phone", phone.trim())
        put("city", city.trim())
    }.toString()

    companion object {
        const val PREFS_KEY = "arunodaya_astrologer_profile"
        private const val LEGACY_NAME_KEY = "astrologer_name"
        private const val LEGACY_CONTACT_KEY = "astrologer_contact"

        fun fromJsonString(raw: String?): AstrologerProfile {
            if (raw.isNullOrBlank()) return AstrologerProfile()
            return runCatching {
                val obj = JSONObject(raw)
                AstrologerProfile(
                    name = obj.optString("name", "").trim(),
                    title = obj.optString("title", "").trim(),
                    phone = obj.optString("phone", "").trim(),
                    city = obj.optString("city", "").trim()
                )
            }.getOrDefault(AstrologerProfile())
        }

        fun load(prefs: SharedPreferences): AstrologerProfile {
            val raw = prefs.getString(PREFS_KEY, null)
            if (!raw.isNullOrBlank()) {
                return fromJsonString(raw)
            }
            // One-time migration from legacy separate keys
            val legacyName = prefs.getString(LEGACY_NAME_KEY, "")?.trim().orEmpty()
            val legacyContact = prefs.getString(LEGACY_CONTACT_KEY, "")?.trim().orEmpty()
            if (legacyName.isNotEmpty() || legacyContact.isNotEmpty()) {
                val migrated = AstrologerProfile(name = legacyName, phone = legacyContact)
                save(prefs, migrated)
                return migrated
            }
            return AstrologerProfile()
        }

        fun save(prefs: SharedPreferences, profile: AstrologerProfile) {
            val clean = profile.normalized()
            val editor = prefs.edit()
            if (clean.hasAnyDetails) {
                editor.putString(PREFS_KEY, clean.toJsonString())
            } else {
                editor.remove(PREFS_KEY)
            }
            editor.remove(LEGACY_NAME_KEY)
            editor.remove(LEGACY_CONTACT_KEY)
            editor.apply()
        }
    }
}
