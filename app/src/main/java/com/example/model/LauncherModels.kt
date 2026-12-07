package com.example.model

import android.view.View
import androidx.compose.runtime.Immutable

data class LaunchSourceBounds(
    val sourceView: View,
    val startX: Int,
    val startY: Int,
    val width: Int,
    val height: Int
)

class LaunchBoundsHolder {
    var bounds: LaunchSourceBounds? = null
}

enum class AppCategory {
    GAME,
    MEDIA,
    UTILITY
}

enum class BackdropStyle {
    HORIZON_BLUE,
    MEDIA_AURORA,
    PURE_OBSIDIAN,
    CUSTOM_PHOTO
}

enum class OrientationMode {
    AUTO,
    LANDSCAPE,
    PORTRAIT
}

enum class LibraryFilter {
    ALL,
    GAMES,
    MEDIA,
    HIDDEN
}

@Immutable
data class ConsoleMenu(
    val id: String,
    val title: String,
    val isDefaultHome: Boolean = false
)

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val accentColorArgb: Long,
    val isInActiveMenu: Boolean = false,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val lastLaunchedAt: Long = 0L,
    val isSystemApp: Boolean = false,
    val subtitle: String = ""
)

@Immutable
data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isOnline: Boolean = true,
    val isWifi: Boolean = true,
    val isDefaultLauncher: Boolean = false,
    val currentTimeText: String = "12:00",
    val currentDateText: String = ""
)

@Immutable
data class LauncherSettings(
    val backdropStyle: BackdropStyle = BackdropStyle.PURE_OBSIDIAN,
    val customWallpaperUri: String? = null,
    val particlesEnabled: Boolean = true,
    val dynamicAccentGlow: Boolean = true,
    val showAppNamesOnShelf: Boolean = true,
    val ps5SoundEnabled: Boolean = true,
    val soundVolume: Float = 1.0f,
    val fullscreenMode: Boolean = false,
    val showNavigationBar: Boolean = true,
    val showStatusBar: Boolean = true,
    val orientationMode: OrientationMode = OrientationMode.AUTO
)

sealed interface LauncherOverlay {
    data object None : LauncherOverlay
    data object AddToMenu : LauncherOverlay
    data class Library(val startWithSearch: Boolean = false) : LauncherOverlay
    data object Settings : LauncherOverlay
    data class AppOptions(val app: InstalledApp) : LauncherOverlay
}

sealed interface LauncherUiState {
    data object Loading : LauncherUiState
    @Immutable
    data class Ready(
        val hasCompletedSetup: Boolean,
        val menus: List<ConsoleMenu>,
        val activeMenu: ConsoleMenu,
        val allApps: List<InstalledApp>,
        val shelfApps: List<InstalledApp>,
        val focusedApp: InstalledApp?,
        val telemetry: SystemTelemetry,
        val settings: LauncherSettings
    ) : LauncherUiState
    data class Error(val message: String) : LauncherUiState
}
