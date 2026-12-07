package com.example.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BackdropStyle
import com.example.model.ConsoleMenu
import com.example.model.InstalledApp
import com.example.model.LaunchBoundsHolder
import com.example.model.LaunchSourceBounds
import com.example.model.LauncherOverlay
import com.example.model.LauncherUiState
import com.example.model.OrientationMode
import com.example.ui.components.AppIconImage
import com.example.ui.components.ConsoleBackdrop
import com.example.ui.components.ConsoleCardRail
import com.example.ui.components.ConsoleHeroStage
import com.example.ui.components.ConsoleTopBar
import com.example.ui.components.HomeFocusZone
import com.example.ui.components.ShelfActionTile
import com.example.ui.components.rememberIsControllerConnected
import com.example.ui.components.rememberPs5ShelfLockCoordinator
import com.example.ui.overlays.AddManualMenuDialog
import com.example.ui.overlays.AddToHomeOverlay
import com.example.ui.overlays.AppOptionsSheet
import com.example.ui.overlays.ConsoleLibraryOverlay
import com.example.ui.overlays.ConsoleSettingsOverlay
import com.example.ui.overlays.ConsoleWelcomeSetupOverlay
import com.example.ui.overlays.EditManualMenuDialog
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun HorizonHomeScreen(
    viewModel: LauncherViewModel,
    onSystemBarsChanged: (fullscreen: Boolean, showNavigationBar: Boolean, showStatusBar: Boolean) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val librarySearchQuery by viewModel.librarySearchQuery.collectAsStateWithLifecycle()

    var showAddMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<ConsoleMenu?>(null) }
    var focusedActionTile by remember { mutableStateOf<ShelfActionTile?>(null) }
    var homeFocusZone by remember { mutableStateOf(HomeFocusZone.SHELF) }
    var shouldPlayHomeReveal by remember { mutableStateOf(false) }
    var suppressOverlayExit by remember { mutableStateOf(false) }
    val focusedAppBoundsHolder = remember { LaunchBoundsHolder() }

    val settingsFocusRequester = remember { FocusRequester() }
    val heroFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val isControllerConnected = rememberIsControllerConnected()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val defaultLauncherChooser = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onHostResumed()
    }
    val launchDefaultChooser: () -> Unit = {
        viewModel.playConfirmSound()
        runCatching {
            defaultLauncherChooser.launch(viewModel.getDefaultLauncherIntent())
        }.onFailure {
            viewModel.openDefaultLauncherChooser()
        }
    }

    var wasStoppedInBackground by remember { mutableStateOf(false) }
    var resumeTransitionTick by remember { mutableIntStateOf(0) }
    var isLaunchingTransition by remember { mutableStateOf(false) }
    var launchingAppPackage by remember { mutableStateOf<String?>(null) }

    val launchZoomScale = remember { Animatable(1f) }
    val launchFadeAlpha = remember { Animatable(1f) }
    val iconLaunchZoom = remember { Animatable(0.84f) }
    val iconLaunchAlpha = remember { Animatable(0f) }
    val transitionScope = rememberCoroutineScope()

    val triggerLaunchWithZoom: (InstalledApp?, LaunchSourceBounds?, Boolean) -> Unit = { app, bounds, isPlayStore ->
        if (!isLaunchingTransition) {
            isLaunchingTransition = true
            launchingAppPackage = app?.packageName
            viewModel.playLaunchSound()
            transitionScope.launch {
                try {
                    launchZoomScale.snapTo(1f)
                    launchFadeAlpha.snapTo(1f)
                    iconLaunchZoom.snapTo(0.84f)
                    iconLaunchAlpha.snapTo(0f)
                    coroutineScope {
                        launch {
                            launchZoomScale.animateTo(1.16f, tween(230, easing = FastOutSlowInEasing))
                        }
                        launch {
                            launchFadeAlpha.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
                        }
                        if (app != null) {
                            launch {
                                iconLaunchZoom.animateTo(1.58f, tween(230, easing = FastOutSlowInEasing))
                            }
                            launch {
                                iconLaunchAlpha.animateTo(0.95f, tween(85, easing = FastOutSlowInEasing))
                                iconLaunchAlpha.animateTo(0f, tween(145, easing = FastOutSlowInEasing))
                            }
                        }
                    }
                    if (isPlayStore) {
                        viewModel.openPlayStore(context as? Activity, bounds, playSound = false)
                    } else if (app != null) {
                        viewModel.launchApp(app, context as? Activity, bounds, playSound = false)
                    }
                    delay(550L)
                    if (isLaunchingTransition) {
                        isLaunchingTransition = false
                        launchingAppPackage = null
                        coroutineScope {
                            launch { launchZoomScale.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
                            launch { launchFadeAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
                        }
                    }
                } catch (_: Throwable) {
                    isLaunchingTransition = false
                    launchingAppPackage = null
                    launchZoomScale.snapTo(1f)
                    launchFadeAlpha.snapTo(1f)
                    iconLaunchAlpha.snapTo(0f)
                }
            }
        }
    }

    // Sync launcher state cleanly and trigger zoom-out + fade-in reveal whenever user returns to Home
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wasStoppedInBackground = true
                    isLaunchingTransition = false
                    launchingAppPackage = null
                }
                Lifecycle.Event.ON_START -> {
                    if (wasStoppedInBackground) {
                        wasStoppedInBackground = false
                        resumeTransitionTick++
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onHostResumed()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Apply user's selected screen orientation (Forced Landscape / Forced Portrait / Auto)
    val orientationMode = (uiState as? LauncherUiState.Ready)?.settings?.orientationMode
    LaunchedEffect(orientationMode) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val target = when (orientationMode) {
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OrientationMode.AUTO, null -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
        if (activity.requestedOrientation != target) {
            activity.requestedOrientation = target
        }
    }

    // Apply user's fullscreen mode and system bar visibility preferences
    val currentSettings = (uiState as? LauncherUiState.Ready)?.settings
    val fullscreenMode = currentSettings?.fullscreenMode ?: false
    val showNavigationBar = currentSettings?.showNavigationBar ?: true
    val showStatusBar = currentSettings?.showStatusBar ?: true
    LaunchedEffect(fullscreenMode, showNavigationBar, showStatusBar) {
        onSystemBarsChanged(fullscreenMode, showNavigationBar, showStatusBar)
    }

    // Reset focus cleanly to the PS5 Shelf when overlays or dialogs close
    val readyState = uiState as? LauncherUiState.Ready
    LaunchedEffect(activeOverlay, showAddMenuDialog, editingMenu) {
        if (activeOverlay !is LauncherOverlay.None) {
            suppressOverlayExit = false
        }
        if (activeOverlay is LauncherOverlay.None && !showAddMenuDialog && editingMenu == null) {
            homeFocusZone = HomeFocusZone.SHELF
            focusManager.clearFocus(force = true)
        }
    }

    // Keep trailing action tile coherent when menu or shelf count changes
    LaunchedEffect(readyState?.activeMenu?.id, readyState?.shelfApps?.size) {
        if (readyState != null && readyState.shelfApps.isEmpty()) {
            focusedActionTile = ShelfActionTile.ADD_APP
        } else if (readyState != null && readyState.shelfApps.isNotEmpty() && focusedActionTile != null) {
            focusedActionTile = null
        }
    }

    LaunchedEffect(readyState?.shelfApps?.isEmpty(), focusedActionTile) {
        if (readyState != null && readyState.shelfApps.isEmpty() && focusedActionTile == null) {
            focusedActionTile = ShelfActionTile.ADD_APP
        }
    }

    // As a real Android home launcher, Back on the root home screen stays on Home
    BackHandler(
        enabled = readyState?.hasCompletedSetup == true &&
            activeOverlay is LauncherOverlay.None &&
            !showAddMenuDialog &&
            editingMenu == null
    ) {
        homeFocusZone = HomeFocusZone.SHELF
        focusedActionTile = if (readyState?.shelfApps.isNullOrEmpty()) ShelfActionTile.ADD_APP else null
        focusManager.clearFocus(force = true)
        viewModel.resetFocusToHome()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleObsidian)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                val currentReady = uiState as? LauncherUiState.Ready ?: return@onPreviewKeyEvent false
                if (!currentReady.hasCompletedSetup) {
                    return@onPreviewKeyEvent false
                }

                // Button B / Circle acts as universal Back across overlays
                if (activeOverlay !is LauncherOverlay.None) {
                    if (keyEvent.key == Key.ButtonB) {
                        viewModel.closeOverlay()
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                if (showAddMenuDialog || editingMenu != null) {
                    if (keyEvent.key == Key.ButtonB) {
                        showAddMenuDialog = false
                        editingMenu = null
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }

                // Global gamepad shortcuts on root Home dashboard
                when (keyEvent.key) {
                    Key.ButtonL1, Key.PageUp -> {
                        homeFocusZone = HomeFocusZone.SHELF
                        if (currentReady.menus.size > 1) {
                            focusedActionTile = null
                            viewModel.selectPreviousMenu()
                        } else if (currentReady.shelfApps.isEmpty() && focusedActionTile == null) {
                            focusedActionTile = ShelfActionTile.ADD_APP
                        }
                        focusManager.clearFocus(force = true)
                        return@onPreviewKeyEvent true
                    }
                    Key.ButtonR1, Key.PageDown -> {
                        homeFocusZone = HomeFocusZone.SHELF
                        if (currentReady.menus.size > 1) {
                            focusedActionTile = null
                            viewModel.selectNextMenu()
                        } else if (currentReady.shelfApps.isEmpty() && focusedActionTile == null) {
                            focusedActionTile = ShelfActionTile.ADD_APP
                        }
                        focusManager.clearFocus(force = true)
                        return@onPreviewKeyEvent true
                    }
                    Key.ButtonX -> {
                        val app = currentReady.focusedApp
                        if (app != null && focusedActionTile == null) {
                            viewModel.openOverlay(LauncherOverlay.AppOptions(app))
                        } else {
                            viewModel.openOverlay(LauncherOverlay.AddToMenu)
                        }
                        return@onPreviewKeyEvent true
                    }
                    Key.ButtonY -> {
                        viewModel.openOverlay(LauncherOverlay.Library())
                        return@onPreviewKeyEvent true
                    }
                    Key.ButtonStart, Key.Menu -> {
                        viewModel.openOverlay(LauncherOverlay.Settings)
                        return@onPreviewKeyEvent true
                    }
                    Key.ButtonB -> {
                        homeFocusZone = HomeFocusZone.SHELF
                        focusedActionTile = if (currentReady.shelfApps.isEmpty()) ShelfActionTile.ADD_APP else null
                        focusManager.clearFocus(force = true)
                        viewModel.focusFirstApp()
                        return@onPreviewKeyEvent true
                    }
                    else -> Unit
                }

                // Deterministic zone navigation (never breaks in Android Touch Mode)
                when (homeFocusZone) {
                    HomeFocusZone.SHELF -> {
                        when (keyEvent.key) {
                            Key.DirectionLeft -> {
                                when (focusedActionTile) {
                                    ShelfActionTile.LIBRARY -> {
                                        focusedActionTile = ShelfActionTile.STORE
                                        viewModel.playNavSound()
                                    }
                                    ShelfActionTile.STORE -> {
                                        focusedActionTile = ShelfActionTile.ADD_APP
                                        viewModel.playNavSound()
                                    }
                                    ShelfActionTile.ADD_APP -> {
                                        if (currentReady.shelfApps.isNotEmpty()) {
                                            focusedActionTile = null
                                            viewModel.focusLastApp()
                                        }
                                    }
                                    null -> viewModel.focusPreviousApp()
                                }
                                true
                            }
                            Key.DirectionRight -> {
                                when (focusedActionTile) {
                                    null -> {
                                        if (!viewModel.focusNextApp()) {
                                            focusedActionTile = ShelfActionTile.ADD_APP
                                            viewModel.playNavSound()
                                        }
                                    }
                                    ShelfActionTile.ADD_APP -> {
                                        focusedActionTile = ShelfActionTile.STORE
                                        viewModel.playNavSound()
                                    }
                                    ShelfActionTile.STORE -> {
                                        focusedActionTile = ShelfActionTile.LIBRARY
                                        viewModel.playNavSound()
                                    }
                                    ShelfActionTile.LIBRARY -> Unit
                                }
                                true
                            }
                            Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                when (focusedActionTile) {
                                    ShelfActionTile.STORE -> triggerLaunchWithZoom(null, null, true)
                                    ShelfActionTile.ADD_APP -> viewModel.openOverlay(LauncherOverlay.AddToMenu)
                                    ShelfActionTile.LIBRARY -> viewModel.openOverlay(LauncherOverlay.Library())
                                    null -> {
                                        val app = currentReady.focusedApp
                                        if (app != null) {
                                            triggerLaunchWithZoom(app, focusedAppBoundsHolder.bounds, false)
                                        } else {
                                            viewModel.openOverlay(LauncherOverlay.AddToMenu)
                                        }
                                    }
                                }
                                true
                            }
                            Key.DirectionUp -> {
                                homeFocusZone = HomeFocusZone.TOP_BAR
                                viewModel.playNavSound()
                                runCatching { settingsFocusRequester.requestFocus() }
                                true
                            }
                            Key.DirectionDown -> {
                                homeFocusZone = HomeFocusZone.HERO
                                viewModel.playNavSound()
                                runCatching { heroFocusRequester.requestFocus() }
                                true
                            }
                            else -> false
                        }
                    }

                    HomeFocusZone.TOP_BAR -> {
                        if (keyEvent.key == Key.DirectionDown) {
                            homeFocusZone = HomeFocusZone.SHELF
                            viewModel.playNavSound()
                            focusManager.clearFocus(force = true)
                            true
                        } else {
                            false
                        }
                    }

                    HomeFocusZone.HERO -> {
                        if (keyEvent.key == Key.DirectionUp) {
                            homeFocusZone = HomeFocusZone.SHELF
                            viewModel.playNavSound()
                            focusManager.clearFocus(force = true)
                            true
                        } else {
                            false
                        }
                    }
                }
            }
    ) {
        val isCompactHeight = maxHeight < 520.dp

        when (val state = uiState) {
            LauncherUiState.Loading -> {
                ConsoleBackdrop(
                    backdropStyle = BackdropStyle.PURE_OBSIDIAN,
                    customWallpaperUri = null,
                    focusedAccentArgb = null,
                    dynamicAccentGlow = false,
                    particlesEnabled = false
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = ConsoleIceCyan)
                    Text(
                        text = "Memuat konsol…",
                        style = MaterialTheme.typography.titleMedium,
                        color = ConsoleTextSecondary
                    )
                }
            }

            is LauncherUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = ConsoleError
                    )
                }
            }

            is LauncherUiState.Ready -> {
                ConsoleBackdrop(
                    backdropStyle = state.settings.backdropStyle,
                    customWallpaperUri = state.settings.customWallpaperUri,
                    focusedAccentArgb = state.focusedApp?.accentColorArgb,
                    dynamicAccentGlow = state.settings.dynamicAccentGlow,
                    particlesEnabled = state.settings.particlesEnabled
                )

                if (!state.hasCompletedSetup) {
                    ConsoleWelcomeSetupOverlay(
                        sampleApps = state.allApps,
                        isDefaultLauncher = state.telemetry.isDefaultLauncher,
                        isCompactHeight = isCompactHeight,
                        getCachedIcon = viewModel::getCachedIcon,
                        loadIcon = viewModel::loadIcon,
                        onPlayStepConfirm = viewModel::playConfirmSound,
                        onOpenDefaultLauncher = launchDefaultChooser,
                        onCompleteSetup = {
                            shouldPlayHomeReveal = true
                            viewModel.completeInitialSetup()
                        }
                    )
                } else {
                    // Smooth opacity reveal on first-install Setup + zoom-out/fade-in when returning from an app
                    val homeAlpha = remember(shouldPlayHomeReveal) { Animatable(if (shouldPlayHomeReveal) 0f else 1f) }
                    val returnZoomScale = remember { Animatable(1f) }
                    val returnFadeAlpha = remember { Animatable(1f) }

                    LaunchedEffect(shouldPlayHomeReveal) {
                        if (shouldPlayHomeReveal) {
                            homeAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
                        }
                    }

                    LaunchedEffect(resumeTransitionTick) {
                        if (resumeTransitionTick > 0) {
                            isLaunchingTransition = false
                            launchingAppPackage = null
                            launchZoomScale.snapTo(1f)
                            launchFadeAlpha.snapTo(1f)
                            iconLaunchAlpha.snapTo(0f)
                            returnZoomScale.snapTo(1.08f)
                            returnFadeAlpha.snapTo(0.20f)
                            coroutineScope {
                                launch {
                                    returnZoomScale.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                                }
                                launch {
                                    returnFadeAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                                }
                            }
                        }
                    }

                    val shelfListState = remember(state.activeMenu.id) { LazyListState() }
                    val shelfLockCoordinator = rememberPs5ShelfLockCoordinator(shelfListState)
                    val externalShelfInteractionSource = remember { MutableInteractionSource() }
                    val layoutDirection = LocalLayoutDirection.current

                    // Main PS5 Dashboard Stage — swipe horizontally anywhere to glide shelf, or double-tap to open selected app
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = homeAlpha.value * launchFadeAlpha.value * returnFadeAlpha.value
                                val combinedScale = launchZoomScale.value * returnZoomScale.value
                                scaleX = combinedScale
                                scaleY = combinedScale
                            }
                            .nestedScroll(shelfLockCoordinator.nestedScrollConnection)
                            .scrollable(
                                state = shelfListState,
                                orientation = Orientation.Horizontal,
                                enabled = activeOverlay is LauncherOverlay.None && !showAddMenuDialog && editingMenu == null,
                                reverseDirection = ScrollableDefaults.reverseDirection(
                                    layoutDirection = layoutDirection,
                                    orientation = Orientation.Horizontal,
                                    reverseScrolling = false
                                ),
                                flingBehavior = shelfLockCoordinator.flingBehavior,
                                interactionSource = externalShelfInteractionSource
                            )
                            .pointerInput(activeOverlay, showAddMenuDialog, editingMenu, state.focusedApp?.packageName, focusedActionTile) {
                                if (activeOverlay !is LauncherOverlay.None || showAddMenuDialog || editingMenu != null) {
                                    return@pointerInput
                                }
                                detectTapGestures(
                                    onDoubleTap = {
                                        when (focusedActionTile) {
                                            ShelfActionTile.ADD_APP -> viewModel.openOverlay(LauncherOverlay.AddToMenu)
                                            ShelfActionTile.STORE -> triggerLaunchWithZoom(null, null, true)
                                            ShelfActionTile.LIBRARY -> viewModel.openOverlay(LauncherOverlay.Library())
                                            null -> {
                                                val targetApp = state.focusedApp
                                                if (targetApp != null) {
                                                    triggerLaunchWithZoom(targetApp, focusedAppBoundsHolder.bounds, false)
                                                } else {
                                                    viewModel.openOverlay(LauncherOverlay.AddToMenu)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .padding(bottom = if (isCompactHeight) 10.dp else 16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ConsoleTopBar(
                                    menus = state.menus,
                                    activeMenu = state.activeMenu,
                                    telemetry = state.telemetry,
                                    isCompactHeight = isCompactHeight,
                                    settingsFocusRequester = settingsFocusRequester,
                                    onSelectMenu = { menuId ->
                                        homeFocusZone = HomeFocusZone.SHELF
                                        focusedActionTile = if (menuId == state.activeMenu.id && state.shelfApps.isEmpty()) {
                                            ShelfActionTile.ADD_APP
                                        } else {
                                            null
                                        }
                                        viewModel.selectMenu(menuId)
                                    },
                                    onLongPressCustomMenu = {
                                        viewModel.playConfirmSound()
                                        editingMenu = it
                                    },
                                    onAddManualMenu = {
                                        viewModel.playConfirmSound()
                                        showAddMenuDialog = true
                                    },
                                    onOpenSettings = { viewModel.openOverlay(LauncherOverlay.Settings) }
                                )

                                if (!isCompactHeight) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                }

                                ConsoleCardRail(
                                    activeMenuId = state.activeMenu.id,
                                    apps = state.shelfApps,
                                    focusedApp = state.focusedApp,
                                    focusedActionTile = focusedActionTile,
                                    isShelfActive = homeFocusZone == HomeFocusZone.SHELF,
                                    showAppNames = state.settings.showAppNamesOnShelf,
                                    isCompactHeight = isCompactHeight,
                                    getCachedIcon = viewModel::getCachedIcon,
                                    loadIcon = viewModel::loadIcon,
                                    onFocusApp = {
                                        val returningFromAction = focusedActionTile != null
                                        homeFocusZone = HomeFocusZone.SHELF
                                        focusedActionTile = null
                                        viewModel.focusApp(it.packageName, forceSound = returningFromAction)
                                    },
                                    onFocusActionTile = { tile ->
                                        homeFocusZone = HomeFocusZone.SHELF
                                        if (focusedActionTile != tile) {
                                            focusedActionTile = tile
                                            viewModel.playNavSound()
                                        }
                                    },
                                    onLaunchApp = { app, bounds ->
                                        triggerLaunchWithZoom(app, bounds, false)
                                    },
                                    onLongPressApp = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                                    onOpenPlayStore = { bounds -> triggerLaunchWithZoom(null, bounds, true) },
                                    onOpenAddToHome = { viewModel.openOverlay(LauncherOverlay.AddToMenu) },
                                    onOpenLibrary = { viewModel.openOverlay(LauncherOverlay.Library()) },
                                    onFocusedAppBoundsChanged = { bounds -> focusedAppBoundsHolder.bounds = bounds },
                                    listState = shelfListState,
                                    lockCoordinator = shelfLockCoordinator,
                                    externalScrollInteractionSource = externalShelfInteractionSource
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ConsoleHeroStage(
                                    focusedApp = state.focusedApp,
                                    focusedActionTile = focusedActionTile,
                                    totalShelfAppsCount = state.shelfApps.size,
                                    telemetry = state.telemetry,
                                    isCompactHeight = isCompactHeight,
                                    heroFocusRequester = heroFocusRequester,
                                    getCachedIcon = viewModel::getCachedIcon,
                                    loadIcon = viewModel::loadIcon,
                                    onLaunchApp = { app, bounds ->
                                        triggerLaunchWithZoom(app, bounds, false)
                                    },
                                    onOpenOptions = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                                    onSetDefaultLauncher = launchDefaultChooser,
                                    onOpenPlayStore = { bounds -> triggerLaunchWithZoom(null, bounds, true) },
                                    onOpenAddToHome = { viewModel.openOverlay(LauncherOverlay.AddToMenu) },
                                    onOpenLibrary = { viewModel.openOverlay(LauncherOverlay.Library()) }
                                )

                                if (isControllerConnected) {
                                    Row(
                                        modifier = Modifier
                                            .displayCutoutPadding()
                                            .padding(horizontal = 24.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = ConsoleIceCyan,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.controller_hint_bar),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ConsoleTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = launchFadeAlpha.value
                                scaleX = launchZoomScale.value
                                scaleY = launchZoomScale.value
                            }
                    ) {
                        // Fade in / out dialogs for creating & managing manual top menus
                        AnimatedVisibility(
                            visible = showAddMenuDialog,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(380, easing = FastOutSlowInEasing))
                    ) {
                        AddManualMenuDialog(
                            onConfirm = viewModel::addCustomMenu,
                            onDismiss = { showAddMenuDialog = false }
                        )
                    }

                    var lastMenuToEdit by remember { mutableStateOf<ConsoleMenu?>(null) }
                    if (editingMenu != null) {
                        lastMenuToEdit = editingMenu
                    }
                    AnimatedVisibility(
                        visible = editingMenu != null,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(380, easing = FastOutSlowInEasing))
                    ) {
                        val targetMenu = editingMenu ?: lastMenuToEdit
                        if (targetMenu != null) {
                            EditManualMenuDialog(
                                menu = targetMenu,
                                onRename = { newTitle -> viewModel.renameCustomMenu(targetMenu.id, newTitle) },
                                onDelete = { viewModel.deleteCustomMenu(targetMenu.id) },
                                onDismiss = { editingMenu = null }
                            )
                        }
                    }

                    // Smooth opacity fade in / out for all floating Windows (zero exit veil on external app launch)
                    AnimatedVisibility(
                        visible = activeOverlay is LauncherOverlay.AddToMenu,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
                        exit = if (suppressOverlayExit) ExitTransition.None else fadeOut(tween(380, easing = FastOutSlowInEasing))
                    ) {
                        AddToHomeOverlay(
                            activeMenuTitle = state.activeMenu.title,
                            allApps = state.allApps,
                            getCachedIcon = viewModel::getCachedIcon,
                            loadIcon = viewModel::loadIcon,
                            onToggleAppInMenu = viewModel::toggleAppInActiveMenu,
                            onClose = viewModel::closeOverlay
                        )
                    }

                    val libraryOverlay = activeOverlay as? LauncherOverlay.Library
                    var lastLibraryStartWithSearch by remember { mutableStateOf(false) }
                    if (libraryOverlay != null) {
                        lastLibraryStartWithSearch = libraryOverlay.startWithSearch
                    }
                    AnimatedVisibility(
                        visible = libraryOverlay != null,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
                        exit = if (suppressOverlayExit) ExitTransition.None else fadeOut(tween(380, easing = FastOutSlowInEasing))
                    ) {
                        val activeShelfPackages = remember(state.shelfApps) {
                            state.shelfApps.mapTo(HashSet()) { it.packageName }
                        }
                        ConsoleLibraryOverlay(
                            allApps = state.allApps,
                            excludedPackages = activeShelfPackages,
                            searchQuery = librarySearchQuery,
                            startWithSearch = libraryOverlay?.startWithSearch ?: lastLibraryStartWithSearch,
                            getCachedIcon = viewModel::getCachedIcon,
                            loadIcon = viewModel::loadIcon,
                            onSearchQueryChange = viewModel::updateLibrarySearchQuery,
                            onLaunchApp = { app, bounds ->
                                suppressOverlayExit = true
                                triggerLaunchWithZoom(app, bounds, false)
                            },
                            onLongPressApp = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                            onUnhideApp = { viewModel.setAppHidden(it, hidden = false) },
                            onClose = viewModel::closeOverlay
                        )
                    }

                    AnimatedVisibility(
                        visible = activeOverlay is LauncherOverlay.Settings,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
                        exit = if (suppressOverlayExit) ExitTransition.None else fadeOut(tween(380, easing = FastOutSlowInEasing))
                    ) {
                        ConsoleSettingsOverlay(
                            settings = state.settings,
                            hiddenCount = state.allApps.count { it.isHidden },
                            isDefaultLauncher = state.telemetry.isDefaultLauncher,
                            onSelectOrientationMode = viewModel::updateOrientationMode,
                            onSelectBackdropStyle = viewModel::updateBackdropStyle,
                            onCustomWallpaperPicked = viewModel::updateCustomWallpaper,
                            onTogglePs5Sound = viewModel::setPs5SoundEnabled,
                            onToggleFullscreen = viewModel::setFullscreenMode,
                            onToggleShowNavigationBar = viewModel::setShowNavigationBar,
                            onToggleShowStatusBar = viewModel::setShowStatusBar,
                            onToggleDynamicGlow = viewModel::setDynamicAccentGlow,
                            onToggleParticles = viewModel::setParticlesEnabled,
                            onToggleShowNames = viewModel::setShowAppNamesOnShelf,
                            onClearHiddenApps = viewModel::clearAllHidden,
                            onSetDefaultLauncher = launchDefaultChooser,
                            onClose = viewModel::closeOverlay
                        )
                    }

                    val optionsOverlay = activeOverlay as? LauncherOverlay.AppOptions
                    var lastOptionsApp by remember { mutableStateOf<com.example.model.InstalledApp?>(null) }
                    if (optionsOverlay != null) {
                        lastOptionsApp = optionsOverlay.app
                    }
                    val activeOptionsApp = optionsOverlay?.app ?: lastOptionsApp
                    AnimatedVisibility(
                        visible = optionsOverlay != null,
                        enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
                        exit = if (suppressOverlayExit) ExitTransition.None else fadeOut(tween(380, easing = FastOutSlowInEasing))
                    ) {
                        if (activeOptionsApp != null) {
                            val liveApp = state.allApps.firstOrNull { it.packageName == activeOptionsApp.packageName }
                                ?: activeOptionsApp
                            AppOptionsSheet(
                                app = liveApp,
                                activeMenuTitle = state.activeMenu.title,
                                getCachedIcon = viewModel::getCachedIcon,
                                loadIcon = viewModel::loadIcon,
                                onLaunchApp = { bounds ->
                                    suppressOverlayExit = true
                                    triggerLaunchWithZoom(liveApp, bounds, false)
                                },
                                onToggleInMenu = { viewModel.toggleAppInActiveMenu(liveApp) },
                                onTogglePin = { viewModel.togglePin(liveApp) },
                                onSetCategory = { cat -> viewModel.setAppCategory(liveApp, cat) },
                                onToggleHide = { viewModel.setAppHidden(liveApp, !liveApp.isHidden) },
                                onOpenAppInfo = { viewModel.openAppInfo(liveApp.packageName) },
                                onDismiss = viewModel::closeOverlay
                            )
                        }
                    }
                    }

                    val launchPkg = launchingAppPackage
                    if (launchPkg != null && iconLaunchAlpha.value > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = iconLaunchAlpha.value
                                    scaleX = iconLaunchZoom.value
                                    scaleY = iconLaunchZoom.value
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(28.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                AppIconImage(
                                    packageName = launchPkg,
                                    contentDescription = "",
                                    getCachedIcon = viewModel::getCachedIcon,
                                    loadIcon = viewModel::loadIcon,
                                    iconSize = 84.dp
                                )
                            }
                        }
                    }
                }
            }
        }

    }
}
