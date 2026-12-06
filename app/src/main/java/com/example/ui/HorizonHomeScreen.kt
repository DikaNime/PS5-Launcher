package com.example.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.model.LauncherOverlay
import com.example.model.LauncherUiState
import com.example.model.OrientationMode
import com.example.ui.components.ConsoleBackdrop
import com.example.ui.components.ConsoleCardRail
import com.example.ui.components.ConsoleHeroStage
import com.example.ui.components.ConsoleTopBar
import com.example.ui.components.HomeFocusZone
import com.example.ui.components.ShelfActionTile
import com.example.ui.components.rememberIsControllerConnected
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
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOLD_TO_SETTINGS_MS = 1100L

@Composable
fun HorizonHomeScreen(
    viewModel: LauncherViewModel,
    onFullscreenChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val librarySearchQuery by viewModel.librarySearchQuery.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()

    var showAddMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<ConsoleMenu?>(null) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var focusedActionTile by remember { mutableStateOf<ShelfActionTile?>(null) }
    var homeFocusZone by remember { mutableStateOf(HomeFocusZone.SHELF) }
    var shouldPlayHomeReveal by remember { mutableStateOf(false) }

    val settingsFocusRequester = remember { FocusRequester() }
    val heroFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val isControllerConnected = rememberIsControllerConnected()

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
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

    // Sync launcher state cleanly whenever user returns to Home
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onHostResumed()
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

    // Apply user's fullscreen mode (hides status bar + transient navigation bar)
    val fullscreenMode = (uiState as? LauncherUiState.Ready)?.settings?.fullscreenMode ?: false
    LaunchedEffect(fullscreenMode) {
        onFullscreenChanged(fullscreenMode)
    }

    // Reset focus cleanly to the PS5 Shelf when overlays or dialogs close
    val readyState = uiState as? LauncherUiState.Ready
    LaunchedEffect(activeOverlay, showAddMenuDialog, editingMenu) {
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
                        viewModel.openOverlay(LauncherOverlay.Library)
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
                                        focusedActionTile = ShelfActionTile.LIBRARY
                                        viewModel.playNavSound()
                                    }
                                    ShelfActionTile.LIBRARY -> Unit
                                }
                                true
                            }
                            Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                when (focusedActionTile) {
                                    ShelfActionTile.ADD_APP -> viewModel.openOverlay(LauncherOverlay.AddToMenu)
                                    ShelfActionTile.LIBRARY -> viewModel.openOverlay(LauncherOverlay.Library)
                                    null -> {
                                        val app = currentReady.focusedApp
                                        if (app != null) {
                                            viewModel.launchApp(app, context as? Activity)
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
                    // PS5 Home reveal animation when entering from first-install Setup
                    val homeAlpha = remember(shouldPlayHomeReveal) { Animatable(if (shouldPlayHomeReveal) 0f else 1f) }
                    val railSlideX = remember(shouldPlayHomeReveal) { Animatable(if (shouldPlayHomeReveal) 64f else 0f) }
                    val heroSlideY = remember(shouldPlayHomeReveal) { Animatable(if (shouldPlayHomeReveal) 28f else 0f) }

                    LaunchedEffect(shouldPlayHomeReveal) {
                        if (shouldPlayHomeReveal) {
                            launch { homeAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
                            launch { railSlideX.animateTo(0f, tween(460, easing = FastOutSlowInEasing)) }
                            launch { heroSlideY.animateTo(0f, tween(460, easing = FastOutSlowInEasing)) }
                        }
                    }

                    val shelfListState = rememberLazyListState()
                    val shelfFlingBehavior = rememberSnapFlingBehavior(
                        lazyListState = shelfListState,
                        snapPosition = SnapPosition.Start
                    )
                    val externalShelfInteractionSource = remember { MutableInteractionSource() }
                    val layoutDirection = LocalLayoutDirection.current

                    // Main PS5 Dashboard Stage — swipe horizontally anywhere to glide shelf, or hold open space for Settings
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = homeAlpha.value
                            }
                            .scrollable(
                                state = shelfListState,
                                orientation = Orientation.Horizontal,
                                enabled = activeOverlay is LauncherOverlay.None && !showAddMenuDialog && editingMenu == null,
                                reverseDirection = ScrollableDefaults.reverseDirection(
                                    layoutDirection = layoutDirection,
                                    orientation = Orientation.Horizontal,
                                    reverseScrolling = false
                                ),
                                flingBehavior = shelfFlingBehavior,
                                interactionSource = externalShelfInteractionSource
                            )
                            .pointerInput(activeOverlay) {
                                if (activeOverlay !is LauncherOverlay.None) return@pointerInput
                                val touchSlop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    homeFocusZone = HomeFocusZone.SHELF
                                    val startPos = down.position
                                    var active = true
                                    val holdJob = coroutineScope.launch {
                                        val startTime = System.currentTimeMillis()
                                        delay(160L)
                                        while (active) {
                                            val elapsed = System.currentTimeMillis() - startTime
                                            val fraction = (elapsed.toFloat() / HOLD_TO_SETTINGS_MS).coerceIn(0f, 1f)
                                            holdProgress = fraction
                                            if (fraction >= 1f) {
                                                active = false
                                                holdProgress = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.openOverlay(LauncherOverlay.Settings)
                                                break
                                            }
                                            delay(16L)
                                        }
                                    }

                                    try {
                                        while (active) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                break
                                            }
                                            if ((change.position - startPos).getDistance() > touchSlop) {
                                                break
                                            }
                                        }
                                    } finally {
                                        active = false
                                        holdJob.cancel()
                                        holdProgress = 0f
                                    }
                                }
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

                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        translationX = railSlideX.value
                                    }
                                ) {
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
                                            viewModel.launchApp(app, context as? Activity, bounds)
                                        },
                                        onLongPressApp = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                                        onOpenAddToHome = { viewModel.openOverlay(LauncherOverlay.AddToMenu) },
                                        onOpenLibrary = { viewModel.openOverlay(LauncherOverlay.Library) },
                                        listState = shelfListState,
                                        snapFlingBehavior = shelfFlingBehavior,
                                        externalScrollInteractionSource = externalShelfInteractionSource
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = heroSlideY.value
                                    },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ConsoleHeroStage(
                                    activeMenuTitle = state.activeMenu.title,
                                    focusedApp = state.focusedApp,
                                    totalAppsCount = state.allApps.size,
                                    telemetry = state.telemetry,
                                    isCompactHeight = isCompactHeight,
                                    heroFocusRequester = heroFocusRequester,
                                    getCachedIcon = viewModel::getCachedIcon,
                                    loadIcon = viewModel::loadIcon,
                                    onLaunchApp = { app, bounds ->
                                        viewModel.launchApp(app, context as? Activity, bounds)
                                    },
                                    onOpenOptions = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                                    onSetDefaultLauncher = launchDefaultChooser,
                                    onOpenAddToHome = { viewModel.openOverlay(LauncherOverlay.AddToMenu) },
                                    onOpenLibrary = { viewModel.openOverlay(LauncherOverlay.Library) }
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

                        // Visual feedback pill when touching and holding the page to open Settings
                        AnimatedVisibility(
                            visible = holdProgress > 0.05f,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ConsoleSurfaceElevated.copy(alpha = 0.92f))
                                    .border(1.dp, ConsoleIceCyan.copy(alpha = 0.65f), RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { holdProgress },
                                    color = ConsoleIceCyan,
                                    trackColor = Color.White.copy(alpha = 0.16f),
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hold_progress_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ConsoleTextPrimary
                                )
                            }
                        }
                    }

                    // Dialogs for creating & managing manual top menus
                    if (showAddMenuDialog) {
                        AddManualMenuDialog(
                            onConfirm = viewModel::addCustomMenu,
                            onDismiss = { showAddMenuDialog = false }
                        )
                    }

                    val menuToEdit = editingMenu
                    if (menuToEdit != null) {
                        EditManualMenuDialog(
                            menu = menuToEdit,
                            onRename = { newTitle -> viewModel.renameCustomMenu(menuToEdit.id, newTitle) },
                            onDelete = { viewModel.deleteCustomMenu(menuToEdit.id) },
                            onDismiss = { editingMenu = null }
                        )
                    }

                    // Animated Overlays (AddToMenu, Library + compact search toggle, Settings)
                    AnimatedVisibility(
                        visible = activeOverlay is LauncherOverlay.AddToMenu,
                        enter = fadeIn(tween(260)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 12 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 12 }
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

                    AnimatedVisibility(
                        visible = activeOverlay is LauncherOverlay.Library,
                        enter = fadeIn(tween(260)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 12 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 12 }
                    ) {
                        ConsoleLibraryOverlay(
                            allApps = state.allApps,
                            filter = libraryFilter,
                            searchQuery = librarySearchQuery,
                            getCachedIcon = viewModel::getCachedIcon,
                            loadIcon = viewModel::loadIcon,
                            onSelectFilter = viewModel::selectLibraryFilter,
                            onSearchQueryChange = viewModel::updateLibrarySearchQuery,
                            onLaunchApp = { app, bounds ->
                                viewModel.launchApp(app, context as? Activity, bounds)
                            },
                            onLongPressApp = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                            onUnhideApp = { viewModel.setAppHidden(it, hidden = false) },
                            onClose = viewModel::closeOverlay
                        )
                    }

                    AnimatedVisibility(
                        visible = activeOverlay is LauncherOverlay.Settings,
                        enter = fadeIn(tween(260)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 10 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 10 }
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
                        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.95f, animationSpec = tween(220, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.96f, animationSpec = tween(160, easing = FastOutSlowInEasing))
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
                                    viewModel.launchApp(liveApp, context as? Activity, bounds)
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
            }
        }

    }
}
