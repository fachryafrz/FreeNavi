package dev.freenavi

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freenavi.data.SearchPlaceResult
import dev.freenavi.nav.MainUiState
import dev.freenavi.nav.NavigationViewModel
import dev.freenavi.shared.LatLng
import dev.freenavi.ui.*

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    CONNECTION("Connection", Icons.Default.Sensors),
    SETTINGS("Settings", Icons.Default.Settings),
}

class MainActivity : ComponentActivity() {
    private val vm: NavigationViewModel by viewModels()
    private var openMapFromIntent by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleGeoIntent(intent)

        setContent {
            val state by vm.ui.collectAsState()
            FreeNaviTheme {
                FreeNaviAppRoot(
                    state = state,
                    vm = vm,
                    openMapInitially = openMapFromIntent,
                    onConsumeInitialMap = { openMapFromIntent = false },
                    onRequestBatteryOptimization = ::requestIgnoreBatteryOptimizations,
                    onOpenNotificationAccess = ::openNotificationAccessSettings,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDeviceStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGeoIntent(intent)
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimizations() {
        runCatching {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }

    private fun openNotificationAccessSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun handleGeoIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme == "geo") {
            openMapFromIntent = true
            val ssp = data.schemeSpecificPart.substringBefore("?")
            val parts = ssp.split(",")
            val lat = parts.getOrNull(0)?.toDoubleOrNull()
            val lon = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                vm.addWaypointAndRoute(SearchPlaceResult("Shared Location", LatLng(lat, lon)))
            } else {
                val query = data.getQueryParameter("q")
                if (!query.isNullOrBlank()) {
                    vm.updateSearchQuery(query)
                    vm.performSearch()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreeNaviAppRoot(
    state: MainUiState,
    vm: NavigationViewModel,
    openMapInitially: Boolean,
    onConsumeInitialMap: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var isMapOpen by remember { mutableStateOf(false) }
    var showWatchSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openMapInitially) {
        if (openMapInitially) {
            isMapOpen = true
            onConsumeInitialMap()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank() && !isMapOpen) {
            snackbarHostState.showSnackbar(msg)
            vm.dismissStatusMessage()
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            vm.startLocationUpdates()
        }
        vm.refreshDeviceStatus()
    }

    LaunchedEffect(Unit) {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }.toTypedArray()
        permissionsLauncher.launch(perms)
    }

    BackHandler(enabled = isMapOpen) {
        isMapOpen = false
    }

    Box(modifier = Modifier.fillMaxSize().background(FreeNaviColors.BlackBg)) {
        if (isMapOpen) {
            MapScreen(
                state = state,
                vm = vm,
                onBack = { isMapOpen = false },
                onOpenWatchHud = { showWatchSheet = true },
            )
        } else {
            when (currentTab) {
                MainTab.HOME -> HomeTab(
                    state = state,
                    onOpenMap = { isMapOpen = true },
                    onOpenConnection = { currentTab = MainTab.CONNECTION },
                    onOpenWatchDisplay = { showWatchSheet = true },
                    onOpenCallerNames = {
                        if (!state.isNotificationListenerGranted) onOpenNotificationAccess()
                        else vm.toggleCallerNames()
                    },
                    onOpenExternalNav = {
                        if (!state.isNotificationListenerGranted) onOpenNotificationAccess()
                        else vm.toggleExternalNavBridge()
                    },
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onTestConnection = vm::sendTestConnection,
                )
                MainTab.CONNECTION -> ConnectionTab(
                    state = state,
                    onRefreshDevices = vm::refreshDeviceStatus,
                    onSelectWatch = vm::selectWatch,
                    onTestConnection = vm::sendTestConnection,
                )
                MainTab.SETTINGS -> SettingsTab(
                    state = state,
                    onOpenWatchDisplay = { showWatchSheet = true },
                    onSetTravelMode = vm::setTravelMode,
                    onToggleVoiceMute = vm::toggleVoiceMute,
                    onSetMapStyle = vm::setMapStyle,
                    onToggleCallerNames = vm::toggleCallerNames,
                    onToggleExternalNav = vm::toggleExternalNavBridge,
                    onOpenNotificationAccessSettings = onOpenNotificationAccess,
                    onRequestBatteryOptimization = onRequestBatteryOptimization,
                    onClearLocalData = vm::clearLocalData,
                )
            }

            // Snackbar above floating bottom nav
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp),
            )

            // Floating Pill Bottom Navigation Bar (matches G Navigation Screenshots 1–3)
            FloatingPillBottomNav(
                currentTab = currentTab,
                onSelect = { currentTab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }

    if (showWatchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWatchSheet = false },
            containerColor = FreeNaviColors.CardSurface,
        ) {
            WatchPreviewSheet(
                packet = state.watchPacket,
                config = state.watchConfig,
                enableBridge = state.enableWatchNotificationBridge,
                onToggleBridge = vm::toggleWatchNotificationBridge,
                onUpdateConfig = vm::updateWatchConfig,
                onClose = { showWatchSheet = false },
            )
        }
    }
}

@Composable
private fun FloatingPillBottomNav(
    currentTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(34.dp))
            .background(Color(0xF0121316))
            .border(1.dp, FreeNaviColors.PillBorder, RoundedCornerShape(34.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == currentTab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (selected) FreeNaviColors.ElevatedSurface else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) FreeNaviColors.AccentBlue else FreeNaviColors.TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = tab.label,
                    color = if (selected) FreeNaviColors.AccentBlue else FreeNaviColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}
