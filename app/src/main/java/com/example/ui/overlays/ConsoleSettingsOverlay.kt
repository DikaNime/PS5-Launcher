package com.example.ui.overlays

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.BackdropStyle
import com.example.model.LauncherSettings
import com.example.model.OrientationMode
import com.example.ui.components.consoleTouchSheen
import com.example.ui.components.rememberConsoleFocusInteraction
import com.example.ui.theme.ConsoleElectricBlue
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSoftGold
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary

private const val TRAKTEER_SUPPORT_URL = "https://trakteer.id/DikaNimeStudio/tip"

private enum class SettingsCategory {
    AUDIO,
    DISPLAY,
    BACKDROP,
    SYSTEM
}

@Composable
fun ConsoleSettingsOverlay(
    settings: LauncherSettings,
    hiddenCount: Int,
    isDefaultLauncher: Boolean,
    onSelectOrientationMode: (OrientationMode) -> Unit,
    onSelectBackdropStyle: (BackdropStyle) -> Unit,
    onCustomWallpaperPicked: (String?) -> Unit,
    onTogglePs5Sound: (Boolean) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleShowNavigationBar: (Boolean) -> Unit,
    onToggleShowStatusBar: (Boolean) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleParticles: (Boolean) -> Unit,
    onToggleShowNames: (Boolean) -> Unit,
    onClearHiddenApps: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.AUDIO) }
    var showDonationDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = {
        if (showDonationDialog) {
            showDonationDialog = false
        } else {
            onClose()
        }
    })

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onCustomWallpaperPicked(uri.toString())
        }
    }

    val pickGalleryAction = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val openDonationAction = {
        showDonationDialog = true
    }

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
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 660.dp)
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
            val isWideTwoPane = maxWidth >= 520.dp

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Modern PS5 Window Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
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
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = ConsoleIceCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = stringResource(R.string.action_settings),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = ConsoleTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.settings_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = ConsoleTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val (closeFocusSource, _) = rememberConsoleFocusInteraction()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .consoleTouchSheen(closeFocusSource)
                            .clickable(
                                interactionSource = closeFocusSource,
                                indication = LocalIndication.current,
                                onClick = onClose
                            )
                            .testTag("settings_close_button"),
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

                if (isWideTwoPane) {
                    // PS5 Split-Pane Settings Layout inside floating window
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                    Column(
                        modifier = Modifier
                            .width(236.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val categories = listOf(
                            Triple(
                                SettingsCategory.AUDIO,
                                Triple(R.string.settings_cat_audio, Icons.AutoMirrored.Rounded.VolumeUp, Color.White),
                                if (settings.ps5SoundEnabled) "Aktif" else "Mati"
                            ),
                            Triple(
                                SettingsCategory.DISPLAY,
                                Triple(R.string.settings_cat_display, Icons.Rounded.ScreenRotation, ConsoleTextPrimary),
                                "${settings.orientationMode.shortLabel()}${
                                    if (settings.fullscreenMode || (!settings.showNavigationBar && !settings.showStatusBar)) " • Penuh" else ""
                                }"
                            ),
                            Triple(
                                SettingsCategory.BACKDROP,
                                Triple(R.string.settings_cat_backdrop, Icons.Rounded.Wallpaper, ConsoleTextSecondary),
                                settings.backdropStyle.shortLabel()
                            ),
                            Triple(
                                SettingsCategory.SYSTEM,
                                Triple(R.string.settings_cat_system, Icons.Rounded.Home, ConsoleTextPrimary),
                                "v${BuildConfig.VERSION_NAME} • Dukungan"
                            )
                        )

                        categories.forEach { (category, meta, status) ->
                            val (titleRes, icon, tint) = meta
                            SettingsSidebarTile(
                                title = stringResource(titleRes),
                                subtitle = status,
                                icon = icon,
                                iconTint = tint,
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.08f))
                    )

                    AnimatedContent(
                        targetState = selectedCategory,
                        transitionSpec = {
                            fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(150, easing = FastOutSlowInEasing))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        label = "settingsCategoryPane"
                    ) { category ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (category) {
                                SettingsCategory.AUDIO -> AudioSettingsSection(
                                    settings = settings,
                                    onTogglePs5Sound = onTogglePs5Sound
                                )

                                SettingsCategory.DISPLAY -> DisplaySettingsSection(
                                    settings = settings,
                                    onSelectOrientationMode = onSelectOrientationMode,
                                    onToggleFullscreen = onToggleFullscreen,
                                    onToggleShowNavigationBar = onToggleShowNavigationBar,
                                    onToggleShowStatusBar = onToggleShowStatusBar,
                                    onToggleDynamicGlow = onToggleDynamicGlow,
                                    onToggleParticles = onToggleParticles,
                                    onToggleShowNames = onToggleShowNames
                                )

                                SettingsCategory.BACKDROP -> BackdropSettingsSection(
                                    settings = settings,
                                    onSelectBackdropStyle = onSelectBackdropStyle,
                                    onPickFromGallery = pickGalleryAction,
                                    onClearCustomWallpaper = { onCustomWallpaperPicked(null) }
                                )

                                SettingsCategory.SYSTEM -> SystemSettingsSection(
                                    hiddenCount = hiddenCount,
                                    isDefaultLauncher = isDefaultLauncher,
                                    onClearHiddenApps = onClearHiddenApps,
                                    onSetDefaultLauncher = onSetDefaultLauncher,
                                    onOpenDonation = openDonationAction
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            } else {
                // Portrait / Narrow: Clean Glassmorphic Grouped Vertical Feed
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AudioSettingsSection(
                        settings = settings,
                        onTogglePs5Sound = onTogglePs5Sound
                    )
                    DisplaySettingsSection(
                        settings = settings,
                        onSelectOrientationMode = onSelectOrientationMode,
                        onToggleFullscreen = onToggleFullscreen,
                        onToggleShowNavigationBar = onToggleShowNavigationBar,
                        onToggleShowStatusBar = onToggleShowStatusBar,
                        onToggleDynamicGlow = onToggleDynamicGlow,
                        onToggleParticles = onToggleParticles,
                        onToggleShowNames = onToggleShowNames
                    )
                    BackdropSettingsSection(
                        settings = settings,
                        onSelectBackdropStyle = onSelectBackdropStyle,
                        onPickFromGallery = pickGalleryAction,
                        onClearCustomWallpaper = { onCustomWallpaperPicked(null) }
                    )
                    SystemSettingsSection(
                        hiddenCount = hiddenCount,
                        isDefaultLauncher = isDefaultLauncher,
                        onClearHiddenApps = onClearHiddenApps,
                        onSetDefaultLauncher = onSetDefaultLauncher,
                        onOpenDonation = openDonationAction
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

        AnimatedVisibility(
            visible = showDonationDialog,
            enter = fadeIn(tween(420, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(380, easing = FastOutSlowInEasing))
        ) {
            SupportDialog(
                onCancel = { showDonationDialog = false },
                onContinue = {
                    showDonationDialog = false
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(TRAKTEER_SUPPORT_URL)).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    runCatching { context.startActivity(browserIntent) }
                }
            )
        }
    }
}

@Composable
private fun AudioSettingsSection(
    settings: LauncherSettings,
    onTogglePs5Sound: (Boolean) -> Unit
) {
    SettingsGroupCard(title = stringResource(R.string.sound_section_title)) {
        SettingSwitchRow(
            icon = Icons.Rounded.GraphicEq,
            iconTint = ConsoleIceCyan,
            title = stringResource(R.string.ps5_sound_title),
            subtitle = stringResource(R.string.ps5_sound_subtitle),
            checked = settings.ps5SoundEnabled,
            onCheckedChange = onTogglePs5Sound,
            modifier = Modifier.testTag("settings_ps5_sound_switch")
        )
    }
}

@Composable
private fun DisplaySettingsSection(
    settings: LauncherSettings,
    onSelectOrientationMode: (OrientationMode) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleShowNavigationBar: (Boolean) -> Unit,
    onToggleShowStatusBar: (Boolean) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onToggleParticles: (Boolean) -> Unit,
    onToggleShowNames: (Boolean) -> Unit
) {
    SettingsGroupCard(title = stringResource(R.string.orientation_section_title)) {
        // Sleek 3-Column PS5 Orientation Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val orientations = listOf(
                Triple(OrientationMode.LANDSCAPE, "Landscape", Icons.Rounded.StayCurrentLandscape),
                Triple(OrientationMode.PORTRAIT, "Portrait", Icons.Rounded.StayCurrentPortrait),
                Triple(OrientationMode.AUTO, "Otomatis", Icons.Rounded.ScreenRotation)
            )
            orientations.forEach { (mode, shortLabel, icon) ->
                val selected = settings.orientationMode == mode
                val (focusSource, isFocused) = rememberConsoleFocusInteraction()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isFocused -> Color.White.copy(alpha = 0.22f)
                                selected -> Color.White.copy(alpha = 0.16f)
                                else -> Color.White.copy(alpha = 0.05f)
                            }
                        )
                        .border(
                            width = if (isFocused || selected) 1.5.dp else 1.dp,
                            color = when {
                                isFocused || selected -> Color.White
                                else -> Color.White.copy(alpha = 0.14f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .consoleTouchSheen(focusSource)
                        .clickable(
                            interactionSource = focusSource,
                            indication = LocalIndication.current
                        ) { onSelectOrientationMode(mode) }
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .testTag("settings_orientation_${mode.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected || isFocused) ConsoleIceCyan else ConsoleTextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = shortLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ConsoleTextPrimary else ConsoleTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        val fullscreenChecked = settings.fullscreenMode ||
            (!settings.showNavigationBar && !settings.showStatusBar)
        val navBarChecked = !settings.fullscreenMode && settings.showNavigationBar
        val statusBarChecked = !settings.fullscreenMode && settings.showStatusBar

        SettingSwitchRow(
            icon = Icons.Rounded.Fullscreen,
            iconTint = ConsoleIceCyan,
            title = stringResource(R.string.fullscreen_title),
            subtitle = stringResource(R.string.fullscreen_subtitle),
            checked = fullscreenChecked,
            onCheckedChange = onToggleFullscreen,
            modifier = Modifier.testTag("settings_fullscreen_switch")
        )

        SettingSwitchRow(
            icon = Icons.Rounded.VerticalAlignBottom,
            iconTint = ConsoleIceCyan,
            title = stringResource(R.string.show_nav_bar_title),
            subtitle = stringResource(R.string.show_nav_bar_subtitle),
            checked = navBarChecked,
            onCheckedChange = onToggleShowNavigationBar,
            modifier = Modifier.testTag("settings_navbar_switch")
        )

        SettingSwitchRow(
            icon = Icons.Rounded.VerticalAlignTop,
            iconTint = ConsoleIceCyan,
            title = stringResource(R.string.show_status_bar_title),
            subtitle = stringResource(R.string.show_status_bar_subtitle),
            checked = statusBarChecked,
            onCheckedChange = onToggleShowStatusBar,
            modifier = Modifier.testTag("settings_statusbar_switch")
        )

        SettingSwitchRow(
            icon = Icons.Rounded.AutoAwesome,
            iconTint = ConsoleSoftGold,
            title = "Cahaya Aksen Dinamis",
            subtitle = "Latar menyesuaikan warna ikon aplikasi terpilih",
            checked = settings.dynamicAccentGlow,
            onCheckedChange = onToggleDynamicGlow
        )

        SettingSwitchRow(
            icon = Icons.Rounded.Grain,
            iconTint = ConsoleIceCyan,
            title = stringResource(R.string.particles_title),
            subtitle = stringResource(R.string.particles_subtitle),
            checked = settings.particlesEnabled,
            onCheckedChange = onToggleParticles,
            modifier = Modifier.testTag("settings_particles_switch")
        )

        SettingSwitchRow(
            icon = Icons.Rounded.Subtitles,
            iconTint = ConsoleElectricBlue,
            title = "Tampilkan Nama di Rak",
            subtitle = "Label teks di bawah kartu aplikasi beranda",
            checked = settings.showAppNamesOnShelf,
            onCheckedChange = onToggleShowNames
        )
    }
}

@Composable
private fun BackdropSettingsSection(
    settings: LauncherSettings,
    onSelectBackdropStyle: (BackdropStyle) -> Unit,
    onPickFromGallery: () -> Unit,
    onClearCustomWallpaper: () -> Unit
) {
    SettingsGroupCard(title = "Tema Latar & Gambar Pribadi") {
        val themes = listOf(
            Triple(
                BackdropStyle.PURE_OBSIDIAN,
                "Obsidian Transparan (Hitam Putih)",
                listOf(Color(0xFF282A30), ConsoleObsidian)
            ),
            Triple(
                BackdropStyle.HORIZON_BLUE,
                "Gelombang Monokrom (Abu & Hitam)",
                listOf(Color(0xFFD6D8DE), Color(0xFF1A1C20))
            ),
            Triple(
                BackdropStyle.MEDIA_AURORA,
                "Aurora Hitam Putih (Kontras)",
                listOf(Color.White, Color(0xFF2B2D33))
            )
        )
        themes.forEach { (style, title, swatchColors) ->
            val selected = settings.backdropStyle == style
            val (focusSource, isFocused) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            isFocused -> Color.White.copy(alpha = 0.20f)
                            selected -> Color.White.copy(alpha = 0.14f)
                            else -> Color.White.copy(alpha = 0.05f)
                        }
                    )
                    .border(
                        width = if (isFocused || selected) 1.5.dp else 1.dp,
                        color = when {
                            isFocused || selected -> Color.White
                            else -> Color.White.copy(alpha = 0.12f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .consoleTouchSheen(focusSource)
                    .clickable(
                        interactionSource = focusSource,
                        indication = LocalIndication.current
                    ) { onSelectBackdropStyle(style) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(swatchColors))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = ConsoleTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        val hasCustomPhoto = !settings.customWallpaperUri.isNullOrBlank() &&
            settings.backdropStyle == BackdropStyle.CUSTOM_PHOTO
        val (pickFocusSource, pickFocused) = rememberConsoleFocusInteraction()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when {
                        pickFocused -> Color.White.copy(alpha = 0.20f)
                        hasCustomPhoto -> Color.White.copy(alpha = 0.14f)
                        else -> Color.White.copy(alpha = 0.05f)
                    }
                )
                .border(
                    width = if (pickFocused || hasCustomPhoto) 1.5.dp else 1.dp,
                    color = when {
                        pickFocused || hasCustomPhoto -> Color.White
                        else -> Color.White.copy(alpha = 0.12f)
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .consoleTouchSheen(pickFocusSource)
                .clickable(
                    interactionSource = pickFocusSource,
                    indication = LocalIndication.current,
                    onClick = onPickFromGallery
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("settings_pick_wallpaper"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingIconBadge(icon = Icons.Rounded.PhotoLibrary, tint = ConsoleIceCyan)
            Text(
                text = stringResource(
                    if (hasCustomPhoto) R.string.custom_wallpaper_change else R.string.custom_wallpaper_pick
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = ConsoleTextPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (hasCustomPhoto) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (hasCustomPhoto) ConsoleIceCyan else ConsoleTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        if (!settings.customWallpaperUri.isNullOrBlank()) {
            val (clearFocusSource, _) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .consoleTouchSheen(clearFocusSource)
                    .clickable(
                        interactionSource = clearFocusSource,
                        indication = LocalIndication.current,
                        onClick = onClearCustomWallpaper
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("settings_clear_wallpaper"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingIconBadge(icon = Icons.Rounded.DeleteOutline, tint = ConsoleTextSecondary)
                Text(
                    text = stringResource(R.string.custom_wallpaper_reset),
                    style = MaterialTheme.typography.labelLarge,
                    color = ConsoleTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SystemSettingsSection(
    hiddenCount: Int,
    isDefaultLauncher: Boolean,
    onClearHiddenApps: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenDonation: () -> Unit
) {
    SettingsGroupCard(title = stringResource(R.string.settings_cat_system)) {
        if (hiddenCount > 0) {
            val (restoreFocusSource, _) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .consoleTouchSheen(restoreFocusSource)
                    .clickable(
                        interactionSource = restoreFocusSource,
                        indication = LocalIndication.current,
                        onClick = onClearHiddenApps
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingIconBadge(icon = Icons.Rounded.Restore, tint = ConsoleIceCyan)
                Text(
                    text = "Tampilkan $hiddenCount Aplikasi Tersembunyi",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ConsoleTextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!isDefaultLauncher) {
            val (launcherFocusSource, _) = rememberConsoleFocusInteraction()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                    .consoleTouchSheen(launcherFocusSource)
                    .clickable(
                        interactionSource = launcherFocusSource,
                        indication = LocalIndication.current,
                        onClick = onSetDefaultLauncher
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingIconBadge(icon = Icons.Rounded.Home, tint = Color.White)
                Text(
                    text = stringResource(R.string.action_set_default_launcher),
                    style = MaterialTheme.typography.titleMedium,
                    color = ConsoleTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        val (donationFocusSource, donationFocused) = rememberConsoleFocusInteraction()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (donationFocused) Color.White.copy(alpha = 0.20f)
                    else Color.White.copy(alpha = 0.08f)
                )
                .border(
                    width = if (donationFocused) 2.dp else 1.dp,
                    color = if (donationFocused) Color.White else Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp)
                )
                .consoleTouchSheen(donationFocusSource)
                .clickable(
                    interactionSource = donationFocusSource,
                    indication = LocalIndication.current,
                    onClick = onOpenDonation
                )
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("settings_donation_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingIconBadge(icon = Icons.Rounded.Favorite, tint = Color.White)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.donation_button_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = ConsoleTextPrimary
                )
                Text(
                    text = stringResource(R.string.donation_button_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ConsoleTextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ConsoleTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("settings_version_info"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingIconBadge(icon = Icons.Rounded.Info, tint = ConsoleIceCyan)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_version_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = ConsoleTextPrimary
                )
                Text(
                    text = stringResource(
                        R.string.app_version_format,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ConsoleTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SettingsSidebarTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (tileFocusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    selected -> Color.White.copy(alpha = 0.16f)
                    isFocused -> Color.White.copy(alpha = 0.12f)
                    else -> Color.White.copy(alpha = 0.04f)
                }
            )
            .border(
                width = if (selected || isFocused) 1.5.dp else 1.dp,
                color = if (selected || isFocused) Color.White else Color.White.copy(alpha = 0.09f),
                shape = RoundedCornerShape(16.dp)
            )
            .consoleTouchSheen(tileFocusSource)
            .clickable(
                interactionSource = tileFocusSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SettingIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = ConsoleTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) ConsoleIceCyan else ConsoleTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x9E0D0E12))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = ConsoleIceCyan,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        content()
    }
}

@Composable
private fun SettingIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.24f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val (focusSource, isFocused) = rememberConsoleFocusInteraction()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isFocused) Color.White.copy(alpha = 0.16f)
                else Color.White.copy(alpha = 0.05f)
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp)
            )
            .consoleTouchSheen(focusSource)
            .clickable(
                interactionSource = focusSource,
                indication = LocalIndication.current
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ConsoleTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ConsoleObsidian,
                checkedTrackColor = ConsoleIceCyan
            )
        )
    }
}

@Composable
private fun SupportDialog(
    onCancel: () -> Unit,
    onContinue: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF5191C26),
                            Color(0xF80D0F14)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.donation_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ConsoleTextPrimary
            )
            Text(
                text = stringResource(R.string.donation_dialog_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = ConsoleTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (cancelSource, _) = rememberConsoleFocusInteraction()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .consoleTouchSheen(cancelSource)
                        .clickable(
                            interactionSource = cancelSource,
                            indication = LocalIndication.current,
                            onClick = onCancel
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("support_cancel_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.donation_cancel_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = ConsoleTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                val (continueSource, _) = rememberConsoleFocusInteraction()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .consoleTouchSheen(continueSource)
                        .clickable(
                            interactionSource = continueSource,
                            indication = LocalIndication.current,
                            onClick = onContinue
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("support_continue_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.donation_continue_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ConsoleObsidian
                    )
                }
            }
        }
    }
}

private fun OrientationMode.shortLabel(): String = when (this) {
    OrientationMode.LANDSCAPE -> "Landscape"
    OrientationMode.PORTRAIT -> "Portrait"
    OrientationMode.AUTO -> "Otomatis"
}

private fun BackdropStyle.shortLabel(): String = when (this) {
    BackdropStyle.HORIZON_BLUE -> "Gelombang"
    BackdropStyle.MEDIA_AURORA -> "Aurora B&W"
    BackdropStyle.PURE_OBSIDIAN -> "Obsidian"
    BackdropStyle.CUSTOM_PHOTO -> "Foto Galeri"
}
