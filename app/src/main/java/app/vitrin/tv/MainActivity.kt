package app.vitrin.tv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.vitrin.tv.data.PackageChangeReceiver
import app.vitrin.tv.ui.LauncherScreen
import app.vitrin.tv.ui.components.WallpaperBackgroundLayer
import app.vitrin.tv.ui.theme.VitrinTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private var packageReceiver: PackageChangeReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerPackageWatcher()

        setContent {
            VitrinTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Isolated background layer: never recomposes on focus/scroll/UI state changes
                    WallpaperBackgroundLayer(
                        wallpaperStateFlow = viewModel.wallpaperState,
                        focusedAccentFlow = viewModel.focusedAccentColor
                    )

                    // Foreground launcher UI layer
                    LauncherForegroundHost(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onForegroundResumed()
    }

    override fun onPause() {
        viewModel.onForegroundPaused()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Pressing HOME button on the TV remote returns cleanly to Home
        viewModel.closeOverlay()
    }

    override fun onDestroy() {
        unregisterPackageWatcher()
        super.onDestroy()
    }

    private fun registerPackageWatcher() {
        if (packageReceiver != null) return
        val receiver = PackageChangeReceiver { action, packageName, replacing ->
            viewModel.onPackageChanged(action, packageName, replacing)
        }
        ContextCompat.registerReceiver(
            this,
            receiver,
            PackageChangeReceiver.createIntentFilter(),
            ContextCompat.RECEIVER_EXPORTED
        )
        packageReceiver = receiver
    }

    private fun unregisterPackageWatcher() {
        packageReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        packageReceiver = null
    }
}

@Composable
private fun LauncherForegroundHost(viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LauncherScreen(
        state = uiState,
        weatherStateFlow = viewModel.weatherState,
        wallpaperStateFlow = viewModel.wallpaperState,
        onAppClick = viewModel::launchApp,
        onAppFocused = viewModel::onAppFocused,
        onOpenAllApps = viewModel::openAllApps,
        onOpenQuickSettings = viewModel::openQuickSettings,
        onCloseOverlay = viewModel::closeOverlay,
        onOpenFavoriteEditor = viewModel::openFavoriteEditor,
        onCloseFavoriteEditor = viewModel::closeFavoriteEditor,
        onMoveFavoriteLeft = viewModel::moveFavoriteLeft,
        onMoveFavoriteRight = viewModel::moveFavoriteRight,
        onRemoveFavorite = viewModel::removeFavorite,
        onToggleFavorite = viewModel::toggleFavorite,
        onSelectTvInput = viewModel::selectTvInput,
        onOpenSystemInputPicker = viewModel::openSystemInputPicker,
        onOpenSoundSettings = viewModel::openSoundSettings,
        onSelectSleepTimer = viewModel::selectSleepTimer,
        onOpenNetworkSettings = viewModel::openNetworkSettings,
        onOpenAllSettings = viewModel::openAllSettings,
        onSelectWallpaperMode = viewModel::setWallpaperMode,
        onNextWallpaper = viewModel::nextWallpaper
    )
}
