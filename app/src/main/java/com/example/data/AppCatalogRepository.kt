package com.example.data

import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.io.FileOutputStream
import com.example.model.AppCategory
import com.example.model.InstalledApp
import com.example.model.LaunchSourceBounds
import com.example.model.SystemTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class RawAppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val defaultCategory: AppCategory,
    val isSystemApp: Boolean
)

private val GAME_KEYWORDS = arrayOf(
    "game", "minecraft", "roblox", "pubg", "mobile.legends", "genshin",
    "freefire", "dts.freefire", "codm", "valorant", "steam", "epic",
    "retroarch", "ppsspp", "dolphin", "aethersx", "chess", "puzzle",
    "clash", "brawl", "racing", "arcade", "play.games", "supercell",
    "mojang", "mihoyo", "hoyoverse", "tencent.ig", "activision",
    "gameloft", "kiloo", "outfit7", "rovio", "miniclip", "innersloth",
    "nintendo", "sega", "bandainamco", "square_enix", "capcom",
    "konami", "riotgames", "garena", "netease", "zynga", "playrix",
    "scopely", "nianticlabs", "nekki", "ketchapp", "voodoo", "kurogame",
    "levelinfinite", "firsttouchgames", "madfingergames"
)

private val MEDIA_KEYWORDS = arrayOf(
    "youtube", "netflix", "spotify", "twitch", "disney", "amazon.avod",
    "hbo", "vlc", "mxtech", "tiktok", "instagram", "music", "video",
    "gallery", "photos", "podcast", "radio", "camera", "chrome",
    "browser", "reddit", "whatsapp", "telegram", "discord"
)

class AppCatalogRepository(
    private val context: Context
) {
    private val packageManager: PackageManager = context.packageManager

    // Memory-adaptive LRU icon cache (tuned for 4-8 GB RAM devices)
    private val iconCache: LruCache<String, ImageBitmap> = run {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val maxEntries = if (isLowRam) 40 else 64
        LruCache(maxEntries)
    }

    private val accentCache = ConcurrentHashMap<String, Long>()
    private val focusedAccentFlow = MutableStateFlow<Pair<String, Long>?>(null)
    private val telemetryRefreshFlow = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val trimCallbacks = object : ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            when {
                level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                    iconCache.trimToSize(12)
                }
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                    iconCache.trimToSize(24)
                }
            }
        }

        override fun onConfigurationChanged(newConfig: Configuration) = Unit

        @Deprecated("Deprecated in Java")
        override fun onLowMemory() {
            iconCache.evictAll()
        }
    }

    init {
        context.applicationContext.registerComponentCallbacks(trimCallbacks)
    }

    fun release() {
        runCatching { context.applicationContext.unregisterComponentCallbacks(trimCallbacks) }
    }

    fun observeRawApps(): Flow<List<RawAppEntry>> = callbackFlow {
        launch(Dispatchers.IO) {
            trySend(loadRawApps())
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                launch(Dispatchers.IO) {
                    val pkg = intent?.data?.schemeSpecificPart
                    if (pkg != null) {
                        iconCache.remove(pkg)
                        accentCache.remove(pkg)
                    }
                    trySend(loadRawApps())
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        context.registerReceiver(receiver, filter)

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.flowOn(Dispatchers.IO)

    fun observeFocusedAccent(): Flow<Pair<String, Long>?> = focusedAccentFlow

    fun refreshTelemetry() {
        telemetryRefreshFlow.tryEmit(Unit)
    }

    fun observeSystemTelemetry(): Flow<SystemTelemetry> = callbackFlow {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFormat = SimpleDateFormat("EEE, d MMM", Locale.forLanguageTag("id-ID"))

        fun snapshot(): SystemTelemetry {
            val batteryIntent = context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val percent = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = cm?.activeNetwork
            val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
            val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

            val now = Date()
            return SystemTelemetry(
                batteryPercent = percent.coerceIn(0, 100),
                isCharging = charging,
                isOnline = isOnline,
                isWifi = isWifi,
                isDefaultLauncher = isHorizonDefaultLauncher(),
                currentTimeText = timeFormat.format(now),
                currentDateText = dateFormat.format(now)
            )
        }

        trySend(snapshot())

        // Zero-polling system broadcast listener for battery & minute clock ticks
        val systemReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(snapshot())
            }
        }
        val sysFilter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        context.registerReceiver(systemReceiver, sysFilter)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(snapshot())
            }

            override fun onLost(network: Network) {
                trySend(snapshot())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(snapshot())
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(networkCallback) }

        val refreshJob = launch {
            telemetryRefreshFlow.collect {
                trySend(snapshot())
            }
        }

        awaitClose {
            refreshJob.cancel()
            runCatching { context.unregisterReceiver(systemReceiver) }
            runCatching { cm?.unregisterNetworkCallback(networkCallback) }
        }
    }.flowOn(Dispatchers.Default)

    /** Fast synchronous cache hit avoids coroutine dispatch when icons are already cached. */
    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    /** Pure icon fetch without recomposing the entire app catalog while scrolling Library/AddToHome. */
    suspend fun getAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            runCatching {
                val drawable = packageManager.getApplicationIcon(packageName)
                // 96x96 keeps icons crisp on mobile phones while using ~36% less RAM than 120x120
                val bitmap = drawable.toBitmap(width = 96, height = 96, config = Bitmap.Config.ARGB_8888)
                bitmap.prepareToDraw()
                if (!accentCache.containsKey(packageName)) {
                    accentCache[packageName] = extractDominantAccent(bitmap)
                }
                val img = bitmap.asImageBitmap()
                iconCache.put(packageName, img)
                img
            }.getOrNull()
        }
    }

    /** Resolves accent color on-demand only for the currently focused shelf app (zero scroll churn). */
    suspend fun ensureFocusedAccent(packageName: String) {
        accentCache[packageName]?.let { cached ->
            focusedAccentFlow.value = packageName to cached
            return
        }
        withContext(Dispatchers.IO) {
            val cached = accentCache[packageName]
            if (cached != null) {
                focusedAccentFlow.value = packageName to cached
                return@withContext
            }
            val computed = runCatching {
                val drawable = packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toBitmap(width = 48, height = 48, config = Bitmap.Config.ARGB_8888)
                val accent = extractDominantAccent(bitmap)
                bitmap.recycle()
                accent
            }.getOrDefault(0xFF9EA4B0L)
            accentCache[packageName] = computed
            focusedAccentFlow.value = packageName to computed
        }
    }

    fun getCachedAccent(packageName: String): Long = accentCache[packageName] ?: 0xFF9EA4B0L

    fun launchApp(
        app: InstalledApp,
        callerActivity: Activity? = null,
        launchSource: LaunchSourceBounds? = null
    ): Boolean {
        val launcherContext: Context = callerActivity?.takeIf { !it.isFinishing && !it.isDestroyed } ?: context
        val componentIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        val fallbackIntent = packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        val optionsBundle = buildLaunchOptionsBundle(launcherContext, launchSource)
        return runCatching {
            launcherContext.startActivity(componentIntent, optionsBundle)
            true
        }.getOrElse {
            if (fallbackIntent != null) {
                runCatching {
                    launcherContext.startActivity(fallbackIntent, optionsBundle)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }
    }

    fun openPlayStore(
        callerActivity: Activity? = null,
        launchSource: LaunchSourceBounds? = null
    ): Boolean {
        val launcherContext: Context = callerActivity?.takeIf { !it.isFinishing && !it.isDestroyed } ?: context
        val optionsBundle = buildLaunchOptionsBundle(launcherContext, launchSource)

        val vendingIntent = packageManager.getLaunchIntentForPackage("com.android.vending")?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        if (vendingIntent != null && runCatching { launcherContext.startActivity(vendingIntent, optionsBundle); true }.getOrDefault(false)) {
            return true
        }

        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (runCatching { launcherContext.startActivity(marketIntent, optionsBundle); true }.getOrDefault(false)) {
            return true
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching { launcherContext.startActivity(webIntent, optionsBundle); true }.getOrDefault(false)
    }

    private fun buildLaunchOptionsBundle(
        launcherContext: Context,
        launchSource: LaunchSourceBounds?
    ): Bundle {
        if (launchSource != null && launchSource.width > 0 && launchSource.height > 0) {
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                ActivityOptions.makeClipRevealAnimation(
                    launchSource.sourceView,
                    launchSource.startX,
                    launchSource.startY,
                    launchSource.width,
                    launchSource.height
                )
            } else {
                ActivityOptions.makeScaleUpAnimation(
                    launchSource.sourceView,
                    launchSource.startX,
                    launchSource.startY,
                    launchSource.width,
                    launchSource.height
                )
            }
            return options.toBundle()
        }
        return ActivityOptions.makeCustomAnimation(
            launcherContext,
            com.example.R.anim.launcher_enter,
            com.example.R.anim.launcher_exit
        ).toBundle()
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    fun createDefaultLauncherChooserIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeLauncherChooser() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                runCatching { context.startActivity(fallback) }
            }
    }

    fun openSystemSetting(action: String) {
        val intent = Intent(action).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun saveCustomWallpaperFromGallery(uriString: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val sourceUri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > 1920) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            var bitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val rotationDeg = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                if (rotated != bitmap) {
                    bitmap.recycle()
                    bitmap = rotated
                }
            }

            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            dir.listFiles()?.forEach { oldFile -> oldFile.delete() }
            val destFile = File(dir, "custom_bg_${System.currentTimeMillis()}.jpg")
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bitmap.recycle()
            destFile.absolutePath
        }.getOrNull()
    }

    fun isHorizonDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    private fun loadRawApps(): List<RawAppEntry> {
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        val seenPackages = HashSet<String>(activities.size)
        val result = ArrayList<RawAppEntry>(activities.size)
        for (info in activities) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == context.packageName || !seenPackages.add(pkg)) continue
            val appInfo = activityInfo.applicationInfo
            val label = info.loadLabel(packageManager).toString().trim()
                .takeIf { it.isNotEmpty() } ?: pkg
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            result.add(
                RawAppEntry(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = label,
                    defaultCategory = classifyApp(pkg, appInfo),
                    isSystemApp = isSystem
                )
            )
        }
        result.sortWith(compareBy { it.label.lowercase(Locale.getDefault()) })
        return result
    }

    private fun classifyApp(packageName: String, appInfo: ApplicationInfo): AppCategory {
        @Suppress("DEPRECATION")
        if ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
            return AppCategory.GAME
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAME
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE,
                ApplicationInfo.CATEGORY_NEWS,
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.MEDIA
            }
        }

        val pkg = packageName.lowercase(Locale.ROOT)
        for (kw in GAME_KEYWORDS) {
            if (pkg.contains(kw)) return AppCategory.GAME
        }
        for (kw in MEDIA_KEYWORDS) {
            if (pkg.contains(kw)) return AppCategory.MEDIA
        }
        return AppCategory.UTILITY
    }

    private fun extractDominantAccent(bitmap: Bitmap): Long {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        val stepX = (bitmap.width / 6).coerceAtLeast(1)
        val stepY = (bitmap.height / 6).coerceAtLeast(1)
        val hsv = FloatArray(3)

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha > 160) {
                    ColorUtils.colorToHSL(pixel, hsv)
                    if (hsv[1] > 0.22f && hsv[2] in 0.18f..0.82f) {
                        rSum += (pixel ushr 16) and 0xFF
                        gSum += (pixel ushr 8) and 0xFF
                        bSum += pixel and 0xFF
                        count++
                    }
                }
                x += stepX
            }
            y += stepY
        }

        if (count == 0L) return 0xFF9EA4B0L
        val avgR = (rSum / count).toInt().coerceIn(0, 255)
        val avgG = (gSum / count).toInt().coerceIn(0, 255)
        val avgB = (bSum / count).toInt().coerceIn(0, 255)
        val argb = (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB
        ColorUtils.colorToHSL(argb, hsv)
        hsv[1] = hsv[1].coerceAtLeast(0.55f)
        hsv[2] = hsv[2].coerceIn(0.42f, 0.62f)
        return ColorUtils.HSLToColor(hsv).toLong() and 0xFFFFFFFFL
    }
}
