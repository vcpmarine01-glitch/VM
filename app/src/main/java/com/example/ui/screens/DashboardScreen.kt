package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Article
import com.example.data.model.L
import com.example.data.model.VerificationStatus
import com.example.data.model.VolumeId
import com.example.data.repository.AppPreferences
import com.example.ui.MainUiState
import com.example.ui.components.AnalyticsPanel
import com.example.ui.components.ArticleIntelCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiStatCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MaritimeTheme
import com.example.ui.theme.Vol00Soft
import com.example.ui.theme.Vol01Soft
import com.example.ui.theme.Vol02Soft
import com.example.ui.theme.Vol03Soft
import com.example.ui.theme.Vol04Soft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: MainUiState,
    prefs: AppPreferences,
    isSignedIn: Boolean,
    lastCheckFormatted: String,
    onToggleVolume: (VolumeId) -> Unit,
    onSetDateRange: (Long?, Long?) -> Unit,
    onSelectCheckTime: (String?) -> Unit,
    onClearDateRange: () -> Unit,
    onStartCollect: () -> Unit,
    onRetryFailed: () -> Unit,
    onExportPdf: () -> Unit,
    onAnalyzeUrl: (String) -> Unit,
    onBookmark: (Article) -> Unit,
    onDelete: (Article) -> Unit,
    onOpenSignIn: () -> Unit,
    onDismissBanners: () -> Unit
) {
    val mc = MaritimeTheme.colors
    val isArabic = prefs.isArabic
    val isDark = mc.isDark
    var urlInput by remember { mutableStateOf("") }

    val fromMs = state.filterFromDateMs
    val toMs = state.filterToDateMs
    val checkTime = state.filterBriefingWindow
    val hasCustomFilter = fromMs != null || toMs != null || !checkTime.isNullOrBlank()
    val customRangeLabel = remember(fromMs, toMs, checkTime) {
        com.example.ui.components.formatDateRangeLabel(fromMs, toMs, checkTime)
    }

    val cutoffMs = prefs.lastCheckEpochMs.takeIf { it > 0L }
        ?: (System.currentTimeMillis() - 24L * 3600L * 1000L)
    val visibleArticles = remember(
        state.articles, state.selectedVolumes, cutoffMs, fromMs, toMs, checkTime, prefs.checkTimes, state.lastCollectedArticleIds
    ) {
        if (hasCustomFilter) {
            state.articles.filter {
                it.volumeEnum in state.selectedVolumes &&
                    com.example.ui.components.matchesDateAndCheckTime(
                        article = it,
                        fromMs = fromMs,
                        toMs = toMs,
                        checkTime = checkTime,
                        scheduleTimes = prefs.checkTimes
                    )
            }
        } else {
            val windowFiltered = state.articles.filter {
                it.volumeEnum in state.selectedVolumes &&
                    (it.publishedAtMs == 0L || it.publishedAtMs >= cutoffMs || it.id in state.lastCollectedArticleIds)
            }
            if (windowFiltered.isNotEmpty()) windowFiltered else state.articles.filter { it.volumeEnum in state.selectedVolumes }
        }
    }

    val verifiedCount = visibleArticles.count { it.verificationEnum == VerificationStatus.VERIFIED }
    val breakingCount = visibleArticles.count { it.breaking }
    val activeSourcesCount = state.sources.count { it.enabled }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sync notice banner when signed out
        if (!isSignedIn) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    shadowElevation = if (isDark) 0.dp else 4.dp,
                    border = BorderStroke(
                        1.1.dp,
                        if (isDark) Color(0xFF8B7F44) else Color(0xFFCDE2FA)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isDark) Brush.horizontalGradient(
                                    listOf(Color(0xE61F363B), Color(0xE6153048), Color(0xE6123354))
                                ) else Brush.horizontalGradient(
                                    listOf(Color(0xFFF3F8FF), Color(0xFFF3F8FF))
                                )
                            )
                    ) {
                        if (!isDark) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val wave = Path().apply {
                                    moveTo(size.width * 0.45f, size.height)
                                    cubicTo(size.width * 0.6f, size.height * 0.55f, size.width * 0.8f, size.height * 0.85f, size.width, size.height * 0.35f)
                                    lineTo(size.width, size.height)
                                    close()
                                }
                                drawPath(wave, Color(0x336FB7FF))
                            }
                        }
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E))
                            )
                            Text(
                                text = L(
                                    "Mode local actif — Connectez-vous avec Google pour synchroniser Firestore.",
                                    "الوضع المحلي نشط — سجّل الدخول عبر Google لمزامنة Firestore.",
                                    isArabic
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = mc.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isDark) Color(0xFF143C68) else Color.White,
                                shadowElevation = if (isDark) 0.dp else 2.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) Color(0xFF4778AD) else Color(0xFFCBE0F7)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onOpenSignIn() }
                                    .testTag("banner_google_signin_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "G",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isDark) Color(0xFF53A8FF) else Color(0xFF2563EB)
                                    )
                                    Text(
                                        text = L("Connexion", "دخول", isArabic),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = mc.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Info / Error feedback banners
        if (!state.infoBanner.isNullOrBlank() || !state.errorBanner.isNullOrBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.infoBanner?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = mc.verifiedGreenSoft,
                            border = BorderStroke(1.dp, mc.verifiedGreen.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDismissBanners() }
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = mc.verifiedGreen, modifier = Modifier.padding(10.dp))
                        }
                    }
                    state.errorBanner?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = mc.alertRedSoft,
                            border = BorderStroke(1.dp, mc.alertRed.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDismissBanners() }
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = mc.alertRed, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }

        // Hero Countdown Card (Radar grid + frigate in Dark Mode / Luminous sky waves in Light Mode)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isDark) Color(0xFF072B59) else Color(0xFFF6FAFF),
                shadowElevation = if (isDark) 0.dp else 6.dp,
                border = BorderStroke(
                    width = if (isDark) 1.2.dp else 1.dp,
                    color = if (isDark) Color(0xFF2A74BE) else Color(0xFFD2E4F8)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height

                        if (isDark) {
                            // Deep sapphire gradient with soft horizon glow behind the frigate
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color(0xFF072B59), Color(0xFF093A73), Color(0xFF0A4485))
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x6658B3FF), Color(0x22267AD0), Color.Transparent),
                                    center = Offset(w * 0.78f, h * 0.66f),
                                    radius = w * 0.48f
                                ),
                                radius = w * 0.48f,
                                center = Offset(w * 0.78f, h * 0.66f)
                            )

                            // Concentric radar grid rings sweeping from right horizon
                            val radarCenter = Offset(w * 0.80f, h * 0.64f)
                            val radarStroke = Color(0x2E7FC4FF)
                            for (rFrac in listOf(0.18f, 0.28f, 0.38f, 0.48f)) {
                                drawCircle(
                                    color = radarStroke,
                                    radius = w * rFrac,
                                    center = radarCenter,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f)
                                )
                            }
                            for (deg in listOf(-165.0, -145.0, -125.0, -105.0, -85.0)) {
                                val rad = Math.toRadians(deg)
                                drawLine(
                                    color = radarStroke,
                                    start = radarCenter,
                                    end = Offset(
                                        radarCenter.x + (kotlin.math.cos(rad) * w * 0.50f).toFloat(),
                                        radarCenter.y + (kotlin.math.sin(rad) * w * 0.50f).toFloat()
                                    ),
                                    strokeWidth = 1f
                                )
                            }
                        }

                        // Back wave
                        val backWave = Path().apply {
                            moveTo(0f, h * 0.88f)
                            cubicTo(w * 0.25f, h * 0.78f, w * 0.62f, h * 0.68f, w, h * 0.42f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            backWave,
                            brush = Brush.verticalGradient(
                                if (isDark) listOf(Color(0x552E84DB), Color(0x880B3F7D))
                                else listOf(Color(0x458BC6FF), Color(0x993590F5))
                            )
                        )

                        // Naval frigate silhouette resting on right horizon
                        val shipBaseY = h * 0.75f
                        val sx = w * 0.71f
                        val shipColor = if (isDark) Color(0xDD0A2E5C) else Color(0xAA4D84C2)
                        val shipHighlight = if (isDark) Color(0x667EC2FF) else Color.Transparent
                        val ship = Path().apply {
                            moveTo(sx, shipBaseY)
                            lineTo(sx + w * 0.24f, shipBaseY)
                            lineTo(sx + w * 0.225f, shipBaseY - 12f)
                            lineTo(sx + w * 0.16f, shipBaseY - 14f)
                            lineTo(sx + w * 0.135f, shipBaseY - 32f)
                            lineTo(sx + w * 0.095f, shipBaseY - 32f)
                            lineTo(sx + w * 0.09f, shipBaseY - 52f)
                            lineTo(sx + w * 0.078f, shipBaseY - 52f)
                            lineTo(sx + w * 0.074f, shipBaseY - 30f)
                            lineTo(sx + w * 0.05f, shipBaseY - 30f)
                            lineTo(sx + w * 0.036f, shipBaseY - 14f)
                            lineTo(sx + 6f, shipBaseY - 12f)
                            close()
                        }
                        drawPath(ship, shipColor)
                        if (isDark) {
                            drawPath(
                                ship,
                                shipHighlight,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                            )
                        }
                        drawLine(
                            shipColor,
                            Offset(sx + w * 0.084f, shipBaseY - 52f),
                            Offset(sx + w * 0.084f, shipBaseY - 68f),
                            strokeWidth = 2.2f
                        )

                        // Front glowing wave crest
                        val frontWave = Path().apply {
                            moveTo(w * 0.18f, h)
                            cubicTo(w * 0.48f, h * 0.78f, w * 0.76f, h * 0.68f, w, h * 0.74f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(
                            frontWave,
                            brush = Brush.horizontalGradient(
                                if (isDark) listOf(Color(0x55124B8E), Color(0xCC2478CF))
                                else listOf(Color(0x666DB7FF), Color(0xCC1E7CF0))
                            )
                        )
                    }

                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFFF5CB4C) else Color(0xFF0E64F1),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = L(
                                        "PROCHAINE FENÊTRE • ",
                                        "النافذة القادمة • ",
                                        isArabic
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) Color(0xFFF5CB4C) else mc.textPrimary
                                )
                                Text(
                                    text = state.countdown.nextWindowLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mc.textPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) Color(0x556E6633) else Color(0xFFCDE6FF),
                                border = if (isDark) BorderStroke(1.dp, Color(0xFF8C8042)) else null
                            ) {
                                Text(
                                    text = state.currentWindowLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) Color(0xFFF7D65C) else Color(0xFF0C48B8),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.countdown.countdownText,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = MaterialTheme.typography.displaySmall.fontSize * 1.25f
                            ),
                            color = mc.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        val slotsLabel = prefs.checkTimes.joinToString(" • ")
                        Text(
                            text = L(
                                "Créneaux : $slotsLabel\n(Casablanca)",
                                "المواعيد: $slotsLabel (الدار البيضاء)",
                                isArabic
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFE3EEF9) else mc.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = L("Coupure active : ", "آخر تحديث مرجعي: ", isArabic),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = mc.textPrimary
                            )
                            Text(
                                text = customRangeLabel ?: lastCheckFormatted,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (isDark) Color(0xFF6BC4FF) else mc.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Volume Filter Pills (Jewel-toned glass in Dark Mode / Pastel in Light Mode)
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VolumeId.entries.forEach { vol ->
                    val selected = vol in state.selectedVolumes
                    val (bgColor, pillBorder, pillIconTint) = if (isDark) {
                        when (vol) {
                            VolumeId.VOL_00 -> Triple(Color(0xFF06428A), Color(0xFF2188F2), Color(0xFF38BDF8))
                            VolumeId.VOL_01 -> Triple(Color(0xFF07458B), Color(0xFF2687EE), Color(0xFF42AEFF))
                            VolumeId.VOL_02 -> Triple(Color(0xFF076B6F), Color(0xFF21C0B6), Color(0xFF34D399))
                            VolumeId.VOL_03 -> Triple(Color(0xFF2E3B8C), Color(0xFF6C6FE8), Color(0xFFA78BFA))
                            VolumeId.VOL_04 -> Triple(Color(0xFF4F3E2D), Color(0xFFC48E3A), Color(0xFFF5B841))
                        }.let { (bg, bd, ic) ->
                            Triple(
                                bg.copy(alpha = if (selected) 0.94f else 0.42f),
                                bd.copy(alpha = if (selected) 0.95f else 0.35f),
                                ic.copy(alpha = if (selected) 1f else 0.55f)
                            )
                        }
                    } else {
                        val soft = when (vol) {
                            VolumeId.VOL_00 -> Vol00Soft
                            VolumeId.VOL_01 -> Vol01Soft
                            VolumeId.VOL_02 -> Vol02Soft
                            VolumeId.VOL_03 -> Vol03Soft
                            VolumeId.VOL_04 -> Vol04Soft
                        }
                        Triple(
                            soft.copy(alpha = if (selected) 1f else 0.55f),
                            if (selected) vol.accent.copy(alpha = 0.55f) else Color.Transparent,
                            vol.accent
                        )
                    }
                    val icon = when (vol) {
                        VolumeId.VOL_00 -> Icons.Outlined.PlayArrow
                        VolumeId.VOL_01 -> Icons.Outlined.Shield
                        VolumeId.VOL_02 -> Icons.Outlined.VerifiedUser
                        VolumeId.VOL_03 -> Icons.Outlined.VerifiedUser
                        VolumeId.VOL_04 -> Icons.Outlined.Shield
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = BorderStroke(
                            width = if (selected) 1.3.dp else 0.8.dp,
                            color = pillBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleVolume(vol) }
                            .testTag("filter_chip_${vol.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = pillIconTint, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${vol.code.removePrefix("VOL. ")} ${L(vol.shortFr, vol.shortAr, isArabic)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) Color(0xFFF4F8FF) else Color(0xFF0C234B)
                            )
                        }
                    }
                }
            }
        }

        // Primary Gradient CTA Row ("Collecter" + "Bulletin PDF")
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.horizontalGradient(listOf(mc.ctaStart, mc.ctaEnd)))
                        .clickable(enabled = !state.isCollecting) { onStartCollect() }
                        .testTag("collect_now_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val ctaFg = if (isDark) Color(0xFF060B15) else Color.White
                        if (state.isCollecting) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = ctaFg)
                        } else {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ctaFg, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = state.collectionStatus ?: L("Collecter", "جمع الأخبار", isArabic),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ctaFg,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onExportPdf,
                    enabled = !state.isGeneratingPdf,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.8.dp, mc.gold),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isDark) Color(0xFF052248) else Color.White,
                        contentColor = if (isDark) mc.goldHighlight else Color(0xFF0C48B8)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("export_pdf_button")
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        L("Bulletin PDF", "نشرة PDF", isArabic),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }

            if (state.failedSourceIds.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onRetryFailed,
                    enabled = !state.isCollecting,
                    border = BorderStroke(1.dp, mc.alertRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mc.alertRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("retry_failed_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L("Réessayer les sources en échec (${state.failedSourceIds.size})", "إعادة المصادر المتعثرة (${state.failedSourceIds.size})", isArabic))
                }
            }
        }

        // 4 KPI Cards (2×2 grid matching reference screenshot)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiStatCard(
                        label = L("ARTICLES FENÊTRE", "مقالات الفترة", isArabic),
                        value = "${visibleArticles.size}",
                        accent = if (isDark) Color(0xFFF5CB4C) else Color(0xFF0E64F1),
                        icon = Icons.Outlined.Article,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        label = L("VÉRIFIÉS IA", "موثّقة بالذكاء", isArabic),
                        value = "$verifiedCount",
                        accent = if (isDark) Color(0xFF2EE2A8) else Color(0xFF0D9488),
                        icon = Icons.Outlined.Verified,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiStatCard(
                        label = L("ALERTES CRITIQUES", "تنبيهات عاجلة", isArabic),
                        value = "$breakingCount",
                        accent = if (isDark) Color(0xFFFF5468) else Color(0xFFE11D48),
                        icon = Icons.Outlined.WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        label = L("SOURCES ACTIVES", "المصادر النشطة", isArabic),
                        value = "$activeSourcesCount",
                        accent = if (isDark) Color(0xFF42AEFF) else Color(0xFF2563EB),
                        icon = Icons.Outlined.RssFeed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick URL Analyzer Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (isDark) 0.dp else 4.dp,
                border = BorderStroke(if (isDark) 1.1.dp else 1.dp, mc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Link, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(18.dp))
                        Text(
                            text = L("ANALYSEUR RAPIDE D'URL", "محلّل الروابط السريع", isArabic),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) mc.goldHighlight else mc.textPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            placeholder = {
                                Text(
                                    "https://www.navalnews.com/...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) Color(0xFF8FB1D6) else mc.textMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = if (isDark) Color(0xFF041B3B) else Color.Transparent,
                                focusedContainerColor = if (isDark) Color(0xFF041B3B) else Color.Transparent,
                                unfocusedBorderColor = mc.border,
                                focusedBorderColor = mc.gold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_url_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            border = if (isDark) BorderStroke(1.dp, Color(0xFF4B7CAE)) else null,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            if (isDark) listOf(Color(0xFF2B5685), Color(0xFF1F426E))
                                            else listOf(mc.ctaStart, mc.ctaEnd)
                                        )
                                    )
                                    .clickable(enabled = !state.isAnalyzingUrl && urlInput.isNotBlank()) {
                                        onAnalyzeUrl(urlInput)
                                        urlInput = ""
                                    }
                                    .padding(horizontal = 20.dp)
                                    .testTag("quick_url_analyze_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                val verifyFg = Color.White
                                if (state.isAnalyzingUrl) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = verifyFg)
                                } else {
                                    Text(
                                        L("Vérifier", "تحليل", isArabic),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = verifyFg
                                    )
                                }
                            }
                        }
                    }
                    state.urlAnalyzerResult?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = mc.verifiedGreen)
                    }
                    state.urlAnalyzerError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = mc.alertRed)
                    }
                }
            }
        }

        // Custom Date Range & Check-Time Filter (From -> To + Slot)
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

        // Analytics Panel
        item {
            AnalyticsPanel(articles = state.articles, isArabic = isArabic)
        }

        // Volume-grouped live articles
        if (visibleArticles.isEmpty()) {
            item {
                EmptyStatePanel(
                    title = if (hasCustomFilter) {
                        L("Aucun article sur cette période", "لا توجد مقالات خلال هذه الفترة", isArabic)
                    } else {
                        L("Aucune dépêche collectée pour l'instant", "لا توجد أخبار مجمّعة حالياً", isArabic)
                    },
                    subtitle = if (hasCustomFilter) {
                        L(
                            "Filtre actif : ${customRangeLabel.orEmpty()}. Lancez une collecte ou élargissez vos dates/créneau.",
                            "الفلتر النشط: ${customRangeLabel.orEmpty()}. ابدأ الجمع أو وسّع نطاق التواريخ/الموعد.",
                            isArabic
                        )
                    } else {
                        L(
                            "Lancez une collecte en direct sur les $activeSourcesCount sources vérifiées et Bing News pour afficher et traduire les actualités réelles.",
                            "ابدأ الجمع المباشر من $activeSourcesCount مصدراً موثّقاً وBing News لعرض الأخبار الحقيقية وترجمتها.",
                            isArabic
                        )
                    },
                    ctaLabel = L("Lancer la collecte", "بدء الجمع المباشر", isArabic),
                    onCtaClick = onStartCollect
                )
            }
        } else {
            val grouped = VolumeId.entries.mapNotNull { vol ->
                val list = visibleArticles.filter { it.volumeEnum == vol }
                if (list.isEmpty()) null else vol to list
            }
            grouped.forEach { (vol, list) ->
                item(key = "hdr_${vol.name}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(vol.accent)
                        )
                        Text(
                            text = "${vol.code} — ${L(vol.titleFr, vol.titleAr, isArabic)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = mc.textPrimary
                        )
                        Spacer(Modifier.weight(1f))
                        Text(text = "${list.size}", style = MaterialTheme.typography.labelMedium, color = vol.accent)
                    }
                }
                items(list, key = { it.id }) { article ->
                    ArticleIntelCard(
                        article = article,
                        showBilingual = prefs.showBilingualCards,
                        isArabic = isArabic,
                        onBookmark = { onBookmark(article) },
                        onDelete = { onDelete(article) }
                    )
                }
            }
        }
    }
}
