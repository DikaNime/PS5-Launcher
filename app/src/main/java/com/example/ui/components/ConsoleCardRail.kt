package com.example.ui.components

import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF as AndroidRectF
import android.graphics.SweepGradient as AndroidSweepGradient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.InstalledApp
import com.example.model.LaunchBoundsHolder
import com.example.model.LaunchSourceBounds
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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

        return when {
            abs(forwardVelocity) >= 2400f -> {
                val steps = (forwardVelocity / 2000f).roundToInt().coerceIn(-3, 3)
                (startIdx + steps).coerceIn(0, total - 1)
            }
            abs(forwardDrag) >= peekPx * 1.35f -> {
                val count = (forwardDrag / peekPx).roundToInt().coerceIn(-3, 3)
                (startIdx + count).coerceIn(0, total - 1)
            }
            abs(forwardVelocity) >= 130f -> {
                val step = if (forwardVelocity > 0f) 1 else -1
                (startIdx + step).coerceIn(0, total - 1)
            }
            abs(forwardDrag) >= peekPx * 0.24f -> {
                val step = if (forwardDrag > 0f) 1 else -1
                (startIdx + step).coerceIn(0, total - 1)
            }
            else -> startIdx
        }
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && abs(available.x) > 0.01f) {
                if (!gestureActive) {
                    gestureActive = true
                    handledByFling = false
                    dragStartIndex = currentFocusedIndex
                    totalRawDragX = 0f
                }
                totalRawDragX += available.x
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
            gestureActive = false
            isListDragging = false
            isExternalDragging = false
            totalRawDragX = 0f
            onLockIndex(nextIdx)
            snapRequestTick++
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
            gestureActive = false
            isListDragging = false
            isExternalDragging = false
            totalRawDragX = 0f
            onLockIndex(nextIdx)
            snapRequestTick++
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
    val borderAngleState = borderInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ps5BorderAngle"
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
        val startLockPadding = 24.dp
        val shelfVerticalPad = if (isCompactHeight) 4.dp else 6.dp
        val endLockPadding = (maxWidth - startLockPadding - focusedTileSize).coerceAtLeast(24.dp)

        val density = LocalDensity.current
        val leftPeekPx = with(density) { (unfocusedTileSize + itemSpacing).roundToPx() }
        lockCoordinator.leftPeekPx = leftPeekPx
        val startLockPaddingPx = with(density) { startLockPadding.toPx() }
        val labelGapPx = with(density) { 14.dp.toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val endReservePx = with(density) { 20.dp.toPx() }

        // Fallback lock watcher if a gesture ended without fling (e.g. cancelled)
        LaunchedEffect(listState, leftPeekPx) {
            snapshotFlow {
                listState.isScrollInProgress || lockCoordinator.isDragging
            }
                .distinctUntilChanged()
                .collect { busy ->
                    if (!busy && !isProgrammaticSnap && pendingUserSnap && !lockCoordinator.handledByFling) {
                        pendingUserSnap = false
                        val snappedIdx = if (abs(lockCoordinator.totalRawDragX) >= 1f) {
                            lockCoordinator.resolveNextIndex(0f, lockCoordinator.totalRawDragX)
                        } else {
                            val visible = listState.layoutInfo.visibleItemsInfo
                            val totalCount = latestApps.size + 3
                            if (visible.isNotEmpty()) {
                                val atVeryStart = listState.firstVisibleItemIndex == 0 &&
                                    listState.firstVisibleItemScrollOffset < (leftPeekPx * 0.40f)
                                val anchorItem = if (atVeryStart) {
                                    visible.first()
                                } else {
                                    visible.minByOrNull { abs(it.offset - leftPeekPx) } ?: visible.last()
                                }
                                anchorItem.index.coerceIn(0, (totalCount - 1).coerceAtLeast(0))
                            } else {
                                lockCoordinator.currentFocusedIndex
                            }
                        }
                        lockCoordinator.gestureActive = false
                        lockCoordinator.isListDragging = false
                        lockCoordinator.isExternalDragging = false
                        lockCoordinator.totalRawDragX = 0f
                        lockSelectionAtIndex(snappedIdx)
                        lockCoordinator.snapRequestTick++
                    }
                }
        }

        // Coordinator: locks selected item near the left (with 1 peek slot when index > 0), fades on menu change
        var lastMenuId by remember { mutableStateOf(activeMenuId) }
        val menuFadeAlpha = remember { Animatable(1f) }
        LaunchedEffect(
            activeMenuId,
            targetScrollIndex,
            apps.size,
            leftPeekPx,
            lockCoordinator.snapRequestTick,
            lockCoordinator.isDragging
        ) {
            val menuChanged = lastMenuId != activeMenuId
            lastMenuId = activeMenuId

            if (menuChanged) {
                pendingUserSnap = false
                lockCoordinator.gestureActive = false
                lockCoordinator.isListDragging = false
                lockCoordinator.isExternalDragging = false
                lockCoordinator.totalRawDragX = 0f
                isProgrammaticSnap = true
                try {
                    menuFadeAlpha.snapTo(0.28f)
                    val safeTarget = targetScrollIndex.coerceAtLeast(0)
                    val targetOffset = if (safeTarget > 0) -leftPeekPx else 0
                    listState.scrollToItem(index = safeTarget, scrollOffset = targetOffset)
                    menuFadeAlpha.animateTo(1f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
                } finally {
                    if (menuFadeAlpha.value < 1f) {
                        menuFadeAlpha.snapTo(1f)
                    }
                    isProgrammaticSnap = false
                }
                return@LaunchedEffect
            }

            if (targetScrollIndex < 0 || lockCoordinator.isDragging) {
                return@LaunchedEffect
            }
            pendingUserSnap = false
            val desiredOffset = if (targetScrollIndex > 0) -leftPeekPx else 0
            isProgrammaticSnap = true
            try {
                listState.animateScrollToItem(index = targetScrollIndex, scrollOffset = desiredOffset)
            } finally {
                isProgrammaticSnap = false
            }
        }

        val isStoreFocused = effectiveActionTile == ShelfActionTile.STORE
        val isAddFocused = effectiveActionTile == ShelfActionTile.ADD_APP
        val isLibFocused = effectiveActionTile == ShelfActionTile.LIBRARY

        val labelStartPx by remember(targetScrollIndex, startLockPaddingPx, labelGapPx) {
            derivedStateOf {
                val layoutInfo = listState.layoutInfo
                val focusedItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetScrollIndex }
                if (focusedItem != null) {
                    val rightInBox = (focusedItem.offset - layoutInfo.viewportStartOffset) + focusedItem.size
                    (rightInBox + labelGapPx).coerceAtLeast(startLockPaddingPx)
                } else {
                    null
                }
            }
        }

        val labelTopDp = shelfVerticalPad + unfocusedTileSize + 3.dp
        val labelHeightDp = 26.dp
        val railHeight = maxOf(
            focusedTileSize + shelfVerticalPad * 2,
            labelTopDp + labelHeightDp + 2.dp
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(railHeight)
                .graphicsLayer { alpha = menuFadeAlpha.value }
        ) {
            LazyRow(
                state = listState,
                flingBehavior = lockCoordinator.flingBehavior,
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties { canFocus = false },
                contentPadding = PaddingValues(
                    start = startLockPadding,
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
                        borderAngleState = borderAngleState,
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
                        borderAngleState = borderAngleState,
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
                        borderAngleState = borderAngleState,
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
                        borderAngleState = borderAngleState,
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

            // PS5-style selected app name tucked directly beside the enlarged icon, below smaller icons
            val currentStartPx = labelStartPx
            val minLabelWidthPx = with(density) { 60.dp.toPx() }
            if (showAppNames && !selectedLabel.isNullOrBlank() && currentStartPx != null && currentStartPx + minLabelWidthPx <= maxWidthPx - endReservePx) {
                val availableWidthDp = with(density) {
                    (maxWidthPx - currentStartPx - endReservePx).coerceAtLeast(60f).toDp()
                }
                val labelTopPx = with(density) { labelTopDp.roundToPx() }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(currentStartPx.roundToInt(), labelTopPx) }
                        .width(availableWidthDp)
                        .height(labelHeightDp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    AnimatedContent(
                        targetState = selectedLabel,
                        transitionSpec = {
                            fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(150, easing = FastOutSlowInEasing))
                        },
                        contentAlignment = Alignment.CenterStart,
                        label = "shelfSelectedLabel"
                    ) { label ->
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleAppTile(
    app: InstalledApp,
    isFocused: Boolean,
    isShelfActive: Boolean,
    focusedTileSize: Dp,
    unfocusedTileSize: Dp,
    borderAngleState: State<Float>,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onFocusedBoundsChanged: (LaunchSourceBounds?) -> Unit,
    onClick: (LaunchSourceBounds?) -> Unit,
    onLongClick: () -> Unit
) {
    val rootView = LocalView.current
    val boundsHolder = remember(app.packageName) { LaunchBoundsHolder() }
    val (interactionSource, _) = rememberConsoleFocusInteraction()
    // Instant size lock (prevents horizontal sliding of neighboring tiles) + 150ms opacity fade
    val animatedSize = if (isFocused) focusedTileSize else unfocusedTileSize
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5RingAlpha"
    )
    val highlightMix by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5HighlightMix"
    )
    val contentFade by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.78f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5ContentFade"
    )

    // Selection light sweep from top-left to bottom-right with smooth sinusoidal fade in/out
    val selectionSheen = remember { Animatable(0f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            selectionSheen.snapTo(0f)
            selectionSheen.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 860, easing = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1.0f))
            )
        } else {
            selectionSheen.snapTo(0f)
        }
    }

    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp
    val ringGap = if (isFocused) 3.dp else 0.dp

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
                        angleDeg = borderAngleState.value,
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
                val t = selectionSheen.value
                val envelope = sin(PI * t).toFloat().coerceIn(0f, 1f)
                if (isFocused && t in 0.005f..0.995f && envelope > 0.01f) {
                    val c = -0.30f + t * 1.60f
                    val bandX = size.width * 0.42f
                    val bandY = size.height * 0.42f
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.White.copy(alpha = 0.42f * envelope),
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.Transparent
                        ),
                        start = Offset(c * size.width - bandX, c * size.height - bandY),
                        end = Offset(c * size.width + bandX, c * size.height + bandY)
                    )
                    drawRect(brush = sheenBrush)
                }
            }
            .consoleTouchSheen(interactionSource)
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
    borderAngleState: State<Float>,
    onClick: (LaunchSourceBounds?) -> Unit,
    modifier: Modifier = Modifier,
    forcedAnimatedSize: Dp? = null,
    iconContent: @Composable (tint: Color, iconSize: Dp) -> Unit
) {
    val rootView = LocalView.current
    val boundsHolder = remember { LaunchBoundsHolder() }
    val (interactionSource, _) = rememberConsoleFocusInteraction()
    val ownAnimatedSize = if (isFocused) focusedTileSize else unfocusedTileSize
    val animatedSize = forcedAnimatedSize ?: ownAnimatedSize
    val ringAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && isShelfActive -> 1f
            isFocused -> 0.58f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5ActionRingAlpha"
    )
    val contentFade by animateFloatAsState(
        targetValue = if (isFocused || highlighted) 1f else 0.78f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "ps5ActionContentFade"
    )

    val selectionSheen = remember { Animatable(0f) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            selectionSheen.snapTo(0f)
            selectionSheen.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 860, easing = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1.0f))
            )
        } else {
            selectionSheen.snapTo(0f)
        }
    }

    val outerRadius = if (isFocused) 18.dp else 13.dp
    val innerRadius = if (isFocused) 15.dp else 13.dp
    val ringGap = if (isFocused) 3.dp else 0.dp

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
                        angleDeg = borderAngleState.value,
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
                val t = selectionSheen.value
                val envelope = sin(PI * t).toFloat().coerceIn(0f, 1f)
                if (isFocused && t in 0.005f..0.995f && envelope > 0.01f) {
                    val c = -0.30f + t * 1.60f
                    val bandX = size.width * 0.42f
                    val bandY = size.height * 0.42f
                    val sheenBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.White.copy(alpha = 0.38f * envelope),
                            Color.White.copy(alpha = 0.14f * envelope),
                            Color.Transparent
                        ),
                        start = Offset(c * size.width - bandX, c * size.height - bandY),
                        end = Offset(c * size.width + bandX, c * size.height + bandY)
                    )
                    drawRect(brush = sheenBrush)
                }
            }
            .consoleTouchSheen(interactionSource)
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
    private var cachedW = -1f
    private var cachedH = -1f
    private var shader: AndroidSweepGradient? = null

    fun getOrCreateShader(width: Float, height: Float): AndroidSweepGradient {
        if (shader == null || width != cachedW || height != cachedH) {
            cachedW = width
            cachedH = height
            shader = AndroidSweepGradient(
                width * 0.5f,
                height * 0.5f,
                PERIMETER_COLORS,
                PERIMETER_STOPS
            )
        }
        return shader!!
    }

    private companion object {
        val PERIMETER_COLORS = intArrayOf(
            android.graphics.Color.argb(0, 255, 255, 255),
            android.graphics.Color.argb(0, 255, 255, 255),
            android.graphics.Color.argb(24, 255, 255, 255),
            android.graphics.Color.argb(76, 255, 255, 255),
            android.graphics.Color.argb(158, 255, 255, 255),
            android.graphics.Color.argb(232, 255, 255, 255),
            android.graphics.Color.argb(255, 255, 255, 255),
            android.graphics.Color.argb(232, 255, 255, 255),
            android.graphics.Color.argb(158, 255, 255, 255),
            android.graphics.Color.argb(76, 255, 255, 255),
            android.graphics.Color.argb(24, 255, 255, 255),
            android.graphics.Color.argb(0, 255, 255, 255),
            android.graphics.Color.argb(0, 255, 255, 255)
        )
        val PERIMETER_STOPS = floatArrayOf(
            0.00f,
            0.14f,
            0.24f,
            0.31f,
            0.38f,
            0.44f,
            0.50f,
            0.56f,
            0.62f,
            0.69f,
            0.76f,
            0.86f,
            1.00f
        )
    }
}

private fun DrawScope.drawPs5PerimeterBorder(
    cornerRadiusPx: Float,
    ringAlpha: Float,
    angleDeg: Float,
    painter: Ps5BorderPainter
) {
    val breath = 0.84f + 0.16f * (0.5f - 0.5f * cos(angleDeg * (PI / 180.0)).toFloat())
    val inset = 1.2.dp.toPx()
    val baseStrokePx = 1.8.dp.toPx()
    val coreStrokePx = 2.2.dp.toPx()
    val haloStrokePx = 4.2.dp.toPx()
    val rectW = (size.width - inset * 2f).coerceAtLeast(1f)
    val rectH = (size.height - inset * 2f).coerceAtLeast(1f)
    val adjustedCorner = (cornerRadiusPx - inset * 0.5f).coerceAtLeast(1f)

    // Continuous subtle frosted outline around all 4 sides
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f * breath * ringAlpha),
        topLeft = Offset(inset, inset),
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(adjustedCorner, adjustedCorner),
        style = Stroke(width = baseStrokePx)
    )

    val sweep = painter.getOrCreateShader(size.width, size.height)
    painter.shaderMatrix.setRotate(angleDeg, size.width * 0.5f, size.height * 0.5f)
    sweep.setLocalMatrix(painter.shaderMatrix)

    painter.rectF.set(inset, inset, size.width - inset, size.height - inset)

    painter.haloPaint.shader = sweep
    painter.haloPaint.strokeWidth = haloStrokePx
    painter.haloPaint.alpha = (78f * breath * ringAlpha).toInt().coerceIn(0, 255)

    painter.corePaint.shader = sweep
    painter.corePaint.strokeWidth = coreStrokePx
    painter.corePaint.alpha = (250f * breath * ringAlpha).toInt().coerceIn(0, 255)

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        native.drawRoundRect(painter.rectF, adjustedCorner, adjustedCorner, painter.haloPaint)
        native.drawRoundRect(painter.rectF, adjustedCorner, adjustedCorner, painter.corePaint)
    }
}
