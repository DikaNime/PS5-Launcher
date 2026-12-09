package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppCategory
import com.example.model.InstalledApp
import com.example.model.LaunchBoundsHolder
import com.example.model.LaunchSourceBounds
import com.example.model.SystemTelemetry
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleTextPrimary
import kotlin.math.roundToInt

private data class HeroTargetState(
    val orderKey: Int,
    val app: InstalledApp?,
    val tile: ShelfActionTile?
)

private val HeroGlideEasing = CubicBezierEasing(0.24f, 0.06f, 0.18f, 1.0f)

@Composable
fun ConsoleHeroStage(
    focusedApp: InstalledApp?,
    focusedActionTile: ShelfActionTile?,
    focusedOrderKey: Int = 0,
    totalShelfAppsCount: Int,
    telemetry: SystemTelemetry,
    isCompactHeight: Boolean,
    heroFocusRequester: FocusRequester,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp, LaunchSourceBounds?) -> Unit,
    onOpenOptions: (InstalledApp) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenPlayStore: (LaunchSourceBounds?) -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        val isWide = maxWidth >= 560.dp
        val heroStageHeight = when {
            isWide && isCompactHeight -> 86.dp
            isWide -> 144.dp
            isCompactHeight -> if (!telemetry.isDefaultLauncher) 138.dp else 102.dp
            else -> if (!telemetry.isDefaultLauncher) 156.dp else 136.dp
        }

        val heroTarget = when {
            focusedActionTile != null -> HeroTargetState(
                orderKey = focusedOrderKey,
                app = null,
                tile = focusedActionTile
            )
            focusedApp != null -> HeroTargetState(
                orderKey = focusedOrderKey,
                app = focusedApp,
                tile = null
            )
            else -> HeroTargetState(
                orderKey = focusedOrderKey,
                app = null,
                tile = ShelfActionTile.ADD_APP
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroStageHeight),
            contentAlignment = Alignment.TopStart
        ) {
            AnimatedContent(
                targetState = heroTarget,
                contentKey = { it.app?.packageName ?: "tile_${it.tile?.name}" },
                transitionSpec = {
                    val forward = targetState.orderKey >= initialState.orderKey
                    val shiftDivisor = 10
                    ((slideInHorizontally(
                        animationSpec = tween(durationMillis = 260, easing = HeroGlideEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / shiftDivisor else -fullWidth / shiftDivisor }
                    ) + fadeIn(tween(durationMillis = 220, easing = HeroGlideEasing))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 200, easing = HeroGlideEasing),
                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / shiftDivisor else fullWidth / shiftDivisor }
                        ) + fadeOut(tween(durationMillis = 160, easing = HeroGlideEasing))))
                        .using(SizeTransform(clip = false))
                },
                label = "heroContentTransition"
            ) { target ->
                val targetTile = target.tile
                val targetApp = target.app
                if (targetTile != null) {
                    val showDefaultLauncher = !telemetry.isDefaultLauncher
                    HeroActionTilePanel(
                        tile = targetTile,
                        showDefaultLauncherHint = showDefaultLauncher,
                        isCompactHeight = isCompactHeight,
                        heroFocusRequester = heroFocusRequester,
                        onActionClick = { bounds ->
                            when (targetTile) {
                                ShelfActionTile.STORE -> onOpenPlayStore(bounds)
                                ShelfActionTile.ADD_APP -> onOpenAddToHome()
                                ShelfActionTile.LIBRARY -> onOpenLibrary()
                            }
                        },
                        onSetDefaultLauncher = onSetDefaultLauncher
                    )
                } else if (targetApp != null) {
                    HeroPrimaryPanel(
                        app = targetApp,
                        showDefaultLauncherHint = !telemetry.isDefaultLauncher,
                        isCompactHeight = isCompactHeight,
                        showInlineIcon = !isWide,
                        heroFocusRequester = heroFocusRequester,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onLaunchApp = { bounds -> onLaunchApp(targetApp, bounds) },
                        onOpenOptions = { onOpenOptions(targetApp) },
                        onSetDefaultLauncher = onSetDefaultLauncher
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroActionTilePanel(
    tile: ShelfActionTile,
    showDefaultLauncherHint: Boolean,
    isCompactHeight: Boolean,
    heroFocusRequester: FocusRequester,
    onActionClick: (LaunchSourceBounds?) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleText = when (tile) {
        ShelfActionTile.STORE -> stringResource(R.string.action_store)
        ShelfActionTile.ADD_APP -> stringResource(R.string.add_app_to_home)
        ShelfActionTile.LIBRARY -> stringResource(R.string.action_library)
    }
    val buttonText = stringResource(R.string.action_launch_app_short)
    val testTagName = when (tile) {
        ShelfActionTile.STORE -> "hero_store_button"
        ShelfActionTile.ADD_APP -> "empty_home_add_button"
        ShelfActionTile.LIBRARY -> "empty_home_library_button"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
    ) {
        Text(
            text = titleText,
            style = (if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayLarge)
                .copy(fontWeight = FontWeight.Bold),
            color = ConsoleTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val (btnFocusSource, btnFocused) = rememberConsoleFocusInteraction()
        val rootView = LocalView.current
        val actionBoundsHolder = remember(tile) { LaunchBoundsHolder() }
        val actionButton: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .widthIn(min = if (isCompactHeight) 148.dp else 188.dp)
                    .height(if (isCompactHeight) 38.dp else 42.dp)
                    .onGloballyPositioned { coords ->
                        val rect = coords.boundsInRoot()
                        actionBoundsHolder.bounds = LaunchSourceBounds(
                            sourceView = rootView,
                            startX = rect.left.roundToInt(),
                            startY = rect.top.roundToInt(),
                            width = rect.width.roundToInt().coerceAtLeast(1),
                            height = rect.height.roundToInt().coerceAtLeast(1)
                        )
                    }
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (btnFocused) Color.White
                        else Color.White.copy(alpha = 0.22f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (btnFocused) Color.White else Color.White.copy(alpha = 0.26f),
                        shape = RoundedCornerShape(50)
                    )
                    .consoleTouchSheen(btnFocusSource)
                    .focusRequester(heroFocusRequester)
                    .clickable(
                        interactionSource = btnFocusSource,
                        indication = LocalIndication.current,
                        onClick = { onActionClick(actionBoundsHolder.bounds) }
                    )
                    .padding(horizontal = if (isCompactHeight) 18.dp else 24.dp)
                    .testTag(testTagName),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (btnFocused) ConsoleObsidian else ConsoleTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showDefaultLauncherHint && isCompactHeight) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actionButton()
                DefaultLauncherBanner(
                    isCompactHeight = true,
                    onClick = onSetDefaultLauncher
                )
            }
        } else {
            actionButton()
            if (showDefaultLauncherHint) {
                DefaultLauncherBanner(
                    isCompactHeight = false,
                    onClick = onSetDefaultLauncher
                )
            }
        }
    }
}

@Composable
private fun HeroPrimaryPanel(
    app: InstalledApp,
    showDefaultLauncherHint: Boolean,
    isCompactHeight: Boolean,
    showInlineIcon: Boolean,
    heroFocusRequester: FocusRequester,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (LaunchSourceBounds?) -> Unit,
    onOpenOptions: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeSize = if (isCompactHeight) 48.dp else 56.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showInlineIcon) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color(0xBA111216)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconImage(
                        packageName = app.packageName,
                        contentDescription = app.label,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        iconSize = badgeSize * 0.74f
                    )
                }
            }

            Text(
                text = app.label,
                style = (if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayLarge)
                    .copy(fontWeight = FontWeight.Bold),
                color = ConsoleTextPrimary,
                maxLines = if (isCompactHeight || showDefaultLauncherHint) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        val actionButtonsRow: @Composable () -> Unit = {
            // Authentic PS5 translucent frosted-glass Play pill + Circle Options button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val (playFocusSource, playFocused) = rememberConsoleFocusInteraction()
                val rootView = LocalView.current
                val playBoundsHolder = remember(app.packageName) { LaunchBoundsHolder() }
                Box(
                    modifier = Modifier
                        .widthIn(min = if (isCompactHeight) 132.dp else 164.dp)
                        .height(if (isCompactHeight) 38.dp else 42.dp)
                        .onGloballyPositioned { coords ->
                            val rect = coords.boundsInRoot()
                            playBoundsHolder.bounds = LaunchSourceBounds(
                                sourceView = rootView,
                                startX = rect.left.roundToInt(),
                                startY = rect.top.roundToInt(),
                                width = rect.width.roundToInt().coerceAtLeast(1),
                                height = rect.height.roundToInt().coerceAtLeast(1)
                            )
                        }
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (playFocused) Color.White
                            else Color.White.copy(alpha = 0.22f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (playFocused) Color.White else Color.White.copy(alpha = 0.26f),
                            shape = RoundedCornerShape(50)
                        )
                        .consoleTouchSheen(playFocusSource)
                        .focusRequester(heroFocusRequester)
                        .clickable(
                            interactionSource = playFocusSource,
                            indication = LocalIndication.current,
                            onClick = { onLaunchApp(playBoundsHolder.bounds) }
                        )
                        .padding(horizontal = 22.dp)
                        .testTag("hero_launch_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (app.category == AppCategory.GAME) {
                            stringResource(R.string.action_launch_game)
                        } else {
                            stringResource(R.string.action_launch_app_short)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (playFocused) ConsoleObsidian else ConsoleTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val (optFocusSource, optFocused) = rememberConsoleFocusInteraction()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(if (isCompactHeight) 38.dp else 42.dp)
                        .clip(CircleShape)
                        .background(
                            if (optFocused) Color.White
                            else Color.White.copy(alpha = 0.16f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (optFocused) Color.White else Color.White.copy(alpha = 0.22f),
                            shape = CircleShape
                        )
                        .consoleTouchSheen(optFocusSource)
                        .clickable(
                            interactionSource = optFocusSource,
                            indication = LocalIndication.current,
                            onClick = onOpenOptions
                        )
                        .testTag("hero_options_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_app_options),
                        tint = if (optFocused) ConsoleObsidian else ConsoleTextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (showDefaultLauncherHint && isCompactHeight) {
                    DefaultLauncherBanner(
                        isCompactHeight = true,
                        onClick = onSetDefaultLauncher
                    )
                }
            }
        }

        actionButtonsRow()
        if (showDefaultLauncherHint && !isCompactHeight) {
            DefaultLauncherBanner(
                isCompactHeight = false,
                onClick = onSetDefaultLauncher
            )
        }
    }
}

@Composable
private fun DefaultLauncherBanner(
    isCompactHeight: Boolean = false,
    onClick: () -> Unit
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = Modifier
            .widthIn(max = if (isCompactHeight) 230.dp else 360.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(
                if (isFocused) Color.White.copy(alpha = 0.24f)
                else Color.White.copy(alpha = 0.12f)
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.24f),
                shape = RoundedCornerShape(50)
            )
            .consoleTouchSheen(focusSource)
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = if (isCompactHeight) 7.dp else 8.dp)
            .testTag("default_launcher_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = null,
            tint = ConsoleIceCyan,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(R.string.action_set_default_launcher),
            style = MaterialTheme.typography.labelMedium,
            color = ConsoleTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
