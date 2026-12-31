package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DirectoryEntry
import com.example.data.model.InternationalDirectory
import com.example.data.model.L
import com.example.data.model.MaritimeCopy
import com.example.data.model.MonitoredSource
import com.example.data.model.PriorityLevel
import com.example.data.model.ReliabilityGrade
import com.example.data.model.SourcePlatform
import com.example.data.model.VolumeId
import com.example.data.network.UrlSafety
import com.example.ui.MainUiState
import com.example.ui.components.ReliabilityBadge
import com.example.ui.components.VolumeBadge
import com.example.ui.theme.MaritimeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourcesScreen(
    state: MainUiState,
    customArchiveEntries: List<DirectoryEntry>,
    isArabic: Boolean,
    onAddSource: (String, String, String?, SourcePlatform, VolumeId, String, String, ReliabilityGrade, PriorityLevel) -> Unit,
    onToggleSource: (MonitoredSource) -> Unit,
    onDeleteSource: (MonitoredSource) -> Unit,
    onSeedDefaults: () -> Unit,
    onCheckHealth: () -> Unit,
    onResolveYoutube: (String) -> Unit,
    onImportEntry: (DirectoryEntry) -> Unit,
    onImportBatch: (List<DirectoryEntry>) -> Unit
) {
    val mc = MaritimeTheme.colors
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val allArchiveEntries = remember(customArchiveEntries, state.sources) {
        InternationalDirectory.mergedArchiveEntries(customArchiveEntries, state.sources)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = mc.goldHighlight
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(L("Sources actives (${state.sources.size})", "المصادر النشطة (${state.sources.size})", isArabic)) },
                modifier = Modifier.testTag("sources_tab_active")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(L("Archive / Annuaire (${allArchiveEntries.size})", "أرشيف المصادر (${allArchiveEntries.size})", isArabic)) },
                modifier = Modifier.testTag("sources_tab_directory")
            )
        }

        if (activeTab == 0) {
            var platformFilter by remember { mutableStateOf<SourcePlatform?>(null) }
            val filteredSources = remember(state.sources, platformFilter) {
                state.sources.filter { platformFilter == null || it.platformEnum == platformFilter }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("add_source_btn")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(L("Ajouter", "إضافة", isArabic))
                        }
                        OutlinedButton(
                            onClick = onCheckHealth,
                            enabled = !state.isCheckingSources,
                            modifier = Modifier.testTag("check_sources_health_btn")
                        ) {
                            if (state.isCheckingSources) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(L("Tester flux", "فحص المصادر", isArabic))
                        }
                        OutlinedButton(onClick = onSeedDefaults) {
                            val totalDefault = com.example.data.model.DefaultFeedsAndKeywords.defaultSources.size
                            Text(L("Charger $totalDefault flux", "تحميل $totalDefault مصدر", isArabic))
                        }
                    }
                }

                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = platformFilter == null,
                            onClick = { platformFilter = null },
                            label = { Text(L("Toutes", "الكل", isArabic)) }
                        )
                        SourcePlatform.entries.forEach { p ->
                            FilterChip(
                                selected = platformFilter == p,
                                onClick = { platformFilter = if (platformFilter == p) null else p },
                                label = { Text(L(p.labelFr, p.labelAr, isArabic)) }
                            )
                        }
                    }
                }

                items(filteredSources, key = { it.id }) { src ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, mc.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(src.name, style = MaterialTheme.typography.titleSmall, color = mc.textPrimary)
                                    ReliabilityBadge(src.reliabilityEnum)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(mc.elevatedCard)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(src.priorityEnum.name, style = MaterialTheme.typography.labelSmall, color = mc.goldHighlight)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    VolumeBadge(src.volumeEnum, isArabic)
                                    Text(
                                        "${src.country} • ${src.language} • ${src.lastStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mc.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = src.enabled,
                                onCheckedChange = { onToggleSource(src) }
                            )
                            IconButton(onClick = { onDeleteSource(src) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = L("Supprimer", "حذف", isArabic), tint = mc.textMuted)
                            }
                        }
                    }
                }
            }
        } else {
            // Tab 2: International Directory
            var search by remember { mutableStateOf("") }
            var selectedRegion by remember { mutableStateOf("Toutes") }
            var onlyRssVerified by remember { mutableStateOf(false) }

            val activeNormalized = remember(state.sources) {
                state.sources.map { UrlSafety.normalizeForDedup(it.url) }.toSet()
            }

            val filteredEntries = remember(allArchiveEntries, search, selectedRegion, onlyRssVerified) {
                val q = search.trim().lowercase()
                allArchiveEntries.filter { e ->
                    val matchRegion = selectedRegion == "Toutes" || e.regionGroup == selectedRegion
                    val matchRss = !onlyRssVerified || e.rssVerified
                    val matchQ = q.isEmpty() ||
                        e.name.lowercase().contains(q) ||
                        e.country.lowercase().contains(q) ||
                        e.affiliationNote.orEmpty().lowercase().contains(q)
                    matchRegion && matchRss && matchQ
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Neutral methodological caution banner
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mc.goldSoft,
                        border = BorderStroke(1.dp, mc.gold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(18.dp))
                            Text(
                                text = MaritimeCopy.cautiousBanner(isArabic),
                                style = MaterialTheme.typography.bodySmall,
                                color = mc.textPrimary
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        placeholder = { Text(L("Rechercher média, pays, affiliation...", "بحث في الدليل الدولي...", isArabic)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("directory_search_input")
                    )
                }

                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        InternationalDirectory.regions.forEach { region ->
                            FilterChip(
                                selected = selectedRegion == region,
                                onClick = { selectedRegion = region },
                                label = { Text(region) }
                            )
                        }
                        FilterChip(
                            selected = onlyRssVerified,
                            onClick = { onlyRssVerified = !onlyRssVerified },
                            label = { Text(L("RSS vérifié", "RSS موثّق", isArabic)) }
                        )
                    }
                }

                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onImportBatch(allArchiveEntries.filter { it.rssVerified })
                            },
                            modifier = Modifier.testTag("import_verified_rss_btn")
                        ) {
                            Icon(Icons.Outlined.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(L("Importer RSS vérifiés", "استيراد RSS الموثّقة", isArabic))
                        }
                        OutlinedButton(
                            onClick = { onImportBatch(filteredEntries) },
                            modifier = Modifier.testTag("import_filtered_btn")
                        ) {
                            Text(L("Importer sélection (${filteredEntries.size})", "استيراد المحدد (${filteredEntries.size})", isArabic))
                        }
                    }
                }

                items(filteredEntries, key = { it.id }) { entry ->
                    val alreadyAdded = UrlSafety.normalizeForDedup(entry.url) in activeNormalized
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, mc.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(entry.name, style = MaterialTheme.typography.titleSmall, color = mc.textPrimary)
                                    ReliabilityBadge(entry.reliability)
                                    if (entry.rssVerified) {
                                        Text(
                                            "RSS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = mc.verifiedGreen
                                        )
                                    }
                                }
                                Text(
                                    "${entry.regionGroup} • ${entry.country} • ${entry.language}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mc.textMuted
                                )
                                entry.affiliationNote?.let { note ->
                                    Text(note, style = MaterialTheme.typography.bodySmall, color = mc.goldHighlight)
                                }
                            }
                            if (alreadyAdded) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Added", tint = mc.verifiedGreen)
                            } else {
                                OutlinedButton(onClick = { onImportEntry(entry) }) {
                                    Text(L("Ajouter", "إضافة", isArabic))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var rssUrl by remember { mutableStateOf("") }
        var country by remember { mutableStateOf("Maroc") }
        var ytMode by remember { mutableStateOf(false) }
        var selectedVol by remember { mutableStateOf(VolumeId.VOL_04) }
        var selectedPriority by remember { mutableStateOf(PriorityLevel.P1) }

        if (state.resolvedYoutubeRss != null && rssUrl.isBlank()) {
            rssUrl = state.resolvedYoutubeRss
        }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(L("Ajouter une source", "إضافة مصدر جديد", isArabic)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(L("Nom", "الاسم", isArabic)) }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL (https://...)") }, singleLine = true)
                    OutlinedTextField(value = rssUrl, onValueChange = { rssUrl = it }, label = { Text("RSS URL (optionnel)") }, singleLine = true)
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text(L("Pays", "البلد", isArabic)) }, singleLine = true)
                    Text(
                        text = L("Volume cible", "المجلد المستهدف", isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        VolumeId.entries.forEach { vol ->
                            FilterChip(
                                selected = selectedVol == vol,
                                onClick = { selectedVol = vol },
                                label = { Text(vol.code.removePrefix("VOL. "), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(
                        text = L("Priorité (P1 = Navale / Militaire)", "الأولوية (P1 = بحري / عسكري)", isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PriorityLevel.entries.forEach { prio ->
                            FilterChip(
                                selected = selectedPriority == prio,
                                onClick = { selectedPriority = prio },
                                label = { Text(prio.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(
                        text = L(
                            "Cette source sera archivée automatiquement dans l'Archive des sources.",
                            "سيُحفظ هذا المصدر تلقائياً في أرشيف المصادر.",
                            isArabic
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.verifiedGreen
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(L("Détecter RSS YouTube", "اكتشاف RSS يوتيوب", isArabic), style = MaterialTheme.typography.bodySmall)
                        TextButton(
                            onClick = {
                                ytMode = true
                                onResolveYoutube(url)
                            },
                            enabled = url.isNotBlank() && !state.isResolvingYoutube
                        ) {
                            Text(if (state.isResolvingYoutube) "..." else L("Résoudre", "كشف", isArabic))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && url.isNotBlank()) {
                            onAddSource(
                                name,
                                url,
                                rssUrl.ifBlank { null },
                                if (ytMode || url.contains("youtube.com")) SourcePlatform.YOUTUBE else SourcePlatform.WEB_RSS,
                                selectedVol,
                                country,
                                "FR",
                                if (selectedPriority == PriorityLevel.P1) ReliabilityGrade.A else ReliabilityGrade.B,
                                selectedPriority
                            )
                            showAddDialog = false
                        }
                    }
                ) {
                    Text(L("Enregistrer", "حفظ", isArabic))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(L("Annuler", "إلغاء", isArabic))
                }
            }
        )
    }
}
