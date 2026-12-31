package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.L
import com.example.data.model.MaritimeCopy
import com.example.data.model.VolumeId
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.formatShortTime
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MaritimeTheme
import java.io.File

private fun sharePdfFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, MaritimeCopy.PDF_TITLE))
    } catch (_: Exception) {
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    state: MainUiState,
    isArabic: Boolean,
    checkTimes: List<String>,
    onSetDateRange: (Long?, Long?) -> Unit,
    onSelectCheckTime: (String?) -> Unit,
    onClearDateRange: () -> Unit,
    onGeneratePdf: (Set<VolumeId>) -> Unit
) {
    val mc = MaritimeTheme.colors
    val context = LocalContext.current
    var pdfVolumes by remember { mutableStateOf(VolumeId.entries.toSet()) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            com.example.ui.components.DateRangeFilterBar(
                fromMs = state.filterFromDateMs,
                toMs = state.filterToDateMs,
                isArabic = isArabic,
                onSelectRange = onSetDateRange,
                onClear = onClearDateRange,
                checkTimes = checkTimes,
                selectedCheckTime = state.filterBriefingWindow,
                onSelectCheckTime = onSelectCheckTime
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.gold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = MaritimeCopy.PDF_TITLE,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mc.textPrimary
                            )
                            Text(
                                text = L(
                                    "Bulletin éditorial bilingue FR/AR • Vignettes 28mm × 28mm • Liens cliquables",
                                    "نشرة تحريرية ثنائية اللغة FR/AR • صور مصغّرة 28×28 مم • روابط قابلة للنقر",
                                    isArabic
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = mc.textSecondary
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val fromMs = state.filterFromDateMs
                        val toMs = state.filterToDateMs
                        val rangeFiltered = state.articles.filter { a ->
                            com.example.ui.components.matchesDateAndCheckTime(
                                article = a,
                                fromMs = fromMs,
                                toMs = toMs,
                                checkTime = state.filterBriefingWindow,
                                scheduleTimes = checkTimes
                            )
                        }
                        VolumeId.entries.forEach { vol ->
                            val selected = vol in pdfVolumes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    pdfVolumes = if (selected && pdfVolumes.size > 1) pdfVolumes - vol else pdfVolumes + vol
                                },
                                label = { Text("${vol.code} (${rangeFiltered.count { it.volumeEnum == vol }})") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onGeneratePdf(pdfVolumes) },
                            enabled = !state.isGeneratingPdf,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_pdf_bulletin_btn")
                        ) {
                            if (state.isGeneratingPdf) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(L("Générer PDF", "إنشاء PDF", isArabic))
                        }
                    }

                    state.lastPdfResult?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = mc.elevatedCard,
                            border = BorderStroke(1.dp, mc.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = res.fileName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                    color = mc.goldHighlight
                                )
                                Text(
                                    text = if (res.savedToDownloads) {
                                        L("Enregistré dans Téléchargements/VeilleMaritime", "تم الحفظ في التنزيلات/VeilleMaritime", isArabic)
                                    } else {
                                        L("Fichier prêt à partager", "الملف جاهز للمشاركة", isArabic)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mc.verifiedGreen
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { showPreviewDialog = true },
                                        modifier = Modifier.testTag("preview_pdf_html_btn")
                                    ) {
                                        Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(L("Aperçu", "معاينة", isArabic))
                                    }
                                    OutlinedButton(
                                        onClick = { sharePdfFile(context, res.file) },
                                        modifier = Modifier.testTag("share_pdf_btn")
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(L("Partager", "مشاركة", isArabic))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = L("HISTORIQUE DES BULLETINS (${state.reports.size})", "سجل النشرات (${state.reports.size})", isArabic),
                style = MaterialTheme.typography.labelMedium,
                color = mc.goldHighlight
            )
        }

        if (state.reports.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = L("Aucun bulletin généré", "لم يتم إنشاء أي نشرة بعد", isArabic),
                    subtitle = L(
                        "Générez votre premier PDF bilingue à partir des articles collectés.",
                        "أنشئ أول نشرة PDF ثنائية اللغة انطلاقاً من المقالات المجمّعة.",
                        isArabic
                    ),
                    icon = Icons.Outlined.Description
                )
            }
        } else {
            items(state.reports, key = { it.id }) { rep ->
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
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = mc.goldHighlight)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rep.fileName, style = MaterialTheme.typography.titleSmall, color = mc.textPrimary)
                            Text(
                                "${rep.windowLabel} • ${rep.articleCount} articles • ${formatShortTime(rep.generatedAtMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = mc.textMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPreviewDialog && state.lastPdfResult != null) {
        Dialog(
            onDismissRequest = { showPreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = MaritimeCopy.PDF_TITLE,
                            style = MaterialTheme.typography.titleSmall,
                            color = mc.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { showPreviewDialog = false }) {
                            Text(L("Fermer", "إغلاق", isArabic))
                        }
                    }
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: android.webkit.WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString() ?: return true
                                        if (com.example.data.network.UrlSafety.isSafeDisplayUrl(url)) {
                                            try {
                                                ctx.startActivity(
                                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                                )
                                            } catch (_: Exception) {
                                            }
                                        }
                                        return true
                                    }
                                }
                                loadDataWithBaseURL(
                                    null,
                                    state.lastPdfResult.htmlPreview,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
