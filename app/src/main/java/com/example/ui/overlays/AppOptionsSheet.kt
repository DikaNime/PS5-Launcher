package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.components.AppIconImage
import com.example.ui.components.consoleTouchSheen
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlin.math.roundToInt

/**
 * Simple, modern PS5 monochrome translucent long-press menu with seamless expand-to-fullscreen toggle.
 */
@Composable
fun AppOptionsSheet(
    app: InstalledApp,
    activeMenuTitle: String,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap? = { null },
    onLaunchApp: (LaunchSourceBounds?) -> Unit,
    onToggleInMenu: () -> Unit,
    onTogglePin: () -> Unit,
    onSetCategory: (AppCategory) -> Unit,
    onToggleHide: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    var isFullScreenMenu by rememberSaveable(app.packageName) { mutableStateOf(false) }
    var selectedCategory by remember(app.packageName, app.category) { mutableStateOf(app.category) }

    BackHandler {
        if (isFullScreenMenu) {
            isFullScreenMenu = false
        } else {
            onDismiss()
        }
    }

    val panelCorner = if (isFullScreenMenu) 0.dp else 24.dp
    val outerPadding = if (isFullScreenMenu) 0.dp else 20.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8050507))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!isFullScreenMenu) onDismiss() }
            ),
        contentAlignment = Alignment.Center
    ) {
        val containerShape = RoundedCornerShape(panelCorner)
        val panelModifier = if (isFullScreenMenu) {
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xEB0A0B0E),
                            Color(0xF6050507)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        } else {
            Modifier
                .padding(outerPadding)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(containerShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xDF16171C),
                            Color(0xE80B0C0F)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.20f), containerShape)
        }

        Box(
            modifier = panelModifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("app_options_menu"),
            contentAlignment = if (isFullScreenMenu) Alignment.Center else Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .then(if (isFullScreenMenu) Modifier.widthIn(max = 520.dp) else Modifier)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isFullScreenMenu) 24.dp else 18.dp, vertical = if (isFullScreenMenu) 20.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isFullScreenMenu) 14.dp else 10.dp)
            ) {
                // Header: Icon + Name + Expand Fullscreen + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isFullScreenMenu) 58.dp else 46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            contentDescription = app.label,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            iconSize = if (isFullScreenMenu) 42.dp else 34.dp
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = app.label,
                            style = (if (isFullScreenMenu) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge)
                                .copy(fontWeight = FontWeight.Bold),
                            color = ConsoleTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val categoryLabel = when (selectedCategory) {
                            AppCategory.GAME -> stringResource(R.string.category_game)
                            AppCategory.MEDIA -> stringResource(R.string.category_media)
                            AppCategory.UTILITY -> stringResource(R.string.category_utility)
                        }
                        val statusText = if (app.isPinned) {
                            "$categoryLabel • ${stringResource(R.string.pinned_badge)}"
                        } else {
                            categoryLabel
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = ConsoleTextSecondary,
                            maxLines = 1
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MenuHeaderCircleButton(
                            icon = if (isFullScreenMenu) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = stringResource(
                                if (isFullScreenMenu) R.string.menu_fullscreen_collapse else R.string.menu_fullscreen_expand
                            ),
                            highlighted = isFullScreenMenu,
                            onClick = { isFullScreenMenu = !isFullScreenMenu },
                            modifier = Modifier.testTag("app_menu_fullscreen_toggle")
                        )

                        MenuHeaderCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            highlighted = false,
                            onClick = onDismiss,
                            modifier = Modifier.testTag("app_menu_close_button")
                        )
                    }
                }

                // Primary launch pill
                val rootView = LocalView.current
                val launchBoundsHolder = remember(app.packageName) { LaunchBoundsHolder() }
                val (launchSource, _) = rememberConsoleFocusInteraction()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .onGloballyPositioned { coords ->
                            val rect = coords.boundsInRoot()
                            launchBoundsHolder.bounds = LaunchSourceBounds(
                                sourceView = rootView,
                                startX = rect.left.roundToInt(),
                                startY = rect.top.roundToInt(),
                                width = rect.width.roundToInt().coerceAtLeast(1),
                                height = rect.height.roundToInt().coerceAtLeast(1)
                            )
                        }
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .consoleTouchSheen(launchSource)
                        .clickable(
                            interactionSource = launchSource,
                            indication = LocalIndication.current
                        ) {
                            onLaunchApp(launchBoundsHolder.bounds)
                            onDismiss()
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("app_menu_launch_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = ConsoleObsidian,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (selectedCategory == AppCategory.GAME) {
                            stringResource(R.string.action_launch_game)
                        } else {
                            stringResource(R.string.action_launch_app)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ConsoleObsidian
                    )
                }

                // Quick 2-column Shelf Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        SimpleOptionTile(
                            icon = if (app.isInActiveMenu) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.AddCircleOutline,
                            label = if (app.isInActiveMenu) "Hapus dari $activeMenuTitle" else "Ke $activeMenuTitle",
                            onClick = {
                                onToggleInMenu()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_menu_toggle_shelf")
                        )

                        SimpleOptionTile(
                            icon = Icons.Rounded.PushPin,
                            label = stringResource(if (app.isPinned) R.string.unpin_short else R.string.pin_short),
                            active = app.isPinned,
                            onClick = {
                                onTogglePin()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_menu_toggle_pin")
                        )
                    }

                    // Single Compact 3-Segment Category Picker
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.category_label),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ConsoleTextSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val categories = listOf(
                                Triple(AppCategory.GAME, stringResource(R.string.category_game), Icons.Rounded.SportsEsports),
                                Triple(AppCategory.MEDIA, stringResource(R.string.category_media), Icons.Rounded.Theaters),
                                Triple(AppCategory.UTILITY, stringResource(R.string.category_utility), Icons.Rounded.Apps)
                            )
                            categories.forEach { (category, label, icon) ->
                                val isSelected = selectedCategory == category
                                val bg by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "catSegBg"
                                )
                                val (catSource, _) = rememberConsoleFocusInteraction()
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .consoleTouchSheen(catSource)
                                        .clickable(
                                            interactionSource = catSource,
                                            indication = LocalIndication.current
                                        ) {
                                            selectedCategory = category
                                            onSetCategory(category)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                        .testTag("app_menu_cat_${category.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) ConsoleObsidian else ConsoleTextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) ConsoleObsidian else ConsoleTextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Bottom 2-column Utility Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SimpleOptionTile(
                            icon = if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            label = stringResource(if (app.isHidden) R.string.unhide_short else R.string.hide_short),
                            onClick = {
                                onToggleHide()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_menu_toggle_hide")
                        )

                        SimpleOptionTile(
                            icon = Icons.Rounded.Info,
                            label = stringResource(R.string.app_info),
                            onClick = {
                                onOpenAppInfo()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("app_menu_info")
                        )
                    }
            }
        }
    }
}

@Composable
private fun MenuHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (circleSource, _) = rememberConsoleFocusInteraction()
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (highlighted) Color.White else Color.White.copy(alpha = 0.10f)
            )
            .border(
                width = 1.dp,
                color = if (highlighted) Color.White else Color.White.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .consoleTouchSheen(circleSource)
            .clickable(
                interactionSource = circleSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (highlighted) ConsoleObsidian else ConsoleTextPrimary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SimpleOptionTile(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isFocused -> Color.White.copy(alpha = 0.24f)
                    active -> Color.White.copy(alpha = 0.14f)
                    else -> Color.White.copy(alpha = 0.07f)
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    isFocused -> Color.White
                    active -> Color.White.copy(alpha = 0.36f)
                    else -> Color.White.copy(alpha = 0.13f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .consoleTouchSheen(focusSource)
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ConsoleTextPrimary,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = ConsoleTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
