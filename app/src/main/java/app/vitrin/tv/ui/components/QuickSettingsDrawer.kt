package app.vitrin.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vitrin.tv.R
import app.vitrin.tv.data.SleepTimerState
import app.vitrin.tv.data.TvInputItem
import app.vitrin.tv.data.WallpaperMode
import app.vitrin.tv.data.WallpaperState
import app.vitrin.tv.ui.theme.ProColors
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun QuickSettingsDrawer(
    tvInputs: List<TvInputItem>,
    volumePercent: Int,
    networkStatus: String,
    sleepTimer: SleepTimerState,
    wallpaperStateFlow: StateFlow<WallpaperState>,
    onSelectInput: (TvInputItem) -> Unit,
    onOpenSystemInputs: () -> Unit,
    onOpenSound: () -> Unit,
    onSelectSleepMinutes: (Int?) -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenAllSettings: () -> Unit,
    onSelectWallpaperMode: (WallpaperMode) -> Unit,
    onNextWallpaper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstFocus = remember { FocusRequester() }
    val wallpaper by wallpaperStateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(368.dp)
            .background(ProColors.SurfaceDrawer)
    ) {
        // Subtle crisp left divider line
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(1.dp)
                .background(ProColors.BorderSubtle)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(top = 28.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                    Text(
                        text = stringResource(R.string.quick_settings_title),
                        color = ProColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.quick_settings_close_hint),
                        color = ProColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            // 1. Input Source Section
            item(key = "section_inputs") {
                SectionLabel(stringResource(R.string.section_input_source))
            }

            if (tvInputs.isNotEmpty()) {
                items(
                    items = tvInputs,
                    key = { "input_${it.id}" }
                ) { input ->
                    val isFirst = input.id == tvInputs.first().id
                    DrawerActionRow(
                        icon = Icons.AutoMirrored.Rounded.Input,
                        title = input.label,
                        subtitle = if (input.isPassthrough) {
                            stringResource(R.string.input_subtitle_external)
                        } else {
                            stringResource(R.string.input_subtitle_live_tv)
                        },
                        onClick = { onSelectInput(input) },
                        modifier = if (isFirst) Modifier.focusRequester(firstFocus) else Modifier
                    )
                }
                item(key = "input_picker_alt") {
                    DrawerActionRow(
                        icon = Icons.AutoMirrored.Rounded.Input,
                        title = stringResource(R.string.input_system_picker_title),
                        subtitle = stringResource(R.string.input_system_picker_subtitle),
                        onClick = onOpenSystemInputs
                    )
                }
            } else {
                item(key = "input_picker_primary") {
                    DrawerActionRow(
                        icon = Icons.AutoMirrored.Rounded.Input,
                        title = stringResource(R.string.input_select_title),
                        subtitle = stringResource(R.string.input_select_subtitle),
                        onClick = onOpenSystemInputs,
                        modifier = Modifier.focusRequester(firstFocus)
                    )
                }
            }

            // 2. Wallpaper Section
            item(key = "section_wallpaper") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionLabel(stringResource(R.string.section_wallpaper))
            }

            item(key = "wallpaper_block") {
                WallpaperSettingsBlock(
                    wallpaper = wallpaper,
                    onSelectMode = onSelectWallpaperMode,
                    onNextPhoto = onNextWallpaper
                )
            }

            // 3. Sound & System Settings
            item(key = "section_controls") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionLabel(stringResource(R.string.section_system))
            }

            item(key = "sound") {
                DrawerActionRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = stringResource(R.string.sound_settings_title),
                    subtitle = if (volumePercent > 0) {
                        stringResource(R.string.sound_volume_format, volumePercent)
                    } else {
                        stringResource(R.string.sound_settings_subtitle)
                    },
                    onClick = onOpenSound
                )
            }

            // 3. Sleep Timer (15 / 30 / 60 / 90 min)
            item(key = "sleep_timer") {
                SleepTimerBlock(
                    sleepTimer = sleepTimer,
                    onSelectSleepMinutes = onSelectSleepMinutes
                )
            }

            // 4. Network Settings
            item(key = "network") {
                DrawerActionRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.network_settings_title),
                    subtitle = networkStatus.ifBlank { stringResource(R.string.network_settings_subtitle) },
                    onClick = onOpenNetwork
                )
            }

            // 5. All Settings
            item(key = "all_settings") {
                DrawerActionRow(
                    icon = Icons.Rounded.Settings,
                    title = stringResource(R.string.all_settings_title),
                    subtitle = stringResource(R.string.all_settings_subtitle),
                    onClick = onOpenAllSettings
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = ProColors.TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp, start = 2.dp)
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DrawerActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(12.dp) }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, ProColors.BorderSubtle), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, ProColors.BorderFocused), shape = shape)
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = ProColors.SurfaceCard,
            focusedContainerColor = ProColors.SurfaceCardFocused
        ),
        glow = ClickableSurfaceDefaults.glow(
            glow = Glow.None,
            focusedGlow = Glow.None,
            pressedGlow = Glow.None
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ProColors.TextPrimarySoft,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ProColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = ProColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SleepTimerBlock(
    sleepTimer: SleepTimerState,
    onSelectSleepMinutes: (Int?) -> Unit
) {
    val containerShape = remember { RoundedCornerShape(12.dp) }
    val pillShape = remember { RoundedCornerShape(8.dp) }
    val options = remember { listOf(15, 30, 60, 90) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ProColors.SurfaceCard, containerShape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = ProColors.TextPrimarySoft,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.sleep_timer_title),
                color = ProColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { minutes ->
                val isSelected = sleepTimer.activeMinutes == minutes
                Surface(
                    onClick = { onSelectSleepMinutes(minutes) },
                    modifier = Modifier.weight(1f),
                    shape = ClickableSurfaceDefaults.shape(shape = pillShape),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f, pressedScale = 1.0f),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            BorderStroke(
                                1.dp,
                                if (isSelected) ProColors.Accent else ProColors.BorderSubtle
                            ),
                            shape = pillShape
                        ),
                        focusedBorder = Border(
                            BorderStroke(2.dp, ProColors.BorderFocused),
                            shape = pillShape
                        )
                    ),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) ProColors.SurfaceSelectedAccent else ProColors.SurfacePill,
                        focusedContainerColor = ProColors.SurfaceCardFocused
                    ),
                    glow = ClickableSurfaceDefaults.glow(
                        glow = Glow.None,
                        focusedGlow = Glow.None,
                        pressedGlow = Glow.None
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.minutes_short, minutes),
                            color = if (isSelected) ProColors.Accent else ProColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (sleepTimer.activeMinutes != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = { onSelectSleepMinutes(null) },
                modifier = Modifier.fillMaxWidth(),
                shape = ClickableSurfaceDefaults.shape(shape = pillShape),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
                border = ClickableSurfaceDefaults.border(
                    border = Border(BorderStroke(1.dp, ProColors.BorderSubtle), shape = pillShape),
                    focusedBorder = Border(BorderStroke(2.dp, ProColors.BorderFocused), shape = pillShape)
                ),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = ProColors.SurfacePill,
                    focusedContainerColor = ProColors.SurfaceCardFocused
                ),
                glow = ClickableSurfaceDefaults.glow(
                    glow = Glow.None,
                    focusedGlow = Glow.None,
                    pressedGlow = Glow.None
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_cancel),
                        color = ProColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        val note = sleepTimer.statusNote
        if (!note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note,
                color = ProColors.Accent,
                fontSize = 11.sp
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WallpaperSettingsBlock(
    wallpaper: WallpaperState,
    onSelectMode: (WallpaperMode) -> Unit,
    onNextPhoto: () -> Unit
) {
    val containerShape = remember { RoundedCornerShape(12.dp) }
    val pillShape = remember { RoundedCornerShape(8.dp) }
    val modeOptions = remember {
        listOf(
            WallpaperMode.GRADIENT to R.string.wallpaper_mode_gradient,
            WallpaperMode.PHOTO to R.string.wallpaper_mode_photo,
            WallpaperMode.SLIDESHOW to R.string.wallpaper_mode_slideshow
        )
    }

    val counterLabel = when {
        wallpaper.photoCount <= 0 -> stringResource(R.string.wallpaper_count_none)
        wallpaper.hasActivePhoto -> "${wallpaper.currentIndex + 1}/${wallpaper.photoCount}"
        else -> pluralStringResource(R.plurals.wallpaper_count, wallpaper.photoCount, wallpaper.photoCount)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ProColors.SurfaceCard, containerShape)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    tint = ProColors.TextPrimarySoft,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.wallpaper_title),
                    color = ProColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = counterLabel,
                color = if (wallpaper.photoCount > 0) ProColors.TextSecondary else ProColors.TextMuted,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            modeOptions.forEach { (mode, labelRes) ->
                val isSelected = wallpaper.mode == mode
                val label = stringResource(labelRes)
                Surface(
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ClickableSurfaceDefaults.shape(shape = pillShape),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(
                            BorderStroke(
                                1.dp,
                                if (isSelected) ProColors.Accent else ProColors.BorderSubtle
                            ),
                            shape = pillShape
                        ),
                        focusedBorder = Border(
                            BorderStroke(2.dp, ProColors.BorderFocused),
                            shape = pillShape
                        )
                    ),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) ProColors.SurfaceSelectedAccent else ProColors.SurfacePill,
                        focusedContainerColor = ProColors.SurfaceCardFocused
                    ),
                    glow = ClickableSurfaceDefaults.glow(
                        glow = Glow.None,
                        focusedGlow = Glow.None,
                        pressedGlow = Glow.None
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) ProColors.Accent else ProColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = ProColors.Accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        if (wallpaper.mode == WallpaperMode.PHOTO) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = onNextPhoto,
                modifier = Modifier.fillMaxWidth(),
                shape = ClickableSurfaceDefaults.shape(shape = pillShape),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
                border = ClickableSurfaceDefaults.border(
                    border = Border(BorderStroke(1.dp, ProColors.BorderSubtle), shape = pillShape),
                    focusedBorder = Border(BorderStroke(2.dp, ProColors.BorderFocused), shape = pillShape)
                ),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = ProColors.SurfacePill,
                    focusedContainerColor = ProColors.SurfaceCardFocused
                ),
                glow = ClickableSurfaceDefaults.glow(
                    glow = Glow.None,
                    focusedGlow = Glow.None,
                    pressedGlow = Glow.None
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = ProColors.TextPrimarySoft,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.wallpaper_next_photo),
                        color = ProColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        val hintText = when {
            wallpaper.mode != WallpaperMode.GRADIENT && wallpaper.photoCount == 0 ->
                stringResource(R.string.wallpaper_empty_hint)
            wallpaper.mode == WallpaperMode.SLIDESHOW && wallpaper.photoCount == 1 ->
                stringResource(R.string.wallpaper_single_slideshow_hint)
            wallpaper.hasActivePhoto && !wallpaper.currentFileName.isNullOrBlank() ->
                wallpaper.currentFileName
            else -> null
        }

        if (!hintText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = hintText,
                color = if (wallpaper.photoCount == 0) ProColors.TextMuted else ProColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
