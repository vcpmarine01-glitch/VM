package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Article
import com.example.data.model.CollectionRun
import com.example.data.model.MonitoredSource
import com.example.data.model.PdfReportRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MaritimeRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required for Firestore sync.")

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_${System.currentTimeMillis()}" }

    fun observeArticles(uid: String): Flow<List<Article>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/articles"
        emitAll(
            db.collection("users").document(uid).collection("articles")
                .orderBy("publishedAtMs", Query.Direction.DESCENDING)
                .limit(1000)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Article::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSources(uid: String): Flow<List<MonitoredSource>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/sources"
        emitAll(
            db.collection("users").document(uid).collection("sources")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MonitoredSource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRuns(uid: String): Flow<List<CollectionRun>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/runs"
        emitAll(
            db.collection("users").document(uid).collection("runs")
                .orderBy("startedAtMs", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CollectionRun::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeReports(uid: String): Flow<List<PdfReportRecord>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/reports"
        emitAll(
            db.collection("users").document(uid).collection("reports")
                .orderBy("generatedAtMs", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PdfReportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveArticle(article: Article): Result<Unit> {
        var docPath = "users/unauth/articles"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(article.id)
            val docRef = db.collection("users").document(uid).collection("articles").document(id)
            docPath = docRef.path
            // The rules refuse a second set() because createdAt would change
            if (docRef.get().await().exists()) return Result.success(Unit)
            val payload = mapOf(
                "userId" to uid,
                "url" to article.url.take(1000),
                "normalizedUrl" to article.normalizedUrl.take(1000),
                "titleFr" to article.titleFr.take(500),
                "titleAr" to article.titleAr.take(500),
                "summaryFr" to article.summaryFr.take(2000),
                "summaryAr" to article.summaryAr.take(2000),
                "sourceName" to article.sourceName.take(150),
                "volume" to article.volume,
                "language" to article.language,
                "reliability" to article.reliability,
                "verification" to article.verification,
                "country" to article.country.take(100),
                "region" to article.region.take(100),
                "category" to article.category.take(120),
                "briefingWindow" to article.briefingWindow.take(20),
                "imageUrl" to article.imageUrl?.take(1200),
                "breaking" to article.breaking,
                "bookmarked" to article.bookmarked,
                "publishedAtMs" to article.publishedAtMs.coerceAtLeast(1L),
                "latitude" to article.latitude?.takeIf { it in -90.0..90.0 },
                "longitude" to article.longitude?.takeIf { it in -180.0..180.0 },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(articleId: String, newValue: Boolean): Result<Unit> {
        var docPath = "users/unauth/articles/$articleId"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(articleId)
            val docRef = db.collection("users").document(uid).collection("articles").document(id)
            docPath = docRef.path
            docRef.update(
                mapOf("bookmarked" to newValue, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteArticle(articleId: String): Result<Unit> {
        var docPath = "users/unauth/articles/$articleId"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(articleId)
            val docRef = db.collection("users").document(uid).collection("articles").document(id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSource(source: MonitoredSource): Result<Unit> {
        var docPath = "users/unauth/sources"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(source.id)
            val docRef = db.collection("users").document(uid).collection("sources").document(id)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to source.name.take(150),
                "url" to source.url.take(1000),
                "rssUrl" to source.rssUrl?.take(1000),
                "platform" to source.platform,
                "volume" to source.volume,
                "country" to source.country.take(100),
                "region" to source.region.take(100),
                "language" to source.language.take(30),
                "reliability" to source.reliability,
                "priority" to source.priority,
                "enabled" to source.enabled,
                "lastStatus" to source.lastStatus.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSourceToggle(sourceId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/unauth/sources/$sourceId"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(sourceId)
            val docRef = db.collection("users").document(uid).collection("sources").document(id)
            docPath = docRef.path
            docRef.update(
                mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSourceStatus(sourceId: String, status: String): Result<Unit> {
        var docPath = "users/unauth/sources/$sourceId"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(sourceId)
            val docRef = db.collection("users").document(uid).collection("sources").document(id)
            docPath = docRef.path
            docRef.update(
                mapOf("lastStatus" to status.take(120), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSource(sourceId: String): Result<Unit> {
        var docPath = "users/unauth/sources/$sourceId"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(sourceId)
            val docRef = db.collection("users").document(uid).collection("sources").document(id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logCollectionRun(
        windowLabel: String,
        fetched: Int,
        kept: Int,
        failed: Int
    ): Result<Unit> {
        var docPath = "users/unauth/runs"
        return try {
            val uid = requireUserId()
            val id = "run_${System.currentTimeMillis()}"
            val docRef = db.collection("users").document(uid).collection("runs").document(id)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "windowLabel" to windowLabel.take(60),
                "fetchedCount" to fetched.toLong().coerceAtLeast(0L),
                "keptCount" to kept.toLong().coerceAtLeast(0L),
                "failedSources" to failed.toLong().coerceAtLeast(0L),
                "startedAtMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logReportRecord(record: PdfReportRecord): Result<Unit> {
        var docPath = "users/unauth/reports"
        return try {
            val uid = requireUserId()
            val id = sanitizeDocId(record.id.ifBlank { "rep_${System.currentTimeMillis()}" })
            val docRef = db.collection("users").document(uid).collection("reports").document(id)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to record.title.take(200),
                "windowLabel" to record.windowLabel.take(60),
                "articleCount" to record.articleCount.coerceAtLeast(0L),
                "volumesIncluded" to record.volumesIncluded.take(120),
                "fileName" to record.fileName.take(200),
                "generatedAtMs" to record.generatedAtMs.coerceAtLeast(1L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
