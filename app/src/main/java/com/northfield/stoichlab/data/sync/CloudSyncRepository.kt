package com.northfield.stoichlab.data.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.stoichlab.BuildConfig
import com.northfield.stoichlab.R
import com.northfield.stoichlab.data.local.LabWorkbookEntity
import com.northfield.stoichlab.data.local.ReactionPresetEntity
import com.northfield.stoichlab.data.local.SavedTitrationEntity
import com.northfield.stoichlab.data.local.StoichLabDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class SyncState(
    val isFirebaseConfigured: Boolean = false,
    val signedInEmail: String? = null,
    val uid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncMessage: String? = null,
)

class CloudSyncRepository(
    private val context: Context,
    private val dao: StoichLabDao,
) {
    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    init {
        refreshAuthSnapshot()
    }

    fun refreshAuthSnapshot() {
        val available = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!available) {
            _syncState.update { it.copy(isFirebaseConfigured = false, signedInEmail = null, uid = null) }
            return
        }
        val auth = getTenantAuth()
        val user = auth?.currentUser
        _syncState.update {
            it.copy(
                isFirebaseConfigured = auth != null,
                signedInEmail = user?.email ?: user?.displayName,
                uid = user?.uid,
            )
        }
    }

    private fun getTenantAuth(): FirebaseAuth? = runCatching {
        FirebaseAuth.getInstance().apply {
            setTenantId(BuildConfig.FIREBASE_TENANT_ID)
        }
    }.getOrNull()

    private fun getNamedFirestore(): FirebaseFirestore? = runCatching {
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
    }.getOrNull()

    suspend fun signInWithGoogle(activity: Activity): Result<String> = withContext(Dispatchers.IO) {
        val auth = getTenantAuth()
            ?: return@withContext Result.failure(IllegalStateException("Firebase not provisioned in this build."))
        val clientIdRes = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (clientIdRes == 0) {
            return@withContext Result.failure(IllegalStateException("Missing Google Web Client ID configuration."))
        }
        val webClientId = context.getString(clientIdRes)
        if (webClientId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Google Web Client ID is empty."))
        }

        return@withContext runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val label = authResult.user?.email ?: authResult.user?.uid ?: "Signed in"
                refreshAuthSnapshot()
                label
            } else {
                error("Unsupported credential response.")
            }
        }
    }

    fun signOut() {
        getTenantAuth()?.signOut()
        refreshAuthSnapshot()
    }

    suspend fun syncRecords(): Result<Int> = withContext(Dispatchers.IO) {
        val auth = getTenantAuth()
        val db = getNamedFirestore()
        val uid = auth?.currentUser?.uid
        if (auth == null || db == null || uid == null) {
            return@withContext Result.failure(IllegalStateException("Sign in with Google to sync to cloud."))
        }
        _syncState.update { it.copy(isSyncing = true) }
        return@withContext runCatching {
            val count = pushLocalRecords(db, uid)
            pullRemoteRecords(db, uid)
            db.collection("users").document(uid)
                .collection("preferences").document("app_settings")
                .set(
                    mapOf("lastSyncedAt" to System.currentTimeMillis(), "app" to context.getString(R.string.app_name)),
                    SetOptions.merge(),
                ).await()

            _syncState.update {
                it.copy(isSyncing = false, lastSyncMessage = "Synced $count records")
            }
            count
        }.onFailure { err ->
            _syncState.update { it.copy(isSyncing = false, lastSyncMessage = err.message) }
        }
    }

    private suspend fun pushLocalRecords(db: FirebaseFirestore, uid: String): Int {
        var count = 0
        dao.getAllWorkbooks().forEach { w ->
            db.collection("users").document(uid)
                .collection("records").document("lab_workbooks")
                .collection("items").document(w.id)
                .set(workbookToMap(w), SetOptions.merge())
                .await()
            count++
        }
        dao.getAllTitrations().forEach { t ->
            db.collection("users").document(uid)
                .collection("records").document("saved_titrations")
                .collection("items").document(t.id)
                .set(titrationToMap(t), SetOptions.merge())
                .await()
            count++
        }
        return count
    }

    private suspend fun pullRemoteRecords(db: FirebaseFirestore, uid: String) {
        val localWorkbooks = dao.getAllWorkbooks().associateBy { it.id }
        val remoteWorkbooks = recordsCollection(db, uid, "lab_workbooks").get().await()
        val mergedWorkbooks = remoteWorkbooks.documents.mapNotNull { doc ->
            parseWorkbookIfNewer(doc.id, doc.data, localWorkbooks[doc.id]?.updatedAtMillis ?: -1L)
        }
        if (mergedWorkbooks.isNotEmpty()) dao.upsertWorkbooks(mergedWorkbooks)

        val localTitrations = dao.getAllTitrations().associateBy { it.id }
        val remoteTitrations = recordsCollection(db, uid, "saved_titrations").get().await()
        val mergedTitrations = remoteTitrations.documents.mapNotNull { doc ->
            parseTitrationIfNewer(doc.id, doc.data, localTitrations[doc.id]?.updatedAtMillis ?: -1L)
        }
        if (mergedTitrations.isNotEmpty()) dao.upsertTitrations(mergedTitrations)
    }

    private fun recordsCollection(db: FirebaseFirestore, uid: String, collection: String) =
        db.collection("users").document(uid)
            .collection("records").document(collection)
            .collection("items")

    private fun parseWorkbookIfNewer(id: String, data: Map<String, Any>?, localTs: Long): LabWorkbookEntity? {
        val map = data ?: return null
        val title = map["title"] as? String ?: return null
        val remoteTs = (map["updatedAtMillis"] as? Number)?.toLong() ?: 0L
        if (remoteTs <= localTs) return null
        return LabWorkbookEntity(
            id = id,
            title = title,
            formula = (map["formula"] as? String).orEmpty(),
            molarMassGPerMol = (map["molarMassGPerMol"] as? Number)?.toDouble() ?: 0.0,
            equation = (map["equation"] as? String).orEmpty(),
            limitingReagent = (map["limitingReagent"] as? String).orEmpty(),
            theoreticalYieldG = (map["theoreticalYieldG"] as? Number)?.toDouble() ?: 0.0,
            percentYield = (map["percentYield"] as? Number)?.toDouble(),
            notes = (map["notes"] as? String).orEmpty(),
            updatedAtMillis = remoteTs,
        )
    }

    private fun parseTitrationIfNewer(id: String, data: Map<String, Any>?, localTs: Long): SavedTitrationEntity? {
        val map = data ?: return null
        val title = map["title"] as? String ?: return null
        val remoteTs = (map["updatedAtMillis"] as? Number)?.toLong() ?: 0L
        if (remoteTs <= localTs) return null
        return SavedTitrationEntity(
            id = id,
            title = title,
            systemName = (map["systemName"] as? String).orEmpty(),
            analyteMolarity = (map["analyteMolarity"] as? Number)?.toDouble() ?: 0.1,
            analyteVolumeMl = (map["analyteVolumeMl"] as? Number)?.toDouble() ?: 25.0,
            titrantMolarity = (map["titrantMolarity"] as? Number)?.toDouble() ?: 0.1,
            pka = (map["pka"] as? Number)?.toDouble() ?: 4.76,
            eqVolumeMl = (map["eqVolumeMl"] as? Number)?.toDouble() ?: 25.0,
            eqPh = (map["eqPh"] as? Number)?.toDouble() ?: 7.0,
            indicator = (map["indicator"] as? String).orEmpty(),
            updatedAtMillis = remoteTs,
        )
    }

    suspend fun deleteRemoteRecord(id: String, isTitration: Boolean) = withContext(Dispatchers.IO) {
        val auth = getTenantAuth() ?: return@withContext
        val db = getNamedFirestore() ?: return@withContext
        val uid = auth.currentUser?.uid ?: return@withContext
        val col = if (isTitration) "saved_titrations" else "lab_workbooks"
        runCatching {
            db.collection("users").document(uid)
                .collection("records").document(col)
                .collection("items").document(id)
                .delete()
                .await()
        }
    }

    private fun workbookToMap(w: LabWorkbookEntity): Map<String, Any?> = mapOf(
        "id" to w.id,
        "title" to w.title,
        "formula" to w.formula,
        "molarMassGPerMol" to w.molarMassGPerMol,
        "equation" to w.equation,
        "limitingReagent" to w.limitingReagent,
        "theoreticalYieldG" to w.theoreticalYieldG,
        "percentYield" to w.percentYield,
        "notes" to w.notes,
        "updatedAtMillis" to w.updatedAtMillis,
    )

    private fun titrationToMap(t: SavedTitrationEntity): Map<String, Any?> = mapOf(
        "id" to t.id,
        "title" to t.title,
        "systemName" to t.systemName,
        "analyteMolarity" to t.analyteMolarity,
        "analyteVolumeMl" to t.analyteVolumeMl,
        "titrantMolarity" to t.titrantMolarity,
        "pka" to t.pka,
        "eqVolumeMl" to t.eqVolumeMl,
        "eqPh" to t.eqPh,
        "indicator" to t.indicator,
        "updatedAtMillis" to t.updatedAtMillis,
    )

    suspend fun saveReactionPreset(preset: ReactionPresetEntity) {
        dao.upsertPreset(preset)
    }
}
