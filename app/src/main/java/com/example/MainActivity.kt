package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.history.HistoryScreen
import com.example.ui.live.LiveScreen
import com.example.ui.packs.PacksScreen
import com.example.ui.theme.VoxBridgeTheme
import com.example.viewmodel.TranslatorViewModel
import kotlinx.coroutines.flow.collectLatest

object Routes {
    const val LIVE = "live"
    const val PACKS = "packs"
    const val HISTORY = "history"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavDestinationItem(
        route = Routes.LIVE,
        labelRes = R.string.nav_live,
        selectedIcon = Icons.Rounded.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_live"
    ),
    NavDestinationItem(
        route = Routes.PACKS,
        labelRes = R.string.nav_packs,
        selectedIcon = Icons.Rounded.CloudDownload,
        unselectedIcon = Icons.Outlined.CloudDownload,
        testTag = "nav_packs"
    ),
    NavDestinationItem(
        route = Routes.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoxBridgeTheme {
                VoxBridgeApp()
            }
        }
    }
}

@Composable
fun VoxBridgeApp(
    viewModel: TranslatorViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.LIVE

    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val downloadedModels by viewModel.downloadedModels.collectAsStateWithLifecycle()
    val downloadingModels by viewModel.downloadingModels.collectAsStateWithLifecycle()
    val isRefreshingModels by viewModel.isRefreshingModels.collectAsStateWithLifecycle()
    val historyEntries by viewModel.historyEntries.collectAsStateWithLifecycle()
    val speakingId by viewModel.speakingId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSettings by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            pendingMicAction?.invoke()
            pendingMicAction = null
        } else {
            showPermissionDialog = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        if (route != Routes.LIVE && speechState.isListening) {
            viewModel.stopListening()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.LIVE
                    ) {
                        composable(Routes.LIVE) {
                            LiveScreen(
                                liveState = liveState,
                                speechState = speechState,
                                preferences = preferences,
                                downloadedModels = downloadedModels,
                                downloadingModels = downloadingModels,
                                speakingId = speakingId,
                                isExpanded = isExpanded,
                                hasMicPermission = hasMicPermission,
                                onRequestMic = { action ->
                                    val alreadyGranted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (alreadyGranted) {
                                        hasMicPermission = true
                                        action()
                                    } else {
                                        pendingMicAction = action
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                onSetMode = viewModel::setLiveMode,
                                onSelectSource = viewModel::selectSourceLang,
                                onSelectTarget = viewModel::selectTargetLang,
                                onSwapSingle = viewModel::swapSingleLanguages,
                                onSelectConvA = viewModel::selectConversationLangA,
                                onSelectConvB = viewModel::selectConversationLangB,
                                onSwapConv = viewModel::swapConversationLanguages,
                                onToggleFlipTop = {
                                    viewModel.updatePreferences { it.copy(flipTopCard = !it.flipTopCard) }
                                },
                                onToggleSingleListen = viewModel::toggleSingleListening,
                                onToggleConvSpeaker = viewModel::toggleConversationSpeaker,
                                onSubmitTyped = viewModel::submitTypedText,
                                onClearStage = viewModel::clearLiveStage,
                                onDownloadPack = viewModel::downloadPack,
                                onSpeak = viewModel::speakText,
                                onToggleCurrentFavorite = viewModel::toggleCurrentFavorite,
                                onToggleEntryFavorite = viewModel::toggleEntryFavorite,
                                onOpenSettings = { showSettings = true },
                                onNotify = viewModel::notifyMessage
                            )
                        }

                        composable(Routes.PACKS) {
                            PacksScreen(
                                downloadedModels = downloadedModels,
                                downloadingModels = downloadingModels,
                                isRefreshing = isRefreshingModels,
                                preferences = preferences,
                                onDownloadPack = viewModel::downloadPack,
                                onDeletePack = viewModel::deletePack,
                                onRefresh = viewModel::refreshPacks,
                                onToggleWifiOnly = {
                                    viewModel.updatePreferences {
                                        it.copy(wifiOnlyDownloads = !it.wifiOnlyDownloads)
                                    }
                                }
                            )
                        }

                        composable(Routes.HISTORY) {
                            HistoryScreen(
                                entries = historyEntries,
                                speakingId = speakingId,
                                onSpeak = viewModel::speakText,
                                onToggleFavorite = viewModel::toggleEntryFavorite,
                                onDeleteEntry = viewModel::deleteHistoryEntry,
                                onClearNonFavorites = viewModel::clearNonFavoriteHistory,
                                onNotify = viewModel::notifyMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            preferences = preferences,
            onUpdate = viewModel::updatePreferences,
            onDismiss = { showSettings = false }
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text(stringResource(R.string.mic_permission_title)) },
            text = { Text(stringResource(R.string.mic_permission_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionDialog = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.open_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPermissionDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }
}
