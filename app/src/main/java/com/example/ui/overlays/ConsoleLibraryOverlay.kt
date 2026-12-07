package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledApp
import com.example.model.LaunchBoundsHolder
import com.example.model.LaunchSourceBounds
import com.example.ui.components.AppIconImage
import com.example.ui.components.consoleTouchSheen
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlin.math.roundToInt

@Composable
fun ConsoleLibraryOverlay(
    allApps: List<InstalledApp>,
    excludedPackages: Set<String> = emptySet(),
    searchQuery: String,
    startWithSearch: Boolean = false,
    getCachedIcon: (String) -> ImageBitmap? = { null },
    loadIcon: suspend (String) -> ImageBitmap?,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp, LaunchSourceBounds?) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onUnhideApp: (InstalledApp) -> Unit,
    onClose: () -> Unit
) {
    var searchExpanded by rememberSaveable(startWithSearch) {
        mutableStateOf(searchQuery.isNotEmpty() || startWithSearch)
    }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(startWithSearch) {
        if (startWithSearch) {
            searchExpanded = true
        }
    }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(onBack = {
        if (searchExpanded) {
            onSearchQueryChange("")
            searchExpanded = false
        } else {
            onClose()
        }
    })

    val groupedApps = remember(allApps, excludedPackages, searchQuery) {
        val q = searchQuery.trim()
        allApps
            .filter { app ->
                !app.isHidden &&
                    app.packageName !in excludedPackages &&
                    (q.isEmpty() || app.label.contains(q, ignoreCase = true))
            }
            .sortedBy { it.label.lowercase() }
            .groupBy { app ->
                val first = app.label.trim().firstOrNull()?.uppercaseChar()
                if (first != null && first in 'A'..'Z') first.toString() else "#"
            }
            .entries
            .sortedWith(compareBy<Map.Entry<String, List<InstalledApp>>> { it.key == "#" }.thenBy { it.key })
    }
    val totalFilteredCount = remember(groupedApps) { groupedApps.sumOf { it.value.size } }

    // Floating Window Scrim
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.Center
    ) {
        // Floating Frosted Window
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF2151820),
                            Color(0xF60B0C10)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Window Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.action_library),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ConsoleTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$totalFilteredCount ${stringResource(R.string.library_count_suffix)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ConsoleTextSecondary,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (searchToggleSource, _) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (searchExpanded) Color.White.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.10f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (searchExpanded) Color.White else Color.White.copy(alpha = 0.18f),
                                shape = CircleShape
                            )
                            .consoleTouchSheen(searchToggleSource)
                            .clickable(
                                interactionSource = searchToggleSource,
                                indication = LocalIndication.current
                            ) {
                                if (searchExpanded) {
                                    onSearchQueryChange("")
                                    searchExpanded = false
                                } else {
                                    searchExpanded = true
                                }
                            }
                            .testTag("library_search_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = ConsoleTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    val (closeSource, _) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .consoleTouchSheen(closeSource)
                            .clickable(
                                interactionSource = closeSource,
                                indication = LocalIndication.current,
                                onClick = onClose
                            )
                            .testTag("library_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = ConsoleTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = searchExpanded,
                enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(220, easing = FastOutSlowInEasing))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ConsoleTextSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ConsoleIceCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchQuery.isNotEmpty()) {
                                onSearchQueryChange("")
                            } else {
                                searchExpanded = false
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = ConsoleTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ConsoleIceCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                        focusedTextColor = ConsoleTextPrimary,
                        unfocusedTextColor = ConsoleTextPrimary,
                        focusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.88f),
                        unfocusedContainerColor = ConsoleSurfaceElevated.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .focusRequester(searchFocusRequester)
                        .testTag("library_search_input")
                )
            }

            if (groupedApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (searchQuery.isNotBlank()) Icons.Rounded.Search else Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = ConsoleIceCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                stringResource(R.string.empty_search)
                            } else {
                                stringResource(R.string.empty_library_remaining)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = ConsoleTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    groupedApps.forEach { (letter, appsInGroup) ->
                        item(key = "header_$letter", contentType = "alpha_header") {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ConsoleIceCyan,
                                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(
                            items = appsInGroup,
                            key = { it.packageName },
                            contentType = { "library_app_row" }
                        ) { app ->
                            LibraryAppListItem(
                                app = app,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                onClick = { bounds ->
                                    if (app.isHidden) onUnhideApp(app) else onLaunchApp(app, bounds)
                                },
                                onLongClick = { onLongPressApp(app) }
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
private fun LibraryAppListItem(
    app: InstalledApp,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: (LaunchSourceBounds?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    val rootView = LocalView.current
    val boundsHolder = remember(app.packageName) { LaunchBoundsHolder() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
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
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isFocused) Color.White.copy(alpha = 0.18f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp)
            )
            .consoleTouchSheen(focusSource)
            .combinedClickable(
                interactionSource = focusSource,
                indication = LocalIndication.current,
                onClick = { onClick(boundsHolder.bounds) },
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("library_app_${app.packageName}")
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(alpha = if (isFocused) 0.16f else 0.07f)),
            contentAlignment = Alignment.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                contentDescription = app.label,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                iconSize = 32.dp
            )
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = ConsoleTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (app.isHidden) {
            Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = stringResource(R.string.unhide_app),
                tint = ConsoleIceCyan,
                modifier = Modifier.size(16.dp)
            )
        } else if (app.isPinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = stringResource(R.string.pinned_badge),
                tint = ConsoleIceCyan,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
