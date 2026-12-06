package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSoftGold
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlin.math.roundToInt

@Composable
fun ConsoleHeroStage(
    activeMenuTitle: String,
    focusedApp: InstalledApp?,
    totalAppsCount: Int,
    telemetry: SystemTelemetry,
    isCompactHeight: Boolean,
    heroFocusRequester: FocusRequester,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (InstalledApp, LaunchSourceBounds?) -> Unit,
    onOpenOptions: (InstalledApp) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .padding(horizontal = 24.dp)
    ) {
        val isWide = maxWidth >= 560.dp

        if (focusedApp == null) {
            EmptyHeroCard(
                activeMenuTitle = activeMenuTitle,
                isCompactHeight = isCompactHeight,
                telemetry = telemetry,
                heroFocusRequester = heroFocusRequester,
                onOpenAddToHome = onOpenAddToHome,
                onOpenLibrary = onOpenLibrary,
                onSetDefaultLauncher = onSetDefaultLauncher
            )
        } else {
            AnimatedContent(
                targetState = focusedApp,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 280, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(durationMillis = 180, easing = FastOutSlowInEasing))
                },
                label = "heroContentTransition"
            ) { app ->
                if (isWide) {
                    // Authentic PS5 landscape layout: Title + borderless frosted Play pill bottom-left, Showcase card bottom-right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        HeroPrimaryPanel(
                            app = app,
                            isCompactHeight = isCompactHeight,
                            showInlineIcon = false,
                            heroFocusRequester = heroFocusRequester,
                            telemetry = telemetry,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { bounds -> onLaunchApp(app, bounds) },
                            onOpenOptions = { onOpenOptions(app) },
                            onSetDefaultLauncher = onSetDefaultLauncher,
                            modifier = Modifier.weight(1.15f)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        HeroShowcaseTile(
                            app = app,
                            activeMenuTitle = activeMenuTitle,
                            totalAppsCount = totalAppsCount,
                            isCompactHeight = isCompactHeight,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { bounds -> onLaunchApp(app, bounds) }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroPrimaryPanel(
                            app = app,
                            isCompactHeight = isCompactHeight,
                            showInlineIcon = true,
                            heroFocusRequester = heroFocusRequester,
                            telemetry = telemetry,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            onLaunchApp = { bounds -> onLaunchApp(app, bounds) },
                            onOpenOptions = { onOpenOptions(app) },
                            onSetDefaultLauncher = onSetDefaultLauncher
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPrimaryPanel(
    app: InstalledApp,
    isCompactHeight: Boolean,
    showInlineIcon: Boolean,
    heroFocusRequester: FocusRequester,
    telemetry: SystemTelemetry,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (LaunchSourceBounds?) -> Unit,
    onOpenOptions: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeSize = if (isCompactHeight) 54.dp else 64.dp
    val categoryName = when (app.category) {
        AppCategory.GAME -> stringResource(R.string.category_game)
        AppCategory.MEDIA -> stringResource(R.string.category_media)
        AppCategory.UTILITY -> stringResource(R.string.category_utility)
    }
    val subtitleText = if (app.isPinned) "$categoryName • Disematkan di beranda" else "$categoryName • Siap dijalankan"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showInlineIcon) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color(0xBA111216)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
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

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(category = app.category)
                    if (app.isPinned) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = ConsoleIceCyan,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = stringResource(R.string.pinned_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ConsoleIceCyan
                            )
                        }
                    }
                }

                Text(
                    text = app.label,
                    style = if (isCompactHeight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                    color = ConsoleTextPrimary,
                    maxLines = if (isCompactHeight) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ConsoleTextSecondary.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Authentic PS5 borderless frosted-glass Play pill + Circle Options button (no side lines)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val (playFocusSource, playFocused) = rememberConsoleFocusInteraction()
            val rootView = LocalView.current
            val playBoundsHolder = remember(app.packageName) { LaunchBoundsHolder() }
            Box(
                modifier = Modifier
                    .widthIn(min = if (isCompactHeight) 136.dp else 156.dp)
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
                        else Color.White.copy(alpha = 0.16f)
                    )
                    .focusRequester(heroFocusRequester)
                    .clickable(
                        interactionSource = playFocusSource,
                        indication = LocalIndication.current,
                        onClick = { onLaunchApp(playBoundsHolder.bounds) }
                    )
                    .padding(horizontal = 24.dp)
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
                    maxLines = 1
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
                        else Color.White.copy(alpha = 0.14f)
                    )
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
        }

        if (!telemetry.isDefaultLauncher && !isCompactHeight) {
            DefaultLauncherBanner(onClick = onSetDefaultLauncher)
        }
    }
}

/** Right-side PS5 Showcase Card (clean borderless frosted dark-glass card matching PS5 screenshot). */
@Composable
private fun HeroShowcaseTile(
    app: InstalledApp,
    activeMenuTitle: String,
    totalAppsCount: Int,
    isCompactHeight: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (LaunchSourceBounds?) -> Unit
) {
    val cardWidth = if (isCompactHeight) 186.dp else 216.dp
    val artworkHeight = if (isCompactHeight) 82.dp else 102.dp
    val iconSize = if (isCompactHeight) 54.dp else 64.dp
    val rootView = LocalView.current
    val tileBoundsHolder = remember(app.packageName) { LaunchBoundsHolder() }

    Column(
        modifier = Modifier
            .widthIn(max = cardWidth)
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                tileBoundsHolder.bounds = LaunchSourceBounds(
                    sourceView = rootView,
                    startX = rect.left.roundToInt(),
                    startY = rect.top.roundToInt(),
                    width = rect.width.roundToInt().coerceAtLeast(1),
                    height = rect.height.roundToInt().coerceAtLeast(1)
                )
            }
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xAD0D0E11))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .clickable(onClick = { onLaunchApp(tileBoundsHolder.bounds) })
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(artworkHeight)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color(0xBA111216)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                contentDescription = app.label,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                iconSize = iconSize
            )
            Text(
                text = activeMenuTitle,
                style = MaterialTheme.typography.labelSmall,
                color = ConsoleTextPrimary,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ConsoleObsidian.copy(alpha = 0.66f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xC8090A0D))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.labelSmall,
                    color = ConsoleTextSecondary
                )
                Text(
                    text = when (app.category) {
                        AppCategory.GAME -> "Game"
                        AppCategory.MEDIA -> "Media"
                        AppCategory.UTILITY -> "Utilitas"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ConsoleTextPrimary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Terpasang",
                    style = MaterialTheme.typography.labelSmall,
                    color = ConsoleTextSecondary
                )
                Text(
                    text = "$totalAppsCount Apl",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ConsoleTextPrimary
                )
            }
        }
    }
}

@Composable
private fun CategoryBadge(category: AppCategory) {
    val (labelRes, icon, tint) = when (category) {
        AppCategory.GAME -> Triple(R.string.category_game, Icons.Rounded.SportsEsports, ConsoleSoftGold)
        AppCategory.MEDIA -> Triple(R.string.category_media, Icons.Rounded.Theaters, ConsoleIceCyan)
        AppCategory.UTILITY -> Triple(R.string.category_utility, Icons.Rounded.Widgets, ConsoleTextSecondary)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint
        )
    }
}

@Composable
private fun DefaultLauncherBanner(
    onClick: () -> Unit
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isFocused) Color.White.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.10f)
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.24f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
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
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun EmptyHeroCard(
    activeMenuTitle: String,
    isCompactHeight: Boolean,
    telemetry: SystemTelemetry,
    heroFocusRequester: FocusRequester,
    onOpenAddToHome: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSetDefaultLauncher: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ConsoleObsidian.copy(alpha = 0.72f))
            .padding(if (isCompactHeight) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        Text(
            text = "Halaman $activeMenuTitle Kosong",
            style = if (isCompactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = ConsoleTextPrimary
        )
        Text(
            text = stringResource(R.string.empty_home_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = ConsoleTextSecondary,
            maxLines = if (isCompactHeight) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onOpenAddToHome,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = ConsoleObsidian
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(38.dp)
                    .focusRequester(heroFocusRequester)
                    .testTag("empty_home_add_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.add_app_to_home),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = onOpenLibrary,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("empty_home_library_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = ConsoleTextPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.action_library),
                    style = MaterialTheme.typography.labelMedium,
                    color = ConsoleTextPrimary
                )
            }
        }
        if (!telemetry.isDefaultLauncher && !isCompactHeight) {
            DefaultLauncherBanner(onClick = onSetDefaultLauncher)
        }
        Text(
            text = stringResource(R.string.hold_for_settings_hint),
            style = MaterialTheme.typography.labelSmall,
            color = ConsoleTextSecondary.copy(alpha = 0.72f)
        )
    }
}
