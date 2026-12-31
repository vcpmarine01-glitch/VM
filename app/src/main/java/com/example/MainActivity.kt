package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutGoogle
import com.example.data.model.AppNavDestination
import com.example.data.model.L
import com.example.data.model.MaritimeCopy
import com.example.ui.MainViewModel
import com.example.ui.screens.ArchivesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.KeywordsScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.screens.VolumesScreen
import com.example.ui.theme.CinzelDisplay
import com.example.ui.theme.MaritimeTheme
import com.example.ui.theme.VeilleMaritimeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mandatory: Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            VeilleMaritimeRoot()
        }
    }
}

@Composable
private fun VeilleMaritimeRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember {
        mutableStateOf(
            try { Firebase.auth.currentUser } catch (_: Exception) { null }
        )
    }

    DisposableEffect(Unit) {
        val auth = try { Firebase.auth } catch (_: Exception) { null }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = try { Firebase.auth.currentUser } catch (_: Exception) { null } },
            onUnauthenticated = {},
            scope = scope
        )
    }

    val uidKey = currentUser?.uid ?: "signed_out_local"
    key(uidKey) {
        val vm: MainViewModel = viewModel(
            key = uidKey,
            factory = viewModelFactory {
                initializer {
                    MainViewModel(context.applicationContext, currentUser?.uid)
                }
            }
        )
        VeilleMaritimeApp(
            viewModel = vm,
            userEmail = currentUser?.email,
            isSignedIn = currentUser != null,
            credentialManager = credentialManager,
            onAuthChanged = { currentUser = try { Firebase.auth.currentUser } catch (_: Exception) { null } }
        )
    }
}

private fun iconFor(dest: AppNavDestination): ImageVector = when (dest) {
    AppNavDestination.DASHBOARD -> Icons.Outlined.Dashboard
    AppNavDestination.VOLUMES -> Icons.Outlined.Layers
    AppNavDestination.ARCHIVES -> Icons.Outlined.Archive
    AppNavDestination.MAP -> Icons.Outlined.Map
    AppNavDestination.REPORTS -> Icons.Outlined.PictureAsPdf
    AppNavDestination.SOURCES -> Icons.Outlined.RssFeed
    AppNavDestination.KEYWORDS -> Icons.Outlined.Key
    AppNavDestination.SETTINGS -> Icons.Outlined.Settings
}

@Composable
private fun VeilleMaritimeApp(
    viewModel: MainViewModel,
    userEmail: String?,
    isSignedIn: Boolean,
    credentialManager: CredentialManager,
    onAuthChanged: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var currentDest by remember { mutableStateOf(AppNavDestination.DASHBOARD) }
    var showSignInDialog by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val askNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        com.example.data.notifications.BriefingNotificationScheduler.ensureChannel(context)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (currentDest != AppNavDestination.DASHBOARD) {
        BackHandler { currentDest = AppNavDestination.DASHBOARD }
    }

    val compactBottomItems = listOf(
        AppNavDestination.DASHBOARD,
        AppNavDestination.VOLUMES,
        AppNavDestination.MAP,
        AppNavDestination.SOURCES,
        AppNavDestination.REPORTS
    )

    VeilleMaritimeTheme(darkTheme = prefs.darkTheme, isArabic = prefs.isArabic) {
        val mc = MaritimeTheme.colors
        val isArabic = prefs.isArabic

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 700.dp

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !isExpanded,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = R.drawable.ic_maritime_emblem_1798626057311,
                                    contentDescription = "Veille Maritime emblem",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                )
                                Column {
                                    Text(
                                        text = MaritimeCopy.BRAND_LATIN,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CinzelDisplay),
                                        color = mc.goldHighlight
                                    )
                                    Text(
                                        text = MaritimeCopy.BRAND_ARABIC,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mc.textSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = mc.border)
                            Spacer(Modifier.height(8.dp))
                            AppNavDestination.entries.forEach { dest ->
                                NavigationDrawerItem(
                                    selected = currentDest == dest,
                                    onClick = {
                                        currentDest = dest
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(iconFor(dest), contentDescription = null) },
                                    label = { Text(L(dest.labelFr, dest.labelAr, isArabic)) },
                                    modifier = Modifier.testTag("drawer_item_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = Color.Transparent,
                    topBar = {
                        Surface(
                            color = if (mc.isDark) Color(0xF507254D) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            shadowElevation = if (mc.isDark) 0.dp else 4.dp,
                            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                            border = BorderStroke(0.9.dp, if (mc.isDark) Color(0xFF1E568F) else mc.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isExpanded) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_drawer_btn")
                                    ) {
                                        Icon(
                                            Icons.Outlined.Menu,
                                            contentDescription = "Menu",
                                            tint = if (mc.isDark) mc.goldHighlight else mc.textPrimary
                                        )
                                    }
                                }
                                AsyncImage(
                                    model = R.drawable.ic_maritime_emblem_1798626057311,
                                    contentDescription = "Emblem",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) MaritimeCopy.BRAND_ARABIC else MaritimeCopy.BRAND_LATIN,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (isArabic) MaterialTheme.typography.titleSmall.fontFamily else CinzelDisplay,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = mc.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                // FR+AR bilingual card toggle
                                IconButton(
                                    onClick = { viewModel.setBilingualCards(!prefs.showBilingualCards) },
                                    modifier = Modifier.testTag("toggle_bilingual_cards_btn")
                                ) {
                                    Text(
                                        text = if (prefs.showBilingualCards) "FR★AR" else "1L",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (prefs.showBilingualCards) {
                                            if (mc.isDark) mc.goldHighlight else mc.textPrimary
                                        } else mc.textMuted
                                    )
                                }
                                // Dark / Light mode toggle
                                IconButton(
                                    onClick = { viewModel.setDarkTheme(!prefs.darkTheme) },
                                    modifier = Modifier.testTag("toggle_theme_btn")
                                ) {
                                    Icon(
                                        imageVector = if (prefs.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                        contentDescription = "Theme",
                                        tint = if (prefs.darkTheme) Color(0xFFF5CB4C) else Color(0xFFEAB308),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                // FR / AR LTR/RTL switcher
                                IconButton(
                                    onClick = { viewModel.setArabic(!prefs.isArabic) },
                                    modifier = Modifier.testTag("toggle_language_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Translate,
                                        contentDescription = "Language",
                                        tint = if (mc.isDark) Color(0xFFF4F8FF) else mc.goldHighlight,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                // Google account button
                                IconButton(
                                    onClick = {
                                        if (isSignedIn) currentDest = AppNavDestination.SETTINGS
                                        else showSignInDialog = true
                                    },
                                    modifier = Modifier.testTag("header_auth_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountCircle,
                                        contentDescription = "Account",
                                        tint = if (isSignedIn) mc.verifiedGreen else mc.textPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            Surface(
                                color = if (mc.isDark) Color(0xF5062247) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                shadowElevation = if (mc.isDark) 0.dp else 10.dp,
                                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                                border = BorderStroke(0.9.dp, if (mc.isDark) Color(0xFF2366A8) else mc.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    compactBottomItems.forEach { dest ->
                                        val selected = currentDest == dest
                                        val pillShape = RoundedCornerShape(if (mc.isDark) 16.dp else 24.dp)
                                        val tint = if (selected) Color.White else {
                                            if (mc.isDark) Color(0xFFE2EEFC) else mc.textPrimary
                                        }
                                        val pillGradient = if (mc.isDark) {
                                            listOf(Color(0xFF2793FF), Color(0xFF0A66E8))
                                        } else {
                                            listOf(mc.ctaStart, mc.ctaEnd)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(pillShape)
                                                .then(
                                                    if (selected) Modifier.background(
                                                        androidx.compose.ui.graphics.Brush.verticalGradient(pillGradient)
                                                    ) else Modifier
                                                )
                                                .clickable { currentDest = dest }
                                                .semantics {
                                                    role = Role.Tab
                                                    this.selected = selected
                                                }
                                                .testTag("nav_${dest.route}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = iconFor(dest),
                                                    contentDescription = L(dest.labelFr, dest.labelAr, isArabic),
                                                    tint = tint,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = L(dest.labelFr, dest.labelAr, isArabic),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = tint,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    if (mc.isDark) listOf(Color(0xFF06234B), Color(0xFF05244E), Color(0xFF021A3B))
                                    else listOf(Color(0xFFF3F8FF), Color(0xFFE9F3FD), Color(0xFFDCECFD))
                                )
                            )
                    ) {
                        if (mc.isDark) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val swell1 = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(0f, h * 0.48f)
                                    cubicTo(w * 0.30f, h * 0.36f, w * 0.65f, h * 0.56f, w, h * 0.40f)
                                    lineTo(w, h)
                                    lineTo(0f, h)
                                    close()
                                }
                                drawPath(
                                    swell1,
                                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color(0x221A6EC4), Color(0x0A062044))
                                    )
                                )
                                val swell2 = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(0f, h * 0.62f)
                                    cubicTo(w * 0.38f, h * 0.52f, w * 0.72f, h * 0.68f, w, h * 0.54f)
                                    lineTo(w, h)
                                    lineTo(0f, h)
                                    close()
                                }
                                drawPath(
                                    swell2,
                                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(Color(0x2B2486DE), Color(0x08031630))
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                        if (isExpanded) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                AppNavDestination.entries.forEach { dest ->
                                    NavigationRailItem(
                                        selected = currentDest == dest,
                                        onClick = { currentDest = dest },
                                        icon = { Icon(iconFor(dest), contentDescription = dest.labelFr) },
                                        label = { Text(L(dest.labelFr, dest.labelAr, isArabic), maxLines = 1) }
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentDest) {
                                AppNavDestination.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    prefs = prefs,
                                    isSignedIn = isSignedIn,
                                    lastCheckFormatted = if (prefs.lastCheckEpochMs > 0L) {
                                        viewModel.formatCasablanca(prefs.lastCheckEpochMs)
                                    } else L("24 dernières heures", "آخر 24 ساعة", isArabic),
                                    onToggleVolume = viewModel::toggleVolumeFilter,
                                    onSetDateRange = viewModel::setDateRangeFilter,
                                    onSelectCheckTime = viewModel::setCheckTimeFilter,
                                    onClearDateRange = viewModel::clearDateRangeFilter,
                                    onStartCollect = { viewModel.triggerLiveCollection() },
                                    onRetryFailed = { viewModel.triggerLiveCollection(retryFailedOnly = true) },
                                    onExportPdf = {
                                        viewModel.generatePdfBulletin()
                                        currentDest = AppNavDestination.REPORTS
                                    },
                                    onAnalyzeUrl = viewModel::analyzeUrl,
                                    onBookmark = viewModel::toggleBookmark,
                                    onDelete = viewModel::deleteArticle,
                                    onOpenSignIn = { showSignInDialog = true },
                                    onDismissBanners = viewModel::dismissBanners
                                )
                                AppNavDestination.VOLUMES -> VolumesScreen(
                                    state = state,
                                    prefs = prefs,
                                    onCollectVolume = { vol -> viewModel.triggerLiveCollection(setOf(vol)) },
                                    onBookmark = viewModel::toggleBookmark,
                                    onDelete = viewModel::deleteArticle
                                )
                                AppNavDestination.ARCHIVES -> ArchivesScreen(
                                    state = state,
                                    prefs = prefs,
                                    onSetDateRange = viewModel::setDateRangeFilter,
                                    onSelectCheckTime = viewModel::setCheckTimeFilter,
                                    onClearDateRange = viewModel::clearDateRangeFilter,
                                    onAddSavedSearch = viewModel::addSavedSearch,
                                    onRemoveSavedSearch = viewModel::removeSavedSearch,
                                    onExportFilteredPdf = { list ->
                                        viewModel.generatePdfBulletin(articlesOverride = list)
                                        currentDest = AppNavDestination.REPORTS
                                    },
                                    onBookmark = viewModel::toggleBookmark,
                                    onDelete = viewModel::deleteArticle
                                )
                                AppNavDestination.MAP -> MapScreen(
                                    articles = state.articles,
                                    isArabic = isArabic
                                )
                                AppNavDestination.REPORTS -> ReportsScreen(
                                    state = state,
                                    isArabic = isArabic,
                                    checkTimes = prefs.checkTimes,
                                    onSetDateRange = viewModel::setDateRangeFilter,
                                    onSelectCheckTime = viewModel::setCheckTimeFilter,
                                    onClearDateRange = viewModel::clearDateRangeFilter,
                                    onGeneratePdf = { vols -> viewModel.generatePdfBulletin(vols) }
                                )
                                AppNavDestination.SOURCES -> SourcesScreen(
                                    state = state,
                                    customArchiveEntries = prefs.customArchiveSources,
                                    isArabic = isArabic,
                                    onAddSource = viewModel::addSource,
                                    onToggleSource = viewModel::toggleSourceEnabled,
                                    onDeleteSource = viewModel::deleteSource,
                                    onSeedDefaults = viewModel::seedRecommendedSources,
                                    onCheckHealth = viewModel::checkAllSourcesHealth,
                                    onResolveYoutube = viewModel::resolveYoutubeChannel,
                                    onImportEntry = viewModel::importDirectoryEntry,
                                    onImportBatch = viewModel::importDirectoryBatch
                                )
                                AppNavDestination.KEYWORDS -> KeywordsScreen(
                                    prefs = prefs,
                                    onAddCustomKeyword = viewModel::addCustomKeyword,
                                    onRemoveCustomKeyword = viewModel::removeCustomKeyword
                                )
                                AppNavDestination.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    userEmail = userEmail,
                                    onToggleTheme = viewModel::setDarkTheme,
                                    onToggleArabic = viewModel::setArabic,
                                    onToggleBilingualCards = viewModel::setBilingualCards,
                                    onToggleAutoCollect = viewModel::setAutoCollect,
                                    onToggleAutoPdf = viewModel::setAutoPdf,
                                    onToggleNotifications = viewModel::setNotificationsEnabled,
                                    onAddCheckTime = viewModel::addCheckTime,
                                    onUpdateCheckTime = viewModel::updateCheckTime,
                                    onRemoveCheckTime = viewModel::removeCheckTime,
                                    onResetCheckTimes = viewModel::resetCheckTimes,
                                    onTestNotification = viewModel::sendTestNotification,
                                    onToggleAlertVol01 = viewModel::setAlertVol01,
                                    onToggleAlertNato = viewModel::setAlertNato,
                                    onToggleAlertSubs = viewModel::setAlertSubmarines,
                                    onToggleAlertIncidents = viewModel::setAlertIncidents,
                                    onSignInClick = { showSignInDialog = true },
                                    onSignOutClick = {
                                        signOutGoogle(credentialManager, scope) {
                                            onAuthChanged()
                                        }
                                    }
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        if (showSignInDialog) {
            AlertDialog(
                onDismissRequest = { if (!isSigningIn) showSignInDialog = false },
                title = {
                    Text(L("Synchronisation Google & Firestore", "مزامنة Google وFirestore", isArabic))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            L(
                                "Connectez-vous avec votre compte Google pour sauvegarder vos articles, sources, favoris et bulletins PDF dans Firestore.",
                                "سجّل الدخول بحساب Google لحفظ مقالاتك ومصادرك وتقارير PDF في السحابة.",
                                isArabic
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        authError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = mc.alertRed)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            isSigningIn = true
                            authError = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    showSignInDialog = false
                                    onAuthChanged()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isSigningIn = false }
                            )
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier.testTag("dialog_google_signin_confirm")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(L("Continuer avec Google", "المتابعة باستخدام Google", isArabic))
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSignInDialog = false }) {
                        Text(L("Mode local", "الوضع المحلي", isArabic))
                    }
                }
            )
        }
    }
}
