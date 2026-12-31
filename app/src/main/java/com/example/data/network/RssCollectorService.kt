package com.example.data.network

import android.util.Xml
import com.example.data.model.DefaultFeedsAndKeywords
import com.example.data.model.MaritimeCopy
import com.example.data.model.MonitoredSource
import com.example.data.model.PriorityLevel
import com.example.data.model.RawFeedItem
import com.example.data.model.ReliabilityGrade
import com.example.data.model.SourceHealthResult
import com.example.data.model.VolumeId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class RssCollectorService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false) // Manual safe redirect checks prevent SSRF redirect bypass
        .build()

    private val casablancaTz: TimeZone = TimeZone.getTimeZone(MaritimeCopy.TIMEZONE_ID)

    private val rssDatePatterns = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss z",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd HH:mm:ss"
    )

    private suspend fun safeGetText(url: String, maxBytes: Int = 2 * 1024 * 1024): Pair<Int, String>? =
        withContext(Dispatchers.IO) {
            var currentUrl = url.trim()
            repeat(3) {
                if (!UrlSafety.isSafeExternalUrl(currentUrl)) return@withContext null
                val request = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", "VeilleMaritimeIntel/1.0 (+https://veillemaritime.app)")
                    .header("Accept", "application/rss+xml, application/xml, text/xml, text/html;q=0.9")
                    .build()
                try {
                    client.newCall(request).execute().use { response ->
                        val code = response.code
                        if (code in 300..399) {
                            val loc = response.header("Location") ?: return@withContext null
                            currentUrl = java.net.URI(currentUrl).resolve(loc).toString()
                            return@use
                        }
                        if (!response.isSuccessful) return@withContext code to ""
                        val body = response.body ?: return@withContext code to ""
                        val bytes = body.byteStream().use { stream ->
                            val buf = ByteArray(8192)
                            val out = java.io.ByteArrayOutputStream()
                            var total = 0
                            while (total < maxBytes) {
                                val read = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
                                if (read <= 0) break
                                out.write(buf, 0, read)
                                total += read
                            }
                            out.toByteArray()
                        }
                        return@withContext code to String(bytes, StandardCharsets.UTF_8)
                    }
                } catch (_: Exception) {
                    return@withContext null
                }
            }
            null
        }

    suspend fun collectLiveFeeds(
        sources: List<MonitoredSource>,
        selectedVolumes: Set<VolumeId>,
        customKeywords: List<String>,
        cutoffEpochMs: Long,
        maxEpochMs: Long? = null,
        strictDateRange: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): CollectionOutcome = withContext(Dispatchers.IO) {
        val activeRssSources = sources.filter {
            it.enabled && !it.rssUrl.isNullOrBlank() && it.volumeEnum in selectedVolumes
        }
        val failedIds = mutableListOf<String>()
        val rawItems = mutableListOf<RawFeedItem>()

        onProgress("RSS (${activeRssSources.size})")
        // Fetch in bounded batches so 70+ feeds stay fast and avoid exhausting Android sockets
        val sourceResults = mutableListOf<Pair<String, List<RawFeedItem>?>>()
        for (batch in activeRssSources.sortedBy { it.priorityEnum.ordinal }.chunked(12)) {
            val batchResults = coroutineScope {
                batch.map { source ->
                    async {
                        val rssUrl = source.rssUrl ?: return@async source.id to emptyList<RawFeedItem>()
                        val resp = safeGetText(rssUrl)
                        if (resp == null || resp.first !in 200..299 || resp.second.isBlank()) {
                            source.id to null
                        } else {
                            val parsed = parseRssXml(
                                xml = resp.second,
                                sourceName = source.name,
                                reliability = source.reliabilityEnum,
                                priority = source.priorityEnum,
                                language = source.language,
                                suggestedVolume = source.volumeEnum
                            )
                            source.id to parsed
                        }
                    }
                }.awaitAll()
            }
            sourceResults.addAll(batchResults)
        }

        for ((id, items) in sourceResults) {
            if (items == null) failedIds.add(id) else rawItems.addAll(items)
        }

        // Also query Bing News RSS search feeds — naval & military volumes first!
        val prioritizedVolOrder = listOf(
            VolumeId.VOL_04,
            VolumeId.VOL_01,
            VolumeId.VOL_03,
            VolumeId.VOL_02,
            VolumeId.VOL_00
        )
        val bingQueries = mutableListOf<Pair<VolumeId, String>>()
        prioritizedVolOrder.filter { it in selectedVolumes }.forEach { vol ->
            DefaultFeedsAndKeywords.bingSearchQueriesByVolume[vol].orEmpty().forEach { q ->
                bingQueries.add(vol to q)
            }
        }
        customKeywords.take(20).forEach { kw ->
            bingQueries.add(VolumeId.VOL_01 to kw)
        }

        onProgress("Bing News (${bingQueries.size})")
        val bingResults = mutableListOf<List<RawFeedItem>>()
        for (batch in bingQueries.chunked(8)) {
            val batchRes = coroutineScope {
                batch.map { (vol, q) ->
                    async {
                        val encoded = URLEncoder.encode(q, StandardCharsets.UTF_8.name())
                        val bingUrl = "https://www.bing.com/news/search?q=$encoded&format=rss"
                        val resp = safeGetText(bingUrl)
                        if (resp != null && resp.first in 200..299 && resp.second.isNotBlank()) {
                            parseRssXml(
                                xml = resp.second,
                                sourceName = "Bing News",
                                reliability = ReliabilityGrade.B,
                                priority = if (vol == VolumeId.VOL_04 || vol == VolumeId.VOL_01) PriorityLevel.P1 else PriorityLevel.P2,
                                language = if (containsArabic(q)) "AR" else "FR",
                                suggestedVolume = vol
                            )
                        } else {
                            emptyList()
                        }
                    }
                }.awaitAll()
            }
            bingResults.addAll(batchRes)
        }
        bingResults.forEach { rawItems.addAll(it) }

        // Extra source: GDELT worldwide news search. A refusal never stops the collection.
        onProgress("GDELT")
        val gdelt = collectGdelt(selectedVolumes, cutoffEpochMs, maxEpochMs)
        rawItems.addAll(gdelt.first)
        if (!gdelt.second) failedIds.add("gdelt")

        val fetchedCount = rawItems.size

        // Layer 1: Strict time window (or exact custom From -> To date range when selected)
        val withinWindow = rawItems.filter { item ->
            val ts = item.publishedAtMs
            if (strictDateRange) {
                ts > 0L && ts >= cutoffEpochMs && (maxEpochMs == null || ts <= maxEpochMs)
            } else {
                ts == 0L || (ts >= cutoffEpochMs && (maxEpochMs == null || ts <= maxEpochMs))
            }
        }
        val timeFiltered = if (strictDateRange || withinWindow.isNotEmpty()) withinWindow else {
            val twentyFourHoursAgo = System.currentTimeMillis() - 24L * 3600L * 1000L
            rawItems.filter { it.publishedAtMs == 0L || it.publishedAtMs >= twentyFourHoursAgo }
        }

        // Layer 2: Strict 3-layer relevance filter with strong naval/military protection
        val relevant = timeFiltered.filter { item ->
            passesThreeLayerRelevance(item, customKeywords)
        }

        // Layer 3: Single-source deduplication (keep best authoritative source)
        val deduped = deduplicateBestSource(relevant)

        CollectionOutcome(
            fetchedCount = fetchedCount,
            filteredItems = deduped.sortedWith(
                compareByDescending<RawFeedItem> { navalPriorityScore(it) }
                    .thenByDescending { it.publishedAtMs }
            ),
            failedSourceIds = failedIds
        )
    }

    /** Returns the articles found, and false if GDELT refused or failed. */
    private suspend fun collectGdelt(
        selectedVolumes: Set<VolumeId>,
        cutoffEpochMs: Long,
        maxEpochMs: Long?
    ): Pair<List<RawFeedItem>, Boolean> {
        val queries = listOf(
            VolumeId.VOL_04 to """(navy OR warship OR frigate OR submarine OR destroyer OR corvette OR "coast guard" OR "aircraft carrier")""",
            VolumeId.VOL_02 to """(Morocco OR Moroccan) (immigration OR migration OR migrants OR migrant)""",
            VolumeId.VOL_02 to """(Ceuta OR Melilla OR Sebta)"""
        ).filter { it.first in selectedVolumes }
        val languages = "(sourcelang:english OR sourcelang:french OR sourcelang:arabic OR sourcelang:spanish OR sourcelang:portuguese)"
        val dateFormat = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        // GDELT only searches the last 3 months
        val start = maxOf(cutoffEpochMs, System.currentTimeMillis() - 89L * 24L * 3600L * 1000L)
        val end = maxEpochMs ?: System.currentTimeMillis()

        val found = mutableListOf<RawFeedItem>()
        for ((index, entry) in queries.withIndex()) {
            val (volume, terms) = entry
            // GDELT asks for at most one request every 5 seconds
            if (index > 0) delay(6_000L)
            val query = URLEncoder.encode("$terms $languages", StandardCharsets.UTF_8.name())
            val url = "https://api.gdeltproject.org/api/v2/doc/doc?query=$query" +
                "&mode=artlist&format=json&maxrecords=250&sort=datedesc" +
                "&startdatetime=${dateFormat.format(start)}&enddatetime=${dateFormat.format(end)}"
            val resp = safeGetText(url)
            if (resp == null || resp.first !in 200..299) return found to false
            val parsed = parseGdeltJson(resp.second, volume) ?: return found to false
            found.addAll(parsed)
        }
        return found to true
    }

    /** Null means the answer was not JSON (GDELT sends error messages as plain text). */
    private fun parseGdeltJson(body: String, volume: VolumeId): List<RawFeedItem>? {
        val articles = try {
            // No match gives an empty object
            JSONObject(body).optJSONArray("articles") ?: return emptyList()
        } catch (_: Exception) {
            return null
        }
        val seenFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return (0 until articles.length()).mapNotNull { i ->
            val article = articles.optJSONObject(i) ?: return@mapNotNull null
            val link = article.optString("url")
            val title = article.optString("title").trim()
            if (title.isEmpty() || !UrlSafety.isSafeDisplayUrl(link)) return@mapNotNull null
            RawFeedItem(
                title = title,
                url = link,
                normalizedUrl = UrlSafety.normalizeForDedup(link),
                description = "",
                sourceName = article.optString("domain").ifBlank { "GDELT" },
                sourceReliability = ReliabilityGrade.C,
                sourcePriority = PriorityLevel.P3,
                language = when (article.optString("language")) {
                    "French" -> "FR"
                    "Arabic" -> "AR"
                    "Spanish" -> "ES"
                    "Portuguese" -> "PT"
                    else -> "EN"
                },
                publishedAtMs = try {
                    seenFormat.parse(article.optString("seendate"))?.time ?: 0L
                } catch (_: Exception) {
                    0L
                },
                imageUrl = normalizeImageUrl(article.optString("socialimage")),
                suggestedVolume = volume
            )
        }
    }

    private val shortNavalWordRegex = Regex(
        """\b(navy|naval|opv|asw|asuw|usv|uuv|lhd|lpd|ssn|ssbn|ssk|ddg|ffg|fremm|sigma|aegis|marcom|ukmto|snmg1|snmg2|seapower|marinha|marina|armada|shipyard|warship|warships|frigate|frigates|corvette|corvettes|destroyer|destroyers|cruiser|cruisers|submarine|submarines|torpedo|torpedoes|sonar|minehunter|minesweeper|amphibious|carrier|carriers|fleet|flotte|admiral|amiral|coast guard|seaborne|maritime|nautical|bosphorus|bosporus|strait|straits)\b""",
        RegexOption.IGNORE_CASE
    )

    private val strongNavalTerms = listOf(
        "marine royale", "inspecteur de la marine",
        "frégate", "fregate", "sous-marin", "porte-avions", "navire de guerre", "bâtiment de guerre",
        "torpille", "chasseur de mines", "guerre des mines", "amphibie", "patrouilleur", "patrol vessel",
        "patrol boat", "patrol craft", "aéronavale", "aeronavale", "aviation navale", "naval aviation",
        "drone naval", "strike group", "task force", "shadow fleet", "flotte fantôme",
        "anti-ship", "anti-navire", "antiship", "exocet", "tomahawk", "harpoon", "naval strike",
        "blockade", "blocus", "nato marcom", "standing nato maritime", "eunavfor", "atalanta", "aspides",
        "bab el-mandeb", "hormuz", "ormuz", "suez canal", "canal de suez", "red sea", "mer rouge",
        "houthi", "malacca", "garde-côtes", "royal navy", "marine nationale", "marina militare",
        "us navy", "u.s. navy", "usni", "royal canadian navy", "royal australian navy", "indian navy",
        "turkish navy", "pla navy", "irgc navy", "sixth fleet", "fifth fleet", "seventh fleet",
        "maritime security", "sécurité maritime", "tanker seizure", "ship attack", "vessel attack",
        "undersea cable", "câble sous-marin", "piracy", "piraterie", "hijacking", "gulf of guinea",
        "golfe de guinée", "détroit de gibraltar", "strait of gibraltar", "tanger med",
        "nador west med", "dakhla atlantique", "chantier naval", "force navale", "forces navales",
        "défense navale", "defense navale", "exercice naval", "naval exercise", "naval base",
        "base navale", "dockyard", "drydock", "hull ", "keel laying", "sea trials", "commissioning",
        "coastguard", "sea power", "sea-based", "subsea", "seabed", "hydrographic", "hydrographique",
        "african lion", "flotte de guerre", "missile anti-navire", "navire", "vedette",
        "البحرية الملكية", "فرقاطة", "غواصة", "مدمرة", "كورفيت", "حاملة طائرات",
        "بارجة", "طوربيد", "خفر السواحل", "ألغام بحرية", "أسطول", "أدميرال",
        "buque de guerra", "fragata", "submarino", "portaaviones", "corbeta", "patrullero",
        "fregatte", "u-boot", "kriegsschiff", "البحرية", "بحرية",
        "سفينة حربية", "قاعدة بحرية", "مناورات بحرية", "أمن بحري", "البحر الأحمر",
        "مضيق هرمز", "باب المندب", "قناة السويس", "مضيق جبل طارق", "الزوارق الحربية"
    )

    private val royalFigureTerms = listOf(
        "mohammed vi", "sm le roi", "sa majesté le roi", "roi du maroc",
        "moulay el hassan", "prince héritier", "moulay rachid", "princesses royales",
        "palais royal", "activité royale", "activités royales", "audience royale",
        "discours royal", "inauguration royale", "cérémonie royale", "cabinet royal",
        "الملك محمد السادس", "صاحب الجلالة", "ولي العهد", "الأمير مولاي الحسن",
        "الأمير مولاي رشيد", "الأنشطة الملكية", "نشاط ملكي", "خطاب ملكي", "الديوان الملكي"
    )

    private val smallIslandNames = listOf(
        "chafarinas", "isla del congreso", "isabel ii", "isla del rey",
        "alhucemas", "isla de mar", "isla de tierra",
        "vélez de la gomera", "velez de la gomera",
        "perejil", "leila", "layla", "peñón", "peñones", "penon", "plazas de soberanía",
        "إشفارن", "الجعفرية", "جزر الحسيمة", "صخرة باديس", "جزيرة ليلى", "بيريخيل", "الجزر الجعفرية"
    )

    private val enclaveNames = listOf(
        "ceuta", "sebta", "melilla", "melilia", "mellilia", "سبتة", "مليلية"
    )

    private val migrationTerms = listOf(
        "migrant", "migrants", "migration", "migratoire", "migratory", "immigration",
        "immigré", "immigrés", "immigrante", "inmigrante", "inmigrantes", "inmigración",
        "clandestin", "clandestins", "harraga", "patera", "pateras", "cayuco", "cayucos",
        "embarcation", "zodiac", "swimmer", "swimmers", "nageur", "nageurs",
        "nadando", "nadadores", "asylum", "asile", "expulsion", "refoulement",
        "devolución", "devoluciones", "deport", "rescue", "sauvetage", "rescate",
        "salvamento marítimo", "crossing", "traversée", "border", "frontière", "frontera",
        "fence", "clôture", "valla", "subsaharien", "sub-saharan",
        "هجرة", "مهاجر", "مهاجرين", "مهاجرون", "حراكة", "قارب", "زورق",
        "إنقاذ", "تسلل", "سباحة", "ترحيل", "لجوء"
    )

    private val moroccoTerms = listOf(
        "maroc", "morocc", "marruecos", "marroqu", "المغرب", "مغربي"
    )

    private val strictMigrationTerms = listOf(
        "migrant", "migration", "migratoire", "migratory", "immigr", "inmigra", "emigr", "émigr",
        "harraga", "patera", "cayuco", "clandestin", "asylum", "asile", "refoulement", "deport",
        "devolucion", "devolución", "هجرة", "مهاجر", "حراكة", "ترحيل", "لجوء"
    )

    internal fun isMoroccoMigration(text: String): Boolean =
        moroccoTerms.any { text.contains(it) } && strictMigrationTerms.any { text.contains(it) }

    private fun isSportsOrEntertainment(text: String): Boolean =
        listOf("Sports & Football", "Divertissement & People").any { category ->
            DefaultFeedsAndKeywords.excludedKeywordsByGroup[category].orEmpty()
                .any { text.contains(it.lowercase(Locale.ROOT)) }
        }

    internal fun isStrictRoyalDirect(text: String): Boolean {
        if (royalFigureTerms.none { text.contains(it) }) return false
        val royalIndirect = DefaultFeedsAndKeywords.excludedKeywordsByGroup["VOL. 00 — Actions indirectes exclues"].orEmpty()
        if (royalIndirect.any { text.contains(it.lowercase(Locale.ROOT)) }) {
            val directActivity = listOf("préside", "inaugure", "reçoit", "prononce", "visite", "ترأس", "دشن", "استقبل", "ألقى")
            if (directActivity.none { text.contains(it) }) {
                return false
            }
        }
        return true
    }

    internal fun isSmallIslandOrEnclaveMigration(text: String): Boolean {
        val mentionsSmallIsland = smallIslandNames.any { text.contains(it) }
        val mentionsEnclave = enclaveNames.any { text.contains(it) }
        if (!mentionsSmallIsland && !mentionsEnclave) return false
        val hasMigration = migrationTerms.any { text.contains(it) }
        if (mentionsSmallIsland) {
            // Uninhabited/small rock outposts: accept migration AND naval/military/sovereignty reports
            val hasSovereigntyOrNaval = listOf(
                "anti-drone", "armada", "navy", "naval", "marine", "military", "militaire",
                "flag", "drapeau", "bandera", "fish farm", "aquacole", "cemetery", "cementerio",
                "remains", "restos", "troop", "soldier", "patrol", "patrouille", "guardia civil",
                "garde-côtes", "sovereignty", "souveraineté", "سفينة", "بحرية", "عسكري", "إنذار",
                "علم", "مقبرة", "درون", "مزرعة"
            ).any { text.contains(it) }
            return hasMigration || hasSovereigntyOrNaval
        }
        // Ceuta / Sebta / Melilia: accept everything except sports and entertainment
        return hasMigration || isNavalDomain(text) || !isSportsOrEntertainment(text)
    }

    internal fun isNavalDomain(text: String): Boolean {
        return strongNavalTerms.any { text.contains(it) } || shortNavalWordRegex.containsMatchIn(text)
    }

    fun navalPriorityScore(item: RawFeedItem): Int {
        val text = "${item.title} ${item.description}".lowercase(Locale.ROOT)
        var score = 0
        if (isNavalDomain(text)) score += 120
        if (isStrictRoyalDirect(text)) score += 95
        if (isSmallIslandOrEnclaveMigration(text) || isMoroccoMigration(text)) score += 90
        if (item.suggestedVolume == VolumeId.VOL_04) score += 40
        if (item.suggestedVolume == VolumeId.VOL_01) score += 38
        if (item.suggestedVolume == VolumeId.VOL_03) score += 28
        if (item.suggestedVolume == VolumeId.VOL_00) score += 25
        if (text.contains("marine royale") || text.contains("البحرية الملكية") || text.contains("inspecteur de la marine")) {
            score += 65
        }
        if (text.contains("ukmto") || text.contains("missile") || text.contains("attack") || text.contains("seized") || text.contains("incident") || text.contains("alert")) {
            score += 25
        }
        score += when (item.sourcePriority) {
            PriorityLevel.P1 -> 30
            PriorityLevel.P2 -> 15
            PriorityLevel.P3 -> 5
            PriorityLevel.P4 -> 0
        }
        score += when (item.sourceReliability) {
            ReliabilityGrade.A -> 20
            ReliabilityGrade.B -> 12
            ReliabilityGrade.C -> 6
            else -> 0
        }
        return score
    }

    internal fun passesThreeLayerRelevance(item: RawFeedItem, customKeywords: List<String>): Boolean {
        val text = "${item.title} ${item.description}".lowercase(Locale.ROOT)
        if (text.isBlank()) return false

        // Strictly reject indirect Royal mentions ("sur Hautes Instructions" alone)
        if (royalFigureTerms.any { text.contains(it) } && !isStrictRoyalDirect(text)) {
            val isAlsoNavalOrIsland = isNavalDomain(text) || isSmallIslandOrEnclaveMigration(text)
            if (!isAlsoNavalOrIsland) return false
        }

        // Strict 3-pillar acceptance rule:
        // 1) Naval / Maritime Defense & Security domain
        // 2) Direct Royal Activity (VOL. 00)
        // 3) Immigration / Migration & Sovereignty news on the small islands/présides (Chafarinas, Alhucemas, Vélez, Perejil/Leila, Ceuta/Melilla)
        val matchesCustom = customKeywords.any { it.isNotBlank() && text.contains(it.lowercase(Locale.ROOT)) }
        val allowedByDomain = isNavalDomain(text) ||
            isStrictRoyalDirect(text) ||
            isSmallIslandOrEnclaveMigration(text) ||
            isMoroccoMigration(text) ||
            matchesCustom

        if (!allowedByDomain) return false

        // Block pure sports/entertainment/domestic politics even if an ambiguous term slipped in,
        // unless it genuinely hits an unmistakable naval domain keyword or direct royal event.
        if (!isNavalDomain(text) && !isStrictRoyalDirect(text) &&
            !isSmallIslandOrEnclaveMigration(text) && !isMoroccoMigration(text)
        ) {
            val blockedCategories = listOf(
                "Sports & Football",
                "Divertissement & People",
                "Élections & Politique interne hors défense"
            )
            for (cat in blockedCategories) {
                val terms = DefaultFeedsAndKeywords.excludedKeywordsByGroup[cat].orEmpty()
                if (terms.any { text.contains(it.lowercase(Locale.ROOT)) }) {
                    return false
                }
            }
        }
        return true
    }

    private fun deduplicateBestSource(items: List<RawFeedItem>): List<RawFeedItem> {
        val sortedByAuthority = items.sortedWith(
            compareBy<RawFeedItem> { it.sourceReliability.ordinal }
                .thenBy { it.sourcePriority.ordinal }
                .thenByDescending { !it.imageUrl.isNullOrBlank() }
                .thenByDescending { it.publishedAtMs }
        )
        val kept = mutableListOf<RawFeedItem>()
        val seenUrls = mutableSetOf<String>()

        for (candidate in sortedByAuthority) {
            if (candidate.normalizedUrl in seenUrls) continue
            val candTokens = tokenize(candidate.title)
            val isDuplicateHeadline = kept.any { existing ->
                val existTokens = tokenize(existing.title)
                jaccardSimilarity(candTokens, existTokens) >= 0.56
            }
            if (!isDuplicateHeadline) {
                seenUrls.add(candidate.normalizedUrl)
                kept.add(candidate)
            }
        }
        return kept
    }

    private fun tokenize(text: String): Set<String> =
        text.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 4 }
            .toSet()

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.intersect(b).size.toDouble()
        val union = a.union(b).size.toDouble()
        return if (union == 0.0) 0.0 else inter / union
    }

    private fun parseRssXml(
        xml: String,
        sourceName: String,
        reliability: ReliabilityGrade,
        priority: PriorityLevel,
        language: String,
        suggestedVolume: VolumeId?
    ): List<RawFeedItem> {
        val items = mutableListOf<RawFeedItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideItem = false
            var tag = ""
            var title = ""
            var link = ""
            var description = ""
            var pubDate = ""
            var imageUrl: String? = null
            var itemSource = sourceName

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        tag = parser.name.lowercase(Locale.ROOT)
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                            title = ""
                            link = ""
                            description = ""
                            pubDate = ""
                            imageUrl = null
                            itemSource = sourceName
                        } else if (insideItem) {
                            when (tag) {
                                "media:content", "media:thumbnail", "enclosure" -> {
                                    val candidate = parser.getAttributeValue(null, "url")
                                    if (!candidate.isNullOrBlank() && imageUrl == null) {
                                        imageUrl = normalizeImageUrl(candidate)
                                    }
                                }
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    if (!href.isNullOrBlank() && link.isBlank()) {
                                        link = href
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideItem) {
                            val text = parser.text.orEmpty().trim()
                            if (text.isNotEmpty()) {
                                when (tag) {
                                    "title" -> if (title.isEmpty()) title = stripHtml(text)
                                    "link" -> if (link.isEmpty()) link = text
                                    "description", "summary", "content", "content:encoded" -> {
                                        if (description.isEmpty()) description = stripHtml(text).take(500)
                                        if (imageUrl == null) {
                                            imageUrl = extractImgFromHtml(text)
                                        }
                                    }
                                    "pubdate", "published", "updated", "dc:date" -> {
                                        if (pubDate.isEmpty()) pubDate = text
                                    }
                                    "news:image" -> {
                                        if (imageUrl == null) imageUrl = normalizeImageUrl(text)
                                    }
                                    "source", "news:source" -> {
                                        itemSource = text
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val endTag = parser.name.lowercase(Locale.ROOT)
                        if ((endTag == "item" || endTag == "entry") && insideItem) {
                            insideItem = false
                            val unwrapped = UrlSafety.unwrapPublisherUrl(link)
                            if (title.isNotBlank() && UrlSafety.isSafeDisplayUrl(unwrapped)) {
                                items.add(
                                    RawFeedItem(
                                        title = title,
                                        url = unwrapped,
                                        normalizedUrl = UrlSafety.normalizeForDedup(unwrapped),
                                        description = description,
                                        sourceName = itemSource,
                                        sourceReliability = reliability,
                                        sourcePriority = priority,
                                        language = if (containsArabic(title)) "AR" else language,
                                        publishedAtMs = parseDateMs(pubDate),
                                        imageUrl = imageUrl,
                                        suggestedVolume = suggestedVolume
                                    )
                                )
                            }
                        }
                        tag = ""
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            // Return partially parsed items gracefully
        }
        return items.take(100)
    }

    suspend fun checkSourceHealth(source: MonitoredSource): SourceHealthResult {
        val target = source.rssUrl?.takeIf { it.isNotBlank() } ?: source.url
        val start = System.currentTimeMillis()
        val resp = safeGetText(target, maxBytes = 128 * 1024)
        val latency = abs(System.currentTimeMillis() - start)
        if (resp == null) {
            return SourceHealthResult(source.id, "UNREACHABLE / BLOCKED", false, latency, 0)
        }
        val (code, body) = resp
        if (code !in 200..299) {
            return SourceHealthResult(source.id, "HTTP $code", false, latency, 0)
        }
        val count = Regex("<(item|entry)[\\s>]", RegexOption.IGNORE_CASE).findAll(body).count()
        return SourceHealthResult(
            sourceId = source.id,
            statusText = "OK ($code • ${latency}ms)",
            isOk = true,
            latencyMs = latency,
            itemCount = count
        )
    }

    /**
     * Finds the RSS/Atom feed of a publisher that is not monitored yet.
     * Returns null if the site is already known or has no readable feed.
     */
    suspend fun discoverSource(
        articleUrl: String,
        volume: VolumeId,
        language: String,
        knownSources: List<MonitoredSource>
    ): MonitoredSource? = withContext(Dispatchers.IO) {
        val host = hostOf(articleUrl) ?: return@withContext null
        val aggregators = listOf("bing.com", "msn.com", "google.com", "yahoo.com", "youtube.com")
        if (aggregators.any { host == it || host.endsWith(".$it") }) return@withContext null
        val knownHosts = knownSources
            .flatMap { listOfNotNull(hostOf(it.url), it.rssUrl?.let { rss -> hostOf(rss) }) }
            .toSet()
        if (host in knownHosts) return@withContext null

        val home = "https://$host/"
        val declared = safeGetText(home)?.second.orEmpty().let { html ->
            Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(html)
                .map { it.value }
                .filter { it.contains("application/rss+xml", true) || it.contains("application/atom+xml", true) }
                .mapNotNull { tag ->
                    Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(1)
                }
                .mapNotNull { href ->
                    try {
                        java.net.URI(home).resolve(href.replace("&amp;", "&")).toString()
                    } catch (_: Exception) {
                        null
                    }
                }
                .take(2)
                .toList()
        }

        val feedUrl = (declared + listOf("${home}feed", "${home}rss.xml")).firstOrNull { candidate ->
            val resp = safeGetText(candidate)
            resp != null && resp.first in 200..299 && parseRssXml(
                resp.second, host, ReliabilityGrade.D, PriorityLevel.P4, language, volume
            ).isNotEmpty()
        } ?: return@withContext null

        MonitoredSource(
            id = "auto_" + host.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(100),
            name = host,
            url = home,
            rssUrl = feedUrl,
            platform = com.example.data.model.SourcePlatform.WEB_RSS.name,
            volume = volume.name,
            country = "Global",
            region = "Global",
            language = language,
            reliability = ReliabilityGrade.D.name,
            priority = PriorityLevel.P4.name,
            enabled = true,
            lastStatus = "AUTO-DÉCOUVERTE"
        )
    }

    private fun hostOf(url: String): String? = try {
        java.net.URI(url.trim()).host?.lowercase(Locale.ROOT)?.removePrefix("www.")
    } catch (_: Exception) {
        null
    }

    suspend fun resolveYoutubeRss(channelUrl: String): String? {
        if (!UrlSafety.isSafeExternalUrl(channelUrl)) return null
        val resp = safeGetText(channelUrl, maxBytes = 256 * 1024) ?: return null
        val html = resp.second
        val rssMatch = Regex("""<link[^>]+type=["']application/rss\+xml["'][^>]+href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)
        if (rssMatch != null) return rssMatch.groupValues[1]
        val idMatch = Regex(""""channelId":"(UC[a-zA-Z0-9_-]{22})"""").find(html)
            ?: Regex("""externalId":"(UC[a-zA-Z0-9_-]{22})"""").find(html)
        return idMatch?.let { "https://www.youtube.com/feeds/videos.xml?channel_id=${it.groupValues[1]}" }
    }

    suspend fun fetchPageMetadata(rawUrl: String): PageMetadata? {
        val unwrapped = UrlSafety.unwrapPublisherUrl(rawUrl)
        if (!UrlSafety.isSafeExternalUrl(unwrapped)) return null
        val resp = safeGetText(unwrapped, maxBytes = 256 * 1024) ?: return null
        if (resp.first !in 200..299) return null
        val html = resp.second
        val title = extractMeta(html, "og:title")
            ?: Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)?.groupValues?.get(1)?.let { stripHtml(it) }
            ?: unwrapped
        val description = extractMeta(html, "og:description")
            ?: extractMeta(html, "description")
            ?: stripHtml(html).take(400)
        val imageUrl = extractMeta(html, "og:image")?.let { normalizeImageUrl(it) }
        val siteName = extractMeta(html, "og:site_name")
            ?: try { java.net.URI(unwrapped).host?.removePrefix("www.") ?: "Source" } catch (_: Exception) { "Source" }
        return PageMetadata(
            url = unwrapped,
            title = title.take(300),
            description = description.take(1200),
            imageUrl = imageUrl,
            sourceName = siteName.take(100)
        )
    }

    private fun extractMeta(html: String, key: String): String? {
        val pattern = Regex(
            """<meta[^>]+(?:property|name)=["']${Regex.escape(key)}["'][^>]+content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        return pattern.find(html)?.groupValues?.get(1)?.trim()
    }

    private fun extractImgFromHtml(html: String): String? {
        val match = Regex("""<img[^>]+src=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.get(1)?.let { normalizeImageUrl(it) }
    }

    private fun normalizeImageUrl(raw: String): String? {
        val clean = raw.trim().replace("&amp;", "&")
        return if (clean.startsWith("https://") || clean.startsWith("http://")) clean else null
    }

    private fun stripHtml(text: String): String =
        text.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun parseDateMs(raw: String): Long {
        if (raw.isBlank()) return 0L
        for (pattern in rssDatePatterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) fmt.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = fmt.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return 0L
    }

    private fun containsArabic(s: String): Boolean =
        s.any { it in '\u0600'..'\u06FF' }

    fun currentBriefingWindowLabel(
        nowMs: Long = System.currentTimeMillis(),
        scheduleTimes: List<String> = com.example.data.notifications.BriefingNotificationScheduler.DEFAULT_CHECK_TIMES
    ): String {
        val slots = com.example.data.notifications.BriefingNotificationScheduler.normalizeTimes(scheduleTimes)
        val cal = Calendar.getInstance(casablancaTz).apply { timeInMillis = nowMs }
        val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val active = slots.lastOrNull { slot ->
            val (h, m) = com.example.data.notifications.BriefingNotificationScheduler.parseHourMinute(slot) ?: return@lastOrNull false
            (h * 60 + m) <= nowMins
        } ?: slots.last()
        return active
    }

    fun nextBriefingCountdown(
        nowMs: Long = System.currentTimeMillis(),
        scheduleTimes: List<String> = com.example.data.notifications.BriefingNotificationScheduler.DEFAULT_CHECK_TIMES
    ): CountdownInfo {
        val slots = com.example.data.notifications.BriefingNotificationScheduler.normalizeTimes(scheduleTimes)
        val best = slots.map { slot ->
            slot to com.example.data.notifications.BriefingNotificationScheduler.computeNextTriggerMs(slot, nowMs)
        }.minByOrNull { it.second } ?: ("12:00" to (nowMs + 3600_000L))
        val diffSec = ((best.second - nowMs) / 1000L).coerceAtLeast(0L)
        val h = diffSec / 3600L
        val m = (diffSec % 3600L) / 60L
        val s = diffSec % 60L
        return CountdownInfo(
            nextWindowLabel = best.first,
            countdownText = String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, s)
        )
    }

    fun formatCasablancaTime(epochMs: Long): String {
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).apply {
            timeZone = casablancaTz
        }
        return "${fmt.format(epochMs)} (Africa/Casablanca)"
    }
}

data class CollectionOutcome(
    val fetchedCount: Int,
    val filteredItems: List<RawFeedItem>,
    val failedSourceIds: List<String>
)

data class PageMetadata(
    val url: String,
    val title: String,
    val description: String,
    val imageUrl: String?,
    val sourceName: String
)

data class CountdownInfo(
    val nextWindowLabel: String,
    val countdownText: String
)
