package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Battery2Bar
import androidx.compose.material.icons.rounded.Battery4Bar
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConsoleMenu
import com.example.model.SystemTelemetry
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

@Composable
fun ConsoleTopBar(
    menus: List<ConsoleMenu>,
    activeMenu: ConsoleMenu,
    telemetry: SystemTelemetry,
    isCompactHeight: Boolean,
    settingsFocusRequester: FocusRequester,
    onSelectMenu: (String) -> Unit,
    onLongPressCustomMenu: (ConsoleMenu) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .displayCutoutPadding()
            .statusBarsPadding()
    ) {
        val isNarrow = maxWidth < 520.dp
        val edgePadding = if (isNarrow) 16.dp else 24.dp
        val tabGap = if (isNarrow) 16.dp else 24.dp

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = edgePadding,
                    vertical = if (isCompactHeight) 2.dp else 4.dp
                )
                .height(if (isCompactHeight) 48.dp else 52.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Clean borderless PS5 tabs with smooth left/right edge fade when scrolled or clipped
            val tabsScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val w = size.width
                        if (w > 8f && tabsScrollState.maxValue > 0) {
                            val leftFadeFactor = (tabsScrollState.value / 28f).coerceIn(0f, 1f)
                            val rightFadeFactor = ((tabsScrollState.maxValue - tabsScrollState.value) / 28f).coerceIn(0f, 1f)
                            if (leftFadeFactor > 0.01f || rightFadeFactor > 0.01f) {
                                val leftStop = (20.dp.toPx() / w).coerceIn(0.01f, 0.25f)
                                val rightStop = (1f - (24.dp.toPx() / w)).coerceIn(0.75f, 0.99f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0.0f to Color.Black.copy(alpha = 1f - leftFadeFactor),
                                        leftStop to Color.Black,
                                        rightStop to Color.Black,
                                        1.0f to Color.Black.copy(alpha = 1f - rightFadeFactor)
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                    }
                    .horizontalScroll(tabsScrollState)
                    .focusProperties { canFocus = false },
                horizontalArrangement = Arrangement.spacedBy(tabGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                menus.forEach { menu ->
                    ConsoleMenuTabItem(
                        label = menu.title,
                        selected = menu.id == activeMenu.id,
                        isNarrow = isNarrow,
                        onClick = { onSelectMenu(menu.id) },
                        onLongClick = if (!menu.isDefaultHome) {
                            { onLongPressCustomMenu(menu) }
                        } else null,
                        modifier = Modifier.testTag("menu_tab_${menu.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.width(if (isNarrow) 6.dp else 12.dp))

            // Right: Search, Settings, and Battery grouped tightly together, followed by Clock
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 0.dp else 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (searchFocusSource, searchFocused) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (isNarrow) 34.dp else 36.dp)
                            .clip(CircleShape)
                            .background(if (searchFocused) Color.White else Color.Transparent)
                            .then(
                                if (searchFocused) Modifier.border(1.5.dp, ConsoleIceCyan, CircleShape)
                                else Modifier
                            )
                            .consoleTouchSheen(searchFocusSource)
                            .focusProperties { canFocus = false }
                            .clickable(
                                interactionSource = searchFocusSource,
                                indication = LocalIndication.current,
                                onClick = onOpenSearch
                            )
                            .testTag("top_search_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = if (searchFocused) Color.Black else ConsoleTextPrimary.copy(alpha = 0.92f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val (gearFocusSource, gearFocused) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(if (isNarrow) 34.dp else 36.dp)
                            .clip(CircleShape)
                            .background(if (gearFocused) Color.White else Color.Transparent)
                            .then(
                                if (gearFocused) Modifier.border(1.5.dp, ConsoleIceCyan, CircleShape)
                                else Modifier
                            )
                            .consoleTouchSheen(gearFocusSource)
                            .focusRequester(settingsFocusRequester)
                            .clickable(
                                interactionSource = gearFocusSource,
                                indication = LocalIndication.current,
                                onClick = onOpenSettings
                            )
                            .testTag("top_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = if (gearFocused) Color.Black else ConsoleTextPrimary.copy(alpha = 0.92f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val batteryIcon = when {
                        telemetry.isCharging -> Icons.Rounded.BatteryChargingFull
                        telemetry.batteryPercent <= 15 -> Icons.Rounded.BatteryAlert
                        telemetry.batteryPercent <= 35 -> Icons.Rounded.Battery2Bar
                        telemetry.batteryPercent <= 60 -> Icons.Rounded.Battery4Bar
                        telemetry.batteryPercent <= 85 -> Icons.Rounded.Battery5Bar
                        else -> Icons.Rounded.BatteryFull
                    }
                    val batteryTint = when {
                        telemetry.isCharging -> ConsoleIceCyan
                        telemetry.batteryPercent <= 15 -> ConsoleError
                        else -> ConsoleTextPrimary.copy(alpha = 0.92f)
                    }
                    Row(
                        modifier = Modifier
                            .padding(start = if (isNarrow) 2.dp else 4.dp)
                            .semantics(mergeDescendants = true) {}
                            .testTag("top_battery_status"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = batteryIcon,
                            contentDescription = "${stringResource(R.string.cd_battery)} ${telemetry.batteryPercent}%",
                            tint = batteryTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = batteryTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Text(
                    text = telemetry.currentTimeText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                    color = ConsoleTextPrimary.copy(alpha = 0.94f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConsoleMenuTabItem(
    label: String,
    selected: Boolean,
    isNarrow: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) ConsoleTextPrimary else ConsoleTextSecondary.copy(alpha = 0.56f),
        animationSpec = tween(durationMillis = 160),
        label = "tabColor"
    )

    val (tabInteractionSource, _) = rememberConsoleFocusInteraction()
    // Clean PS5 tab text without underline or border box; switched via L1/R1 on controller
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .widthIn(max = 136.dp)
            .clip(CircleShape)
            .consoleTouchSheen(tabInteractionSource)
            .focusProperties { canFocus = false }
            .combinedClickable(
                interactionSource = tabInteractionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = if (isNarrow) 2.dp else 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = (if (isNarrow) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
