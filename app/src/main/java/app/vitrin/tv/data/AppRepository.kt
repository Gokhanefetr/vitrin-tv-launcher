package app.vitrin.tv.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.asImageBitmap
import androidx.palette.graphics.Palette
import app.vitrin.tv.R
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val ownPackage: String = context.packageName
    private val trLocale: Locale = Locale.forLanguageTag("tr-TR")
    private val visualsCache = ConcurrentHashMap<String, AppVisuals>()

    fun queryInstalledApps(): List<AppItem> {
        val byPackage = LinkedHashMap<String, AppItem>()

        // 1. Leanback TV apps first (preferred on Google TV)
        val tvIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        queryActivitiesSafe(tvIntent).forEach { info ->
            val pkg = info.activityInfo?.packageName ?: return@forEach
            if (pkg == ownPackage || byPackage.containsKey(pkg)) return@forEach
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
            byPackage[pkg] = AppItem(
                packageName = pkg,
                activityName = info.activityInfo.name,
                label = label,
                isTvApp = true
            )
        }

        // 2. Standard launcher apps (e.g. sideloaded apps or Settings without Leanback category)
        val stdIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        queryActivitiesSafe(stdIntent).forEach { info ->
            val pkg = info.activityInfo?.packageName ?: return@forEach
            if (pkg == ownPackage || byPackage.containsKey(pkg)) return@forEach
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
            byPackage[pkg] = AppItem(
                packageName = pkg,
                activityName = info.activityInfo.name,
                label = label,
                isTvApp = false
            )
        }

        // 3. Ensure TV Settings is always reachable even if hidden from standard launcher query
        val settingsPkg = findSettingsPackage(byPackage)
        if (settingsPkg == null) {
            val settingsIntent = Intent(android.provider.Settings.ACTION_SETTINGS)
            val resolved = queryActivitiesSafe(settingsIntent).firstOrNull()
            val pkg = resolved?.activityInfo?.packageName
            if (pkg != null && pkg != ownPackage && !byPackage.containsKey(pkg)) {
                byPackage[pkg] = AppItem(
                    packageName = pkg,
                    activityName = resolved.activityInfo.name,
                    label = context.getString(R.string.fallback_settings_label),
                    isTvApp = true
                )
            }
        }

        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }
        return byPackage.values.sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    fun findBeinConnectPackage(apps: List<AppItem>): String? {
        return apps.firstOrNull { app ->
            val pkg = app.packageName.lowercase(Locale.ROOT)
            val lbl = app.label.lowercase(trLocale)
            pkg.contains("bein") || pkg.contains("digiturk") || lbl.contains("bein")
        }?.packageName
    }

    fun resolveDefaultFavorites(apps: List<AppItem>): List<String> {
        val result = LinkedHashSet<String>()

        fun addFirstMatching(predicate: (AppItem) -> Boolean) {
            apps.firstOrNull { !result.contains(it.packageName) && predicate(it) }
                ?.let { result.add(it.packageName) }
        }

        // 1. beIN CONNECT
        addFirstMatching { app ->
            val pkg = app.packageName.lowercase(Locale.ROOT)
            val lbl = app.label.lowercase(trLocale)
            pkg.contains("bein") || pkg.contains("digiturk") || lbl.contains("bein")
        }

        // 2. YouTube
        addFirstMatching { app ->
            val pkg = app.packageName.lowercase(Locale.ROOT)
            val lbl = app.label.lowercase(trLocale)
            pkg == "com.google.android.youtube.tv" ||
                pkg == "com.google.android.youtube" ||
                pkg.contains("youtube.tv") ||
                lbl == "youtube"
        }

        // 3. Netflix
        addFirstMatching { app ->
            val pkg = app.packageName.lowercase(Locale.ROOT)
            val lbl = app.label.lowercase(trLocale)
            pkg == "com.netflix.ninja" || pkg == "com.netflix.mediaclient" || lbl == "netflix"
        }

        // 4. TV / Canlı Yayın (Uydu)
        addFirstMatching { app ->
            val pkg = app.packageName.lowercase(Locale.ROOT)
            val lbl = app.label.lowercase(trLocale)
            pkg in LIVE_TV_PACKAGES ||
                pkg.contains("tvcenter") ||
                pkg.contains("livetv") ||
                pkg.contains("livechannels") ||
                lbl == "tv" ||
                lbl.contains("canlı tv") ||
                lbl.contains("canli tv") ||
                lbl.contains("live tv") ||
                lbl.contains("uydu")
        }

        // 4b. Kick
        addFirstMatching { it.packageName == "com.kick.mobile" || it.label.lowercase(trLocale) == "kick" }

        // 4c. Prime Video
        addFirstMatching { it.packageName.startsWith("com.amazon.amazonvideo") || it.label.lowercase(trLocale).contains("prime video") }

        // 5. Ayarlar
        addFirstMatching { app ->
            val pkg = app.packageName.lowercase(Locale.ROOT)
            val lbl = app.label.lowercase(trLocale)
            pkg == "com.android.tv.settings" ||
                pkg == "com.android.settings" ||
                lbl == "ayarlar" ||
                lbl == "settings"
        }

        // If device has very few of the standard 5 installed, fill gently up to 6 with TV apps
        if (result.size < 4) {
            apps.asSequence()
                .filter { it.isTvApp && !result.contains(it.packageName) }
                .take(6 - result.size)
                .forEach { result.add(it.packageName) }
        }

        return result.toList()
    }

    fun getCachedVisuals(packageName: String): AppVisuals? = visualsCache[packageName]

    fun snapshotVisuals(): Map<String, AppVisuals> = HashMap(visualsCache)

    fun loadOrGetVisuals(app: AppItem): AppVisuals {
        visualsCache[app.packageName]?.let { return it }

        val component = ComponentName(app.packageName, app.activityName)
        val bannerDrawable = runCatching {
            pm.getActivityBanner(component) ?: pm.getApplicationBanner(app.packageName)
        }.getOrNull()

        val iconDrawable = runCatching {
            pm.getActivityIcon(component)
        }.getOrNull() ?: runCatching {
            pm.getApplicationIcon(app.packageName)
        }.getOrNull()

        val bannerBitmap = bannerDrawable?.let { drawableToBitmap(it, BANNER_WIDTH, BANNER_HEIGHT) }
        val iconBitmap = iconDrawable?.let { drawableToBitmap(it, ICON_SIZE, ICON_SIZE) }

        val accentColor = extractAmbientAccent(bannerBitmap ?: iconBitmap)

        bannerBitmap?.prepareToDraw()
        iconBitmap?.prepareToDraw()

        val visuals = AppVisuals(
            banner = bannerBitmap?.asImageBitmap(),
            icon = iconBitmap?.asImageBitmap(),
            accentColorArgb = accentColor
        )
        visualsCache[app.packageName] = visuals
        return visuals
    }

    fun invalidatePackage(packageName: String) {
        visualsCache.remove(packageName)
    }

    fun retainOnly(validPackages: Set<String>) {
        val iterator = visualsCache.keys.iterator()
        while (iterator.hasNext()) {
            if (iterator.next() !in validPackages) {
                iterator.remove()
            }
        }
    }

    fun launchApp(app: AppItem): Boolean {
        val intent = pm.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: pm.getLaunchIntentForPackage(app.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(app.packageName, app.activityName)
            }

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun queryActivitiesSafe(intent: Intent): List<ResolveInfo> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
    }

    private fun findSettingsPackage(map: Map<String, AppItem>): String? {
        return map.keys.firstOrNull {
            it == "com.android.tv.settings" || it == "com.android.settings"
        }
    }

    private fun drawableToBitmap(drawable: Drawable, maxWidth: Int, maxHeight: Int): Bitmap? {
        return runCatching {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val src = drawable.bitmap
                if (src.width <= maxWidth && src.height <= maxHeight) {
                    return src
                }
                val scale = minOf(maxWidth.toFloat() / src.width, maxHeight.toFloat() / src.height)
                val targetW = (src.width * scale).toInt().coerceAtLeast(1)
                val targetH = (src.height * scale).toInt().coerceAtLeast(1)
                return Bitmap.createScaledBitmap(src, targetW, targetH, true)
            }
            val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxWidth
            val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeight
            val scale = minOf(1f, minOf(maxWidth.toFloat() / intrinsicW, maxHeight.toFloat() / intrinsicH))
            val w = (intrinsicW * scale).toInt().coerceAtLeast(1)
            val h = (intrinsicH * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    private fun extractAmbientAccent(bitmap: Bitmap?): Int {
        if (bitmap == null) return DEFAULT_AMBIENT_COLOR
        val raw = runCatching {
            val palette = Palette.from(bitmap)
                .maximumColorCount(8)
                .resizeBitmapArea(64 * 64)
                .generate()
            palette.getDarkVibrantColor(
                palette.getVibrantColor(
                    palette.getDarkMutedColor(
                        palette.getDominantColor(DEFAULT_AMBIENT_COLOR)
                    )
                )
            )
        }.getOrDefault(DEFAULT_AMBIENT_COLOR)

        // Clamp saturation and brightness so ambient wash stays refined and cinematic
        val hsv = FloatArray(3)
        Color.colorToHSV(raw, hsv)
        hsv[1] = hsv[1].coerceIn(0.18f, 0.65f)
        hsv[2] = hsv[2].coerceIn(0.28f, 0.58f)
        return Color.HSVToColor(hsv)
    }

    companion object {
        const val DEFAULT_AMBIENT_COLOR: Int = 0xFF1A2A42.toInt()
        private const val BANNER_WIDTH = 320
        private const val BANNER_HEIGHT = 180
        private const val ICON_SIZE = 128

        private val LIVE_TV_PACKAGES = setOf(
            "com.google.android.tv",
            "com.android.tv",
            "com.mediatek.wwtv.tvcenter",
            "com.arcelik.tv",
            "com.beko.tv",
            "org.droidtv.playtv",
            "com.realtek.tv",
            "com.hisense.tv.livetv",
            "com.tcl.tv"
        )
    }
}
