package com.example.parihara

import java.util.Locale

enum class CaseStatus(val wireValue: String, val label: String) {
    ACTIVE("active", "Active"),
    FOLLOW_UP("follow_up", "Follow-up"),
    COMPLETED("completed", "Completed"),
    ARCHIVED("archived", "Archived");

    companion object {
        fun fromWire(value: String?): CaseStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

data class CaseRevisionItem(
    val remedyId: String = "",
    val title: String = "",
    val category: String = "General",
    val type: String = "text",
    val sourceScript: String = "en",
    val contentSnapshot: String = "",
    val customJapa: String = "",
    val durationDays: String = "",
    val itemNotes: String = ""
)

data class PariharaCaseHeader(
    val id: String = "",
    val baseCaseKey: String = "",
    val yajamanaSlug: String = "",
    val openYm: String = "",
    val latestDisplayId: String = "",
    val currentVersion: Int = 1,
    val yajamanaName: String = "",
    val yajamanaNameLower: String = "",
    val prucchakaName: String = "",
    val prucchakaNameLower: String = "",
    val nakshatraRashi: String = "",
    val dob: String = "",
    val phoneLast4: String = "",
    val status: CaseStatus = CaseStatus.ACTIVE,
    val lastVisitDate: String = "",
    val updatedAtMillis: Long = 0L,
    val practitionerEmail: String = "",
    val practitionerUid: String = "",
    val parentCaseId: String = "",
    val remedyCount: Int = 0,
    val summaryTitles: List<String> = emptyList()
)

data class PariharaCaseRevision(
    val versionKey: String = "",
    val displayId: String = "",
    val version: Int = 1,
    val visitDate: String = "",
    val revYm: String = "",
    val amendReason: String = "",
    val deliveredLanguage: String = "en",
    val nakshatraRashi: String = "",
    val notes: String = "",
    val createdByEmail: String = "",
    val createdAtMillis: Long = 0L,
    val items: List<CaseRevisionItem> = emptyList()
)

data class SavedCaseResult(
    val caseDocId: String,
    val baseCaseKey: String,
    val yajamanaSlug: String,
    val openYm: String,
    val currentVersion: Int,
    val versionKey: String,
    val displayId: String,
    val isAmendment: Boolean
)

data class CaseHistoryUiState(
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String = "",
    val cases: List<PariharaCaseHeader> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: String = "ALL", // "ALL" or CaseStatus.wireValue
    val hasMore: Boolean = false,
    val selectedCaseForRevisions: PariharaCaseHeader? = null,
    val revisions: List<PariharaCaseRevision> = emptyList(),
    val isLoadingRevisions: Boolean = false,
    val revisionsError: String = ""
) {
    val filteredCases: List<PariharaCaseHeader>
        get() {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) return cases
            return cases.filter { c ->
                c.baseCaseKey.lowercase(Locale.ROOT).contains(q) ||
                    c.latestDisplayId.lowercase(Locale.ROOT).contains(q) ||
                    c.yajamanaNameLower.contains(q) ||
                    c.prucchakaNameLower.contains(q) ||
                    c.openYm.contains(q) ||
                    c.phoneLast4.contains(q) ||
                    c.summaryTitles.any { it.lowercase(Locale.ROOT).contains(q) }
            }
        }
}

object CaseMessageBuilder {
    fun buildWhatsAppSummary(
        displayId: String,
        yajamanaName: String,
        visitDateIso: String,
        nakshatraRashi: String,
        items: List<CaseRevisionItem>,
        generalNotes: String
    ): String {
        val lines = mutableListOf("*Arunodaya Darpana — Parihara Prescription*")
        if (displayId.isNotBlank()) lines.add("Case ID: *$displayId*")
        if (yajamanaName.isNotBlank()) lines.add("Yajamana: $yajamanaName")
        if (visitDateIso.isNotBlank()) lines.add("Visit Date: ${CaseId.isoToDdMmYyyy(visitDateIso)}")
        if (nakshatraRashi.isNotBlank()) lines.add("Nakshatra / Rashi: $nakshatraRashi")
        if (items.isNotEmpty()) {
            lines.add("")
            lines.add("*Prescribed Remedies:*")
            items.forEachIndexed { idx, it ->
                val meta = listOf(it.customJapa, it.durationDays).filter { s -> s.isNotBlank() }.joinToString(" · ")
                lines.add("${idx + 1}. ${it.title}${if (meta.isNotEmpty()) " ($meta)" else ""}")
            }
        }
        if (generalNotes.isNotBlank()) {
            lines.add("")
            lines.add(generalNotes.trim())
        }
        lines.add("")
        lines.add("— Arunodaya Darpana")
        return lines.joinToString("\n")
    }
}
