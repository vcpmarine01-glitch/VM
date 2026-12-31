package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.GeminiIntelligenceService
import com.example.data.model.Article
import com.example.data.model.CollectionRun
import com.example.data.model.DefaultFeedsAndKeywords
import com.example.data.model.DirectoryEntry
import com.example.data.model.MaritimeCopy
import com.example.data.model.MonitoredSource
import com.example.data.model.PdfReportRecord
import com.example.data.model.PriorityLevel
import com.example.data.model.ReliabilityGrade
import com.example.data.model.SourcePlatform
import com.example.data.model.VerificationStatus
import com.example.data.model.VolumeId
import com.example.data.network.CountdownInfo
import com.example.data.network.RssCollectorService
import com.example.data.network.UrlSafety
import com.example.data.pdf.BulletinPdfGenerator
import com.example.data.pdf.GeneratedPdfResult
import com.example.data.repository.AppPreferences
import com.example.data.repository.MaritimeRepository
import com.example.data.repository.PreferencesStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

data class MainUiState(
    val articles: List<Article> = emptyList(),
    val sources: List<MonitoredSource> = DefaultFeedsAndKeywords.defaultSources,
    val runs: List<CollectionRun> = emptyList(),
    val reports: List<PdfReportRecord> = emptyList(),
    val selectedVolumes: Set<VolumeId> = VolumeId.entries.toSet(),
    val isCollecting: Boolean = false,
    val collectionStatus: String? = null,
    val failedSourceIds: List<String> = emptyList(),
    val isAnalyzingUrl: Boolean = false,
    val urlAnalyzerResult: String? = null,
    val urlAnalyzerError: String? = null,
    val isGeneratingPdf: Boolean = false,
    val lastPdfResult: GeneratedPdfResult? = null,
    val countdown: CountdownInfo = CountdownInfo("12:00", "00:00:00"),
    val currentWindowLabel: String = "12:00",
    val errorBanner: String? = null,
    val infoBanner: String? = null,
    val isCheckingSources: Boolean = false,
    val resolvedYoutubeRss: String? = null,
    val isResolvingYoutube: Boolean = false,
    val filterFromDateMs: Long? = null,
    val filterToDateMs: Long? = null,
    val filterBriefingWindow: String? = null,
    val lastCollectedArticleIds: Set<String> = emptySet()
)

class MainViewModel(
    private val appContext: Context,
    private val userId: String?
) : ViewModel() {

    private val prefsStore = PreferencesStore(appContext)
    private val rssService = RssCollectorService()
    private val geminiService = GeminiIntelligenceService()
    private val pdfGenerator = BulletinPdfGenerator(appContext)
    private val repository: MaritimeRepository? =
        if (!userId.isNullOrBlank()) MaritimeRepository(appContext) else null

    val preferences: StateFlow<AppPreferences> = prefsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    private val _uiState = MutableStateFlow(
        MainUiState(
            countdown = rssService.nextBriefingCountdown(),
            currentWindowLabel = rssService.currentBriefingWindowLabel()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var lastAutoWindowTriggered: String? = null
    private var collectorJob: Job? = null
    private var defaultsSeeded = false

    init {
        startCountdownTicker()
        observeNotificationSchedule()
        if (!userId.isNullOrBlank() && repository != null) {
            observeFirestoreData(userId, repository)
        }
    }

    private fun observeNotificationSchedule() {
        viewModelScope.launch {
            var lastKey: Pair<List<String>, Boolean>? = null
            prefsStore.preferencesFlow.collect { prefs ->
                val key = prefs.checkTimes to prefs.notificationsEnabled
                if (key != lastKey) {
                    lastKey = key
                    com.example.data.notifications.BriefingNotificationScheduler.scheduleAll(
                        context = appContext,
                        times = prefs.checkTimes,
                        enabled = prefs.notificationsEnabled
                    )
                }
            }
        }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                val nowMs = System.currentTimeMillis()
                val slots = preferences.value.checkTimes
                val next = rssService.nextBriefingCountdown(nowMs, slots)
                val active = rssService.currentBriefingWindowLabel(nowMs, slots)
                _uiState.update { it.copy(countdown = next, currentWindowLabel = active) }
                if (preferences.value.autoCollect && lastAutoWindowTriggered != active && !_uiState.value.isCollecting) {
                    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(MaritimeCopy.TIMEZONE_ID)).apply {
                        timeInMillis = nowMs
                    }
                    val hhMm = com.example.data.notifications.BriefingNotificationScheduler.formatSlot(
                        cal.get(java.util.Calendar.HOUR_OF_DAY),
                        cal.get(java.util.Calendar.MINUTE)
                    )
                    if (hhMm in slots) {
                        lastAutoWindowTriggered = hhMm
                        triggerLiveCollection()
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun observeFirestoreData(uid: String, repo: MaritimeRepository) {
        viewModelScope.launch {
            repo.observeArticles(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _uiState.update { it.copy(errorBanner = (fsError ?: error).localizedMessage) }
                }
                .collect { list ->
                    _uiState.update { it.copy(articles = list) }
                }
        }
        viewModelScope.launch {
            repo.observeSources(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Source stream error", error)
                }
                .collect { list ->
                    if (list.isEmpty() && !defaultsSeeded) {
                        defaultsSeeded = true
                        DefaultFeedsAndKeywords.defaultSources.forEach { src ->
                            viewModelScope.launch { repo.saveSource(src.copy(userId = uid)) }
                        }
                    }
                    _uiState.update { state ->
                        state.copy(sources = if (list.isEmpty()) DefaultFeedsAndKeywords.defaultSources else list)
                    }
                }
        }
        viewModelScope.launch {
            repo.observeRuns(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Runs stream error", error)
                }
                .collect { list ->
                    _uiState.update { it.copy(runs = list) }
                }
        }
        viewModelScope.launch {
            repo.observeReports(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Reports stream error", error)
                }
                .collect { list ->
                    _uiState.update { it.copy(reports = list) }
                }
        }
    }

    fun toggleVolumeFilter(volume: VolumeId) {
        _uiState.update { state ->
            val updated = state.selectedVolumes.toMutableSet()
            if (updated.contains(volume) && updated.size > 1) updated.remove(volume)
            else updated.add(volume)
            state.copy(selectedVolumes = updated)
        }
    }

    fun triggerLiveCollection(
        volumesOverride: Set<VolumeId>? = null,
        retryFailedOnly: Boolean = false
    ) {
        if (_uiState.value.isCollecting) return
        collectorJob?.cancel()
        collectorJob = viewModelScope.launch {
            val isAr = preferences.value.isArabic
            val activeVolumes = volumesOverride ?: _uiState.value.selectedVolumes
            val candidateSources = if (retryFailedOnly && _uiState.value.failedSourceIds.isNotEmpty()) {
                _uiState.value.sources.filter { it.id in _uiState.value.failedSourceIds }
            } else {
                _uiState.value.sources
            }
            val customFrom = _uiState.value.filterFromDateMs
            val customTo = _uiState.value.filterToDateMs
            val hasCustomRange = customFrom != null || customTo != null
            val cutoffMs = customFrom
                // Look 12 h further back: feeds often publish late. Saved URLs are skipped anyway.
                ?: preferences.value.lastCheckEpochMs
                    .takeIf { it > 0L && repository != null && !retryFailedOnly }
                    ?.minus(12L * 3600L * 1000L)
                ?: (System.currentTimeMillis() - 24L * 3600L * 1000L)
            val windowLabel = rssService.currentBriefingWindowLabel(
                scheduleTimes = preferences.value.checkTimes
            )

            _uiState.update {
                it.copy(
                    isCollecting = true,
                    errorBanner = null,
                    infoBanner = null,
                    collectionStatus = if (isAr) "جارٍ جمع الأخبار..." else "Collecte en cours..."
                )
            }

            try {
                val outcome = rssService.collectLiveFeeds(
                    sources = candidateSources,
                    selectedVolumes = activeVolumes,
                    customKeywords = preferences.value.customKeywords.toList(),
                    cutoffEpochMs = cutoffMs,
                    maxEpochMs = customTo,
                    strictDateRange = hasCustomRange,
                    onProgress = { step ->
                        _uiState.update { it.copy(collectionStatus = step) }
                    }
                )

                val rejected = prefsStore.rejectedUrls()
                val newlyRejected = mutableListOf<String>()
                val untranslated = mutableListOf<Article>()
                val existingUrls = _uiState.value.articles.map { it.normalizedUrl }.toMutableSet()
                val allFreshCandidates = outcome.filteredItems
                    .filter { it.normalizedUrl !in existingUrls && it.normalizedUrl !in rejected }
                // Prioritize naval & military items strictly first; classify up to 60 with Gemini in small batches of 3
                val aiCandidates = allFreshCandidates.take(60)
                val overflowNavalCandidates = allFreshCandidates.drop(60).take(300)

                val collectedArticles = mutableListOf<Article>()
                // Only articles that Gemini judged relevant may introduce new sources
                val aiAccepted = mutableListOf<Article>()
                var aiErrorMessage: String? = null
                var aiFailureCount = 0
                val ownerUid = userId ?: "local"

                var processedCount = 0
                for (batch in aiCandidates.chunked(3)) {
                    _uiState.update {
                        it.copy(
                            collectionStatus = if (isAr) {
                                "تصنيف وترجمة بحرية (${processedCount + 1}/${aiCandidates.size})"
                            } else {
                                "IA navale & traduction (${processedCount + 1}/${aiCandidates.size})"
                            }
                        )
                    }
                    val batchResults = coroutineScope {
                        batch.map { rawItem ->
                            async {
                                rawItem to geminiService.classifyAndTranslateItem(
                                    item = rawItem,
                                    briefingWindow = windowLabel,
                                    ownerUid = ownerUid
                                )
                            }
                        }.awaitAll()
                    }
                    for ((rawItem, aiResult) in batchResults) {
                        processedCount += 1
                        aiResult.fold(
                            onSuccess = { art ->
                                if (art == null) newlyRejected.add(rawItem.normalizedUrl)
                                if (art != null) {
                                    collectedArticles.add(art)
                                    aiAccepted.add(art)
                                    existingUrls.add(art.normalizedUrl)
                                    if (repository != null && !userId.isNullOrBlank()) {
                                        repository.saveArticle(art)
                                    }
                                }
                            },
                            onFailure = { e ->
                                aiFailureCount += 1
                                aiErrorMessage = GeminiIntelligenceService.describeAiError(e)
                                val fallbackArt = Article(
                                    id = "art_${kotlin.math.abs(rawItem.normalizedUrl.hashCode())}_${rawItem.publishedAtMs % 100000}",
                                    userId = ownerUid,
                                    url = rawItem.url,
                                    normalizedUrl = rawItem.normalizedUrl,
                                    titleFr = rawItem.title,
                                    titleAr = rawItem.title,
                                    summaryFr = rawItem.description.ifBlank { rawItem.title },
                                    summaryAr = rawItem.description.ifBlank { rawItem.title },
                                    sourceName = rawItem.sourceName,
                                    volume = (rawItem.suggestedVolume ?: VolumeId.VOL_04).name,
                                    language = rawItem.language.uppercase().takeIf { it in listOf("FR", "AR", "EN", "ES", "PT") } ?: "OTHER",
                                    reliability = rawItem.sourceReliability.name,
                                    verification = VerificationStatus.PENDING.name,
                                    briefingWindow = windowLabel,
                                    imageUrl = rawItem.imageUrl,
                                    publishedAtMs = rawItem.publishedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                                )
                                untranslated.add(fallbackArt)
                                existingUrls.add(fallbackArt.normalizedUrl)
                            }
                        )
                    }
                }

                // Preserve additional verified naval/military headlines beyond the AI batch cap so nothing important is lost
                overflowNavalCandidates.forEach { rawItem ->
                    if (rawItem.normalizedUrl !in existingUrls) {
                        val pendingArt = Article(
                            id = "art_${kotlin.math.abs(rawItem.normalizedUrl.hashCode())}_${rawItem.publishedAtMs % 100000}",
                            userId = ownerUid,
                            url = rawItem.url,
                            normalizedUrl = rawItem.normalizedUrl,
                            titleFr = rawItem.title,
                            titleAr = rawItem.title,
                            summaryFr = rawItem.description.ifBlank { rawItem.title },
                            summaryAr = rawItem.description.ifBlank { rawItem.title },
                            sourceName = rawItem.sourceName,
                            volume = (rawItem.suggestedVolume ?: VolumeId.VOL_04).name,
                            language = rawItem.language.uppercase().takeIf { it in listOf("FR", "AR", "EN", "ES", "PT") } ?: "OTHER",
                            reliability = rawItem.sourceReliability.name,
                            verification = VerificationStatus.PENDING.name,
                            briefingWindow = windowLabel,
                            imageUrl = rawItem.imageUrl,
                            publishedAtMs = rawItem.publishedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                        )
                        untranslated.add(pendingArt)
                        existingUrls.add(pendingArt.normalizedUrl)
                    }
                }

                _uiState.update { it.copy(collectionStatus = if (isAr) "جارٍ الترجمة..." else "Traduction...") }
                geminiService.translateArticles(untranslated).forEach { art ->
                    collectedArticles.add(art)
                    if (repository != null && !userId.isNullOrBlank()) {
                        repository.saveArticle(art)
                    }
                }

                prefsStore.addRejectedUrls(newlyRejected)
                // Partial runs must not move the time window forward
                if (!retryFailedOnly && !hasCustomRange && outcome.fetchedCount > 0 &&
                    activeVolumes.size == VolumeId.entries.size
                ) {
                    prefsStore.updateLastCheck(System.currentTimeMillis(), windowLabel)
                }

                if (repository != null && !userId.isNullOrBlank()) {
                    repository.logCollectionRun(
                        windowLabel = windowLabel,
                        fetched = outcome.fetchedCount,
                        kept = collectedArticles.size,
                        failed = outcome.failedSourceIds.size
                    )
                } else {
                    val run = CollectionRun(
                        id = "run_${System.currentTimeMillis()}",
                        userId = "local",
                        windowLabel = windowLabel,
                        fetchedCount = outcome.fetchedCount.toLong(),
                        keptCount = collectedArticles.size.toLong(),
                        failedSources = outcome.failedSourceIds.size.toLong(),
                        startedAtMs = System.currentTimeMillis()
                    )
                    _uiState.update { state ->
                        val merged = (collectedArticles + state.articles)
                            .distinctBy { it.normalizedUrl }
                            .sortedByDescending { it.publishedAtMs }
                        state.copy(articles = merged, runs = listOf(run) + state.runs)
                    }
                }

                val newSourceCount = addDiscoveredSources(aiAccepted)

                val summaryMsg = if (isAr) {
                    "تم جلب ${outcome.fetchedCount} عنصراً، وحفظ ${collectedArticles.size} خبراً (${outcome.failedSourceIds.size} مصدر فشل)."
                } else {
                    "${outcome.fetchedCount} éléments scannés • ${collectedArticles.size} nouveaux articles retenus • ${outcome.failedSourceIds.size} échec(s)."
                }

                _uiState.update {
                    it.copy(
                        isCollecting = false,
                        collectionStatus = null,
                        failedSourceIds = outcome.failedSourceIds,
                        lastCollectedArticleIds = collectedArticles.map { a -> a.id }.toSet(),
                        infoBanner = if (newSourceCount == 0) summaryMsg else {
                            summaryMsg + if (isAr) " • مصادر جديدة: $newSourceCount" else " • $newSourceCount nouvelle(s) source(s)"
                        },
                        errorBanner = aiErrorMessage?.let { msg ->
                            if (isAr) {
                                "تنبيه الذكاء الاصطناعي ($aiFailureCount/${aiCandidates.size}): $msg"
                            } else {
                                "IA Gemini ($aiFailureCount/${aiCandidates.size}) : $msg"
                            }
                        }
                    )
                }

                if (preferences.value.autoPdf && collectedArticles.isNotEmpty()) {
                    generatePdfBulletin(activeVolumes)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Collection failed", e)
                _uiState.update {
                    it.copy(
                        isCollecting = false,
                        collectionStatus = null,
                        errorBanner = e.localizedMessage ?: "Collection error"
                    )
                }
            }
        }
    }

    /** Adds up to 5 new publishers per run to the sources database. */
    private suspend fun addDiscoveredSources(articles: List<Article>): Int {
        var added = 0
        var attempts = 0
        val candidates = articles.distinctBy {
            try { java.net.URI(it.url).host?.removePrefix("www.") } catch (_: Exception) { null }
        }
        for (art in candidates) {
            if (added >= 5 || attempts >= 10) break
            val known = _uiState.value.sources
            val knownHosts = known.mapNotNull {
                try { java.net.URI(it.url).host?.removePrefix("www.") } catch (_: Exception) { null }
            }
            val host = try { java.net.URI(art.url).host?.removePrefix("www.") } catch (_: Exception) { null }
            if (host == null || host in knownHosts) continue
            attempts += 1
            val source = rssService.discoverSource(art.url, art.volumeEnum, art.language, known) ?: continue
            if (repository != null && !userId.isNullOrBlank()) {
                // Not awaited on purpose: offline, the server confirmation can take forever
                viewModelScope.launch { repository.saveSource(source.copy(userId = userId)) }
            }
            _uiState.update { it.copy(sources = it.sources + source) }
            added += 1
        }
        return added
    }

    fun analyzeUrl(rawUrl: String) {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isAnalyzingUrl = true, urlAnalyzerError = null, urlAnalyzerResult = null)
            }
            try {
                if (!UrlSafety.isSafeExternalUrl(clean)) {
                    _uiState.update {
                        it.copy(
                            isAnalyzingUrl = false,
                            urlAnalyzerError = if (preferences.value.isArabic) {
                                "رابط غير مسموح به أو غير آمن (SSRF)."
                            } else {
                                "URL bloquée par la validation sécurité (SSRF)."
                            }
                        )
                    }
                    return@launch
                }
                val meta = rssService.fetchPageMetadata(clean)
                if (meta == null) {
                    _uiState.update {
                        it.copy(
                            isAnalyzingUrl = false,
                            urlAnalyzerError = if (preferences.value.isArabic) {
                                "تعذّر جلب محتوى الرابط."
                            } else {
                                "Impossible d'extraire les métadonnées de cet URL."
                            }
                        )
                    }
                    return@launch
                }
                val res = geminiService.analyzeQuickUrl(
                    metadata = meta,
                    briefingWindow = _uiState.value.currentWindowLabel,
                    ownerUid = userId ?: "local"
                )
                res.fold(
                    onSuccess = { art ->
                        if (art == null) {
                            _uiState.update {
                                it.copy(
                                    isAnalyzingUrl = false,
                                    urlAnalyzerResult = if (preferences.value.isArabic) {
                                        "تم استبعاد المقال (خارج نطاق اليقظة البحرية/الملكية)."
                                    } else {
                                        "Article filtré (hors périmètre maritime, naval ou royal direct)."
                                    }
                                )
                            }
                        } else {
                            if (repository != null && !userId.isNullOrBlank()) {
                                repository.saveArticle(art)
                            } else {
                                _uiState.update { state ->
                                    state.copy(
                                        articles = (listOf(art) + state.articles).distinctBy { it.normalizedUrl }
                                    )
                                }
                            }
                            _uiState.update {
                                it.copy(
                                    isAnalyzingUrl = false,
                                    urlAnalyzerResult = "${art.volumeEnum.code} • ${if (preferences.value.isArabic) art.titleAr else art.titleFr}"
                                )
                            }
                        }
                    },
                    onFailure = { e ->
                        _uiState.update {
                            it.copy(
                                isAnalyzingUrl = false,
                                urlAnalyzerError = GeminiIntelligenceService.describeAiError(e)
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isAnalyzingUrl = false, urlAnalyzerError = e.localizedMessage)
                }
            }
        }
    }

    fun toggleBookmark(article: Article) {
        val next = !article.bookmarked
        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.toggleBookmark(article.id, next).onFailure { e ->
                    _uiState.update { it.copy(errorBanner = e.localizedMessage) }
                }
            }
        } else {
            _uiState.update { state ->
                state.copy(articles = state.articles.map {
                    if (it.id == article.id) it.copy(bookmarked = next) else it
                })
            }
        }
    }

    fun deleteArticle(article: Article) {
        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.deleteArticle(article.id).onFailure { e ->
                    _uiState.update { it.copy(errorBanner = e.localizedMessage) }
                }
            }
        } else {
            _uiState.update { state ->
                state.copy(articles = state.articles.filterNot { it.id == article.id })
            }
        }
    }

    fun seedRecommendedSources() {
        viewModelScope.launch {
            val defaults = DefaultFeedsAndKeywords.defaultSources
            val existingIds = _uiState.value.sources.map { it.id }.toSet()
            val merged = _uiState.value.sources + defaults.filter { it.id !in existingIds }
            if (repository != null && !userId.isNullOrBlank()) {
                defaults.filter { it.id !in existingIds }
                    .forEach { repository.saveSource(it.copy(userId = userId)) }
            } else {
                _uiState.update { it.copy(sources = merged) }
            }
            _uiState.update {
                it.copy(
                    infoBanner = if (preferences.value.isArabic) {
                        "تم تحميل ${defaults.size} مصدراً معتمداً (بما في ذلك الجزر والصخور)."
                    } else {
                        "${defaults.size} flux vérifiés chargés (îlots & présides inclus)."
                    }
                )
            }
        }
    }

    fun setDateRangeFilter(fromMs: Long?, toMs: Long?) {
        _uiState.update { it.copy(filterFromDateMs = fromMs, filterToDateMs = toMs) }
    }

    fun setCheckTimeFilter(slot: String?) {
        _uiState.update { it.copy(filterBriefingWindow = slot) }
    }

    fun clearDateRangeFilter() {
        _uiState.update {
            it.copy(filterFromDateMs = null, filterToDateMs = null, filterBriefingWindow = null)
        }
    }

    fun addSource(
        name: String,
        url: String,
        rssUrl: String?,
        platform: SourcePlatform,
        volume: VolumeId,
        country: String,
        language: String,
        reliability: ReliabilityGrade,
        priority: PriorityLevel
    ) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        val cleanRss = rssUrl?.trim()?.ifBlank { null }
        val cleanCountry = country.trim().ifBlank { "Global" }
        val cleanLang = language.trim().ifBlank { "FR" }
        val srcId = "src_${kotlin.math.abs(cleanUrl.hashCode())}_${System.currentTimeMillis() % 10000}"
        val newSrc = MonitoredSource(
            id = srcId,
            userId = userId ?: "local",
            name = cleanName,
            url = cleanUrl,
            rssUrl = cleanRss,
            platform = platform.name,
            volume = volume.name,
            country = cleanCountry,
            region = cleanCountry,
            language = cleanLang,
            reliability = reliability.name,
            priority = priority.name,
            enabled = true,
            lastStatus = "ADDED"
        )
        // Always archive every newly added source in the persistent Source Archive
        viewModelScope.launch {
            prefsStore.addCustomArchiveSource(
                DirectoryEntry(
                    id = "arc_$srcId",
                    name = cleanName,
                    url = cleanUrl,
                    rssUrl = cleanRss,
                    regionGroup = "Personnalisées",
                    country = cleanCountry,
                    language = cleanLang,
                    volume = volume,
                    reliability = reliability,
                    affiliationNote = "Source ajoutée et archivée automatiquement",
                    rssVerified = cleanRss != null
                )
            )
        }
        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.saveSource(newSrc).onFailure { e ->
                    _uiState.update { it.copy(errorBanner = e.localizedMessage) }
                }
            }
        } else {
            _uiState.update { it.copy(sources = listOf(newSrc) + it.sources) }
        }
    }

    fun importDirectoryEntry(entry: DirectoryEntry) {
        addSource(
            name = entry.name,
            url = entry.url,
            rssUrl = entry.rssUrl,
            platform = if (entry.url.contains("youtube.com")) SourcePlatform.YOUTUBE
            else if (entry.url.contains("x.com")) SourcePlatform.X_TWITTER
            else if (entry.url.contains("t.me")) SourcePlatform.TELEGRAM
            else SourcePlatform.WEB_RSS,
            volume = entry.volume,
            country = entry.country,
            language = entry.language,
            reliability = entry.reliability,
            priority = if (entry.rssVerified) PriorityLevel.P1 else PriorityLevel.P3
        )
    }

    fun importDirectoryBatch(entries: List<DirectoryEntry>) {
        val existingUrls = _uiState.value.sources.map { UrlSafety.normalizeForDedup(it.url) }.toSet()
        entries.filter { UrlSafety.normalizeForDedup(it.url) !in existingUrls }
            .forEach { importDirectoryEntry(it) }
    }

    fun toggleSourceEnabled(source: MonitoredSource) {
        val next = !source.enabled
        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch { repository.updateSourceToggle(source.id, next) }
        } else {
            _uiState.update { state ->
                state.copy(sources = state.sources.map {
                    if (it.id == source.id) it.copy(enabled = next) else it
                })
            }
        }
    }

    fun deleteSource(source: MonitoredSource) {
        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch { repository.deleteSource(source.id) }
        } else {
            _uiState.update { state ->
                state.copy(sources = state.sources.filterNot { it.id == source.id })
            }
        }
    }

    fun checkAllSourcesHealth() {
        if (_uiState.value.isCheckingSources) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSources = true) }
            val updated = _uiState.value.sources.toMutableList()
            for (i in updated.indices) {
                val src = updated[i]
                if (!src.enabled) continue
                val res = rssService.checkSourceHealth(src)
                updated[i] = src.copy(lastStatus = res.statusText)
                if (repository != null && !userId.isNullOrBlank()) {
                    repository.updateSourceStatus(src.id, res.statusText)
                }
            }
            _uiState.update { it.copy(sources = updated, isCheckingSources = false) }
        }
    }

    fun resolveYoutubeChannel(channelUrl: String) {
        if (channelUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingYoutube = true, resolvedYoutubeRss = null) }
            val rss = rssService.resolveYoutubeRss(channelUrl.trim())
            _uiState.update {
                it.copy(
                    isResolvingYoutube = false,
                    resolvedYoutubeRss = rss,
                    errorBanner = if (rss == null) "Flux RSS YouTube introuvable pour cette URL." else null
                )
            }
        }
    }

    fun generatePdfBulletin(
        volumes: Set<VolumeId> = _uiState.value.selectedVolumes,
        articlesOverride: List<Article>? = null
    ) {
        if (_uiState.value.isGeneratingPdf) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingPdf = true, errorBanner = null) }
            try {
                val fromMs = _uiState.value.filterFromDateMs
                val toMs = _uiState.value.filterToDateMs
                val checkTime = _uiState.value.filterBriefingWindow
                val scheduleTimes = preferences.value.checkTimes
                val hasRange = fromMs != null || toMs != null || !checkTime.isNullOrBlank()
                val targetArticles = articlesOverride ?: if (hasRange) {
                    _uiState.value.articles.filter { art ->
                        com.example.ui.components.matchesDateAndCheckTime(
                            article = art,
                            fromMs = fromMs,
                            toMs = toMs,
                            checkTime = checkTime,
                            scheduleTimes = scheduleTimes
                        )
                    }
                } else {
                    _uiState.value.articles
                }
                val rangeLabel = com.example.ui.components.formatDateRangeLabel(fromMs, toMs, checkTime)
                val effectiveWindowLabel = rangeLabel ?: _uiState.value.currentWindowLabel
                val result = pdfGenerator.generateBulletinPdf(
                    articles = targetArticles,
                    windowLabel = effectiveWindowLabel,
                    selectedVolumes = volumes,
                    isArabic = preferences.value.isArabic
                )
                val record = PdfReportRecord(
                    id = "rep_${System.currentTimeMillis()}",
                    userId = userId ?: "local",
                    title = MaritimeCopy.PDF_TITLE,
                    windowLabel = effectiveWindowLabel,
                    articleCount = targetArticles.count { it.volumeEnum in volumes }.toLong(),
                    volumesIncluded = volumes.joinToString(",") { it.name },
                    fileName = result.fileName,
                    generatedAtMs = System.currentTimeMillis()
                )
                if (repository != null && !userId.isNullOrBlank()) {
                    repository.logReportRecord(record)
                } else {
                    _uiState.update { it.copy(reports = listOf(record) + it.reports) }
                }
                _uiState.update {
                    it.copy(
                        isGeneratingPdf = false,
                        lastPdfResult = result,
                        infoBanner = if (result.savedToDownloads) {
                            "PDF enregistré dans Téléchargements/VeilleMaritime/${result.fileName}"
                        } else {
                            "PDF prêt : ${result.fileName}"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF generation error", e)
                _uiState.update {
                    it.copy(isGeneratingPdf = false, errorBanner = e.localizedMessage ?: "PDF error")
                }
            }
        }
    }

    fun setDarkTheme(v: Boolean) = viewModelScope.launch { prefsStore.setDarkTheme(v) }
    fun setArabic(v: Boolean) = viewModelScope.launch { prefsStore.setArabic(v) }
    fun setBilingualCards(v: Boolean) = viewModelScope.launch { prefsStore.setBilingualCards(v) }
    fun setAutoCollect(v: Boolean) = viewModelScope.launch { prefsStore.setAutoCollect(v) }
    fun setAutoPdf(v: Boolean) = viewModelScope.launch { prefsStore.setAutoPdf(v) }
    fun setNotificationsEnabled(v: Boolean) = viewModelScope.launch { prefsStore.setNotificationsEnabled(v) }
    fun addCheckTime(slot: String) = viewModelScope.launch { prefsStore.addCheckTime(slot) }
    fun updateCheckTime(oldSlot: String, newSlot: String) = viewModelScope.launch { prefsStore.updateCheckTime(oldSlot, newSlot) }
    fun removeCheckTime(slot: String) = viewModelScope.launch { prefsStore.removeCheckTime(slot) }
    fun resetCheckTimes() = viewModelScope.launch { prefsStore.resetCheckTimes() }
    fun sendTestNotification() {
        com.example.data.notifications.BriefingNotificationScheduler.showBriefingNotification(
            context = appContext,
            slotTime = _uiState.value.currentWindowLabel,
            isArabic = preferences.value.isArabic
        )
    }
    fun setAlertVol01(v: Boolean) = viewModelScope.launch { prefsStore.setAlertVol01(v) }
    fun setAlertNato(v: Boolean) = viewModelScope.launch { prefsStore.setAlertNato(v) }
    fun setAlertSubmarines(v: Boolean) = viewModelScope.launch { prefsStore.setAlertSubmarines(v) }
    fun setAlertIncidents(v: Boolean) = viewModelScope.launch { prefsStore.setAlertIncidents(v) }
    fun addCustomKeyword(kw: String) = viewModelScope.launch { prefsStore.addCustomKeyword(kw) }
    fun removeCustomKeyword(kw: String) = viewModelScope.launch { prefsStore.removeCustomKeyword(kw) }
    fun addSavedSearch(q: String) = viewModelScope.launch { prefsStore.addSavedSearch(q) }
    fun removeSavedSearch(q: String) = viewModelScope.launch { prefsStore.removeSavedSearch(q) }
    fun dismissBanners() = _uiState.update { it.copy(errorBanner = null, infoBanner = null) }
    fun clearYoutubeResolved() = _uiState.update { it.copy(resolvedYoutubeRss = null) }
    fun formatCasablanca(ms: Long): String = rssService.formatCasablancaTime(ms)
}
