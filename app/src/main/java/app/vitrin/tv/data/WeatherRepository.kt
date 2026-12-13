package app.vitrin.tv.data

import app.vitrin.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

class WeatherRepository(private val prefs: LauncherPrefs) {

    fun getCachedState(): WeatherState {
        val cached = prefs.getWeatherCache() ?: return WeatherState()
        return WeatherState(
            temperatureC = cached.temperatureC,
            weatherCode = cached.weatherCode,
            isDay = cached.isDay,
            conditionText = mapWmoToTurkish(cached.weatherCode)
        )
    }

    fun isCacheFresh(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cached = prefs.getWeatherCache() ?: return false
        return (nowMillis - cached.fetchedAtMillis) in 0 until CACHE_TTL_MS
    }

    /**
     * Fetches current weather for the configured location from Open-Meteo (no API key).
     * Never throws; returns updated WeatherState on success or null on failure
     * so callers keep the last cached value silently without any error UI.
     */
    suspend fun fetchIfNeeded(force: Boolean = false): WeatherState? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && isCacheFresh(now)) {
            return@withContext null
        }

        runCatching {
            val connection = (URL(OPEN_METEO_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val current = root.optJSONObject("current") ?: return@runCatching null
                if (!current.has("temperature_2m")) return@runCatching null

                val tempC = current.getDouble("temperature_2m").roundToInt()
                val weatherCode = current.optInt("weather_code", 0)
                val isDay = current.optInt("is_day", 1) == 1

                prefs.saveWeatherCache(tempC, weatherCode, isDay, now)
                WeatherState(
                    temperatureC = tempC,
                    weatherCode = weatherCode,
                    isDay = isDay,
                    conditionText = mapWmoToTurkish(weatherCode)
                )
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    companion object {
        const val CACHE_TTL_MS: Long = 30L * 60L * 1000L
        private val OPEN_METEO_URL =
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${BuildConfig.WEATHER_LAT}&longitude=${BuildConfig.WEATHER_LON}" +
                "&current=temperature_2m,weather_code,is_day&timezone=auto"

        fun mapWmoToTurkish(code: Int): String = when (code) {
            0 -> "Açık"
            1 -> "Az bulutlu"
            2 -> "Parçalı bulutlu"
            3 -> "Kapalı"
            45, 48 -> "Sisli"
            51, 53, 55, 56, 57 -> "Çiseleme"
            61, 63, 65, 66, 67 -> "Yağmurlu"
            71, 73, 75, 77 -> "Karlı"
            80, 81, 82 -> "Sağanak"
            85, 86 -> "Kar sağanağı"
            95, 96, 99 -> "Fırtına"
            else -> ""
        }
    }
}
