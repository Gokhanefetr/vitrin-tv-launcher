package app.vitrin.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.vitrin.tv.R
import app.vitrin.tv.data.ActiveOverlay
import app.vitrin.tv.data.AppItem
import app.vitrin.tv.data.LauncherUiState
import app.vitrin.tv.data.TvInputItem
import app.vitrin.tv.data.WallpaperMode
import app.vitrin.tv.data.WallpaperState
import app.vitrin.tv.data.WeatherState
import app.vitrin.tv.ui.components.AllAppsOverlay
import app.vitrin.tv.ui.components.AppTile
import app.vitrin.tv.ui.components.ContinueCard
import app.vitrin.tv.ui.components.FavoriteActionDialog
import app.vitrin.tv.ui.components.QuickSettingsDrawer
import app.vitrin.tv.ui.components.TopStatusBar
import app.vitrin.tv.ui.theme.ProColors
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LauncherScreen(
    state: LauncherUiState,
    weatherStateFlow: StateFlow<WeatherState>,
    wallpaperStateFlow: StateFlow<WallpaperState>,
    onAppClick: (AppItem) -> Unit,
    onAppFocused: (String) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onCloseOverlay: () -> Unit,
    onOpenFavoriteEditor: (AppItem) -> Unit,
    onCloseFavoriteEditor: () -> Unit,
    onMoveFavoriteLeft: (String) -> Unit,
    onMoveFavoriteRight: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onToggleFavorite: (AppItem) -> Unit,
    onSelectTvInput: (TvInputItem) -> Unit,
    onOpenSystemInputPicker: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onOpenAllSettings: () -> Unit,
    onSelectWallpaperMode: (WallpaperMode) -> Unit,
    onNextWallpaper: () -> Unit
) {
    val continueFocusRequester = remember { FocusRequester() }
    val firstFavoriteFocus = remember { FocusRequester() }
    val allAppsBtnFocus = remember { FocusRequester() }
    val quickSettingsBtnFocus = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }
    var previousOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var wasEditingFavorite by remember { mutableStateOf(false) }

    val isHomeInteractive = state.activeOverlay == ActiveOverlay.NONE && state.editingFavorite == null

    // Back key: closes overlays/dialogs, NEVER exits home screen
    BackHandler(enabled = true) {
        when {
            state.editingFavorite != null -> onCloseFavoriteEditor()
            state.activeOverlay != ActiveOverlay.NONE -> onCloseOverlay()
            else -> Unit
        }
    }

    // Focus the Continue card automatically once loaded on startup
    LaunchedEffect(state.isLoaded, state.continueApp != null) {
        if (!hasRequestedInitialFocus && state.isLoaded && isHomeInteractive) {
            hasRequestedInitialFocus = true
            runCatching {
                if (state.continueApp != null) {
                    continueFocusRequester.requestFocus()
                } else {
                    allAppsBtnFocus.requestFocus()
                }
            }
        }
    }

    // Restore focus cleanly when returning from All Apps or Quick Settings
    LaunchedEffect(state.activeOverlay) {
        if (state.activeOverlay == ActiveOverlay.NONE && previousOverlay != ActiveOverlay.NONE) {
            runCatching {
                when (previousOverlay) {
                    ActiveOverlay.ALL_APPS -> allAppsBtnFocus.requestFocus()
                    ActiveOverlay.QUICK_SETTINGS -> quickSettingsBtnFocus.requestFocus()
                    ActiveOverlay.NONE -> Unit
                }
            }
        }
        previousOverlay = state.activeOverlay
    }

    // Restore focus cleanly after FavoriteActionDialog closes
    LaunchedEffect(state.editingFavorite) {
        if (state.editingFavorite == null && wasEditingFavorite && state.activeOverlay == ActiveOverlay.NONE) {
            runCatching {
                if (state.favoriteApps.isNotEmpty()) {
                    firstFavoriteFocus.requestFocus()
                } else if (state.continueApp != null) {
                    continueFocusRequester.requestFocus()
                } else {
                    allAppsBtnFocus.requestFocus()
                }
            }
        }
        wasEditingFavorite = state.editingFavorite != null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Main Home Screen Layout (fits 1920x1080 / 960x540dp cleanly with overscan margin)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 26.dp)
        ) {
            // 1. Top Bar: Left Clock+Date, Right Weather (isolated weather flow)
            TopStatusBar(
                weatherStateFlow = weatherStateFlow,
                modifier = Modifier.height(48.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Hero Continue Card
            val continueApp = state.continueApp
            if (continueApp != null) {
                ContinueCard(
                    app = continueApp,
                    visuals = state.visualsByPackage[continueApp.packageName],
                    onClick = { onAppClick(continueApp) },
                    onFocused = { onAppFocused(continueApp.packageName) },
                    canReceiveFocus = isHomeInteractive,
                    modifier = Modifier.focusRequester(continueFocusRequester)
                )
            } else {
                Spacer(modifier = Modifier.height(136.dp))
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. Favorites Row (6-8 large tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.favorites_title),
                    color = ProColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.favorites_edit_hint),
                    color = ProColors.TextMuted,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.favoriteApps.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    itemsIndexed(
                        items = state.favoriteApps,
                        key = { _, it -> it.packageName },
                        contentType = { _, _ -> "favorite_tile" }
                    ) { index, app ->
                        AppTile(
                            app = app,
                            visuals = state.visualsByPackage[app.packageName],
                            onClick = { onAppClick(app) },
                            onLongClick = { onOpenFavoriteEditor(app) },
                            onFocused = { onAppFocused(app.packageName) },
                            tileWidth = 156.dp,
                            tileHeight = 88.dp,
                            canReceiveFocus = isHomeInteractive,
                            surfaceFocusRequester = if (index == 0) firstFavoriteFocus else null
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = stringResource(R.string.favorites_empty_hint),
                        color = ProColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4. Bottom Action Row: All apps & Quick settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomActionButton(
                    icon = Icons.Rounded.Apps,
                    label = stringResource(R.string.all_apps_button),
                    badge = if (state.allApps.isNotEmpty()) "${state.allApps.size}" else null,
                    onClick = onOpenAllApps,
                    canReceiveFocus = isHomeInteractive,
                    modifier = Modifier.focusRequester(allAppsBtnFocus)
                )

                BottomActionButton(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(R.string.quick_settings_button),
                    badge = state.sleepTimer.activeMinutes?.let { stringResource(R.string.minutes_short, it) },
                    onClick = onOpenQuickSettings,
                    canReceiveFocus = isHomeInteractive,
                    modifier = Modifier.focusRequester(quickSettingsBtnFocus)
                )
            }
        }

        // Overlay: All Apps Grid (scale + alpha <= 200ms)
        AnimatedVisibility(
            visible = state.activeOverlay == ActiveOverlay.ALL_APPS,
            enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.98f),
            exit = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.98f)
        ) {
            AllAppsOverlay(
                apps = state.allApps,
                favoriteSet = state.favoritePackageSet,
                visualsByPackage = state.visualsByPackage,
                onAppClick = onAppClick,
                onAppLongClick = onToggleFavorite,
                onAppFocused = onAppFocused
            )
        }

        // Overlay: Quick Settings Scrim + Right-Sliding Drawer (<= 220ms)
        AnimatedVisibility(
            visible = state.activeOverlay == ActiveOverlay.QUICK_SETTINGS,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
            )
        }

        AnimatedVisibility(
            visible = state.activeOverlay == ActiveOverlay.QUICK_SETTINGS,
            enter = slideInHorizontally(tween(220)) { it } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(180)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            QuickSettingsDrawer(
                tvInputs = state.tvInputs,
                volumePercent = state.volumePercent,
                networkStatus = state.networkStatus,
                sleepTimer = state.sleepTimer,
                wallpaperStateFlow = wallpaperStateFlow,
                onSelectInput = onSelectTvInput,
                onOpenSystemInputs = onOpenSystemInputPicker,
                onOpenSound = onOpenSoundSettings,
                onSelectSleepMinutes = onSelectSleepTimer,
                onOpenNetwork = onOpenNetworkSettings,
                onOpenAllSettings = onOpenAllSettings,
                onSelectWallpaperMode = onSelectWallpaperMode,
                onNextWallpaper = onNextWallpaper
            )
        }

        // Modal: Favorite Long-Press Context Menu
        val editing = state.editingFavorite
        if (editing != null) {
            val favIndex = state.favoriteApps.indexOfFirst { it.packageName == editing.packageName }
            FavoriteActionDialog(
                app = editing,
                canMoveLeft = favIndex > 0,
                canMoveRight = favIndex >= 0 && favIndex < state.favoriteApps.lastIndex,
                onMoveLeft = { onMoveFavoriteLeft(editing.packageName) },
                onMoveRight = { onMoveFavoriteRight(editing.packageName) },
                onRemove = { onRemoveFavorite(editing.packageName) },
                onDismiss = onCloseFavoriteEditor
            )
        }

        // Lightweight bottom feedback pill (alpha <= 180ms)
        AnimatedVisibility(
            visible = !state.bannerNotice.isNullOrBlank(),
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xFF18212F), RoundedCornerShape(10.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = state.bannerNotice.orEmpty(),
                    color = ProColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun BottomActionButton(
    icon: ImageVector,
    label: String,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    canReceiveFocus: Boolean = true
) {
    val shape = remember { RoundedCornerShape(12.dp) }

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .focusProperties { canFocus = canReceiveFocus },
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f, pressedScale = 1.01f),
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
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ProColors.TextPrimarySoft,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                color = ProColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            if (!badge.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .background(ProColors.SurfacePillHighlight, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        color = ProColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
