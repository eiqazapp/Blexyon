package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.CredentialAuthHelper
import com.example.billing.BlexyonBillingManager
import com.example.data.BlexyonRepository
import com.example.localization.AppLanguage
import com.example.localization.LocalBlexyonStrings
import com.example.model.RadarCategory
import com.example.model.RadarDraft
import com.example.model.SubscriptionTier
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.ui.components.LanguageSwitcherPill
import com.example.ui.components.PaywallSheet
import com.example.ui.components.RadarEditorSheet
import com.example.ui.screens.RadarsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignalsFeedScreen
import com.example.ui.screens.TemplatesScreen
import com.example.widget.BlexyonWidgetProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

object BlexyonRoutes {
    const val SIGNALS = "signals"
    const val RADARS = "radars"
    const val TEMPLATES = "templates"
    const val SETTINGS = "settings"
}

data class SharedRadarPayload(
    val url: String,
    val title: String,
    val prompt: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlexyonMainShell(
    currentUser: FirebaseUser,
    currentLanguage: AppLanguage,
    currentThemeMode: ThemeMode,
    pendingShare: SharedRadarPayload?,
    onConsumeShare: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit
) {
    val strings = LocalBlexyonStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(
                    repository = BlexyonRepository(db),
                    currentUserId = currentUser.uid,
                    initialDisplayName = currentUser.displayName ?: "Blexyon User",
                    initialLanguage = currentLanguage,
                    initialThemeMode = currentThemeMode
                )
            }
        }
    )

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val radarsState by viewModel.radarsState.collectAsStateWithLifecycle()
    val alertsState by viewModel.alertsState.collectAsStateWithLifecycle()
    val filteredAlertsState by viewModel.filteredAlerts.collectAsStateWithLifecycle()
    val digestsState by viewModel.digestsState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val isSavingRadar by viewModel.isSavingRadar.collectAsStateWithLifecycle()
    val isVerifyingPurchase by viewModel.isVerifyingPurchase.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val currentTier = SubscriptionTier.fromWire(userProfile?.subscriptionTier)
    val allAlerts = (alertsState as? UiState.Success)?.data ?: emptyList()
    val unreadCount = allAlerts.count { !it.read }

    // Update Home Screen AppWidget whenever alerts change
    LaunchedEffect(allAlerts) {
        val latest = allAlerts.firstOrNull()
        BlexyonWidgetProvider.updateFromAlerts(
            context = context,
            unreadCount = unreadCount,
            latestRadar = latest?.radarTitle ?: "",
            latestTitle = latest?.titleTranslated ?: ""
        )
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BlexyonRoutes.SIGNALS

    var editorDraft by remember { mutableStateOf<RadarDraft?>(null) }
    var showPaywall by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val billingManager = remember(currentUser.uid) {
        BlexyonBillingManager(
            context = context,
            onPurchaseTokenReady = { purchaseToken, productId ->
                viewModel.verifyPlayPurchase(purchaseToken, productId, context.packageName)
            },
            onBillingError = { message ->
                scope.launch {
                    snackbarHostState.showSnackbar(message ?: strings.billingUnavailableMsg)
                }
            }
        )
    }
    DisposableEffect(billingManager) {
        billingManager.startConnection()
        onDispose { billingManager.endConnection() }
    }
    val productDetailsMap by billingManager.productDetails.collectAsStateWithLifecycle()

    // Handle Share-to-Radar incoming link
    LaunchedEffect(pendingShare) {
        if (pendingShare != null) {
            navController.navigate(BlexyonRoutes.RADARS) {
                launchSingleTop = true
                restoreState = true
            }
            editorDraft = RadarDraft(
                title = pendingShare.title,
                rawPrompt = pendingShare.prompt,
                sourceUrl = pendingShare.url,
                targetLanguage = currentLanguage.code
            )
            onConsumeShare()
        }
    }

    LaunchedEffect(viewModel, strings) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.ActionFailed -> snackbarHostState.showSnackbar(strings.actionFailedMsg)
                is UiEvent.LimitReached -> {
                    snackbarHostState.showSnackbar(strings.radarLimitReachedMsg)
                    showPaywall = true
                }
                is UiEvent.RadarSaved -> {
                    snackbarHostState.showSnackbar(
                        if (event.usedServer) strings.radarSavedServerMsg
                        else strings.radarSavedFallbackMsg
                    )
                }
                is UiEvent.PurchaseVerified -> {
                    showPaywall = false
                    snackbarHostState.showSnackbar(strings.purchaseVerifiedMsg)
                }
                is UiEvent.ExportCsv -> {
                    if (event.csvContent.isBlank()) {
                        snackbarHostState.showSnackbar(strings.exportNoSignals)
                    } else {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "Blexyon Signals Export")
                            putExtra(Intent.EXTRA_TEXT, event.csvContent)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, strings.exportSignalsCta))
                    }
                }
            }
        }
    }

    val navItems = listOf(
        Triple(BlexyonRoutes.SIGNALS, strings.tabSignals, Icons.Rounded.Notifications),
        Triple(BlexyonRoutes.RADARS, strings.tabRadars, Icons.Rounded.Radar),
        Triple(BlexyonRoutes.TEMPLATES, strings.tabTemplates, Icons.Rounded.AutoAwesome),
        Triple(BlexyonRoutes.SETTINGS, strings.tabSettings, Icons.Rounded.Settings)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radar,
                                        contentDescription = strings.appName,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        LanguageSwitcherPill(
                            currentLanguage = currentLanguage,
                            onSelectLanguage = { lang ->
                                onSelectLanguage(lang)
                                viewModel.syncLanguagePreference(lang)
                            },
                            modifier = Modifier.padding(end = 12.dp),
                            testTag = "topbar_language_switcher"
                        )
                    }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (route, label, icon) ->
                            NavigationBarItem(
                                selected = currentRoute == route,
                                onClick = {
                                    navController.navigate(route) {
                                        popUpTo(BlexyonRoutes.SIGNALS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (route == BlexyonRoutes.SIGNALS && unreadCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_tab_$route")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == BlexyonRoutes.SIGNALS || currentRoute == BlexyonRoutes.RADARS) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editorDraft = RadarDraft(targetLanguage = currentLanguage.code)
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = strings.newRadarFab) },
                        text = { Text(strings.newRadarFab) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("create_radar_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (route, label, icon) ->
                            NavigationRailItem(
                                selected = currentRoute == route,
                                onClick = {
                                    navController.navigate(route) {
                                        popUpTo(BlexyonRoutes.SIGNALS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (route == BlexyonRoutes.SIGNALS && unreadCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = label)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = label)
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_tab_$route")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = BlexyonRoutes.SIGNALS,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BlexyonRoutes.SIGNALS) {
                        SignalsFeedScreen(
                            alertsState = filteredAlertsState,
                            digestsState = digestsState,
                            selectedFilter = selectedFilter,
                            onSelectFilter = viewModel::setAlertFilter,
                            onToggleSave = viewModel::toggleAlertSaved,
                            onToggleRead = viewModel::toggleAlertRead,
                            onMarkRead = viewModel::markAlertRead,
                            onDeleteAlert = viewModel::deleteAlert,
                            onExploreTemplates = {
                                navController.navigate(BlexyonRoutes.TEMPLATES) {
                                    popUpTo(BlexyonRoutes.SIGNALS) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onCreateRadar = {
                                editorDraft = RadarDraft(targetLanguage = currentLanguage.code)
                            }
                        )
                    }
                    composable(BlexyonRoutes.RADARS) {
                        RadarsScreen(
                            radarsState = radarsState,
                            userProfile = userProfile,
                            onToggleActive = viewModel::toggleRadarActive,
                            onEditRadar = { radar ->
                                editorDraft = RadarDraft(
                                    radarId = radar.id,
                                    title = radar.title,
                                    rawPrompt = radar.rawPrompt,
                                    includeCriteria = radar.includeCriteria,
                                    excludeCriteria = radar.excludeCriteria,
                                    category = RadarCategory.fromWire(radar.category),
                                    targetLanguage = radar.targetLanguage,
                                    cadenceHours = radar.cadenceHours.toInt(),
                                    priorityMode = radar.priorityMode,
                                    active = radar.active,
                                    sourceUrl = radar.sourceUrl ?: ""
                                )
                            },
                            onDeleteRadar = viewModel::deleteRadar,
                            onOpenPaywall = { showPaywall = true },
                            onCreateRadar = {
                                editorDraft = RadarDraft(targetLanguage = currentLanguage.code)
                            }
                        )
                    }
                    composable(BlexyonRoutes.TEMPLATES) {
                        TemplatesScreen(
                            currentLanguage = currentLanguage,
                            onCustomizeTemplate = { template ->
                                editorDraft = RadarDraft(
                                    title = template.title,
                                    rawPrompt = template.prompt,
                                    includeCriteria = template.includeCriteria,
                                    excludeCriteria = template.excludeCriteria,
                                    category = template.category,
                                    targetLanguage = currentLanguage.code
                                )
                            }
                        )
                    }
                    composable(BlexyonRoutes.SETTINGS) {
                        SettingsScreen(
                            userProfile = userProfile,
                            currentLanguage = currentLanguage,
                            currentThemeMode = currentThemeMode,
                            onSelectLanguage = { lang ->
                                onSelectLanguage(lang)
                                viewModel.syncLanguagePreference(lang)
                            },
                            onSelectThemeMode = { mode ->
                                onSelectThemeMode(mode)
                                viewModel.syncThemePreference(mode)
                            },
                            onToggleInstantPush = viewModel::updateInstantPush,
                            onChangeDigestHour = viewModel::updateDigestHour,
                            onOpenPaywall = { showPaywall = true },
                            onExportSignals = viewModel::requestExportCsv,
                            onSignOut = {
                                CredentialAuthHelper.signOut(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (editorDraft != null) {
        RadarEditorSheet(
            initialDraft = editorDraft!!,
            currentTier = currentTier,
            isSaving = isSavingRadar,
            onDismiss = { if (!isSavingRadar) editorDraft = null },
            onSave = { updatedDraft ->
                viewModel.saveRadar(updatedDraft) {
                    editorDraft = null
                }
            },
            onRequestUpgrade = { showPaywall = true }
        )
    }

    if (showPaywall) {
        PaywallSheet(
            currentTier = currentTier,
            isPurchasing = isVerifyingPurchase,
            priceResolver = { sku ->
                productDetailsMap[sku]
                    ?.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.lastOrNull()
                    ?.formattedPrice
            },
            onSubscribe = { productId ->
                val activity = context.findActivity()
                val launched = if (activity != null) {
                    billingManager.launchSubscriptionFlow(activity, productId, currentUser.uid)
                } else {
                    false
                }
                if (!launched) {
                    scope.launch { snackbarHostState.showSnackbar(strings.billingUnavailableMsg) }
                }
            },
            onRestorePurchases = {
                billingManager.restorePurchases {
                    scope.launch { snackbarHostState.showSnackbar(strings.billingUnavailableMsg) }
                }
            },
            onDismiss = { showPaywall = false }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
