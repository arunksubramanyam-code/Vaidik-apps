package com.example.parihara

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale

object PariharaCaseRepository {
    const val COLLECTION_CASES = "parihara_cases"
    const val SUBCOLLECTION_REVISIONS = "revisions"
    const val COLLECTION_COUNTERS = "case_key_counters"
    const val PAGE_SIZE = 25L

    fun buildRevisionItemsSnapshot(
        textItems: List<PrescribedTextItem>,
        pdfItems: List<AttachedPdfItem>
    ): List<CaseRevisionItem> {
        val out = mutableListOf<CaseRevisionItem>()
        for (it in textItems) {
            val contentSnapshot = it.customContent ?: it.rawSourceContent
            val detected = ScriptConverter.detectSourceScript(contentSnapshot)
            val srcScript = it.effectiveSourceScript.ifBlank { detected ?: "en" }
            out.add(
                CaseRevisionItem(
                    remedyId = it.sourceId.orEmpty(),
                    title = it.title.ifBlank { "Parihara" }.trim(),
                    category = it.category.ifBlank { "General" }.trim(),
                    type = "text",
                    sourceScript = srcScript,
                    contentSnapshot = contentSnapshot,
                    customJapa = it.repetitions.trim(),
                    durationDays = it.durationDays.trim(),
                    itemNotes = it.notes.trim()
                )
            )
        }
        for (p in pdfItems) {
            out.add(
                CaseRevisionItem(
                    remedyId = p.sourceId.orEmpty(),
                    title = p.title.ifBlank { "Attached PDF" }.trim(),
                    category = p.category.ifBlank { "General" }.trim(),
                    type = "pdf",
                    sourceScript = p.language.ifBlank { "en" }.trim(),
                    contentSnapshot = p.pdfUrl.trim(),
                    customJapa = "",
                    durationDays = "",
                    itemNotes = ""
                )
            )
        }
        return out
    }

    private fun itemsToFirestoreMaps(items: List<CaseRevisionItem>): List<Map<String, Any>> =
        items.map {
            hashMapOf(
                "remedyId" to it.remedyId,
                "title" to it.title,
                "category" to it.category,
                "type" to it.type,
                "sourceScript" to it.sourceScript,
                "contentSnapshot" to it.contentSnapshot,
                "customJapa" to it.customJapa,
                "durationDays" to it.durationDays,
                "itemNotes" to it.itemNotes
            )
        }

    suspend fun saveCaseRevision(
        context: Context,
        practitionerEmail: String,
        practitionerUid: String,
        loadedCase: PariharaCaseHeader?,
        rawSlug: String,
        yajamanaName: String,
        prucchakaName: String,
        nakshatraRashi: String,
        dobIso: String,
        phoneLast4: String,
        visitDateIso: String,
        status: CaseStatus,
        amendReason: String,
        deliveredLanguage: String,
        generalNotes: String,
        textItems: List<PrescribedTextItem>,
        pdfItems: List<AttachedPdfItem>,
        parentCaseId: String
    ): SavedCaseResult {
        val email = practitionerEmail.trim().lowercase(Locale.ROOT)
        require(email.isNotBlank()) { PariharaConstants.RESTRICTED_MESSAGE }
        val trimmedName = yajamanaName.trim()
        require(trimmedName.isNotBlank()) { "Please enter Yajamana Name to save this case." }

        val safeVisitDate = if (CaseId.isValidIsoDate(visitDateIso)) visitDateIso else {
            val cal = java.util.Calendar.getInstance()
            String.format(Locale.US, "%04d-%02d-%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
        }
        val revYm = CaseId.isoToYm(safeVisitDate)
        val trimmedPrucchaka = prucchakaName.trim()
        val cleanPhone4 = CaseId.sanitizePhoneLast4(phoneLast4)
        val items = buildRevisionItemsSnapshot(textItems, pdfItems)
        val itemMaps = itemsToFirestoreMaps(items)
        val summaryTitles = items.map { it.title }.filter { it.isNotBlank() }.take(5)
        val safeLang = deliveredLanguage.ifBlank { "en" }
        val db = PariharaFirebase.firestore(context)

        if (loadedCase != null && loadedCase.id.isNotBlank()) {
            val caseRef = db.collection(COLLECTION_CASES).document(loadedCase.id)
            return db.runTransaction { tx ->
                val snap = tx.get(caseRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Case record was not found. Start a fresh case to save.")
                }
                val lockedSlug = snap.getString("yajamanaSlug").orEmpty().ifBlank { loadedCase.yajamanaSlug }
                val lockedOpenYm = snap.getString("openYm").orEmpty().ifBlank { loadedCase.openYm }
                val lockedBaseKey = snap.getString("baseCaseKey").orEmpty().ifBlank { CaseId.formatBaseCaseKey(lockedSlug, lockedOpenYm) }
                val prevVer = (snap.getLong("currentVersion") ?: loadedCase.currentVersion.toLong()).toInt().coerceAtLeast(1)
                val nextVer = prevVer + 1
                val versionKey = CaseId.formatVersionKey(nextVer, revYm)
                val displayId = CaseId.formatDisplayId(lockedSlug, lockedOpenYm, nextVer, revYm)
                val revRef = caseRef.collection(SUBCOLLECTION_REVISIONS).document(versionKey)
                val nowTs = FieldValue.serverTimestamp()

                tx.set(
                    revRef,
                    hashMapOf(
                        "displayId" to displayId,
                        "version" to nextVer,
                        "visitDate" to safeVisitDate,
                        "revYm" to revYm,
                        "amendReason" to amendReason.trim(),
                        "deliveredLanguage" to safeLang,
                        "nakshatraRashi" to nakshatraRashi.trim(),
                        "notes" to generalNotes.trim(),
                        "createdByEmail" to email,
                        "createdAt" to nowTs,
                        "items" to itemMaps
                    )
                )

                tx.update(
                    caseRef,
                    mapOf<String, Any>(
                        "baseCaseKey" to lockedBaseKey,
                        "yajamanaSlug" to lockedSlug,
                        "openYm" to lockedOpenYm,
                        "latestDisplayId" to displayId,
                        "currentVersion" to nextVer,
                        "yajamanaName" to trimmedName,
                        "yajamanaNameLower" to trimmedName.lowercase(Locale.ROOT),
                        "prucchakaName" to trimmedPrucchaka,
                        "prucchakaNameLower" to trimmedPrucchaka.lowercase(Locale.ROOT),
                        "nakshatraRashi" to nakshatraRashi.trim(),
                        "dob" to dobIso.trim(),
                        "phoneLast4" to cleanPhone4,
                        "status" to status.wireValue,
                        "lastVisitDate" to safeVisitDate,
                        "updatedAt" to nowTs,
                        "practitionerEmail" to email,
                        "practitionerUid" to practitionerUid.trim(),
                        "remedyCount" to items.size,
                        "summaryTitles" to summaryTitles
                    )
                )

                SavedCaseResult(
                    caseDocId = loadedCase.id,
                    baseCaseKey = lockedBaseKey,
                    yajamanaSlug = lockedSlug,
                    openYm = lockedOpenYm,
                    currentVersion = nextVer,
                    versionKey = versionKey,
                    displayId = displayId,
                    isAmendment = true
                )
            }.await()
        }

        // NEW case: transactional collision counter on case_key_counters/{RAW_SLUG}-{OPEN_YYYYMM}
        val cleanRawSlug = CaseId.sanitizePart1Override(rawSlug).ifEmpty { CaseId.FALLBACK_SLUG }
        val openYm = revYm
        val counterKey = CaseId.formatBaseCaseKey(cleanRawSlug, openYm)
        val counterRef = db.collection(COLLECTION_COUNTERS).document(counterKey)
        val newCaseRef = db.collection(COLLECTION_CASES).document()

        return db.runTransaction { tx ->
            val counterSnap = tx.get(counterRef)
            val prevSeq = if (counterSnap.exists()) (counterSnap.getLong("lastSeq") ?: 0L).toInt() else 0
            val nextSeq = prevSeq + 1
            val finalSlug = CaseId.applyCollisionSuffix(cleanRawSlug, nextSeq)
            val baseCaseKey = CaseId.formatBaseCaseKey(finalSlug, openYm)
            val versionKey = CaseId.formatVersionKey(1, revYm)
            val displayId = CaseId.formatDisplayId(finalSlug, openYm, 1, revYm)
            val revRef = newCaseRef.collection(SUBCOLLECTION_REVISIONS).document(versionKey)
            val nowTs = FieldValue.serverTimestamp()

            tx.set(
                counterRef,
                hashMapOf(
                    "lastSeq" to nextSeq,
                    "rawSlug" to cleanRawSlug,
                    "openYm" to openYm,
                    "updatedAt" to nowTs
                ),
                SetOptions.merge()
            )

            tx.set(
                newCaseRef,
                hashMapOf(
                    "baseCaseKey" to baseCaseKey,
                    "yajamanaSlug" to finalSlug,
                    "openYm" to openYm,
                    "latestDisplayId" to displayId,
                    "currentVersion" to 1,
                    "yajamanaName" to trimmedName,
                    "yajamanaNameLower" to trimmedName.lowercase(Locale.ROOT),
                    "prucchakaName" to trimmedPrucchaka,
                    "prucchakaNameLower" to trimmedPrucchaka.lowercase(Locale.ROOT),
                    "nakshatraRashi" to nakshatraRashi.trim(),
                    "dob" to dobIso.trim(),
                    "phoneLast4" to cleanPhone4,
                    "status" to status.wireValue,
                    "lastVisitDate" to safeVisitDate,
                    "createdAt" to nowTs,
                    "updatedAt" to nowTs,
                    "practitionerEmail" to email,
                    "practitionerUid" to practitionerUid.trim(),
                    "parentCaseId" to parentCaseId.trim(),
                    "remedyCount" to items.size,
                    "summaryTitles" to summaryTitles
                )
            )

            tx.set(
                revRef,
                hashMapOf(
                    "displayId" to displayId,
                    "version" to 1,
                    "visitDate" to safeVisitDate,
                    "revYm" to revYm,
                    "amendReason" to amendReason.trim().ifEmpty { "Initial consultation" },
                    "deliveredLanguage" to safeLang,
                    "nakshatraRashi" to nakshatraRashi.trim(),
                    "notes" to generalNotes.trim(),
                    "createdByEmail" to email,
                    "createdAt" to nowTs,
                    "items" to itemMaps
                )
            )

            SavedCaseResult(
                caseDocId = newCaseRef.id,
                baseCaseKey = baseCaseKey,
                yajamanaSlug = finalSlug,
                openYm = openYm,
                currentVersion = 1,
                versionKey = versionKey,
                displayId = displayId,
                isAmendment = false
            )
        }.await()
    }

    data class CasesPage(
        val cases: List<PariharaCaseHeader>,
        val lastDoc: DocumentSnapshot?,
        val hasMore: Boolean
    )

    suspend fun fetchCasesPage(
        context: Context,
        statusFilter: String = "ALL",
        lastDoc: DocumentSnapshot? = null
    ): CasesPage {
        var query: Query = PariharaFirebase.firestore(context).collection(COLLECTION_CASES)
        if (statusFilter != "ALL") {
            query = query.whereEqualTo("status", statusFilter)
        }
        query = query.orderBy("updatedAt", Query.Direction.DESCENDING)
        if (lastDoc != null) {
            query = query.startAfter(lastDoc)
        }
        query = query.limit(PAGE_SIZE)

        val snap = query.get().await()
        val list = snap.documents.map { doc ->
            val titles = (doc.get("summaryTitles") as? List<*>)
                ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                .orEmpty()
            PariharaCaseHeader(
                id = doc.id,
                baseCaseKey = doc.getString("baseCaseKey").orEmpty(),
                yajamanaSlug = doc.getString("yajamanaSlug").orEmpty(),
                openYm = doc.getString("openYm").orEmpty(),
                latestDisplayId = doc.getString("latestDisplayId").orEmpty(),
                currentVersion = (doc.getLong("currentVersion") ?: 1L).toInt(),
                yajamanaName = doc.getString("yajamanaName").orEmpty(),
                yajamanaNameLower = doc.getString("yajamanaNameLower").orEmpty(),
                prucchakaName = doc.getString("prucchakaName").orEmpty(),
                prucchakaNameLower = doc.getString("prucchakaNameLower").orEmpty(),
                nakshatraRashi = doc.getString("nakshatraRashi").orEmpty(),
                dob = doc.getString("dob").orEmpty(),
                phoneLast4 = doc.getString("phoneLast4").orEmpty(),
                status = CaseStatus.fromWire(doc.getString("status")),
                lastVisitDate = doc.getString("lastVisitDate").orEmpty(),
                updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L,
                practitionerEmail = doc.getString("practitionerEmail").orEmpty(),
                practitionerUid = doc.getString("practitionerUid").orEmpty(),
                parentCaseId = doc.getString("parentCaseId").orEmpty(),
                remedyCount = (doc.getLong("remedyCount") ?: 0L).toInt(),
                summaryTitles = titles
            )
        }
        val nextCursor = if (snap.documents.size >= PAGE_SIZE.toInt()) snap.documents.lastOrNull() else null
        return CasesPage(list, nextCursor, nextCursor != null)
    }

    suspend fun fetchRevisions(context: Context, caseDocId: String): List<PariharaCaseRevision> {
        val snap = PariharaFirebase.firestore(context)
            .collection(COLLECTION_CASES)
            .document(caseDocId)
            .collection(SUBCOLLECTION_REVISIONS)
            .orderBy("version", Query.Direction.DESCENDING)
            .get()
            .await()

        return snap.documents.map { doc ->
            val rawItems = (doc.get("items") as? List<*>).orEmpty()
            val items = rawItems.mapNotNull { entry ->
                val map = entry as? Map<*, *> ?: return@mapNotNull null
                CaseRevisionItem(
                    remedyId = map["remedyId"]?.toString().orEmpty(),
                    title = map["title"]?.toString().orEmpty().ifBlank { "Parihara" },
                    category = map["category"]?.toString().orEmpty().ifBlank { "General" },
                    type = map["type"]?.toString().orEmpty().ifBlank { "text" },
                    sourceScript = map["sourceScript"]?.toString().orEmpty().ifBlank { "en" },
                    contentSnapshot = map["contentSnapshot"]?.toString().orEmpty(),
                    customJapa = map["customJapa"]?.toString().orEmpty(),
                    durationDays = map["durationDays"]?.toString().orEmpty(),
                    itemNotes = map["itemNotes"]?.toString().orEmpty()
                )
            }
            PariharaCaseRevision(
                versionKey = doc.id,
                displayId = doc.getString("displayId").orEmpty().ifBlank { doc.id },
                version = (doc.getLong("version") ?: 1L).toInt(),
                visitDate = doc.getString("visitDate").orEmpty(),
                revYm = doc.getString("revYm").orEmpty(),
                amendReason = doc.getString("amendReason").orEmpty(),
                deliveredLanguage = doc.getString("deliveredLanguage").orEmpty().ifBlank { "en" },
                nakshatraRashi = doc.getString("nakshatraRashi").orEmpty(),
                notes = doc.getString("notes").orEmpty(),
                createdByEmail = doc.getString("createdByEmail").orEmpty(),
                createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                items = items
            )
        }
    }

    suspend fun updateCaseStatus(context: Context, caseDocId: String, newStatus: CaseStatus) {
        PariharaFirebase.firestore(context)
            .collection(COLLECTION_CASES)
            .document(caseDocId)
            .update(
                mapOf<String, Any>(
                    "status" to newStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
    }
}
