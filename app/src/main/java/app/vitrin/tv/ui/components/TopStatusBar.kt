package app.vitrin.tv.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import app.vitrin.tv.BuildConfig
import app.vitrin.tv.data.WeatherRepository
import app.vitrin.tv.data.WeatherState
import app.vitrin.tv.ui.theme.ProColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopStatusBar(
    weatherStateFlow: StateFlow<WeatherState>,
    modifier: Modifier = Modifier
) {
    val weather by weatherStateFlow.collectAsStateWithLifecycle()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val msIntoMinute = current % 60_000L
            delay((60_000L - msIntoMinute).coerceAtLeast(1_000L))
        }
    }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { Locale.getDefault() }
    val is24Hour = DateFormat.is24HourFormat(context)
    val timeFormatter = remember(locale, is24Hour) {
        val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
        SimpleDateFormat(pattern, locale)
    }
    val dateFormatter = remember(locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        SimpleDateFormat(pattern, locale)
    }

    val dateObj = remember(nowMillis / 60_000L) { Date(nowMillis) }
    val timeText = remember(dateObj, timeFormatter) { timeFormatter.format(dateObj) }
    val dateText = remember(dateObj, dateFormatter, locale) {
        dateFormatter.format(dateObj).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Locale-aware Time + Date
        Row(
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = timeText,
                color = ProColors.TextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = dateText,
                color = ProColors.TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.alignByBaseline()
            )
        }

        // Right: Weather (hidden cleanly if no cached or live data yet)
        if (weather.hasData) {
            val conditionText = WeatherRepository.conditionResForWmo(weather.weatherCode)
                ?.let { stringResource(it) }
                .orEmpty()
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = weatherIconFor(weather.weatherCode, weather.isDay),
                    contentDescription = conditionText.ifEmpty { null },
                    tint = ProColors.TextPrimarySoft,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${weather.temperatureC}°",
                    color = ProColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Light
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = BuildConfig.WEATHER_CITY,
                        color = ProColors.TextPrimarySoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (conditionText.isNotEmpty()) {
                        Text(
                            text = conditionText,
                            color = ProColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

private fun weatherIconFor(code: Int, isDay: Boolean): ImageVector = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2 -> Icons.Rounded.FilterDrama
    3 -> Icons.Rounded.Cloud
    45, 48 -> Icons.Rounded.Grain
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
}
