package com.hisndhikr.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hisndhikr.app.core.preferences.UserSettings
import com.hisndhikr.app.data.card.CardSettings
import com.hisndhikr.app.data.card.CardState
import com.hisndhikr.app.overlay.service.DhikrOverlayService
import com.hisndhikr.app.permissions.PermissionHelper
import com.hisndhikr.app.reminders.receivers.YawmiyatiReminderScheduler
import com.hisndhikr.app.reminders.scheduler.DhikrReminderScheduler
import com.hisndhikr.app.ui.encyclopedia.EncyclopediaScreen
import com.hisndhikr.app.ui.home.HomeScreen
import com.hisndhikr.app.ui.masbaha.MasbahaScreen
import com.hisndhikr.app.ui.settings.SettingsScreen
import com.hisndhikr.app.ui.yawmiyati.YawmiyatiScreen
import com.hisndhikr.app.ui.theme.HisnDhikrTheme
import com.hisndhikr.app.ui.common.PermissionState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as HisnDhikrApp

        setContent {
            HisnDhikrTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HisnDhikrMainContent(app = app)
                }
            }
        }
    }
}

@Composable
private fun HisnDhikrMainContent(app: HisnDhikrApp) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by app.preferencesRepository.settingsFlow.collectAsStateWithLifecycle(
        initialValue = UserSettings()
    )
    val cardSettings by app.cardStateRepository.settingsFlow.collectAsStateWithLifecycle(
        initialValue = CardSettings()
    )
    val cardState by app.cardStateRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = CardState()
    )
    val isServiceRunning by DhikrOverlayService.isRunning.collectAsStateWithLifecycle()
    val nextTriggerAtMillis by DhikrOverlayService.nextTriggerAtMillis.collectAsStateWithLifecycle()
    fun readPermissions() = PermissionState(
        overlay = PermissionHelper.canDrawOverlays(context),
        notifications = PermissionHelper.notificationsEnabled(context),
        battery = PermissionHelper.isIgnoringBatteryOptimizations(context)
    )
    var permissions by remember { mutableStateOf(readPermissions()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        YawmiyatiReminderScheduler.schedule(context)
    }

    val allAdhkar = remember { app.dhikrRepository.getAllAdhkar() }
    val dhikrOfTheDay = remember { app.dhikrRepository.getDhikrOfTheDay() }
    val previewQuranDhikr = remember(allAdhkar) {
        allAdhkar.firstOrNull { it.isQuranic } ?: dhikrOfTheDay
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        DhikrReminderScheduler.startReminders(context)
        PermissionHelper.requestBatteryExemption(context)
    }

    // Re-check overlay permission whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions = readPermissions()
                // Revive reminders the system may have killed while the app was closed.
                scope.launch {
                    if (app.preferencesRepository.settingsFlow.first().remindersEnabled &&
                        !DhikrOverlayService.isRunning.value
                    ) {
                        DhikrReminderScheduler.startReminders(context)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startServiceWithChecks = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            DhikrReminderScheduler.startReminders(context)
            PermissionHelper.requestBatteryExemption(context)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = "الرئيسية") },
                    label = { Text("الرئيسية") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Outlined.MenuBook, contentDescription = "الموسوعة") },
                    label = { Text("الموسوعة") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = "يومياتي") },
                    label = { Text("يومياتي") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Outlined.TouchApp, contentDescription = "المسبحة") },
                    label = { Text("المسبحة") }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات") },
                    label = { Text("الإعدادات") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    settings = settings,
                    isServiceRunning = isServiceRunning,
                    nextTriggerAtMillis = nextTriggerAtMillis,
                    permissions = permissions,
                    dhikrOfTheDay = dhikrOfTheDay,
                    totalAdhkarCount = remember { app.encyclopediaRepository.load().chapters.sumOf { it.items.size } },
                    onToggleService = {
                        if (isServiceRunning) {
                            DhikrReminderScheduler.stopReminders(context)
                        } else if (!permissions.overlay) {
                            context.startActivity(PermissionHelper.overlayPermissionIntent(context))
                        } else {
                            startServiceWithChecks()
                        }
                    },
                    onPreviewFloatingOverlay = {
                        if (permissions.overlay) {
                            DhikrReminderScheduler.triggerImmediatePreview(context)
                        } else {
                            context.startActivity(PermissionHelper.overlayPermissionIntent(context))
                        }
                    },
                    onOpenLibrary = { selectedTab = 1 },
                    onOpenSettings = { selectedTab = 4 }
                )

                1 -> EncyclopediaScreen(
                    encyclopediaRepository = app.encyclopediaRepository,
                    preferencesRepository = app.preferencesRepository
                )

                2 -> YawmiyatiScreen(
                    repository = app.yawmiyatiRepository,
                    cardState = cardState,
                    onReminderSettingsChanged = {
                        scope.launch { YawmiyatiReminderScheduler.schedule(context) }
                    }
                )

                3 -> MasbahaScreen(repository = app.yawmiyatiRepository)

                4 -> SettingsScreen(
                    savedSettings = settings,
                    previewDhikr = dhikrOfTheDay,
                    previewQuranDhikr = previewQuranDhikr,
                    permissions = permissions,
                    cardSettings = cardSettings,
                    builtInShortAdhkar = remember { app.cardStateRepository.builtInShortAdhkar() },
                    onSaveCardSettings = { updated ->
                        scope.launch {
                            app.cardStateRepository.saveSettings(updated)
                            snackbarHostState.showSnackbar("تم حفظ إعدادات الأذكار")
                        }
                    },
                    onSaveSettings = { updated ->
                        scope.launch {
                            app.preferencesRepository.saveAll(updated)
                            DhikrReminderScheduler.refreshSchedule(context)
                            snackbarHostState.showSnackbar("تم حفظ التعديلات وتطبيقها")
                        }
                    },
                    onResetAllDefaults = {
                        scope.launch {
                            app.preferencesRepository.resetToDefaults(keepRemindersEnabled = isServiceRunning)
                            DhikrReminderScheduler.refreshSchedule(context)
                            snackbarHostState.showSnackbar("تمت استعادة الإعدادات الافتراضية")
                        }
                    }
                )
            }
        }
    }
}
