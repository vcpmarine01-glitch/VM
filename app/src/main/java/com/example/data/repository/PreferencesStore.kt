package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DirectoryEntry
import com.example.data.model.ReliabilityGrade
import com.example.data.model.VolumeId
import com.example.data.notifications.BriefingNotificationScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.veilleDataStore by preferencesDataStore(name = "veille_maritime_prefs")

data class AppPreferences(
    val darkTheme: Boolean = false,
    val isArabic: Boolean = false,
    val showBilingualCards: Boolean = false,
    val autoCollect: Boolean = false,
    val autoPdf: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val checkTimes: List<String> = BriefingNotificationScheduler.DEFAULT_CHECK_TIMES,
    val alertVol01: Boolean = true,
    val alertNato: Boolean = true,
    val alertSubmarines: Boolean = true,
    val alertIncidents: Boolean = true,
    val customKeywords: Set<String> = emptySet(),
    val lastCheckEpochMs: Long = 0L,
    val savedSearchQueries: Set<String> = emptySet(),
    val customArchiveSources: List<DirectoryEntry> = emptyList()
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val IS_ARABIC = booleanPreferencesKey("is_arabic")
        val SHOW_BILINGUAL = booleanPreferencesKey("show_bilingual_cards_v2")
        val AUTO_COLLECT = booleanPreferencesKey("auto_collect")
        val AUTO_PDF = booleanPreferencesKey("auto_pdf")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val CHECK_TIMES = stringSetPreferencesKey("check_times")
        val ALERT_VOL01 = booleanPreferencesKey("alert_vol01")
        val ALERT_NATO = booleanPreferencesKey("alert_nato")
        val ALERT_SUBS = booleanPreferencesKey("alert_subs")
        val ALERT_INCIDENTS = booleanPreferencesKey("alert_incidents")
        val CUSTOM_KEYWORDS = stringSetPreferencesKey("custom_keywords")
        val LAST_CHECK_MS = longPreferencesKey("last_check_ms")
        val SAVED_SEARCHES = stringSetPreferencesKey("saved_searches")
        val LAST_WINDOW = stringPreferencesKey("last_window")
        val REJECTED_URLS = stringSetPreferencesKey("rejected_urls")
        val CUSTOM_ARCHIVE_SOURCES = stringSetPreferencesKey("custom_archive_sources")
    }

    val preferencesFlow: Flow<AppPreferences> = context.veilleDataStore.data.map { p ->
        val storedTimes = p[Keys.CHECK_TIMES]
        val normalizedTimes = if (storedTimes.isNullOrEmpty()) {
            BriefingNotificationScheduler.DEFAULT_CHECK_TIMES
        } else {
            BriefingNotificationScheduler.normalizeTimes(storedTimes)
        }
        AppPreferences(
            darkTheme = p[Keys.DARK_THEME] ?: false,
            isArabic = p[Keys.IS_ARABIC] ?: false,
            showBilingualCards = p[Keys.SHOW_BILINGUAL] ?: false,
            autoCollect = p[Keys.AUTO_COLLECT] ?: false,
            autoPdf = p[Keys.AUTO_PDF] ?: false,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            checkTimes = normalizedTimes,
            alertVol01 = p[Keys.ALERT_VOL01] ?: true,
            alertNato = p[Keys.ALERT_NATO] ?: true,
            alertSubmarines = p[Keys.ALERT_SUBS] ?: true,
            alertIncidents = p[Keys.ALERT_INCIDENTS] ?: true,
            customKeywords = p[Keys.CUSTOM_KEYWORDS] ?: emptySet(),
            lastCheckEpochMs = p[Keys.LAST_CHECK_MS] ?: 0L,
            savedSearchQueries = p[Keys.SAVED_SEARCHES] ?: emptySet(),
            customArchiveSources = parseArchiveEntries(p[Keys.CUSTOM_ARCHIVE_SOURCES].orEmpty())
        )
    }

    private fun parseArchiveEntries(raw: Set<String>): List<DirectoryEntry> {
        return raw.mapNotNull { jsonStr ->
            try {
                val o = JSONObject(jsonStr)
                val url = o.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val rss = o.optString("rssUrl").takeIf { it.isNotBlank() }
                DirectoryEntry(
                    id = o.optString("id").ifBlank { "cust_${kotlin.math.abs(url.hashCode())}" },
                    name = name,
                    url = url,
                    rssUrl = rss,
                    regionGroup = o.optString("regionGroup").ifBlank { "Personnalisées" },
                    country = o.optString("country").ifBlank { "Global" },
                    language = o.optString("language").ifBlank { "FR" },
                    volume = VolumeId.safeValueOf(o.optString("volume", VolumeId.VOL_04.name)),
                    reliability = ReliabilityGrade.safeValueOf(o.optString("reliability", ReliabilityGrade.B.name)),
                    affiliationNote = o.optString("note").takeIf { it.isNotBlank() },
                    rssVerified = rss != null
                )
            } catch (_: Exception) {
                null
            }
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun addCustomArchiveSource(entry: DirectoryEntry) {
        val json = JSONObject().apply {
            put("id", entry.id)
            put("name", entry.name)
            put("url", entry.url)
            put("rssUrl", entry.rssUrl.orEmpty())
            put("regionGroup", entry.regionGroup)
            put("country", entry.country)
            put("language", entry.language)
            put("volume", entry.volume.name)
            put("reliability", entry.reliability.name)
            put("note", entry.affiliationNote.orEmpty())
        }.toString()
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_ARCHIVE_SOURCES]?.toMutableSet() ?: mutableSetOf()
            // Deduplicate by normalized URL
            val norm = com.example.data.network.UrlSafety.normalizeForDedup(entry.url)
            current.removeAll { existing ->
                try {
                    val o = JSONObject(existing)
                    com.example.data.network.UrlSafety.normalizeForDedup(o.optString("url")) == norm
                } catch (_: Exception) {
                    false
                }
            }
            current.add(json)
            prefs[Keys.CUSTOM_ARCHIVE_SOURCES] = current
        }
    }

    suspend fun setDarkTheme(value: Boolean) = context.veilleDataStore.edit { it[Keys.DARK_THEME] = value }
    suspend fun setArabic(value: Boolean) = context.veilleDataStore.edit { it[Keys.IS_ARABIC] = value }
    suspend fun setBilingualCards(value: Boolean) = context.veilleDataStore.edit { it[Keys.SHOW_BILINGUAL] = value }
    suspend fun setAutoCollect(value: Boolean) = context.veilleDataStore.edit { it[Keys.AUTO_COLLECT] = value }
    suspend fun setAutoPdf(value: Boolean) = context.veilleDataStore.edit { it[Keys.AUTO_PDF] = value }
    suspend fun setNotificationsEnabled(value: Boolean) = context.veilleDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = value }

    suspend fun setCheckTimes(times: List<String>) {
        val normalized = BriefingNotificationScheduler.normalizeTimes(times)
        context.veilleDataStore.edit { it[Keys.CHECK_TIMES] = normalized.toSet() }
    }

    suspend fun addCheckTime(slot: String) {
        val parsed = BriefingNotificationScheduler.parseHourMinute(slot) ?: return
        val formatted = BriefingNotificationScheduler.formatSlot(parsed.first, parsed.second)
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.CHECK_TIMES]?.toMutableSet()
                ?: BriefingNotificationScheduler.DEFAULT_CHECK_TIMES.toMutableSet()
            current.add(formatted)
            prefs[Keys.CHECK_TIMES] = BriefingNotificationScheduler.normalizeTimes(current).toSet()
        }
    }

    suspend fun updateCheckTime(oldSlot: String, newSlot: String) {
        val parsed = BriefingNotificationScheduler.parseHourMinute(newSlot) ?: return
        val formatted = BriefingNotificationScheduler.formatSlot(parsed.first, parsed.second)
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.CHECK_TIMES]?.toMutableSet()
                ?: BriefingNotificationScheduler.DEFAULT_CHECK_TIMES.toMutableSet()
            current.remove(oldSlot)
            current.add(formatted)
            prefs[Keys.CHECK_TIMES] = BriefingNotificationScheduler.normalizeTimes(current).toSet()
        }
    }

    suspend fun removeCheckTime(slot: String) {
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.CHECK_TIMES]?.toMutableSet()
                ?: BriefingNotificationScheduler.DEFAULT_CHECK_TIMES.toMutableSet()
            if (current.size <= 1) return@edit // Always keep at least one active check time
            current.remove(slot)
            prefs[Keys.CHECK_TIMES] = BriefingNotificationScheduler.normalizeTimes(current).toSet()
        }
    }

    suspend fun resetCheckTimes() {
        context.veilleDataStore.edit {
            it[Keys.CHECK_TIMES] = BriefingNotificationScheduler.DEFAULT_CHECK_TIMES.toSet()
        }
    }

    suspend fun setAlertVol01(value: Boolean) = context.veilleDataStore.edit { it[Keys.ALERT_VOL01] = value }
    suspend fun setAlertNato(value: Boolean) = context.veilleDataStore.edit { it[Keys.ALERT_NATO] = value }
    suspend fun setAlertSubmarines(value: Boolean) = context.veilleDataStore.edit { it[Keys.ALERT_SUBS] = value }
    suspend fun setAlertIncidents(value: Boolean) = context.veilleDataStore.edit { it[Keys.ALERT_INCIDENTS] = value }

    suspend fun addCustomKeyword(keyword: String) {
        val clean = keyword.trim()
        if (clean.isEmpty()) return
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_KEYWORDS]?.toMutableSet() ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.CUSTOM_KEYWORDS] = current
        }
    }

    suspend fun removeCustomKeyword(keyword: String) {
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_KEYWORDS]?.toMutableSet() ?: mutableSetOf()
            current.remove(keyword)
            prefs[Keys.CUSTOM_KEYWORDS] = current
        }
    }

    suspend fun addSavedSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SEARCHES]?.toMutableSet() ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.SAVED_SEARCHES] = current
        }
    }

    suspend fun removeSavedSearch(query: String) {
        context.veilleDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SEARCHES]?.toMutableSet() ?: mutableSetOf()
            current.remove(query)
            prefs[Keys.SAVED_SEARCHES] = current
        }
    }

    /** URLs Gemini already rejected, so they do not use up AI slots again. */
    suspend fun rejectedUrls(): Set<String> =
        context.veilleDataStore.data.first()[Keys.REJECTED_URLS].orEmpty()
            .map { it.substringAfter('|') }.toSet()

    suspend fun addRejectedUrls(urls: Collection<String>) {
        if (urls.isEmpty()) return
        val now = System.currentTimeMillis()
        context.veilleDataStore.edit { prefs ->
            prefs[Keys.REJECTED_URLS] = (prefs[Keys.REJECTED_URLS].orEmpty() + urls.map { "$now|$it" })
                .sortedByDescending { it.substringBefore('|') }
                .take(2000)
                .toSet()
        }
    }

    suspend fun updateLastCheck(epochMs: Long, windowLabel: String) {
        context.veilleDataStore.edit { prefs ->
            prefs[Keys.LAST_CHECK_MS] = epochMs
            prefs[Keys.LAST_WINDOW] = windowLabel
        }
    }
}
