package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Article
import com.example.data.model.L
import com.example.data.model.MaritimeCopy
import com.example.data.model.VerificationStatus
import com.example.data.model.VolumeId
import com.example.data.repository.AppPreferences
import com.example.ui.MainUiState
import com.example.ui.components.ArticleIntelCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.MaritimeTheme

@Composable
fun VolumesScreen(
    state: MainUiState,
    prefs: AppPreferences,
    onCollectVolume: (VolumeId) -> Unit,
    onBookmark: (Article) -> Unit,
    onDelete: (Article) -> Unit
) {
    val mc = MaritimeTheme.colors
    val isArabic = prefs.isArabic
    var activeVolume by remember { mutableStateOf(VolumeId.VOL_00) }
    val volArticles = remember(state.articles, activeVolume) {
        state.articles.filter { it.volumeEnum == activeVolume }
            .sortedByDescending { it.publishedAtMs }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = activeVolume.ordinal,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = activeVolume.accent
        ) {
            VolumeId.entries.forEach { vol ->
                val count = state.articles.count { it.volumeEnum == vol }
                Tab(
                    selected = activeVolume == vol,
                    onClick = { activeVolume = vol },
                    text = {
                        Text(
                            text = "${vol.code} ($count)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier.testTag("volume_tab_${vol.name}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, activeVolume.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${activeVolume.code} — ${L(activeVolume.titleFr, activeVolume.titleAr, isArabic)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = activeVolume.accent
                        )
                        if (activeVolume == VolumeId.VOL_00) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(18.dp))
                                Text(
                                    text = MaritimeCopy.vol00Rule(isArabic),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mc.textSecondary
                                )
                            }
                        }
                        Button(
                            onClick = { onCollectVolume(activeVolume) },
                            enabled = !state.isCollecting,
                            modifier = Modifier.testTag("collect_single_volume_btn")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                L(
                                    "Collecter ${activeVolume.code}",
                                    "جمع ${activeVolume.code}",
                                    isArabic
                                )
                            )
                        }
                    }
                }
            }

            if (activeVolume == VolumeId.VOL_02) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, activeVolume.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = L(
                                    "Îlots & Présides surveillés (Chafarinas • Alhucemas • Vélez • Perejil/Leila)",
                                    "الجزر والصخور المراقبة (إشفارن • الحسيمة • باديس • ليلى/بيريخيل)",
                                    isArabic
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = mc.goldHighlight
                            )
                            com.example.data.model.DefaultFeedsAndKeywords.monitoredIslands.forEach { terr ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = mc.elevatedCard,
                                    border = BorderStroke(0.8.dp, mc.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = L(terr.nameFr, terr.nameAr, isArabic),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = mc.textPrimary
                                        )
                                        Text(
                                            text = terr.islets.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = activeVolume.accent
                                        )
                                        Text(
                                            text = L(terr.statusNoteFr, terr.statusNoteAr, isArabic),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mc.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (volArticles.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = L("Aucun article dans ${activeVolume.code}", "لا توجد مقالات في ${activeVolume.code}", isArabic),
                        subtitle = L(
                            "Lancez une collecte ciblée pour ce volume.",
                            "ابدأ جمع الأخبار المخصّص لهذا المجلد.",
                            isArabic
                        ),
                        ctaLabel = L("Collecter ce volume", "جمع هذا المجلد", isArabic),
                        onCtaClick = { onCollectVolume(activeVolume) }
                    )
                }
            } else {
                items(volArticles, key = { it.id }) { art ->
                    ArticleIntelCard(
                        article = art,
                        showBilingual = prefs.showBilingualCards,
                        isArabic = isArabic,
                        onBookmark = { onBookmark(art) },
                        onDelete = { onDelete(art) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArchivesScreen(
    state: MainUiState,
    prefs: AppPreferences,
    onSetDateRange: (Long?, Long?) -> Unit,
    onSelectCheckTime: (String?) -> Unit,
    onClearDateRange: () -> Unit,
    onAddSavedSearch: (String) -> Unit,
    onRemoveSavedSearch: (String) -> Unit,
    onExportFilteredPdf: (List<Article>) -> Unit,
    onBookmark: (Article) -> Unit,
    onDelete: (Article) -> Unit
) {
    val mc = MaritimeTheme.colors
    val isArabic = prefs.isArabic
    var query by remember { mutableStateOf("") }
    var selectedVolume by remember { mutableStateOf<VolumeId?>(null) }
    var selectedLang by remember { mutableStateOf<String?>(null) }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var onlyVerified by remember { mutableStateOf(false) }
    var sortNewest by remember { mutableStateOf(true) }

    val filtered = remember(
        state.articles, query, selectedVolume, selectedLang, onlyBookmarked, onlyVerified, sortNewest,
        state.filterFromDateMs, state.filterToDateMs, state.filterBriefingWindow, prefs.checkTimes
    ) {
        val q = query.trim().lowercase()
        val fromMs = state.filterFromDateMs
        val toMs = state.filterToDateMs
        val checkTime = state.filterBriefingWindow
        state.articles.filter { a ->
            val matchText = q.isEmpty() ||
                a.titleFr.lowercase().contains(q) ||
                a.titleAr.lowercase().contains(q) ||
                a.summaryFr.lowercase().contains(q) ||
                a.summaryAr.lowercase().contains(q) ||
                a.sourceName.lowercase().contains(q) ||
                a.country.lowercase().contains(q)
            val matchVol = selectedVolume == null || a.volumeEnum == selectedVolume
            val matchLang = selectedLang == null || a.language.equals(selectedLang, ignoreCase = true)
            val matchBm = !onlyBookmarked || a.bookmarked
            val matchVer = !onlyVerified || a.verificationEnum == VerificationStatus.VERIFIED
            val matchDateAndTime = com.example.ui.components.matchesDateAndCheckTime(
                article = a,
                fromMs = fromMs,
                toMs = toMs,
                checkTime = checkTime,
                scheduleTimes = prefs.checkTimes
            )
            matchText && matchVol && matchLang && matchBm && matchVer && matchDateAndTime
        }.let { list ->
            if (sortNewest) list.sortedByDescending { it.publishedAtMs }
            else list.sortedBy { it.publishedAtMs }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("archives_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            com.example.ui.components.DateRangeFilterBar(
                fromMs = state.filterFromDateMs,
                toMs = state.filterToDateMs,
                isArabic = isArabic,
                onSelectRange = onSetDateRange,
                onClear = onClearDateRange,
                checkTimes = prefs.checkTimes,
                selectedCheckTime = state.filterBriefingWindow,
                onSelectCheckTime = onSelectCheckTime
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            placeholder = { Text(L("Rechercher titre, source, pays...", "بحث في العنوان أو المصدر...", isArabic)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("archives_search_input")
                        )
                        OutlinedButton(
                            onClick = { if (query.isNotBlank()) onAddSavedSearch(query) },
                            modifier = Modifier.testTag("save_search_btn")
                        ) {
                            Icon(Icons.Outlined.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }

                    if (prefs.savedSearchQueries.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            prefs.savedSearchQueries.forEach { saved ->
                                InputChip(
                                    selected = query == saved,
                                    onClick = { query = saved },
                                    label = { Text(saved, style = MaterialTheme.typography.labelSmall) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = L("Supprimer", "حذف", isArabic),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(16.dp)
                                                .clickable { onRemoveSavedSearch(saved) }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedVolume == null,
                            onClick = { selectedVolume = null },
                            label = { Text(L("Tous VOL", "الكل", isArabic)) }
                        )
                        VolumeId.entries.forEach { vol ->
                            FilterChip(
                                selected = selectedVolume == vol,
                                onClick = { selectedVolume = if (selectedVolume == vol) null else vol },
                                label = { Text(vol.code.removePrefix("VOL. ")) }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("FR", "AR", "EN", "ES").forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = { selectedLang = if (selectedLang == lang) null else lang },
                                label = { Text(lang) }
                            )
                        }
                        FilterChip(
                            selected = onlyVerified,
                            onClick = { onlyVerified = !onlyVerified },
                            label = { Text(L("Vérifiés", "موثّق", isArabic)) }
                        )
                        FilterChip(
                            selected = onlyBookmarked,
                            onClick = { onlyBookmarked = !onlyBookmarked },
                            label = { Text(L("Favoris", "المفضلة", isArabic)) }
                        )
                        FilterChip(
                            selected = !sortNewest,
                            onClick = { sortNewest = !sortNewest },
                            label = { Text(if (sortNewest) L("Récents ↓", "الأحدث ↓", isArabic) else L("Anciens ↑", "الأقدم ↑", isArabic)) }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = L("${filtered.size} résultat(s)", "${filtered.size} نتيجة", isArabic),
                            style = MaterialTheme.typography.labelMedium,
                            color = mc.textSecondary
                        )
                        OutlinedButton(
                            onClick = { onExportFilteredPdf(filtered) },
                            enabled = filtered.isNotEmpty() && !state.isGeneratingPdf,
                            modifier = Modifier.testTag("export_archives_pdf_btn")
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(L("Exporter PDF", "تصدير PDF", isArabic))
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = L("Archive vide ou aucun résultat", "الأرشيف فارغ أو لا توجد نتائج", isArabic),
                    subtitle = L(
                        "Ajustez vos filtres ou collectez de nouvelles dépêches.",
                        "عدّل عوامل التصفية أو اجمع أخباراً جديدة.",
                        isArabic
                    )
                )
            }
        } else {
            items(filtered, key = { it.id }) { art ->
                ArticleIntelCard(
                    article = art,
                    showBilingual = prefs.showBilingualCards,
                    isArabic = isArabic,
                    onBookmark = { onBookmark(art) },
                    onDelete = { onDelete(art) }
                )
            }
        }
    }
}
