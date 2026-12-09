package com.example.ui.components

import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF as AndroidRectF
import android.graphics.Shader as AndroidShader
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import com.example.R
import com.example.model.InstalledApp
import com.example.model.LaunchBoundsHolder
import com.example.model.LaunchSourceBounds
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

class Ps5ShelfLockCoordinator(
    val listState: LazyListState
) {
    var leftPeekPx: Int by mutableIntStateOf(1)
    var totalItems: Int by mutableIntStateOf(0)
    var currentFocusedIndex: Int by mutableIntStateOf(0)
    var isListDragging: Boolean by mutableStateOf(false)
    var isExternalDragging: Boolean by mutableStateOf(false)
    var gestureActive: Boolean by mutableStateOf(false)
    var snapRequestTick: Int by mutableIntStateOf(0)
    var pendingLockTargetIndex: Int? by mutableStateOf(null)
    var handledByFling: Boolean = false
    var dragStartIndex: Int = 0
    var totalRawDragX: Float = 0f
    var isRtl: Boolean = false
    var onLockIndex: (Int) -> Unit = {}

    val isDragging: Boolean
        get() = isListDragging || isExternalDragging || gestureActive

    fun resolveNextIndex(screenVelocityX: Float, screenDragX: Float): Int {
        val total = totalItems.coerceAtLeast(1)
        val startIdx = dragStartIndex.coerceIn(0, total - 1)
        val peekPx = leftPeekPx.coerceAtLeast(1).toFloat()
        val dirSign = if (isRtl) -1f else 1f
        val forwardVelocity = -screenVelocityX * dirSign
        val forwardDrag = -screenDragX * dirSign

        val visible = listState.layoutInfo.visibleItemsInfo
        val visualClosestIdx = if (visible.isNotEmpty()) {
            (visible.minByOrNull { abs(it.offset) }?.index ?: startIdx).coerceIn(0, total - 1)
        } else {
            startIdx
        }

        return when {
            abs(forwardDrag) >= peekPx * 0.52f -> {
                if (abs(forwardVelocity) >= 2200f && forwardVelocity * forwardDrag > 0f) {
                    val extra = if (abs(forwardVelocity) >= 3600f) 2 else 1
                    val dir = if (forwardVelocity > 0f) 1 else -1
                    (visualClosestIdx + extra * dir).coerceIn(0, total - 1)
                } else {
                    visualClosestIdx
                }
            }
            abs(forwardVelocity) >= 300f -> {
                val step = if (forwardVelocity > 0f) {
                    if (forwardVelocity >= 2900f) 2 else 1
                } else {
                    if (forwardVelocity <= -2900f) -2 else -1
                }
                (startIdx + step).coerceIn(0, total - 1)
            }
            abs(forwardDrag) >= peekPx * 0.22f && forwardVelocity * forwardDrag >= -180f -> {
                val step = if (forwardDrag > 0f) 1 else -1
                (startIdx + step).coerceIn(0, total - 1)
            }
            else -> startIdx
        }
    }

    fun commitSelection(nextIdx: Int) {
        val clamped = nextIdx.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
        pendingLockTargetIndex = clamped
        gestureActive = false
        isListDragging = false
        isExternalDragging = false
        totalRawDragX = 0f
        onLockIndex(clamped)
        snapRequestTick++
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && abs(available.x) > 0.01f) {
                if (!gestureActive) {
                    gestureActive = true
                    handledByFling = false
                    pendingLockTargetIndex = null
                    dragStartIndex = currentFocusedIndex
                    totalRawDragX = 0f
                }
                val dirSign = if (isRtl) -1f else 1f
                val stepForward = -available.x * dirSign
                val canMove = if (stepForward > 0f) listState.canScrollForward else listState.canScrollBackward
                if (canMove) {
                    totalRawDragX += available.x
                }
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (!isDragging && abs(available.x) < 1f && abs(totalRawDragX) < 1f) {
                return Velocity.Zero
            }
            val nextIdx = resolveNextIndex(
                screenVelocityX = available.x,
                screenDragX = totalRawDragX
            )
            handledByFling = true
            commitSelection(nextIdx)
            return available
        }
    }

    val flingBehavior: FlingBehavior = object : FlingBehavior {
        override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
            if (handledByFling) {
                return 0f
            }
            val screenVelX = if (isRtl) initialVelocity else -initialVelocity
            val nextIdx = resolveNextIndex(
                screenVelocityX = screenVelX,
                screenDragX = totalRawDragX
            )
            handledByFling = true
            commitSelection(nextIdx)
            return 0f
        }
    }
}

@Composable
fun rememberPs5ShelfLockCoordinator(listState: LazyListState): Ps5ShelfLockCoordinator =
    remember(listState) { Ps5ShelfLockCoordinator(listState) }

@Composable
fun ConsoleCardRail(
    activeMenuId: String,
    activeMenuIndex: Int = 0,
    apps: List<InstalledApp>,
    focusedApp: InstalledApp?,
    focusedActionTile: ShelfActionTile?,
    isShelfActive: Boolean,
    showAppNames: Boolean,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onFocusApp: (InstalledApp) -> Unit,
    onFocusActionTile: (ShelfActionTile) -> Unit,
    onLaunchApp: (InstalledApp, LaunchSourceBounds?) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenPlayStore: (LaunchSourceBounds?) -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    onFocusedAppBoundsChanged: (LaunchSourceBounds?) -> Unit = {},
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    lockCoordinator: Ps5ShelfLockCoordinator = rememberPs5ShelfLockCoordinator(listState),
    externalScrollInteractionSource: InteractionSource? = null
) {
    var pendingUserSnap by remember { mutableStateOf(false) }
    var isProgrammaticSnap by remember { mutableStateOf(false) }

    val latestApps by rememberUpdatedState(apps)
    val latestOnFocusApp by rememberUpdatedState(onFocusApp)
    val latestOnFocusActionTile by rememberUpdatedState(onFocusActionTile)

    val effectiveActionTile = when {
        focusedActionTile != null -> focusedActionTile
        apps.isEmpty() -> ShelfActionTile.ADD_APP
        else -> null
    }

    val focusedAppIndex = if (effectiveActionTile == null) {
        apps.indexOfFirst { it.packageName == focusedApp?.packageName }
    } else {
        -1
    }
    val targetScrollIndex = when (effectiveActionTile) {
        ShelfActionTile.ADD_APP -> apps.size
        ShelfActionTile.STORE -> apps.size + 1
        ShelfActionTile.LIBRARY -> apps.size + 2
        null -> focusedAppIndex
    }

    fun lockSelectionAtIndex(index: Int) {
        val currentApps = latestApps
        val clamped = index.coerceIn(0, currentApps.size + 2)
        when {
            clamped in currentApps.indices -> latestOnFocusApp(currentApps[clamped])
            clamped == currentApps.size -> latestOnFocusActionTile(ShelfActionTile.ADD_APP)
            clamped == currentApps.size + 1 -> latestOnFocusActionTile(ShelfActionTile.STORE)
            else -> latestOnFocusActionTile(ShelfActionTile.LIBRARY)
        }
    }

    lockCoordinator.totalItems = apps.size + 3
    lockCoordinator.currentFocusedIndex = targetScrollIndex.coerceAtLeast(0)
    lockCoordinator.isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    if (!lockCoordinator.isDragging && !listState.isScrollInProgress) {
        lockCoordinator.dragStartIndex = targetScrollIndex.coerceAtLeast(0)
    }
    lockCoordinator.onLockIndex = { idx ->
        pendingUserSnap = false
        lockSelectionAtIndex(idx)
    }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isProgrammaticSnap = false
                    if (!lockCoordinator.isDragging) {
                        lockCoordinator.dragStartIndex = lockCoordinator.currentFocusedIndex
                        lockCoordinator.handledByFling = false
                        lockCoordinator.pendingLockTargetIndex = null
                        lockCoordinator.totalRawDragX = 0f
                    }
                    lockCoordinator.isListDragging = true
                    pendingUserSnap = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    lockCoordinator.isListDragging = false
                }
            }
        }
    }

    LaunchedEffect(externalScrollInteractionSource) {
        externalScrollInteractionSource?.interactions?.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isProgrammaticSnap = false
                    if (!lockCoordinator.isDragging) {
                        lockCoordinator.dragStartIndex = lockCoordinator.currentFocusedIndex
                        lockCoordinator.handledByFling = false
                        lockCoordinator.pendingLockTargetIndex = null
                        lockCoordinator.totalRawDragX = 0f
                    }
                    lockCoordinator.isExternalDragging = true
                    pendingUserSnap = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    lockCoordinator.isExternalDragging = false
                }
            }
        }
    }

    val borderInfinite = rememberInfiniteTransition(label = "ps5BorderFlow")
    val borderSweepState = borderInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ps5BorderHorizontalSweep"
    )
    val sheenCycleState = borderInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ps5IdleSheenCycle"
    )

    val selectedLabel = when (effectiveActionTile) {
        ShelfActionTile.STORE -> stringResource(R.string.action_store)
        ShelfActionTile.ADD_APP -> stringResource(R.string.add_app_to_home)
        ShelfActionTile.LIBRARY -> stringResource(R.string.action_library)
        null -> focusedApp?.label
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .focusProperties { canFocus = false }
    ) {
        val isPortraitLayout = maxWidth < 560.dp
        val unfocusedTileSize = when {
            !isPortraitLayout && isCompactHeight -> 52.dp
            !isPortraitLayout -> 62.dp
            isCompactHeight -> 50.dp
            else -> 58.dp
        }
        val focusedTileSize = when {
            !isPortraitLayout && isCompactHeight -> 76.dp
            !isPortraitLayout -> 88.dp
            isCompactHeight -> 74.dp
            else -> 84.dp
        }
        val itemSpacing = if (isCompactHeight) 8.dp else 10.dp
        val startEdgePadding = 24.dp
        val lockedContentStartPadding = startEdgePadding + unfocusedTileSize + itemSpacing
        val shelfVerticalPad = if (isCompactHeight) 4.dp else 6.dp
        val endLockPadding = (maxWidth - lockedContentStartPadding - focusedTileSize).coerceAtLeast(24.dp)

        val density = LocalDensity.current
        val leftPeekPx = with(density) { (unfocusedTileSize + itemSpacing).roundToPx() }
        lockCoordinator.leftPeekPx = leftPeekPx
        val fixedLabelStartPx = with(density) { (lockedContentStartPadding + focusedTileSize + 14.dp).toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val endReservePx = with(density) { 20.dp.toPx() }

        // Fallback lock watcher if a gesture ended without fling (e.g. cancelled)
        LaunchedEffect(listState, leftPeekPx) {
            snapshotFlow {
                listState.isScrollInProgress || lockCoordinator.isDragging
            }
                .distinctUntilChanged()
                .collectLatest { busy ->
                    if (!busy) {
                        delay(32L)
                        if (!isProgrammaticSnap && pendingUserSnap && !lockCoordinator.handledByFling && lockCoordinator.pendingLockTargetIndex == null) {
                            pendingUserSnap = false
                            val snappedIdx = if (abs(lockCoordinator.totalRawDragX) >= 1f) {
                                lockCoordinator.resolveNextIndex(0f, lockCoordinator.totalRawDragX)
                            } else {
                                val visible = listState.layoutInfo.visibleItemsInfo
                                val totalCount = latestApps.size + 3
                                if (visible.isNotEmpty()) {
                                    val anchorItem = visible.minByOrNull { abs(it.offset) } ?: visible.first()
                                    anchorItem.index.coerceIn(0, (totalCount - 1).coerceAtLeast(0))
                                } else {
                                    lockCoordinator.currentFocusedIndex
                                }
                            }
                            lockCoordinator.commitSelection(snappedIdx)
                        }
                    }
                }
        }

        // Coordinator: separate menu-switch fade/slide from shelf scroll lock so rapid left/right taps never interrupt page transitions
        var lastTransitionMenuId by remember { mutableStateOf(activeMenuId) }
        var lastTransitionMenuIndex by remember { mutableIntStateOf(activeMenuIndex) }
        var settledMenuId by remember { mutableStateOf(activeMenuId) }
        val menuFadeAlpha = remember { Animatable(1f) }
        val menuSlideOffsetPx = remember { Animatable(0f) }
        val slideOffsetAmplitudePx = with(density) { 56.dp.toPx() }
        val pendingMenuDir = if (activeMenuIndex >= lastTransitionMenuIndex) 1f else -1f
        val awaitingMenuEnter = lastTransitionMenuId != activeMenuId

        LaunchedEffect(activeMenuId) {
            if (lastTransitionMenuId == activeMenuId) return@LaunchedEffect
            val dir = if (activeMenuIndex >= lastTransitionMenuIndex) 1f else -1f
            lastTransitionMenuId = activeMenuId
            lastTransitionMenuIndex = activeMenuIndex
            try {
                menuFadeAlpha.snapTo(0.0f)
                menuSlideOffsetPx.snapTo(slideOffsetAmplitudePx * dir)
                coroutineScope {
                    launch {
                        menuSlideOffsetPx.animateTo(
                            0f,
                            tween(durationMillis = 320, easing = ShelfDecelerateEasing)
                        )
                    }
                    launch {
                        menuFadeAlpha.animateTo(
                            1f,
                            tween(durationMillis = 260, easing = FastOutSlowInEasing)
                        )
                    }
                }
            } finally {
                withContext(NonCancellable) {
                    if (menuFadeAlpha.value < 1f) {
                        menuFadeAlpha.snapTo(1f)
                    }
                    if (abs(menuSlideOffsetPx.value) > 0.1f) {
                        menuSlideOffsetPx.snapTo(0f)
                    }
                }
            }
        }

        LaunchedEffect(
            activeMenuId,
            targetScrollIndex,
            apps.size,
            leftPeekPx,
            lockCoordinator.snapRequestTick,
            lockCoordinator.isDragging
        ) {
            if (settledMenuId != activeMenuId) {
                pendingUserSnap = false
                lockCoordinator.pendingLockTargetIndex = null
                lockCoordinator.gestureActive = false
                lockCoordinator.isListDragging = false
                lockCoordinator.isExternalDragging = false
                lockCoordinator.totalRawDragX = 0f
                isProgrammaticSnap = true
                try {
                    val safeTarget = targetScrollIndex.coerceIn(0, apps.size + 2)
                    listState.scrollToItem(index = safeTarget, scrollOffset = 0)
                    withFrameNanos { }
                    listState.scrollToItem(index = safeTarget, scrollOffset = 0)
                    settledMenuId = activeMenuId
                } finally {
                    isProgrammaticSnap = false
                }
                return@LaunchedEffect
            }

            if (targetScrollIndex < 0 || lockCoordinator.isDragging) {
                return@LaunchedEffect
            }

            val pendingTarget = lockCoordinator.pendingLockTargetIndex
            val fromSwipe = pendingTarget != null
            if (pendingTarget != null) {
                if (targetScrollIndex != pendingTarget) {
                    return@LaunchedEffect
                }
                lockCoordinator.pendingLockTargetIndex = null
            }

            pendingUserSnap = false
            isProgrammaticSnap = true
            try {
                smoothLockScrollToIndex(
                    listState = listState,
                    targetIndex = targetScrollIndex.coerceIn(0, apps.size + 2),
                    approxItemStepPx = leftPeekPx.toFloat(),
                    fromSwipe = fromSwipe
                )
            } finally {
                isProgrammaticSnap = false
            }
        }

        val isStoreFocused = effectiveActionTile == ShelfActionTile.STORE
        val isAddFocused = effectiveActionTile == ShelfActionTile.ADD_APP
        val isLibFocused = effectiveActionTile == ShelfActionTile.LIBRARY

        val labelTopDp = shelfVerticalPad + unfocusedTileSize + 6.dp
        val labelHeightDp = 26.dp
        val railHeight = maxOf(
            focusedTileSize + shelfVerticalPad * 2,
            labelTopDp + labelHeightDp + 2.dp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(railHeight)
                .nestedScroll(lockCoordinator.nestedScrollConnection)
                .graphicsLayer {
                    alpha = if (awaitingMenuEnter) 0f else menuFadeAlpha.value
                    translationX = if (awaitingMenuEnter) slideOffsetAmplitudePx * pendingMenuDir else menuSlideOffsetPx.value
                }
        ) {
            LazyRow(
                state = listState,
                flingBehavior = lockCoordinator.flingBehavior,
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties { canFocus = false },
                contentPadding = PaddingValues(
                    start = lockedContentStartPadding,
                    end = endLockPadding,
                    top = shelfVerticalPad,
                    bottom = shelfVerticalPad
                ),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.Top
            ) {
                itemsIndexed(
                    items = apps,
                    key = { _, item -> item.packageName },
                    contentType = { _, _ -> "shelf_app" }
                ) { _, app ->
                    val isFocused = effectiveActionTile == null && app.packageName == focusedApp?.packageName
                    ConsoleAppTile(
                        app = app,
                        isFocused = isFocused,
                        isShelfActive = isShelfActive,
                        focusedTileSize = focusedTileSize,
                        unfocusedTileSize = unfocusedTileSize,
                        borderSweepState = borderSweepState,
                        sheenCycleState = sheenCycleState,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onFocusedBoundsChanged = { bounds ->
                            if (isFocused) {
                                onFocusedAppBoundsChanged(bounds)
                            }
                        },
                        onClick = { bounds ->
                            if (isFocused) onLaunchApp(app, bounds) else onFocusApp(app)
                        },
                        onLongClick = { onLongPressApp(app) }
                    )
                }

                item(key = "add_app_tile", contentType = "action_tile") {
                    ConsoleActionEndTile(
                        focusedTileSize = focusedTileSize,
                        unfocusedTileSize = unfocusedTileSize,
                        isFocused = isAddFocused,
                        isShelfActive = isShelfActive,
                        highlighted = false,
                        borderSweepState = borderSweepState,
                        sheenCycleState = sheenCycleState,
                        onClick = { _ ->
                            if (isAddFocused) onOpenAddToHome()
                            else onFocusActionTile(ShelfActionTile.ADD_APP)
                        },
                        modifier = Modifier.testTag("shelf_add_app_tile")
                    ) { tint, iconSize ->
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_app_to_home),
                            tint = tint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }

                item(key = "store_tile", contentType = "action_tile") {
                    ConsoleActionEndTile(
                        focusedTileSize = focusedTileSize,
                        unfocusedTileSize = unfocusedTileSize,
                        isFocused = isStoreFocused,
                        isShelfActive = isShelfActive,
                        highlighted = false,
                        borderSweepState = borderSweepState,
                        sheenCycleState = sheenCycleState,
                        onClick = { bounds ->
                            if (isStoreFocused) onOpenPlayStore(bounds)
                            else onFocusActionTile(ShelfActionTile.STORE)
                        },
                        modifier = Modifier.testTag("shelf_store_tile")
                    ) { tint, iconSize ->
                        PlayStationBagIcon(
                            tint = tint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }

                item(key = "library_end_tile", contentType = "action_tile") {
                    ConsoleActionEndTile(
                        focusedTileSize = focusedTileSize,
                        unfocusedTileSize = unfocusedTileSize,
                        isFocused = isLibFocused,
                        isShelfActive = isShelfActive,
                        highlighted = false,
                        borderSweepState = borderSweepState,
                        sheenCycleState = sheenCycleState,
                        onClick = { _ ->
                            if (isLibFocused) onOpenLibrary()
                            else onFocusActionTile(ShelfActionTile.LIBRARY)
                        },
                        modifier = Modifier.testTag("shelf_library_tile")
                    ) { tint, iconSize ->
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = stringResource(R.string.cd_library),
                            tint = tint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
            }

            // PS5-style selected app name fixed beside the locked icon slot with pure fade-in / fade-out
            val minLabelWidthPx = with(density) { 60.dp.toPx() }
            if (showAppNames && fixedLabelStartPx + minLabelWidthPx <= maxWidthPx - endReservePx) {
                val availableWidthDp = with(density) {
                    (maxWidthPx - fixedLabelStartPx - endReservePx).coerceAtLeast(60f).toDp()
                }
                val labelTopPx = with(density) { labelTopDp.roundToPx() }
                val isShelfSettling = awaitingMenuEnter ||
                    settledMenuId != activeMenuId ||
                    lockCoordinator.isDragging ||
                    lockCoordinator.pendingLockTargetIndex != null ||
                    isProgrammaticSnap ||
                    listState.isScrollInProgress
                val visibleLabel = if (isShelfSettling) {
                    null
                } else {
                    selectedLabel
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(fixedLabelStartPx.roundToInt(), labelTopPx) }
                        .width(availableWidthDp)
                        .height(labelHeightDp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    AnimatedContent(
                        targetState = visibleLabel,
                        transitionSpec = {
                            val fadeOutDuration = if (targetState == null) 50 else 100
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(fadeOutDuration, easing = FastOutSlowInEasing)))
                                .using(SizeTransform(clip = false))
                        },
                        contentAlignment = Alignment.CenterStart,
                        label = "shelfSelectedLabel"
                    ) { label ->
                        if (!label.isNullOrBlank()) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.2.sp
                                ),
                                color = ConsoleTextPrimary.copy(alpha = 0.88f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleAppTile(
    app: InstalledApp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    focusedTileSize: Dp,
    unfocusedTileSize: Dp,
    borderSweepState: State<Float>,
    sheenCycleState: State<Float>,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onFocusedBoundsChanged: (LaunchSourceBounds?) -> Unit,
    onClick: (LaunchSourceBounds?) -> Unit,
    onLongClick: () -> Unit
) {
    val rootView = LocalView.current
    val boundsHolder = remember(app.packageName) { LaunchBoundsHolder() }
    val (interactionSource, _) = rememberConsoleFocusInteraction()
    val animatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 320, easing = ShelfTapGlideEasing),
        label = "appTileSize"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "appTileRing"
    )
    val highlightMix by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = ShelfTapGlideEasing),
        label = "appTileHighlight"
    )
    val contentFade by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.78f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "appTileFade"
    )

    val outerRadius = lerp(13.dp, 18.dp, highlightMix)
    val innerRadius = lerp(13.dp, 15.dp, highlightMix)
    val ringGap = lerp(0.dp, 3.dp, highlightMix)

    val topGlassAlpha = 0.07f + highlightMix * 0.11f
    val bottomGlassColor = Color(0xA60B0C10)

    val borderPainter = remember { Ps5BorderPainter() }

    Box(
        modifier = Modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                val bounds = LaunchSourceBounds(
                    sourceView = rootView,
                    startX = rect.left.roundToInt(),
                    startY = rect.top.roundToInt(),
                    width = rect.width.roundToInt().coerceAtLeast(1),
                    height = rect.height.roundToInt().coerceAtLeast(1)
                )
                boundsHolder.bounds = bounds
                if (isFocused) {
                    onFocusedBoundsChanged(bounds)
                }
            }
            .clip(RoundedCornerShape(outerRadius))
            .drawWithContent {
                drawContent()
                if (ringAlpha > 0.01f) {
                    drawPs5PerimeterBorder(
                        cornerRadiusPx = outerRadius.toPx(),
                        ringAlpha = ringAlpha,
                        sweepProgress = borderSweepState.value,
                        painter = borderPainter
                    )
                }
            }
            .padding(ringGap)
            .clip(RoundedCornerShape(innerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topGlassAlpha),
                        bottomGlassColor
                    )
                )
            )
            .then(
                if (ringAlpha < 0.9f) {
                    Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f * (1f - highlightMix)),
                        shape = RoundedCornerShape(innerRadius)
                    )
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                val sweepFraction = 3800f / 6800f
                val t = (sheenCycleState.value / sweepFraction).coerceIn(0f, 1f)
                val inFade = (t / 0.30f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                val outFade = ((1f - t) / 0.30f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                val envelope = inFade * outFade
                if (isFocused && t > 0f && t < 1f && envelope > 0.002f) {
                    val c = -0.35f + t * 1.70f
                    val bandX = size.width * 0.55f
                    val bandY = size.height * 0.55f
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f * envelope),
                            Color.White.copy(alpha = 0.30f * envelope),
                            Color.White.copy(alpha = 0.10f * envelope),
                            Color.Transparent
                        ),
                        start = Offset(c * size.width - bandX, c * size.height - bandY),
                        end = Offset(c * size.width + bandX, c * size.height + bandY)
                    )
                    drawRect(brush = sheenBrush)
                }
            }
            .focusProperties { canFocus = false }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(boundsHolder.bounds) },
                onLongClick = onLongClick
            )
            .testTag("shelf_card_${app.packageName}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = contentFade
            },
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                contentDescription = app.label,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                iconSize = animatedSize * 0.72f
            )
        }

        if (app.isPinned) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.pinned_badge),
                    tint = Color.White,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleActionEndTile(
    focusedTileSize: Dp,
    unfocusedTileSize: Dp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    highlighted: Boolean,
    borderSweepState: State<Float>,
    sheenCycleState: State<Float>,
    onClick: (LaunchSourceBounds?) -> Unit,
    modifier: Modifier = Modifier,
    forcedAnimatedSize: Dp? = null,
    iconContent: @Composable (tint: Color, iconSize: Dp) -> Unit
) {
    val rootView = LocalView.current
    val boundsHolder = remember { LaunchBoundsHolder() }
    val (interactionSource, _) = rememberConsoleFocusInteraction()
    val ownAnimatedSize by animateDpAsState(
        targetValue = if (isFocused) focusedTileSize else unfocusedTileSize,
        animationSpec = tween(durationMillis = 320, easing = ShelfTapGlideEasing),
        label = "actionTileSize"
    )
    val animatedSize = forcedAnimatedSize ?: ownAnimatedSize
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "actionTileRing"
    )
    val highlightMix by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = ShelfTapGlideEasing),
        label = "actionTileHighlight"
    )
    val contentFade by animateFloatAsState(
        targetValue = if (isFocused || highlighted) 1f else 0.78f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "actionTileFade"
    )

    val outerRadius = lerp(13.dp, 18.dp, highlightMix)
    val innerRadius = lerp(13.dp, 15.dp, highlightMix)
    val ringGap = lerp(0.dp, 3.dp, highlightMix)

    val borderPainter = remember { Ps5BorderPainter() }

    Box(
        modifier = modifier
            .size(animatedSize)
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                boundsHolder.bounds = LaunchSourceBounds(
                    sourceView = rootView,
                    startX = rect.left.roundToInt(),
                    startY = rect.top.roundToInt(),
                    width = rect.width.roundToInt().coerceAtLeast(1),
                    height = rect.height.roundToInt().coerceAtLeast(1)
                )
            }
            .clip(RoundedCornerShape(outerRadius))
            .drawWithContent {
                drawContent()
                if (ringAlpha > 0.01f) {
                    drawPs5PerimeterBorder(
                        cornerRadiusPx = outerRadius.toPx(),
                        ringAlpha = ringAlpha,
                        sweepProgress = borderSweepState.value,
                        painter = borderPainter
                    )
                }
            }
            .padding(ringGap)
            .clip(RoundedCornerShape(innerRadius))
            .background(
                when {
                    isFocused -> Color.White.copy(alpha = 0.16f)
                    highlighted -> Color.White.copy(alpha = 0.13f)
                    else -> Color(0x96090A0D)
                }
            )
            .then(
                if (!isFocused) {
                    Modifier.border(
                        width = if (highlighted) 1.5.dp else 1.dp,
                        color = if (highlighted) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(innerRadius)
                    )
                } else {
                    Modifier
                }
            )
            .drawWithContent {
                drawContent()
                val sweepFraction = 3800f / 6800f
                val t = (sheenCycleState.value / sweepFraction).coerceIn(0f, 1f)
                val inFade = (t / 0.30f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                val outFade = ((1f - t) / 0.30f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
                val envelope = inFade * outFade
                if (isFocused && t > 0f && t < 1f && envelope > 0.002f) {
                    val c = -0.35f + t * 1.70f
                    val bandX = size.width * 0.55f
                    val bandY = size.height * 0.55f
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.10f * envelope),
                            Color.White.copy(alpha = 0.30f * envelope),
                            Color.White.copy(alpha = 0.10f * envelope),
                            Color.Transparent
                        ),
                        start = Offset(c * size.width - bandX, c * size.height - bandY),
                        end = Offset(c * size.width + bandX, c * size.height + bandY)
                    )
                    drawRect(brush = sheenBrush)
                }
            }
            .focusProperties { canFocus = false }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(boundsHolder.bounds) }
            ),
        contentAlignment = Alignment.Center
    ) {
        val iconTint = (if (isFocused || highlighted) Color.White else ConsoleTextPrimary).copy(alpha = contentFade)
        iconContent(iconTint, animatedSize * 0.44f)
    }
}

/** Simple PlayStation-style white line shopping bag icon for Store tile. */
@Composable
private fun PlayStationBagIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = (minOf(w, h) * 0.085f).coerceAtLeast(1.8.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        val bodyPath = Path().apply {
            val topY = h * 0.34f
            val bottomY = h * 0.88f
            val topLeftX = w * 0.22f
            val topRightX = w * 0.78f
            val bottomLeftX = w * 0.16f
            val bottomRightX = w * 0.84f
            val r = w * 0.08f

            moveTo(topLeftX, topY)
            lineTo(topRightX, topY)
            lineTo(bottomRightX - r * 0.3f, bottomY - r)
            quadraticTo(bottomRightX, bottomY, bottomRightX - r, bottomY)
            lineTo(bottomLeftX + r, bottomY)
            quadraticTo(bottomLeftX, bottomY, bottomLeftX + r * 0.3f, bottomY - r)
            close()
        }
        drawPath(path = bodyPath, color = tint, style = stroke)

        val handlePath = Path().apply {
            moveTo(w * 0.36f, h * 0.39f)
            lineTo(w * 0.36f, h * 0.25f)
            cubicTo(
                w * 0.36f, h * 0.10f,
                w * 0.64f, h * 0.10f,
                w * 0.64f, h * 0.25f
            )
            lineTo(w * 0.64f, h * 0.39f)
        }
        drawPath(path = handlePath, color = tint, style = stroke)
    }
}

@Composable
fun AppIconImage(
    packageName: String,
    contentDescription: String,
    loadIcon: suspend (String) -> ImageBitmap?,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    getCachedIcon: (String) -> ImageBitmap? = { null }
) {
    val cachedInitial = remember(packageName) { getCachedIcon(packageName) }
    val iconBitmap by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = packageName) {
        if (value == null) {
            value = loadIcon(packageName)
        }
    }

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(iconSize)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(iconSize)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = ConsoleTextSecondary,
                modifier = Modifier.size(iconSize * 0.55f)
            )
        }
    }
}

private class Ps5BorderPainter {
    val haloPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
    }
    val corePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
    }
    val shaderMatrix = AndroidMatrix()
    val rectF = AndroidRectF()
    private var cachedBandW = -1f
    private var shader: AndroidLinearGradient? = null

    fun getOrCreateShader(bandWidth: Float): AndroidLinearGradient {
        if (shader == null || bandWidth != cachedBandW) {
            cachedBandW = bandWidth
            shader = AndroidLinearGradient(
                0f,
                0f,
                bandWidth,
                0f,
                PERIMETER_COLORS,
                PERIMETER_STOPS,
                AndroidShader.TileMode.CLAMP
            )
        }
        return shader!!
    }

    private companion object {
        val PERIMETER_COLORS = intArrayOf(
            android.graphics.Color.argb(0, 255, 255, 255),
            android.graphics.Color.argb(10, 255, 255, 255),
            android.graphics.Color.argb(38, 255, 255, 255),
            android.graphics.Color.argb(96, 255, 255, 255),
            android.graphics.Color.argb(178, 255, 255, 255),
            android.graphics.Color.argb(236, 255, 255, 255),
            android.graphics.Color.argb(255, 255, 255, 255),
            android.graphics.Color.argb(236, 255, 255, 255),
            android.graphics.Color.argb(178, 255, 255, 255),
            android.graphics.Color.argb(96, 255, 255, 255),
            android.graphics.Color.argb(38, 255, 255, 255),
            android.graphics.Color.argb(10, 255, 255, 255),
            android.graphics.Color.argb(0, 255, 255, 255)
        )
        val PERIMETER_STOPS = floatArrayOf(
            0.00f,
            0.10f,
            0.18f,
            0.27f,
            0.36f,
            0.44f,
            0.50f,
            0.56f,
            0.64f,
            0.73f,
            0.82f,
            0.90f,
            1.00f
        )
    }
}

private fun DrawScope.drawPs5PerimeterBorder(
    cornerRadiusPx: Float,
    ringAlpha: Float,
    sweepProgress: Float,
    painter: Ps5BorderPainter
) {
    val inset = 1.2.dp.toPx()
    val baseStrokePx = 1.8.dp.toPx()
    val coreStrokePx = 2.2.dp.toPx()
    val haloStrokePx = 4.2.dp.toPx()
    val rectW = (size.width - inset * 2f).coerceAtLeast(1f)
    val rectH = (size.height - inset * 2f).coerceAtLeast(1f)
    val adjustedCorner = (cornerRadiusPx - inset * 0.5f).coerceAtLeast(1f)

    // Continuous subtle frosted outline around all 4 sides
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f * ringAlpha),
        topLeft = Offset(inset, inset),
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(adjustedCorner, adjustedCorner),
        style = Stroke(width = baseStrokePx)
    )

    val activeProgress = (sweepProgress / 0.85f).coerceIn(0f, 1f)
    if (activeProgress > 0f && activeProgress < 1f) {
        val bandWidth = size.width * 1.15f
        val startX = size.width - activeProgress * (size.width + bandWidth)
        val linear = painter.getOrCreateShader(bandWidth)
        painter.shaderMatrix.setTranslate(startX, 0f)
        linear.setLocalMatrix(painter.shaderMatrix)

        painter.rectF.set(inset, inset, size.width - inset, size.height - inset)

        painter.haloPaint.shader = linear
        painter.haloPaint.strokeWidth = haloStrokePx
        painter.haloPaint.alpha = (74f * ringAlpha).toInt().coerceIn(0, 255)

        painter.corePaint.shader = linear
        painter.corePaint.strokeWidth = coreStrokePx
        painter.corePaint.alpha = (248f * ringAlpha).toInt().coerceIn(0, 255)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.drawRoundRect(painter.rectF, adjustedCorner, adjustedCorner, painter.haloPaint)
            native.drawRoundRect(painter.rectF, adjustedCorner, adjustedCorner, painter.corePaint)
        }
    }
}

private val ShelfDecelerateEasing = CubicBezierEasing(0.18f, 0.88f, 0.25f, 1.0f)
private val ShelfTapGlideEasing = CubicBezierEasing(0.24f, 0.06f, 0.18f, 1.0f)

private suspend fun smoothLockScrollToIndex(
    listState: LazyListState,
    targetIndex: Int,
    approxItemStepPx: Float,
    fromSwipe: Boolean = false
) {
    if (targetIndex < 0) return

    val initialVisible = listState.layoutInfo.visibleItemsInfo
    val startItem = initialVisible.firstOrNull { it.index == targetIndex }
    var lockedStartOffset: Float? = startItem?.offset?.toFloat()
    var lockedStartEased = 0f
    val estimatedTotalOffset = when {
        lockedStartOffset != null -> lockedStartOffset
        initialVisible.isNotEmpty() -> {
            val anchor = initialVisible.first()
            anchor.offset.toFloat() + (targetIndex - anchor.index) * approxItemStepPx.coerceAtLeast(1f)
        }
        else -> {
            listState.scrollToItem(index = targetIndex, scrollOffset = 0)
            return
        }
    }

    if (abs(estimatedTotalOffset) < 1f) {
        if (startItem != null && startItem.offset != 0) {
            listState.scroll { scrollBy(startItem.offset.toFloat()) }
        }
        return
    }

    val easing = if (fromSwipe) ShelfDecelerateEasing else ShelfTapGlideEasing
    val distanceRatio = (abs(estimatedTotalOffset) / approxItemStepPx.coerceAtLeast(1f)).coerceIn(0.25f, 3f)
    val durationNanos = if (fromSwipe) {
        ((300f + 70f * distanceRatio.coerceAtMost(1.4f)) * 1_000_000f).toLong()
    } else {
        ((320f + 70f * distanceRatio.coerceAtMost(1.4f)) * 1_000_000f).toLong()
    }

    listState.scroll {
        var startTimeNanos = 0L
        var lastEased = 0f
        var finished = false
        while (!finished) {
            val now = withFrameNanos { it }
            if (startTimeNanos == 0L) {
                // Seed 16ms elapsed on first callback so scroll starts cleanly alongside tile resize
                startTimeNanos = now - 16_000_000L
            }
            val rawFraction = ((now - startTimeNanos).toFloat() / durationNanos.toFloat()).coerceIn(0f, 1f)
            val eased = easing.transform(rawFraction)
            val currentItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
            if (currentItem != null) {
                val baseOffset = lockedStartOffset ?: currentItem.offset.toFloat().also {
                    lockedStartOffset = it
                    lockedStartEased = lastEased
                }
                val denom = (1f - lockedStartEased).coerceAtLeast(0.001f)
                val remainingProgress = ((eased - lockedStartEased) / denom).coerceIn(0f, 1f)
                val desiredOffset = baseOffset * (1f - remainingProgress)
                val delta = currentItem.offset.toFloat() - desiredOffset
                if (abs(delta) > 0.25f) {
                    scrollBy(delta)
                }
            } else {
                val stepFraction = (eased - lastEased).coerceAtLeast(0f)
                val stepPx = estimatedTotalOffset * stepFraction
                if (abs(stepPx) > 0.25f) {
                    scrollBy(stepPx)
                }
            }
            lastEased = eased
            if (rawFraction >= 1f) {
                finished = true
            }
        }
        val finalItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        if (finalItem != null) {
            if (finalItem.offset != 0) {
                scrollBy(finalItem.offset.toFloat())
            }
            // Wait one frame in case a neighbor tile resize finishes on the boundary frame
            withFrameNanos { }
            val settledItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
            if (settledItem != null && settledItem.offset != 0) {
                scrollBy(settledItem.offset.toFloat())
            }
        } else {
            listState.scrollToItem(index = targetIndex, scrollOffset = 0)
        }
    }
}
