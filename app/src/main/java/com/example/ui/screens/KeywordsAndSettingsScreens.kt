package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DefaultFeedsAndKeywords
import com.example.data.model.L
import com.example.data.model.VolumeId
import com.example.data.notifications.BriefingNotificationScheduler
import com.example.data.repository.AppPreferences
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MaritimeTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeywordsScreen(
    prefs: AppPreferences,
    onAddCustomKeyword: (String) -> Unit,
    onRemoveCustomKeyword: (String) -> Unit
) {
    val mc = MaritimeTheme.colors
    val isArabic = prefs.isArabic
    var customInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Custom Keywords card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.gold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = L("MOTS-CLÉS PERSONNALISÉS", "كلمات مفتاحية مخصصة", isArabic),
                        style = MaterialTheme.typography.labelMedium,
                        color = mc.goldHighlight
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customInput,
                            onValueChange = { customInput = it },
                            placeholder = { Text(L("Ex: FREMM, Agadir, drone USV...", "مثال: فرقاطة، أكادير...", isArabic)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_keyword_input")
                        )
                        Button(
                            onClick = {
                                if (customInput.isNotBlank()) {
                                    onAddCustomKeyword(customInput)
                                    customInput = ""
                                }
                            },
                            modifier = Modifier.testTag("add_custom_keyword_btn")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (prefs.customKeywords.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            prefs.customKeywords.forEach { kw ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveCustomKeyword(kw) },
                                    label = { Text(kw) },
                                    trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Core Search Keywords by Volume
        VolumeId.entries.forEach { vol ->
            item(key = "kw_${vol.name}") {
                val list = DefaultFeedsAndKeywords.keywordsByVolume[vol].orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, mc.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${vol.code} — ${L(vol.titleFr, vol.titleAr, isArabic)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = vol.accent
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            list.forEach { kw ->
                                AssistChip(onClick = {}, label = { Text(kw, style = MaterialTheme.typography.bodySmall) })
                            }
                        }
                    }
                }
            }
        }

        // Direct RSS feeds summary
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.RssFeed, contentDescription = null, tint = mc.verifiedGreen, modifier = Modifier.size(18.dp))
                        val defaultCount = DefaultFeedsAndKeywords.defaultSources.size
                        Text(
                            text = L(
                                "$defaultCount FLUX RSS DIRECTS VÉRIFIÉS",
                                "$defaultCount تغذية RSS مباشرة موثّقة",
                                isArabic
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = mc.verifiedGreen
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DefaultFeedsAndKeywords.defaultSources.forEach { src ->
                            AssistChip(onClick = {}, label = { Text(src.name, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        }

        // Excluded / Blocked Keywords
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.alertRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Block, contentDescription = null, tint = mc.alertRed, modifier = Modifier.size(18.dp))
                        Text(
                            text = L("FILTRE D'EXCLUSION (HORS SUJET)", "الكلمات المستبعدة (خارج الموضوع)", isArabic),
                            style = MaterialTheme.typography.labelMedium,
                            color = mc.alertRed
                        )
                    }
                    DefaultFeedsAndKeywords.excludedKeywordsByGroup.forEach { (group, terms) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(group, style = MaterialTheme.typography.titleSmall, color = mc.textPrimary)
                            Text(terms.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = mc.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    userEmail: String?,
    onToggleTheme: (Boolean) -> Unit,
    onToggleArabic: (Boolean) -> Unit,
    onToggleBilingualCards: (Boolean) -> Unit,
    onToggleAutoCollect: (Boolean) -> Unit,
    onToggleAutoPdf: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onAddCheckTime: (String) -> Unit,
    onUpdateCheckTime: (String, String) -> Unit,
    onRemoveCheckTime: (String) -> Unit,
    onResetCheckTimes: () -> Unit,
    onTestNotification: () -> Unit,
    onToggleAlertVol01: (Boolean) -> Unit,
    onToggleAlertNato: (Boolean) -> Unit,
    onToggleAlertSubs: (Boolean) -> Unit,
    onToggleAlertIncidents: (Boolean) -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val mc = MaritimeTheme.colors
    val isArabic = prefs.isArabic
    val context = LocalContext.current
    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_auth_banner_1798626057099) else null

    var notifPermissionGranted by remember {
        mutableStateOf(BriefingNotificationScheduler.canPostNotifications(context))
    }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }
    var permissionDeniedHint by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted && BriefingNotificationScheduler.canPostNotifications(context)
        permissionDeniedHint = !granted
        when (pendingPermissionAction) {
            "enable" -> {
                onToggleNotifications(granted)
            }
            "test" -> {
                if (granted) onTestNotification()
            }
        }
        pendingPermissionAction = null
    }

    var showTimePickerDialog by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<String?>(null) }
    var initialHour by remember { mutableStateOf(9) }
    var initialMinute by remember { mutableStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account card with maritime chart banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF060B15))
            ) {
                AsyncImage(
                    model = R.drawable.img_auth_banner_1798626057099,
                    contentDescription = "Account banner",
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xE6060B15), Color(0xBB0C1525))))
                )
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = L("COMPTE & SYNCHRONISATION CLOUD", "الحساب والمزامنة السحابية", isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFDFBE68)
                    )
                    Text(
                        text = userEmail ?: L("Mode local (hors connexion Firestore)", "الوضع المحلي (دون مزامنة سحابية)", isArabic),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    if (userEmail == null) {
                        Button(
                            onClick = onSignInClick,
                            modifier = Modifier.testTag("settings_google_signin_btn")
                        ) {
                            Text(L("Connexion avec Google", "تسجيل الدخول عبر Google", isArabic))
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOutClick,
                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                            modifier = Modifier.testTag("settings_signout_btn")
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L("Déconnexion", "تسجيل الخروج", isArabic), color = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }

        // Display & Language
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(18.dp))
                        Text(L("AFFICHAGE & LANGUE", "العرض واللغة", isArabic), style = MaterialTheme.typography.labelMedium, color = mc.goldHighlight)
                    }
                    SettingSwitchRow(
                        label = L("Interface en Arabe (RTL)", "واجهة عربية (من اليمين لليسار)", isArabic),
                        checked = prefs.isArabic,
                        onCheckedChange = onToggleArabic
                    )
                    SettingSwitchRow(
                        label = L("Mode sombre (Navy & Or)", "الوضع الداكن (كحلي وذهبي)", isArabic),
                        checked = prefs.darkTheme,
                        onCheckedChange = onToggleTheme
                    )
                    SettingSwitchRow(
                        label = L("Cartes bilingues FR + AR", "بطاقات ثنائية اللغة FR + AR", isArabic),
                        checked = prefs.showBilingualCards,
                        onCheckedChange = onToggleBilingualCards
                    )
                }
            }
        }

        // Scheduling & Notifications
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(18.dp))
                            Text(
                                L("PLANIFICATION (Africa/Casablanca)", "الجدولة (الدار البيضاء)", isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                color = mc.goldHighlight
                            )
                        }
                        TextButton(
                            onClick = onResetCheckTimes,
                            modifier = Modifier.testTag("reset_check_times_btn")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                L("Réinitialiser", "إعادة ضبط", isArabic),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Text(
                        text = L(
                            "Recevez une notification à chaque créneau pour lancer la collecte et télécharger le PDF.",
                            "تلقَّ إشعاراً عند كل موعد لبدء جمع الأخبار وتنزيل نشرة PDF.",
                            isArabic
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = mc.textSecondary
                    )

                    SettingSwitchRow(
                        label = L("Notifications aux créneaux", "الإشعارات عند المواعيد المجدولة", isArabic),
                        checked = prefs.notificationsEnabled && notifPermissionGranted,
                        switchTestTag = "toggle_notifications_switch",
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !BriefingNotificationScheduler.canPostNotifications(context)) {
                                pendingPermissionAction = "enable"
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notifPermissionGranted = BriefingNotificationScheduler.canPostNotifications(context)
                                permissionDeniedHint = enable && !notifPermissionGranted
                                onToggleNotifications(enable)
                            }
                        }
                    )

                    if (permissionDeniedHint || (prefs.notificationsEnabled && !notifPermissionGranted)) {
                        Text(
                            text = L(
                                "Autorisez les notifications dans les paramètres Android pour recevoir les rappels.",
                                "يرجى السماح بالإشعارات في إعدادات Android لتلقي التذكيرات.",
                                isArabic
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = mc.alertRed
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !BriefingNotificationScheduler.canPostNotifications(context)) {
                                pendingPermissionAction = "test"
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notifPermissionGranted = BriefingNotificationScheduler.canPostNotifications(context)
                                onTestNotification()
                            }
                        },
                        border = BorderStroke(1.dp, mc.gold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_notification_btn")
                    ) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = mc.goldHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            L("Tester la notification", "اختبار الإشعار", isArabic),
                            color = mc.goldHighlight
                        )
                    }

                    HorizontalDivider(color = mc.border.copy(alpha = 0.6f))

                    Text(
                        text = L(
                            "Créneaux actifs (${prefs.checkTimes.size})",
                            "المواعيد المفعّلة (${prefs.checkTimes.size})",
                            isArabic
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = mc.textPrimary
                    )

                    prefs.checkTimes.forEach { slot ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, mc.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = mc.goldHighlight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = slot,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = mc.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val parsed = BriefingNotificationScheduler.parseHourMinute(slot)
                                        initialHour = parsed?.first ?: 9
                                        initialMinute = parsed?.second ?: 0
                                        editingSlot = slot
                                        showTimePickerDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_check_time_$slot")
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = L("Modifier $slot", "تعديل $slot", isArabic),
                                        tint = mc.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveCheckTime(slot) },
                                    enabled = prefs.checkTimes.size > 1,
                                    modifier = Modifier.testTag("delete_check_time_$slot")
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = L("Supprimer $slot", "حذف $slot", isArabic),
                                        tint = if (prefs.checkTimes.size > 1) mc.alertRed else mc.textMuted.copy(alpha = 0.45f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            initialHour = 9
                            initialMinute = 0
                            editingSlot = null
                            showTimePickerDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_check_time_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L("Ajouter un créneau", "إضافة موعد جديد", isArabic))
                    }

                    HorizontalDivider(color = mc.border.copy(alpha = 0.6f))

                    SettingSwitchRow(
                        label = L("Collecte automatique aux créneaux", "الجمع التلقائي عند كل موعد", isArabic),
                        checked = prefs.autoCollect,
                        onCheckedChange = onToggleAutoCollect
                    )
                    SettingSwitchRow(
                        label = L("Export PDF automatique après collecte", "تصدير PDF تلقائياً بعد الجمع", isArabic),
                        checked = prefs.autoPdf,
                        onCheckedChange = onToggleAutoPdf
                    )
                }
            }
        }

        // Alert Rules
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, mc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = mc.goldHighlight, modifier = Modifier.size(18.dp))
                        Text(L("RÈGLES D'ALERTES CRITIQUES", "قواعد التنبيهات العاجلة", isArabic), style = MaterialTheme.typography.labelMedium, color = mc.goldHighlight)
                    }
                    SettingSwitchRow("VOL. 01 — Marine Royale & FAR", prefs.alertVol01, onToggleAlertVol01)
                    SettingSwitchRow("OTAN / NATO MARCOM", prefs.alertNato, onToggleAlertNato)
                    SettingSwitchRow(L("Sous-marins & systèmes stratégiques", "الغواصات والأنظمة الاستراتيجية", isArabic), prefs.alertSubmarines, onToggleAlertSubs)
                    SettingSwitchRow(L("Incidents maritimes & détroits", "الحوادث البحرية والمضائق", isArabic), prefs.alertIncidents, onToggleAlertIncidents)
                }
            }
        }
    }

    if (showTimePickerDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = {
                Text(
                    if (editingSlot == null) {
                        L("Nouveau créneau (Casablanca)", "موعد جديد (الدار البيضاء)", isArabic)
                    } else {
                        L("Modifier le créneau ${editingSlot.orEmpty()}", "تعديل الموعد ${editingSlot.orEmpty()}", isArabic)
                    }
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val formatted = BriefingNotificationScheduler.formatSlot(
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        val old = editingSlot
                        if (old == null) {
                            onAddCheckTime(formatted)
                        } else {
                            onUpdateCheckTime(old, formatted)
                        }
                        showTimePickerDialog = false
                    },
                    modifier = Modifier.testTag("confirm_time_picker_btn")
                ) {
                    Text(L("Enregistrer", "حفظ", isArabic))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePickerDialog = false }) {
                    Text(L("Annuler", "إلغاء", isArabic))
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaritimeTheme.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}
