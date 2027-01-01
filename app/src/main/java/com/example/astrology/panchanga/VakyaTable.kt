package com.example.astrology.panchanga

/**
 * Vararuci 248 Candravākya Table Placeholder.
 *
 * IMPORTANT: Do NOT fabricate or approximate the 248 classical Candravākya entries.
 * Until a verified primary-source 248-row Vararuci table is imported and `isVerified`
 * is switched to `true`, the Vākya engine cleanly surfaces a pending-verification notice
 * rather than displaying unverified Tithi/Nakṣatra timings.
 */
data class CandravakyaRow(
    val index: Int,
    val vakya: String,
    val longitudeDeg: Double
)

object Candravakya248Table {
    const val isVerified: Boolean = false
    const val source: String = "Pending verified Vararuci 248-row Candravākya table import"
    const val GRAND_CYCLE_DAYS: Int = 12372
    const val MID_CYCLE_DAYS: Int = 3031
    const val SMALL_CYCLE_DAYS: Int = 248
    val rows: List<CandravakyaRow> = emptyList()
}
