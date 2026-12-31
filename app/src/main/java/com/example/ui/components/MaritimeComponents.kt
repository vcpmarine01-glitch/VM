package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Article
import com.example.data.model.L
import com.example.data.model.ReliabilityGrade
import com.example.data.model.VerificationStatus
import com.example.data.model.VolumeId
import com.example.data.network.UrlSafety
import com.example.ui.theme.IbmPlexSansArabic
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MaritimeTheme
import com.example.ui.theme.PlusJakartaSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun safeOpenUrl(context: Context, rawUrl: String) {
    if (!UrlSafety.isSafeDisplayUrl(rawUrl)) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl.trim())).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // Ignore if no handler available
    }
}

fun formatShortTime(epochMs: Long): String {
    if (epochMs <= 0L) return "--:--"
    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).apply {
        timeZone = TimeZone.getTimeZone("Africa/Casablanca")
    }
    return fmt.format(Date(epochMs))
}

@Composable
fun KpiStatCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val mc = MaritimeTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (mc.isDark) Color(0xEE06254E) else MaterialTheme.colorScheme.surface,
        shadowElevation = if (mc.isDark) 0.dp else 4.dp,
        border = BorderStroke(if (mc.isDark) 1.1.dp else 1.dp, mc.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = mc.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = if (mc.isDark) 0.20f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = mc.textPrimary
            )
        }
    }
}

@Composable
fun ReliabilityBadge(grade: ReliabilityGrade) {
    val mc = MaritimeTheme.colors
    val color = when (grade) {
        ReliabilityGrade.A -> mc.verifiedGreen
        ReliabilityGrade.B -> Color(0xFF0E64F1)
        ReliabilityGrade.C -> mc.goldHighlight
        ReliabilityGrade.D -> mc.pendingAmber
        ReliabilityGrade.E -> mc.alertRed
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = grade.name,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
fun VolumeBadge(volume: VolumeId, isArabic: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(volume.accent.copy(alpha = 0.14f))
            .border(1.dp, volume.accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = "${volume.code} • ${L(volume.shortFr, volume.shortAr, isArabic)}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = volume.accent,
            maxLines = 1
        )
    }
}

@Composable
fun ArticleIntelCard(
    article: Article,
    showBilingual: Boolean,
    isArabic: Boolean,
    onBookmark: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mc = MaritimeTheme.colors
    val context = LocalContext.current
    val vol = article.volumeEnum

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("article_card_${article.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (mc.isDark) 0.dp else 4.dp,
        border = BorderStroke(
            width = if (article.breaking) 1.5.dp else 1.dp,
            color = if (article.breaking) mc.alertRed.copy(alpha = 0.7f) else mc.border
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Top badges row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VolumeBadge(vol, isArabic)
                ReliabilityBadge(article.reliabilityEnum)
                if (article.breaking) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(mc.alertRedSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Outlined.WarningAmber,
                            contentDescription = "Alert",
                            tint = mc.alertRed,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = L("ALERTE", "عاجل", isArabic),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = mc.alertRed
                        )
                    }
                } else if (article.verificationEnum == VerificationStatus.VERIFIED) {
                    Icon(
                        Icons.Outlined.Verified,
                        contentDescription = "Verified",
                        tint = mc.verifiedGreen,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatShortTime(article.publishedAtMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = mc.textMuted
                )
            }

            Spacer(Modifier.height(10.dp))

            // Main content row with small square thumbnail
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Small square thumbnail (object-cover with brass hairline border)
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(mc.elevatedCard)
                        .border(1.dp, mc.gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!article.imageUrl.isNullOrBlank() && UrlSafety.isSafeDisplayUrl(article.imageUrl)) {
                        AsyncImage(
                            model = article.imageUrl,
                            contentDescription = article.titleFr,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(76.dp)
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Outlined.Explore,
                                contentDescription = null,
                                tint = vol.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = vol.code.removePrefix("VOL. "),
                                style = MaterialTheme.typography.labelSmall,
                                color = mc.gold
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (showBilingual) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = article.titleFr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = PlusJakartaSans),
                                    color = mc.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = article.summaryFr,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PlusJakartaSans),
                                    color = mc.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(vertical = 6.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(mc.border)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = article.titleAr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = IbmPlexSansArabic),
                                    color = mc.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = article.summaryAr,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = IbmPlexSansArabic),
                                    color = mc.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Text(
                            text = L(article.titleFr, article.titleAr, isArabic),
                            style = MaterialTheme.typography.titleSmall,
                            color = mc.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = L(article.summaryFr, article.summaryAr, isArabic),
                            style = MaterialTheme.typography.bodySmall,
                            color = mc.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Footer meta + actions (>= 48dp touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append(article.sourceName)
                            if (article.country.isNotBlank()) append(" • ${article.country}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.goldHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${article.language} • ${L(article.verificationEnum.labelFr, article.verificationEnum.labelAr, isArabic)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.textMuted,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier.testTag("bookmark_article_${article.id}")
                ) {
                    Icon(
                        imageVector = if (article.bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = L("Favori", "حفظ", isArabic),
                        tint = if (article.bookmarked) mc.goldHighlight else mc.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { safeOpenUrl(context, article.url) },
                    modifier = Modifier.testTag("open_article_${article.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = L("Ouvrir la source", "فتح المصدر", isArabic),
                        tint = mc.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_article_${article.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = L("Supprimer", "حذف", isArabic),
                        tint = mc.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AnalyticsPanel(
    articles: List<Article>,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val mc = MaritimeTheme.colors
    val volCounts = VolumeId.entries.map { vol ->
        vol to articles.count { it.volumeEnum == vol }
    }
    val maxVol = (volCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    val relCounts = ReliabilityGrade.entries.map { grade ->
        grade to articles.count { it.reliabilityEnum == grade }
    }
    val maxRel = (relCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    val frCount = articles.count { it.language == "FR" }
    val arCount = articles.count { it.language == "AR" }
    val otherCount = (articles.size - frCount - arCount).coerceAtLeast(0)
    val totalLang = (frCount + arCount + otherCount).coerceAtLeast(1)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (mc.isDark) 0.dp else 4.dp,
        border = BorderStroke(1.dp, mc.border)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = L("ANALYSE & RÉPARTITION", "التحليل والتوزيع", isArabic),
                style = MaterialTheme.typography.labelMedium,
                color = mc.goldHighlight
            )

            // Volume breakdown bars
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                volCounts.forEach { (vol, count) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = vol.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = mc.textSecondary,
                            modifier = Modifier.width(52.dp)
                        )
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                        ) {
                            drawRoundRect(
                                color = mc.border,
                                cornerRadius = CornerRadius(5f, 5f),
                                size = size
                            )
                            val frac = count.toFloat() / maxVol.toFloat()
                            if (frac > 0f) {
                                drawRoundRect(
                                    color = vol.accent,
                                    cornerRadius = CornerRadius(5f, 5f),
                                    size = Size(size.width * frac, size.height)
                                )
                            }
                        }
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = mc.textPrimary,
                            modifier = Modifier.width(24.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Language donut
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        val stroke = Stroke(width = 10f, cap = StrokeCap.Butt)
                        val frSweep = 360f * (frCount.toFloat() / totalLang)
                        val arSweep = 360f * (arCount.toFloat() / totalLang)
                        val otherSweep = 360f - frSweep - arSweep
                        if (articles.isEmpty()) {
                            drawArc(mc.border, 0f, 360f, false, style = stroke)
                        } else {
                            var start = -90f
                            drawArc(Color(0xFF38BDF8), start, frSweep, false, style = stroke); start += frSweep
                            drawArc(mc.goldHighlight, start, arSweep, false, style = stroke); start += arSweep
                            drawArc(Color(0xFFA78BFA), start, otherSweep, false, style = stroke)
                        }
                    }
                    Text(
                        text = "${articles.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = mc.textPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "FR: $frCount  •  AR: $arCount  •  INTL: $otherCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = mc.textSecondary
                    )
                    // Mini reliability A-E sparkline bars
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        relCounts.forEach { (grade, count) ->
                            val barColor = when (grade) {
                                ReliabilityGrade.A -> mc.verifiedGreen
                                ReliabilityGrade.B -> Color(0xFF38BDF8)
                                ReliabilityGrade.C -> mc.goldHighlight
                                ReliabilityGrade.D -> mc.pendingAmber
                                ReliabilityGrade.E -> mc.alertRed
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                val h = (6 + (count.toFloat() / maxRel) * 20).dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(h)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (count == 0) mc.border else barColor)
                                )
                                Text(
                                    text = grade.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mc.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    icon: ImageVector = Icons.Outlined.Explore
) {
    val mc = MaritimeTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (mc.isDark) 0.dp else 4.dp,
        border = BorderStroke(1.dp, mc.border)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(mc.goldSoft)
                    .border(1.dp, mc.gold.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = mc.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = mc.textSecondary
            )
            if (ctaLabel != null && onCtaClick != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onCtaClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("empty_state_cta")
                ) {
                    Text(ctaLabel)
                }
            }
        }
    }
}
