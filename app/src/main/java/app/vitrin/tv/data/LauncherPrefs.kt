package app.vitrin.tv.data

import android.content.Context
import android.content.SharedPreferences

data class CachedWeather(
    val temperatureC: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val fetchedAtMillis: Long
)

class LauncherPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getFavorites(): List<String>? {
        if (!prefs.contains(KEY_FAVORITES)) return null
        val raw = prefs.getString(KEY_FAVORITES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotBlank() }
    }

    fun saveFavorites(packages: List<String>) {
        prefs.edit()
            .putString(KEY_FAVORITES, packages.joinToString(SEPARATOR))
            .apply()
    }

    fun getLastLaunchedPackage(): String? {
        return prefs.getString(KEY_LAST_LAUNCHED, null)?.takeIf { it.isNotBlank() }
    }

    fun saveLastLaunchedPackage(packageName: String) {
        prefs.edit()
            .putString(KEY_LAST_LAUNCHED, packageName)
            .apply()
    }

    fun getWeatherCache(): CachedWeather? {
        if (!prefs.contains(KEY_WEATHER_TEMP)) return null
        return CachedWeather(
            temperatureC = prefs.getInt(KEY_WEATHER_TEMP, 0),
            weatherCode = prefs.getInt(KEY_WEATHER_CODE, 0),
            isDay = prefs.getBoolean(KEY_WEATHER_IS_DAY, true),
            fetchedAtMillis = prefs.getLong(KEY_WEATHER_TIME, 0L)
        )
    }

    fun saveWeatherCache(tempC: Int, weatherCode: Int, isDay: Boolean, fetchedAtMillis: Long) {
        prefs.edit()
            .putInt(KEY_WEATHER_TEMP, tempC)
            .putInt(KEY_WEATHER_CODE, weatherCode)
            .putBoolean(KEY_WEATHER_IS_DAY, isDay)
            .putLong(KEY_WEATHER_TIME, fetchedAtMillis)
            .apply()
    }

    fun getSavedOriginalScreenTimeout(): Int? {
        return if (prefs.contains(KEY_ORIG_TIMEOUT)) prefs.getInt(KEY_ORIG_TIMEOUT, -1).takeIf { it > 0 } else null
    }

    fun saveOriginalScreenTimeout(timeoutMs: Int) {
        prefs.edit().putInt(KEY_ORIG_TIMEOUT, timeoutMs).apply()
    }

    fun clearOriginalScreenTimeout() {
        prefs.edit().remove(KEY_ORIG_TIMEOUT).apply()
    }

    fun getWallpaperMode(): WallpaperMode {
        return WallpaperMode.fromPref(prefs.getString(KEY_WALLPAPER_MODE, null))
    }

    fun saveWallpaperMode(mode: WallpaperMode) {
        prefs.edit().putString(KEY_WALLPAPER_MODE, mode.prefValue).apply()
    }

    fun getSelectedWallpaperFile(): String? {
        return prefs.getString(KEY_WALLPAPER_FILE, null)?.takeIf { it.isNotBlank() }
    }

    fun saveSelectedWallpaperFile(fileName: String?) {
        prefs.edit().apply {
            if (fileName.isNullOrBlank()) {
                remove(KEY_WALLPAPER_FILE)
            } else {
                putString(KEY_WALLPAPER_FILE, fileName)
            }
        }.apply()
    }

    private companion object {
        const val PREFS_NAME = "vitrin_launcher_prefs"
        const val KEY_FAVORITES = "favorite_packages"
        const val KEY_LAST_LAUNCHED = "last_launched_package"
        const val KEY_WEATHER_TEMP = "weather_temp_c"
        const val KEY_WEATHER_CODE = "weather_code"
        const val KEY_WEATHER_IS_DAY = "weather_is_day"
        const val KEY_WEATHER_TIME = "weather_fetched_at"
        const val KEY_ORIG_TIMEOUT = "orig_screen_timeout_ms"
        const val KEY_WALLPAPER_MODE = "wallpaper_mode"
        const val KEY_WALLPAPER_FILE = "wallpaper_selected_file"
        const val SEPARATOR = "|"
    }
}
