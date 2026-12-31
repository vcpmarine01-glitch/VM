package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Article
import com.example.data.model.L
import com.example.data.model.MaritimeCopy
import com.example.data.notifications.BriefingNotificationScheduler
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MaritimeTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val casablancaTz: TimeZone = TimeZone.getTimeZone(MaritimeCopy.TIMEZONE_ID)
private val utcTz: TimeZone = TimeZone.getTimeZone("UTC")

/**
 * Converts a UTC-midnight date picker millis value into the start (00:00:00.000)
 * or end (23:59:59.999) of that calendar date in Africa/Casablanca.
 */
fun pickerUtcDateToCasablancaBound(utcMillis: Long, endOfDay: Boolean): Long {
    val utcCal = Calendar.getInstance(utcTz).apply { timeInMillis = utcMillis }
    val casaCal = Calendar.getInstance(casablancaTz).apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        if (endOfDay) {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        } else {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    return casaCal.timeInMillis
}

fun casablancaMsToPickerUtcMidnight(casablancaMs: Long): Long {
    val casaCal = Calendar.getInstance(casablancaTz).apply { timeInMillis = casablancaMs }
    val utcCal = Calendar.getInstance(utcTz).apply {
        set(Calendar.YEAR, casaCal.get(Calendar.YEAR))
        set(Calendar.MONTH, casaCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, casaCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return utcCal.timeInMillis
}

fun casablancaDayRange(daysBackStart: Int, daysBackEnd: Int = 0): Pair<Long, Long> {
    val start = Calendar.getInstance(casablancaTz).apply {
        add(Calendar.DAY_OF_YEAR, -daysBackStart)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val end = Calendar.getInstance(casablancaTz).apply {
        add(Calendar.DAY_OF_YEAR, -daysBackEnd)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
    return start to end
}

fun windowSlotForTimestamp(
    epochMs: Long,
    scheduleTimes: List<String> = BriefingNotificationScheduler.DEFAULT_CHECK_TIMES
): String? {
    if (epochMs <= 0L) return null
    val slots = BriefingNotificationScheduler.normalizeTimes(scheduleTimes)
    val cal = Calendar.getInstance(casablancaTz).apply { timeInMillis = epochMs }
    val mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    return slots.lastOrNull { slot ->
        val (h, m) = BriefingNotificationScheduler.parseHourMinute(slot) ?: return@lastOrNull false
        (h * 60 + m) <= mins
    } ?: slots.lastOrNull()
}

fun matchesDateAndCheckTime(
    article: Article,
    fromMs: Long?,
    toMs: Long?,
    checkTime: String?,
    scheduleTimes: List<String> = BriefingNotificationScheduler.DEFAULT_CHECK_TIMES
): Boolean {
    val matchFrom = fromMs == null || article.publishedAtMs >= fromMs
    val matchTo = toMs == null || article.publishedAtMs <= toMs
    val matchWindow = checkTime.isNullOrBlank() ||
        article.briefingWindow == checkTime ||
        windowSlotForTimestamp(article.publishedAtMs, scheduleTimes) == checkTime
    return matchFrom && matchTo && matchWindow
}

fun formatDateRangeLabel(fromMs: Long?, toMs: Long?, checkTime: String? = null): String? {
    val datePart = if (fromMs == null && toMs == null) null else {
        val fullFmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).apply { timeZone = casablancaTz }
        val shortFmt = SimpleDateFormat("dd/MM", Locale.FRANCE).apply { timeZone = casablancaTz }
        when {
            fromMs != null && toMs != null -> {
                val startStr = fullFmt.format(fromMs)
                val endStr = fullFmt.format(toMs)
                if (startStr == endStr) startStr else "${shortFmt.format(fromMs)} → $endStr"
            }
            fromMs != null -> "≥ ${fullFmt.format(fromMs)}"
            else -> "≤ ${fullFmt.format(toMs!!)}"
        }
    }
    return when {
        datePart != null && !checkTime.isNullOrBlank() -> "$datePart • $checkTime"
        datePart != null -> datePart
        !checkTime.isNullOrBlank() -> checkTime
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DateRangeFilterBar(
    fromMs: Long?,
    toMs: Long?,
    isArabic: Boolean,
    onSelectRange: (Long?, Long?) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    checkTimes: List<String> = BriefingNotificationScheduler.DEFAULT_CHECK_TIMES,
    selectedCheckTime: String? = null,
    onSelectCheckTime: (String?) -> Unit = {}
) {
    val mc = MaritimeTheme.colors
    val isDark = mc.isDark
    var showPicker by remember { mutableStateOf(false) }

    val activeLabel = remember(fromMs, toMs, selectedCheckTime) {
        formatDateRangeLabel(fromMs, toMs, selectedCheckTime)
    }
    val hasDateRange = fromMs != null || toMs != null
    val hasCustom = hasDateRange || !selectedCheckTime.isNullOrBlank()

    val todayRange = remember { casablancaDayRange(0, 0) }
    val weekRange = remember { casablancaDayRange(6, 0) }
    val monthRange = remember { casablancaDayRange(29, 0) }

    val isToday = fromMs != null && toMs != null &&
        kotlin.math.abs(fromMs - todayRange.first) < 60_000L && kotlin.math.abs(toMs - todayRange.second) < 60_000L
    val isWeek = fromMs != null && toMs != null &&
        kotlin.math.abs(fromMs - weekRange.first) < 60_000L && kotlin.math.abs(toMs - weekRange.second) < 60_000L
    val isMonth = fromMs != null && toMs != null &&
        kotlin.math.abs(fromMs - monthRange.first) < 60_000L && kotlin.math.abs(toMs - monthRange.second) < 60_000L

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xEE06254E) else MaterialTheme.colorScheme.surface,
        shadowElevation = if (isDark) 0.dp else 3.dp,
        border = BorderStroke(if (isDark) 1.dp else 0.9.dp, if (hasCustom) mc.gold else mc.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DateRange,
                        contentDescription = null,
                        tint = mc.goldHighlight,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = L("PÉRIODE (DU → AU)", "الفترة (من → إلى)", isArabic),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) mc.goldHighlight else mc.textPrimary
                    )
                }

                if (hasCustom) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onClear() }
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 6.dp)
                            .testTag("clear_date_range_btn")
                    ) {
                        Text(
                            text = activeLabel.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = mc.goldHighlight
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = L("Réinitialiser dates", "إعادة ضبط التاريخ", isArabic),
                            tint = mc.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DatePresetPill(
                    label = L("Fenêtre", "النافذة", isArabic),
                    selected = !hasCustom,
                    onClick = onClear,
                    tag = "date_preset_window"
                )
                DatePresetPill(
                    label = L("Aujourd'hui", "اليوم", isArabic),
                    selected = isToday,
                    onClick = { onSelectRange(todayRange.first, todayRange.second) },
                    tag = "date_preset_today"
                )
                DatePresetPill(
                    label = L("7 jours", "7 أيام", isArabic),
                    selected = isWeek,
                    onClick = { onSelectRange(weekRange.first, weekRange.second) },
                    tag = "date_preset_7d"
                )
                DatePresetPill(
                    label = L("30 jours", "30 يوماً", isArabic),
                    selected = isMonth,
                    onClick = { onSelectRange(monthRange.first, monthRange.second) },
                    tag = "date_preset_30d"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasDateRange && !isToday && !isWeek && !isMonth) mc.gold else mc.elevatedCard,
                    border = BorderStroke(1.dp, if (hasDateRange && !isToday && !isWeek && !isMonth) mc.gold else mc.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showPicker = true }
                        .testTag("open_date_range_picker_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        val fg = if (hasDateRange && !isToday && !isWeek && !isMonth) {
                            if (isDark) Color(0xFF061529) else Color.White
                        } else mc.textPrimary
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (hasDateRange && !isToday && !isWeek && !isMonth) {
                                formatDateRangeLabel(fromMs, toMs).orEmpty()
                            } else L("Choisir dates", "اختيار التواريخ", isArabic),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = fg
                        )
                    }
                }
            }

            // Check-time / briefing window selector (e.g., 07:00, 12:00, 18:00, 23:00, custom slots)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = mc.goldHighlight,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = L("CRÉNEAU :", "الموعد:", isArabic),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = mc.textSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DatePresetPill(
                    label = L("Tous", "الكل", isArabic),
                    selected = selectedCheckTime.isNullOrBlank(),
                    onClick = { onSelectCheckTime(null) },
                    tag = "check_time_filter_all"
                )
                checkTimes.forEach { slot ->
                    DatePresetPill(
                        label = slot,
                        selected = selectedCheckTime == slot,
                        onClick = {
                            onSelectCheckTime(if (selectedCheckTime == slot) null else slot)
                        },
                        tag = "check_time_filter_$slot",
                        monospace = true
                    )
                }
            }
        }
    }

    if (showPicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = fromMs?.let { casablancaMsToPickerUtcMidnight(it) },
            initialSelectedEndDateMillis = toMs?.let { casablancaMsToPickerUtcMidnight(it) }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sUtc = pickerState.selectedStartDateMillis
                        val eUtc = pickerState.selectedEndDateMillis ?: sUtc
                        if (sUtc != null) {
                            val fromBound = pickerUtcDateToCasablancaBound(sUtc, endOfDay = false)
                            val toBound = pickerUtcDateToCasablancaBound(eUtc ?: sUtc, endOfDay = true)
                            onSelectRange(minOf(fromBound, toBound), maxOf(fromBound, toBound))
                        }
                        showPicker = false
                    },
                    enabled = pickerState.selectedStartDateMillis != null,
                    modifier = Modifier.testTag("confirm_date_range_btn")
                ) {
                    Text(L("Appliquer", "تطبيق", isArabic))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(L("Annuler", "إلغاء", isArabic))
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        text = L("Sélectionner la période (Du → Au)", "اختر الفترة (من → إلى)", isArabic),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
            )
        }
    }
}

@Composable
private fun DatePresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    monospace: Boolean = false
) {
    val mc = MaritimeTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            if (mc.isDark) Color(0xFF0E64F1) else mc.gold
        } else mc.elevatedCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                if (mc.isDark) Color(0xFF3FA0FF) else mc.gold
            } else mc.border
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = if (monospace) JetBrainsMono else MaterialTheme.typography.labelSmall.fontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else mc.textPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
