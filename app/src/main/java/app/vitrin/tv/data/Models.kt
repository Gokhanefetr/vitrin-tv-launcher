package app.vitrin.tv.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isTvApp: Boolean
)

@Immutable
data class AppVisuals(
    val banner: ImageBitmap?,
    val icon: ImageBitmap?,
    val accentColorArgb: Int
)

@Immutable
data class WeatherState(
    val temperatureC: Int? = null,
    val weatherCode: Int = -1,
    val isDay: Boolean = true,
    val conditionText: String = ""
) {
    val hasData: Boolean get() = temperatureC != null
}

@Immutable
data class TvInputItem(
    val id: String,
    val label: String,
    val type: Int,
    val isPassthrough: Boolean
)

@Immutable
data class SleepTimerState(
    val activeMinutes: Int? = null,
    val statusNote: String? = null
)

enum class ActiveOverlay {
    NONE,
    ALL_APPS,
    QUICK_SETTINGS
}

enum class WallpaperMode(val prefValue: String) {
    GRADIENT("gradient"),
    PHOTO("photo"),
    SLIDESHOW("slideshow");

    companion object {
        fun fromPref(value: String?): WallpaperMode {
            return entries.firstOrNull { it.prefValue == value } ?: GRADIENT
        }
    }
}

@Immutable
data class WallpaperImage(
    val path: String,
    val lastModified: Long,
    val bitmap: ImageBitmap
)

@Immutable
data class WallpaperState(
    val mode: WallpaperMode = WallpaperMode.GRADIENT,
    val currentImage: WallpaperImage? = null,
    val photoCount: Int = 0,
    val currentIndex: Int = 0,
    val currentFileName: String? = null
) {
    val hasActivePhoto: Boolean
        get() = mode != WallpaperMode.GRADIENT && currentImage != null
}

@Immutable
data class LauncherUiState(
    val isLoaded: Boolean = false,
    val allApps: List<AppItem> = emptyList(),
    val favoriteApps: List<AppItem> = emptyList(),
    val favoritePackageSet: Set<String> = emptySet(),
    val continueApp: AppItem? = null,
    val visualsByPackage: Map<String, AppVisuals> = emptyMap(),
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val editingFavorite: AppItem? = null,
    val tvInputs: List<TvInputItem> = emptyList(),
    val networkStatus: String = "",
    val volumePercent: Int = 0,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val bannerNotice: String? = null
)
