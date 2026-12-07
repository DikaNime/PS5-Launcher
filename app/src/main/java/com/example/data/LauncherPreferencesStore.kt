package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppCategory
import com.example.model.BackdropStyle
import com.example.model.ConsoleMenu
import com.example.model.LauncherSettings
import com.example.model.OrientationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "horizon_launcher_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

const val MENU_ID_GAMES = "games"
const val MENU_ID_MEDIA = "media"
const val MENU_ID_HOME = MENU_ID_GAMES

data class LauncherPersistedState(
    val customMenus: List<ConsoleMenu> = emptyList(),
    val menuPackages: Map<String, Set<String>> = emptyMap(),
    val pinnedPackages: Set<String> = emptySet(),
    val hiddenPackages: Set<String> = emptySet(),
    val customGamePackages: Set<String> = emptySet(),
    val customMediaPackages: Set<String> = emptySet(),
    val recentLaunchTimestamps: Map<String, Long> = emptyMap(),
    val hasCompletedSetup: Boolean = false,
    val settings: LauncherSettings = LauncherSettings()
)

class LauncherPreferencesStore(private val context: Context) {

    private object Keys {
        val HOME_PACKAGES = stringSetPreferencesKey("home_packages")
        val CUSTOM_MENUS = stringSetPreferencesKey("custom_menus_v1")
        val MENU_ASSIGNMENTS = stringSetPreferencesKey("menu_assignments_v1")
        val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val CUSTOM_GAME_PACKAGES = stringSetPreferencesKey("custom_game_packages")
        val CUSTOM_MEDIA_PACKAGES = stringSetPreferencesKey("custom_media_packages")
        val RECENT_LAUNCHES = stringSetPreferencesKey("recent_launches")
        val BACKDROP_STYLE = stringPreferencesKey("backdrop_style")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val PARTICLES_ENABLED = booleanPreferencesKey("particles_enabled")
        val DYNAMIC_ACCENT_GLOW = booleanPreferencesKey("dynamic_accent_glow")
        val SHOW_APP_NAMES = booleanPreferencesKey("show_app_names_on_shelf")
        val PS5_SOUND_ENABLED = booleanPreferencesKey("ps5_sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val FULLSCREEN_MODE = booleanPreferencesKey("fullscreen_mode")
        val SHOW_NAVIGATION_BAR = booleanPreferencesKey("show_navigation_bar")
        val SHOW_STATUS_BAR = booleanPreferencesKey("show_status_bar")
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
    }

    val stateFlow: Flow<LauncherPersistedState> = context.launcherDataStore.data.map { prefs ->
        val recentMap = (prefs[Keys.RECENT_LAUNCHES] ?: emptySet())
            .mapNotNull { entry ->
                val idx = entry.lastIndexOf(':')
                if (idx <= 0) null
                else {
                    val pkg = entry.substring(0, idx)
                    val ts = entry.substring(idx + 1).toLongOrNull()
                    if (ts != null) pkg to ts else null
                }
            }
            .toMap()

        // Parse custom menus stored as "orderTimestamp|id|title"
        val customMenus = (prefs[Keys.CUSTOM_MENUS] ?: emptySet())
            .mapNotNull { raw ->
                val parts = raw.split("|", limit = 3)
                if (parts.size == 3) {
                    val order = parts[0].toLongOrNull() ?: 0L
                    val id = parts[1]
                    val title = parts[2]
                    if (id.isNotBlank() && title.isNotBlank()) order to ConsoleMenu(id, title, isDefaultHome = false)
                    else null
                } else null
            }
            .sortedBy { it.first }
            .map { it.second }

        // Parse menu assignments stored as "menuId|packageName"
        val menuAssignments = mutableMapOf<String, MutableSet<String>>()
        val legacyHome = prefs[Keys.HOME_PACKAGES] ?: emptySet()
        if (legacyHome.isNotEmpty()) {
            menuAssignments.getOrPut(MENU_ID_GAMES) { mutableSetOf() }.addAll(legacyHome)
        }
        (prefs[Keys.MENU_ASSIGNMENTS] ?: emptySet()).forEach { raw ->
            val sep = raw.indexOf('|')
            if (sep > 0 && sep < raw.length - 1) {
                val menuId = raw.substring(0, sep)
                val pkg = raw.substring(sep + 1)
                menuAssignments.getOrPut(menuId) { mutableSetOf() }.add(pkg)
            }
        }

        val styleName = prefs[Keys.BACKDROP_STYLE]
        val style = BackdropStyle.entries.firstOrNull { it.name == styleName }
            ?: BackdropStyle.PURE_OBSIDIAN

        val orientationName = prefs[Keys.ORIENTATION_MODE]
        val orientation = OrientationMode.entries.firstOrNull { it.name == orientationName }
            ?: OrientationMode.AUTO

        LauncherPersistedState(
            customMenus = customMenus,
            menuPackages = menuAssignments,
            pinnedPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            customGamePackages = prefs[Keys.CUSTOM_GAME_PACKAGES] ?: emptySet(),
            customMediaPackages = prefs[Keys.CUSTOM_MEDIA_PACKAGES] ?: emptySet(),
            recentLaunchTimestamps = recentMap,
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false,
            settings = LauncherSettings(
                backdropStyle = style,
                customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
                particlesEnabled = prefs[Keys.PARTICLES_ENABLED] ?: true,
                dynamicAccentGlow = prefs[Keys.DYNAMIC_ACCENT_GLOW] ?: true,
                showAppNamesOnShelf = prefs[Keys.SHOW_APP_NAMES] ?: true,
                ps5SoundEnabled = prefs[Keys.PS5_SOUND_ENABLED] ?: true,
                soundVolume = 1.0f,
                fullscreenMode = prefs[Keys.FULLSCREEN_MODE] ?: false,
                showNavigationBar = prefs[Keys.SHOW_NAVIGATION_BAR] ?: true,
                showStatusBar = prefs[Keys.SHOW_STATUS_BAR] ?: true,
                orientationMode = orientation
            )
        )
    }

    suspend fun addCustomMenu(title: String): String {
        val cleanTitle = title.trim().replace("|", " ")
        val now = System.currentTimeMillis()
        val id = "menu_$now"
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_MENUS]?.toMutableSet() ?: mutableSetOf()
            current.add("$now|$id|$cleanTitle")
            prefs[Keys.CUSTOM_MENUS] = current
        }
        return id
    }

    suspend fun renameCustomMenu(menuId: String, newTitle: String) {
        val cleanTitle = newTitle.trim().replace("|", " ")
        if (cleanTitle.isEmpty() || menuId == MENU_ID_HOME) return
        context.launcherDataStore.edit { prefs ->
            val updated = (prefs[Keys.CUSTOM_MENUS] ?: emptySet()).map { raw ->
                val parts = raw.split("|", limit = 3)
                if (parts.size == 3 && parts[1] == menuId) {
                    "${parts[0]}|$menuId|$cleanTitle"
                } else {
                    raw
                }
            }.toSet()
            prefs[Keys.CUSTOM_MENUS] = updated
        }
    }

    suspend fun deleteCustomMenu(menuId: String) {
        if (menuId == MENU_ID_GAMES || menuId == MENU_ID_MEDIA) return
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_MENUS] = (prefs[Keys.CUSTOM_MENUS] ?: emptySet())
                .filterNot { raw ->
                    val parts = raw.split("|", limit = 3)
                    parts.size == 3 && parts[1] == menuId
                }
                .toSet()
            prefs[Keys.MENU_ASSIGNMENTS] = (prefs[Keys.MENU_ASSIGNMENTS] ?: emptySet())
                .filterNot { it.startsWith("$menuId|") }
                .toSet()
        }
    }

    suspend fun setAppInMenu(menuId: String, packageName: String, inMenu: Boolean) {
        context.launcherDataStore.edit { prefs ->
            if (menuId == MENU_ID_GAMES || menuId == "home") {
                val legacy = prefs[Keys.HOME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
                if (inMenu) legacy.add(packageName) else legacy.remove(packageName)
                prefs[Keys.HOME_PACKAGES] = legacy
            }
            val current = prefs[Keys.MENU_ASSIGNMENTS]?.toMutableSet() ?: mutableSetOf()
            val entry = "$menuId|$packageName"
            if (inMenu) current.add(entry) else current.remove(entry)
            prefs[Keys.MENU_ASSIGNMENTS] = current
        }
    }

    suspend fun togglePinned(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current
        }
    }

    suspend fun setHidden(packageName: String, hidden: Boolean) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (hidden) current.add(packageName) else current.remove(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun clearAllHidden() {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_PACKAGES] = emptySet()
        }
    }

    suspend fun setCategoryOverride(packageName: String, category: AppCategory) {
        context.launcherDataStore.edit { prefs ->
            val games = prefs[Keys.CUSTOM_GAME_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            val media = prefs[Keys.CUSTOM_MEDIA_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            games.remove(packageName)
            media.remove(packageName)
            when (category) {
                AppCategory.GAME -> games.add(packageName)
                AppCategory.MEDIA -> media.add(packageName)
                AppCategory.UTILITY -> Unit
            }
            prefs[Keys.CUSTOM_GAME_PACKAGES] = games
            prefs[Keys.CUSTOM_MEDIA_PACKAGES] = media
        }
    }

    suspend fun recordLaunch(packageName: String, timestampMillis: Long = System.currentTimeMillis()) {
        context.launcherDataStore.edit { prefs ->
            val filtered = (prefs[Keys.RECENT_LAUNCHES] ?: emptySet())
                .filterNot { it.startsWith("$packageName:") }
                .toMutableSet()
            filtered.add("$packageName:$timestampMillis")
            prefs[Keys.RECENT_LAUNCHES] = filtered
        }
    }

    suspend fun updateBackdropStyle(style: BackdropStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.BACKDROP_STYLE] = style.name
        }
    }

    suspend fun updateCustomWallpaper(uri: String?) {
        context.launcherDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
                if (prefs[Keys.BACKDROP_STYLE] == BackdropStyle.CUSTOM_PHOTO.name) {
                    prefs[Keys.BACKDROP_STYLE] = BackdropStyle.PURE_OBSIDIAN.name
                }
            } else {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = uri
                prefs[Keys.BACKDROP_STYLE] = BackdropStyle.CUSTOM_PHOTO.name
            }
        }
    }

    suspend fun setParticlesEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PARTICLES_ENABLED] = enabled
        }
    }

    suspend fun setDynamicAccentGlow(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_ACCENT_GLOW] = enabled
        }
    }

    suspend fun setShowAppNamesOnShelf(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_APP_NAMES] = show
        }
    }

    suspend fun setPs5SoundEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PS5_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setFullscreenMode(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.FULLSCREEN_MODE] = enabled
            if (!enabled) {
                val nav = prefs[Keys.SHOW_NAVIGATION_BAR] ?: true
                val status = prefs[Keys.SHOW_STATUS_BAR] ?: true
                if (!nav && !status) {
                    prefs[Keys.SHOW_NAVIGATION_BAR] = true
                    prefs[Keys.SHOW_STATUS_BAR] = true
                }
            }
        }
    }

    suspend fun setShowNavigationBar(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            val wasFullscreen = prefs[Keys.FULLSCREEN_MODE] ?: false
            prefs[Keys.SHOW_NAVIGATION_BAR] = show
            if (show) {
                if (wasFullscreen) {
                    prefs[Keys.SHOW_STATUS_BAR] = false
                }
                prefs[Keys.FULLSCREEN_MODE] = false
            } else if ((prefs[Keys.SHOW_STATUS_BAR] ?: true) == false) {
                prefs[Keys.FULLSCREEN_MODE] = true
            }
        }
    }

    suspend fun setShowStatusBar(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            val wasFullscreen = prefs[Keys.FULLSCREEN_MODE] ?: false
            prefs[Keys.SHOW_STATUS_BAR] = show
            if (show) {
                if (wasFullscreen) {
                    prefs[Keys.SHOW_NAVIGATION_BAR] = false
                }
                prefs[Keys.FULLSCREEN_MODE] = false
            } else if ((prefs[Keys.SHOW_NAVIGATION_BAR] ?: true) == false) {
                prefs[Keys.FULLSCREEN_MODE] = true
            }
        }
    }

    suspend fun setSetupCompleted(completed: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_SETUP] = completed
        }
    }

    suspend fun updateOrientationMode(mode: OrientationMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.ORIENTATION_MODE] = mode.name
        }
    }
}
