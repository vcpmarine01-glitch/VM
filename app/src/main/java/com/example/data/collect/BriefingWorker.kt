package com.example.data.collect

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.firebase.GeminiIntelligenceService
import com.example.data.firebase.configureAppCheck
import com.example.data.model.Article
import com.example.data.model.DefaultFeedsAndKeywords
import com.example.data.model.RawFeedItem
import com.example.data.model.VerificationStatus
import com.example.data.model.VolumeId
import com.example.data.network.RssCollectorService
import com.example.data.notifications.BriefingNotificationScheduler
import com.example.data.repository.AppPreferences
import com.example.data.repository.MaritimeRepository
import com.example.data.repository.PreferencesStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/** Collects news at a check time, even when the app is closed. Needs Google sign-in. */
class BriefingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        collect()
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        if (runAttemptCount < 2) Result.retry() else Result.failure()
    }

    private suspend fun collect() {
        configureAppCheck(applicationContext, null)
        val uid = Firebase.auth.currentUser?.uid ?: return
        val store = PreferencesStore(applicationContext)
        val prefs = store.preferencesFlow.first()
        val repo = MaritimeRepository(applicationContext)
        val rss = RssCollectorService()
        val gemini = GeminiIntelligenceService()

        val sources = repo.observeSources(uid).first().ifEmpty { DefaultFeedsAndKeywords.defaultSources }
        val known = repo.observeArticles(uid).first().map { it.normalizedUrl }.toSet()
        val rejected = store.rejectedUrls()
        val window = rss.currentBriefingWindowLabel(scheduleTimes = prefs.checkTimes)
        val since = (prefs.lastCheckEpochMs.takeIf { it > 0L } ?: (System.currentTimeMillis() - DAY_MS / 2)) - DAY_MS / 2

        val outcome = rss.collectLiveFeeds(
            sources = sources,
            selectedVolumes = VolumeId.entries.toSet(),
            customKeywords = prefs.customKeywords.toList(),
            cutoffEpochMs = since
        )
        val fresh = outcome.filteredItems.filter { it.normalizedUrl !in known && it.normalizedUrl !in rejected }

        val saved = mutableListOf<Article>()
        val newlyRejected = mutableListOf<String>()
        val untranslated = mutableListOf<Article>()
        for (batch in fresh.take(60).chunked(3)) {
            val results = coroutineScope {
                batch.map { item -> async { item to gemini.classifyAndTranslateItem(item, window, uid) } }.awaitAll()
            }
            for ((item, result) in results) {
                val article = result.getOrNull()
                if (result.isFailure) {
                    untranslated.add(pending(item, window, uid))
                } else if (article == null) {
                    newlyRejected.add(item.normalizedUrl)
                } else if (repo.saveArticle(article).isSuccess) {
                    saved.add(article)
                }
            }
        }
        // Beyond the AI limit, keep the headlines unclassified so nothing is lost
        fresh.drop(60).take(300).forEach { untranslated.add(pending(it, window, uid)) }
        gemini.translateArticles(untranslated).forEach { article ->
            if (repo.saveArticle(article).isSuccess) saved.add(article)
        }

        store.addRejectedUrls(newlyRejected)
        if (outcome.fetchedCount > 0) store.updateLastCheck(System.currentTimeMillis(), window)
        repo.logCollectionRun(window, outcome.fetchedCount, saved.size, outcome.failedSourceIds.size)
        notifyResult(saved, prefs)
    }

    private fun notifyResult(saved: List<Article>, prefs: AppPreferences) {
        if (saved.isEmpty() || !prefs.notificationsEnabled) return
        val urgent = saved.filter { matchesAlertRule(it, prefs) }
        val count = if (prefs.isArabic) "${saved.size} خبر جديد" else "${saved.size} nouveaux articles"
        val title = if (urgent.isEmpty()) count else "⚠ ${urgent.size} • $count"
        val top = (urgent.ifEmpty { saved }).first()
        BriefingNotificationScheduler.showResultNotification(
            applicationContext, title, if (prefs.isArabic) top.titleAr else top.titleFr
        )
    }

    private fun matchesAlertRule(article: Article, prefs: AppPreferences): Boolean {
        val text = "${article.titleFr} ${article.titleAr}".lowercase()
        fun has(vararg words: String) = words.any { text.contains(it) }
        return (prefs.alertVol01 && article.volume == VolumeId.VOL_01.name) ||
            (prefs.alertNato && has("otan", "nato", "الناتو")) ||
            (prefs.alertSubmarines && has("sous-marin", "submarine", "غواصة")) ||
            (prefs.alertIncidents && (article.breaking || has("détroit", "attaque", "مضيق", "هجوم")))
    }

    private fun pending(item: RawFeedItem, window: String, uid: String) = Article(
        id = "art_${kotlin.math.abs(item.normalizedUrl.hashCode())}_${item.publishedAtMs % 100000}",
        userId = uid,
        url = item.url,
        normalizedUrl = item.normalizedUrl,
        titleFr = item.title,
        titleAr = item.title,
        summaryFr = item.description.ifBlank { item.title },
        summaryAr = item.description.ifBlank { item.title },
        sourceName = item.sourceName,
        volume = (item.suggestedVolume ?: VolumeId.VOL_04).name,
        language = item.language.uppercase().takeIf { it in listOf("FR", "AR", "EN", "ES", "PT") } ?: "OTHER",
        reliability = item.sourceReliability.name,
        verification = VerificationStatus.PENDING.name,
        briefingWindow = window,
        imageUrl = item.imageUrl,
        publishedAtMs = item.publishedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
    )

    companion object {
        private const val DAY_MS = 24L * 3600L * 1000L

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<BriefingWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("briefing_collection", ExistingWorkPolicy.KEEP, request)
        }
    }
}
