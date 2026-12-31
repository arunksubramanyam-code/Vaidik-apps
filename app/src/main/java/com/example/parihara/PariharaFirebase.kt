package com.example.parihara

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale

sealed interface PractitionerAuthResult {
    data class Authorized(val email: String, val displayName: String, val uid: String = "") : PractitionerAuthResult
    data class Denied(val message: String = PariharaConstants.RESTRICTED_MESSAGE) : PractitionerAuthResult
    data object Cancelled : PractitionerAuthResult
    data class Error(val message: String) : PractitionerAuthResult
}

/**
 * Live Firebase connection to the user's `arunodayadarpana` project.
 * Enforces the hidden inner-circle gate by checking Firestore collection
 * `authorized_practitioners/{exact_lowercase_email}` after real Google Sign-In.
 */
object PariharaFirebase {
    private const val TAG = "PariharaFirebase"
    private const val APP_NAME = "arunodayadarpana"

    private const val PROJECT_ID = "arunodayadarpana"
    private const val APP_ID = "1:638445287455:web:44eee2a42b3afd76dcbd2a"
    private const val API_KEY = "AIzaSyBzblW3NqaskodiGma_8SmGvHIJ28XpYoA"
    private const val STORAGE_BUCKET = "arunodayadarpana.firebasestorage.app"
    private const val GCM_SENDER_ID = "638445287455"

    @Volatile
    private var cachedApp: FirebaseApp? = null

    fun ensureApp(context: Context): FirebaseApp {
        cachedApp?.let { return it }
        synchronized(this) {
            cachedApp?.let { return it }
            val appCtx = context.applicationContext
            val existing = FirebaseApp.getApps(appCtx).firstOrNull { it.name == APP_NAME }
            if (existing != null) {
                cachedApp = existing
                return existing
            }
            val options = FirebaseOptions.Builder()
                .setProjectId(PROJECT_ID)
                .setApplicationId(APP_ID)
                .setApiKey(API_KEY)
                .setStorageBucket(STORAGE_BUCKET)
                .setGcmSenderId(GCM_SENDER_ID)
                .build()
            return FirebaseApp.initializeApp(appCtx, options, APP_NAME).also {
                cachedApp = it
            }
        }
    }

    fun auth(context: Context): FirebaseAuth = FirebaseAuth.getInstance(ensureApp(context))

    fun firestore(context: Context): FirebaseFirestore = FirebaseFirestore.getInstance(ensureApp(context))

    /**
     * Checks an existing Firebase Auth session on startup without caching auth in SharedPreferences.
     * Signs out immediately if the email is no longer in `authorized_practitioners`.
     */
    suspend fun restoreAuthorizedSession(context: Context): PractitionerAuthResult? {
        val currentUser = runCatching { auth(context).currentUser }.getOrNull() ?: return null
        return verifyPractitionerDoc(context, currentUser)
    }

    /**
     * Performs real Google Sign-In:
     * - Automatically uses Jetpack Credential Manager when `default_web_client_id` is configured
     *   (via `app/google-services.json`).
     * - Otherwise launches Firebase Auth's web-backed Google OAuthProvider flow via Custom Tabs.
     */
    suspend fun signInPractitioner(activity: Activity): PractitionerAuthResult {
        val fbAuth = try {
            auth(activity)
        } catch (t: Throwable) {
            return PractitionerAuthResult.Error(t.message ?: "Unable to initialize Firebase.")
        }

        val webClientId = resolveDefaultWebClientId(activity)
        return try {
            val user = if (!webClientId.isNullOrBlank()) {
                signInWithCredentialManager(activity, fbAuth, webClientId)
            } else {
                signInWithOAuthProvider(activity, fbAuth)
            }
            if (user == null) {
                PractitionerAuthResult.Denied()
            } else {
                verifyPractitionerDoc(activity, user)
            }
        } catch (_: GetCredentialCancellationException) {
            PractitionerAuthResult.Cancelled
        } catch (t: Throwable) {
            val msg = t.message.orEmpty()
            if (msg.contains("canceled", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true)) {
                PractitionerAuthResult.Cancelled
            } else {
                Log.w(TAG, "Practitioner sign-in failed", t)
                PractitionerAuthResult.Error(msg.ifBlank { "Google Sign-In failed. Please try again." })
            }
        }
    }

    private fun resolveDefaultWebClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) return null
        return runCatching { context.getString(id) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private suspend fun signInWithCredentialManager(
        activity: Activity,
        fbAuth: FirebaseAuth,
        webClientId: String
    ): FirebaseUser? {
        val manager = CredentialManager.create(activity)
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val response = manager.getCredential(activity, request)
        val cred = response.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
            val authResult = fbAuth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            return authResult.user
        }
        throw IllegalStateException("Unexpected sign-in credential type.")
    }

    private suspend fun signInWithOAuthProvider(
        activity: Activity,
        fbAuth: FirebaseAuth
    ): FirebaseUser? {
        val pending = fbAuth.pendingAuthResult
        val authResult = if (pending != null) {
            pending.await()
        } else {
            val provider = OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .build()
            fbAuth.startActivityForSignInWithProvider(activity, provider).await()
        }
        return authResult.user
    }

    private suspend fun verifyPractitionerDoc(
        context: Context,
        user: FirebaseUser
    ): PractitionerAuthResult {
        val fbAuth = auth(context)
        val normalizedEmail = user.email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalizedEmail.isEmpty()) {
            fbAuth.signOut()
            return PractitionerAuthResult.Denied()
        }
        return try {
            val snap = firestore(context)
                .collection(PariharaConstants.COLLECTION_PRACTITIONERS)
                .document(normalizedEmail)
                .get()
                .await()
            if (snap.exists()) {
                PractitionerAuthResult.Authorized(
                    email = normalizedEmail,
                    displayName = user.displayName.orEmpty(),
                    uid = user.uid
                )
            } else {
                fbAuth.signOut()
                PractitionerAuthResult.Denied()
            }
        } catch (e: FirebaseFirestoreException) {
            fbAuth.signOut()
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                PractitionerAuthResult.Denied()
            } else {
                PractitionerAuthResult.Error(e.message ?: "Could not verify practitioner access.")
            }
        } catch (t: Throwable) {
            fbAuth.signOut()
            PractitionerAuthResult.Error(t.message ?: "Could not verify practitioner access.")
        }
    }

    fun signOut(context: Context) {
        runCatching { auth(context).signOut() }
    }

    // ---------- Repository CRUD (`parihara_repository`) ----------

    suspend fun loadRepository(context: Context, r2BaseUrl: String = ""): List<PariharaItem> {
        val snap = firestore(context)
            .collection(PariharaConstants.COLLECTION_REPOSITORY)
            .get()
            .await()
        val rawDocs = snap.documents.map { doc -> doc.id to (doc.data ?: emptyMap<String, Any?>()) }
        val discoveredUrls = rawDocs.map { (_, data) -> PariharaHelpers.getPdfUrlFromMap(data, r2BaseUrl) }
        val effectiveBase = PariharaHelpers.resolveR2BaseUrl(r2BaseUrl, discoveredUrls)

        return rawDocs.map { (id, data) ->
            val rawTags = data["tags"] as? List<*>
            val tags = rawTags
                ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                ?.distinct()
                .orEmpty()
            val cat = (data["category"] as? String).orEmpty().trim().ifBlank { "General" }
            val itemIsPdf = PariharaHelpers.isPdfRemedyFromMap(data)
            val rawPdfKey = if (itemIsPdf) PariharaHelpers.getRawPdfKeyFromMap(data) else ""
            val resolvedPdfUrl = if (itemIsPdf) PariharaHelpers.getPdfUrlFromMap(data, effectiveBase) else ""
            val fallbackTitle = listOf(
                data["title"],
                data["name"],
                data["label"],
                data["docTitle"],
                data["filename"],
                data["fileName"],
                rawPdfKey.ifBlank { null },
                id
            ).firstNotNullOfOrNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
                ?: "Untitled Parihara"
            val lang = listOf(
                data["language"],
                data["lang"],
                data["sourceScript"]
            ).firstNotNullOfOrNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
                ?: "en"
            val textBody = if (itemIsPdf) "" else ((data["text_content"] ?: data["content"]) as? String).orEmpty()
            PariharaItem(
                id = id,
                title = fallbackTitle,
                category = cat,
                tags = tags,
                language = lang,
                type = if (itemIsPdf) PariharaType.PDF else PariharaType.TEXT,
                textContent = textBody,
                pdfUrl = resolvedPdfUrl,
                rawPdfKey = rawPdfKey
            )
        }.sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    suspend fun saveEntry(
        context: Context,
        item: PariharaItem,
        practitionerEmail: String
    ) {
        require(practitionerEmail.isNotBlank()) { PariharaConstants.RESTRICTED_MESSAGE }
        require(item.title.isNotBlank()) { "Please enter a title for this Parihara." }
        if (item.type == PariharaType.TEXT) {
            require(item.textContent.isNotBlank()) { "Please enter the remedy text content." }
        } else {
            require(PariharaHelpers.isSafePdfUrl(item.pdfUrl)) { "Please enter a valid public https:// PDF link." }
        }

        val payload = hashMapOf<String, Any>(
            "title" to item.title.trim(),
            "category" to item.category.ifBlank { "General" },
            "tags" to item.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            "language" to item.language.ifBlank { "en" },
            "type" to item.type.wireValue,
            "text_content" to if (item.type == PariharaType.TEXT) item.textContent.trim() else "",
            "pdf_url" to if (item.type == PariharaType.PDF) item.pdfUrl.trim() else "",
            "updatedAt" to FieldValue.serverTimestamp(),
            "updatedBy" to practitionerEmail.trim().lowercase(Locale.ROOT)
        )

        val col = firestore(context).collection(PariharaConstants.COLLECTION_REPOSITORY)
        if (item.id.isNotBlank()) {
            col.document(item.id).update(payload).await()
        } else {
            payload["createdAt"] = FieldValue.serverTimestamp()
            payload["createdBy"] = practitionerEmail.trim().lowercase(Locale.ROOT)
            col.add(payload).await()
        }
    }

    suspend fun deleteEntry(context: Context, docId: String) {
        require(docId.isNotBlank()) { "Invalid entry ID." }
        firestore(context)
            .collection(PariharaConstants.COLLECTION_REPOSITORY)
            .document(docId)
            .delete()
            .await()
    }

    data class BatchImportResult(
        val importedCount: Int,
        val failedBatches: Int,
        val lastError: String
    )

    suspend fun batchImportEntries(
        context: Context,
        targets: List<Pair<CsvPreviewRow, Boolean>>, // (row, isExistingDoc)
        categoryMap: Map<String, String>,
        mergeExisting: Boolean,
        practitionerEmail: String,
        onProgress: (batchIndex: Int, totalBatches: Int, doneSoFar: Int) -> Unit
    ): BatchImportResult {
        val normalizedEmail = practitionerEmail.trim().lowercase(Locale.ROOT)
        require(normalizedEmail.isNotBlank()) { PariharaConstants.RESTRICTED_MESSAGE }
        if (targets.isEmpty()) return BatchImportResult(0, 0, "")

        val db = firestore(context)
        val col = db.collection(PariharaConstants.COLLECTION_REPOSITORY)
        val chunks = targets.chunked(PariharaCsv.BATCH_LIMIT)
        var importedCount = 0
        var failedBatches = 0
        var lastError = ""

        chunks.forEachIndexed { idx, chunk ->
            onProgress(idx + 1, chunks.size, importedCount)
            try {
                val batch = db.batch()
                chunk.forEach { (row, isExisting) ->
                    val payload = hashMapOf<String, Any>(
                        "title" to row.title,
                        "category" to PariharaCsv.resolveFinalCategory(row, categoryMap),
                        "tags" to row.tags,
                        "language" to row.language,
                        "type" to row.type.wireValue,
                        "text_content" to if (row.type == PariharaType.TEXT) row.content else "",
                        "pdf_url" to if (row.type == PariharaType.PDF) row.content else "",
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "updatedBy" to normalizedEmail
                    )
                    if (!isExisting) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                        payload["createdBy"] = normalizedEmail
                    }
                    val docRef = col.document(row.id)
                    if (mergeExisting) {
                        batch.set(docRef, payload, SetOptions.merge())
                    } else {
                        batch.set(docRef, payload)
                    }
                }
                batch.commit().await()
                importedCount += chunk.size
            } catch (t: Throwable) {
                failedBatches += 1
                lastError = t.message ?: "Batch commit failed."
                Log.w(TAG, "CSV batch ${idx + 1} failed", t)
            }
        }

        return BatchImportResult(importedCount, failedBatches, lastError)
    }
}
