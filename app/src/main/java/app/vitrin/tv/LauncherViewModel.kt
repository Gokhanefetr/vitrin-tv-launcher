package app.vitrin.tv

import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.vitrin.tv.data.ActiveOverlay
import app.vitrin.tv.data.AppItem
import app.vitrin.tv.data.AppRepository
import app.vitrin.tv.data.LauncherPrefs
import app.vitrin.tv.data.LauncherUiState
import app.vitrin.tv.data.SleepTimerApplyResult
import app.vitrin.tv.data.SleepTimerState
import app.vitrin.tv.data.TvInputItem
import app.vitrin.tv.data.TvSystemController
import app.vitrin.tv.data.WallpaperFile
import app.vitrin.tv.data.WallpaperImage
import app.vitrin.tv.data.WallpaperMode
import app.vitrin.tv.data.WallpaperRepository
import app.vitrin.tv.data.WallpaperState
import app.vitrin.tv.data.WeatherRepository
import app.vitrin.tv.data.WeatherState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = LauncherPrefs(application)
    private val appRepo = AppRepository(application)
    private val weatherRepo = WeatherRepository(prefs)
    private val wallpaperRepo = WallpaperRepository(application)
    private val systemController = TvSystemController(application, prefs)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    // Isolated background & ambient flows so focus/scroll never recomposes wallpaper or home screen
    private val _wallpaperState = MutableStateFlow(
        WallpaperState(mode = prefs.getWallpaperMode())
    )
    val wallpaperState: StateFlow<WallpaperState> = _wallpaperState.asStateFlow()

    private val _focusedAccentColor = MutableStateFlow(AppRepository.DEFAULT_AMBIENT_COLOR)
    val focusedAccentColor: StateFlow<Int> = _focusedAccentColor.asStateFlow()

    private val _weatherState = MutableStateFlow(weatherRepo.getCachedState())
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    @Volatile
    private var lastFocusedPackage: String? = null

    private var appLoadJob: Job? = null
    private var noticeJob: Job? = null
    private var weatherLoopJob: Job? = null
    private var wallpaperLoadJob: Job? = null
    private var slideshowJob: Job? = null
    private var isInForeground: Boolean = true
    private var lastSlideshowChangeAtMs: Long = SystemClock.elapsedRealtime()

    init {
        refreshApps()
        refreshWallpapers()
        startWeatherRefreshLoop()
    }

    fun refreshApps() {
        appLoadJob?.cancel()
        appLoadJob = viewModelScope.launch(Dispatchers.IO) {
            val allApps = appRepo.queryInstalledApps()
            val byPkg = allApps.associateBy { it.packageName }
            appRepo.retainOnly(byPkg.keys)

            val savedFavs = prefs.getFavorites()
            val favoritePackages: List<String> = if (savedFavs == null) {
                val defaults = appRepo.resolveDefaultFavorites(allApps)
                if (defaults.isNotEmpty()) {
                    prefs.saveFavorites(defaults)
                }
                defaults
            } else {
                savedFavs.filter { it in byPkg }
            }

            val favoriteApps = favoritePackages.mapNotNull { byPkg[it] }
            val lastLaunched = prefs.getLastLaunchedPackage()
            val continueApp = when {
                lastLaunched != null && lastLaunched in byPkg -> byPkg[lastLaunched]
                else -> {
                    val beinPkg = appRepo.findBeinConnectPackage(allApps)
                    if (beinPkg != null) byPkg[beinPkg]
                    else favoriteApps.firstOrNull() ?: allApps.firstOrNull()
                }
            }

            if (lastFocusedPackage == null) {
                lastFocusedPackage = continueApp?.packageName
            }

            // Phase 1: emit app structure immediately so first frame paints < 500ms
            _uiState.update { state ->
                state.copy(
                    isLoaded = true,
                    allApps = allApps,
                    favoriteApps = favoriteApps,
                    favoritePackageSet = favoritePackages.toSet(),
                    continueApp = continueApp,
                    visualsByPackage = appRepo.snapshotVisuals()
                )
            }

            // Phase 2A: load banners/icons/palettes for visible Home items first
            val priorityApps = buildList {
                continueApp?.let { add(it) }
                addAll(favoriteApps)
            }.distinctBy { it.packageName }

            var changed = false
            for (app in priorityApps) {
                if (!isActive) return@launch
                if (appRepo.getCachedVisuals(app.packageName) == null) {
                    appRepo.loadOrGetVisuals(app)
                    changed = true
                }
            }
            if (changed) {
                _uiState.update { it.copy(visualsByPackage = appRepo.snapshotVisuals()) }
                syncFocusedAccentIfGradient()
            }

            // Phase 2B: pre-warm remaining apps in batches for instant All Apps scrolling
            val prioritySet = priorityApps.mapTo(HashSet()) { it.packageName }
            val remaining = allApps.filter { it.packageName !in prioritySet }
            var batchCounter = 0
            for (app in remaining) {
                if (!isActive) return@launch
                if (appRepo.getCachedVisuals(app.packageName) == null) {
                    appRepo.loadOrGetVisuals(app)
                    batchCounter++
                    if (batchCounter >= 6) {
                        batchCounter = 0
                        _uiState.update { it.copy(visualsByPackage = appRepo.snapshotVisuals()) }
                    }
                }
            }
            if (batchCounter > 0) {
                _uiState.update { it.copy(visualsByPackage = appRepo.snapshotVisuals()) }
            }
        }
    }

    fun onPackageChanged(action: String, packageName: String, replacing: Boolean) {
        appRepo.invalidatePackage(packageName)
        if (action == Intent.ACTION_PACKAGE_REMOVED && !replacing) {
            val currentFavs = prefs.getFavorites()
            if (currentFavs != null && packageName in currentFavs) {
                prefs.saveFavorites(currentFavs.filterNot { it == packageName })
            }
        }
        refreshApps()
    }

    fun onAppFocused(packageName: String?) {
        if (packageName == null) return
        if (lastFocusedPackage == packageName) return
        lastFocusedPackage = packageName
        // In Photo/Slideshow mode, ambient Palette tint is unused — zero StateFlow updates on focus!
        if (_wallpaperState.value.hasActivePhoto) return
        val accent = appRepo.getCachedVisuals(packageName)?.accentColorArgb
            ?: AppRepository.DEFAULT_AMBIENT_COLOR
        if (_focusedAccentColor.value != accent) {
            _focusedAccentColor.value = accent
        }
    }

    private fun syncFocusedAccentIfGradient() {
        if (_wallpaperState.value.hasActivePhoto) return
        val pkg = lastFocusedPackage ?: return
        val accent = appRepo.getCachedVisuals(pkg)?.accentColorArgb
            ?: AppRepository.DEFAULT_AMBIENT_COLOR
        if (_focusedAccentColor.value != accent) {
            _focusedAccentColor.value = accent
        }
    }

    fun launchApp(app: AppItem) {
        val launched = appRepo.launchApp(app)
        if (launched) {
            prefs.saveLastLaunchedPackage(app.packageName)
            _uiState.update {
                it.copy(
                    continueApp = app,
                    activeOverlay = ActiveOverlay.NONE,
                    editingFavorite = null
                )
            }
        } else {
            showNotice(str(R.string.notice_app_open_failed, app.label))
        }
    }

    fun openAllApps() {
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.ALL_APPS,
                editingFavorite = null
            )
        }
    }

    fun openQuickSettings() {
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.QUICK_SETTINGS,
                editingFavorite = null
            )
        }
        refreshQuickSettingsTelemetry()
        refreshWallpapers()
    }

    fun closeOverlay() {
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.NONE,
                editingFavorite = null
            )
        }
    }

    fun openFavoriteEditor(app: AppItem) {
        _uiState.update { it.copy(editingFavorite = app) }
    }

    fun closeFavoriteEditor() {
        _uiState.update { it.copy(editingFavorite = null) }
    }

    fun moveFavoriteLeft(packageName: String) {
        val current = _uiState.value.favoriteApps.map { it.packageName }.toMutableList()
        val idx = current.indexOf(packageName)
        if (idx <= 0) return
        val item = current.removeAt(idx)
        current.add(idx - 1, item)
        commitFavorites(current, keepEditor = false)
    }

    fun moveFavoriteRight(packageName: String) {
        val current = _uiState.value.favoriteApps.map { it.packageName }.toMutableList()
        val idx = current.indexOf(packageName)
        if (idx < 0 || idx >= current.lastIndex) return
        val item = current.removeAt(idx)
        current.add(idx + 1, item)
        commitFavorites(current, keepEditor = false)
    }

    fun removeFavorite(packageName: String) {
        val current = _uiState.value.favoriteApps.map { it.packageName }.filterNot { it == packageName }
        val appLabel = _uiState.value.allApps.firstOrNull { it.packageName == packageName }?.label
        commitFavorites(current, keepEditor = false)
        if (appLabel != null) {
            showNotice(str(R.string.notice_removed_from_favorites, appLabel))
        }
    }

    fun toggleFavorite(app: AppItem) {
        val current = _uiState.value.favoriteApps.map { it.packageName }.toMutableList()
        val added = if (app.packageName in current) {
            current.remove(app.packageName)
            false
        } else {
            current.add(app.packageName)
            true
        }
        commitFavorites(current, keepEditor = false)
        showNotice(
            if (added) str(R.string.notice_added_to_favorites, app.label)
            else str(R.string.notice_removed_from_favorites, app.label)
        )
    }

    private fun commitFavorites(packages: List<String>, keepEditor: Boolean) {
        prefs.saveFavorites(packages)
        _uiState.update { state ->
            val byPkg = state.allApps.associateBy { it.packageName }
            val ordered = packages.mapNotNull { byPkg[it] }
            state.copy(
                favoriteApps = ordered,
                favoritePackageSet = ordered.mapTo(HashSet()) { it.packageName },
                editingFavorite = if (keepEditor) state.editingFavorite else null
            )
        }
    }

    fun onForegroundResumed() {
        isInForeground = true
        viewModelScope.launch {
            weatherRepo.fetchIfNeeded(force = false)?.let { fresh ->
                _weatherState.value = fresh
            }
        }
        refreshWallpapers(advanceIfSlideshowDue = true)
        if (_uiState.value.activeOverlay == ActiveOverlay.QUICK_SETTINGS) {
            refreshQuickSettingsTelemetry()
        }
    }

    fun onForegroundPaused() {
        isInForeground = false
        stopSlideshowLoop()
    }

    fun setWallpaperMode(mode: WallpaperMode) {
        val previousMode = _wallpaperState.value.mode
        prefs.saveWallpaperMode(mode)
        if (mode == previousMode) {
            refreshWallpapers()
            return
        }

        wallpaperLoadJob?.cancel()
        stopSlideshowLoop()

        if (mode == WallpaperMode.GRADIENT) {
            _wallpaperState.update { state ->
                state.copy(
                    mode = WallpaperMode.GRADIENT,
                    currentImage = null,
                    currentIndex = 0,
                    currentFileName = null
                )
            }
            syncFocusedAccentIfGradient()
            return
        }

        if (mode == WallpaperMode.SLIDESHOW) {
            lastSlideshowChangeAtMs = SystemClock.elapsedRealtime()
        }
        _wallpaperState.update { state ->
            state.copy(mode = mode)
        }
        refreshWallpapers()
    }

    fun nextWallpaper() {
        wallpaperLoadJob?.cancel()
        wallpaperLoadJob = viewModelScope.launch {
            val mode = _wallpaperState.value.mode
            val files = wallpaperRepo.scanWallpapers()
            if (!isActive) return@launch

            if (files.isEmpty()) {
                _wallpaperState.value = WallpaperState(
                    mode = mode,
                    currentImage = null,
                    photoCount = 0,
                    currentIndex = 0,
                    currentFileName = null
                )
                syncFocusedAccentIfGradient()
                showNotice(str(R.string.notice_no_wallpapers))
                return@launch
            }

            if (files.size == 1) {
                val singleFile = files.first()
                val currentImg = _wallpaperState.value.currentImage
                val image = if (
                    currentImg != null &&
                    currentImg.path == singleFile.path &&
                    currentImg.lastModified == singleFile.lastModified
                ) {
                    currentImg
                } else {
                    wallpaperRepo.decodeWallpaper(singleFile)
                }
                if (!isActive) return@launch
                if (image != null) {
                    prefs.saveSelectedWallpaperFile(singleFile.name)
                }
                _wallpaperState.value = WallpaperState(
                    mode = mode,
                    currentImage = image,
                    photoCount = 1,
                    currentIndex = 0,
                    currentFileName = if (image != null) singleFile.name else null
                )
                showNotice(
                    if (image != null) str(R.string.notice_single_wallpaper)
                    else str(R.string.notice_wallpaper_read_failed)
                )
                return@launch
            }

            val currentPath = _wallpaperState.value.currentImage?.path
            val savedFileName = prefs.getSelectedWallpaperFile()
            val currentIdx = when {
                currentPath != null -> files.indexOfFirst { it.path == currentPath }
                savedFileName != null -> files.indexOfFirst { it.name == savedFileName }
                else -> -1
            }
            val startIdx = if (currentIdx >= 0) (currentIdx + 1) % files.size else 0
            val decoded = decodeFirstValidFrom(files, startIdx)
            if (!isActive) return@launch

            if (decoded != null) {
                val (validIdx, validFile, image) = decoded
                prefs.saveSelectedWallpaperFile(validFile.name)
                lastSlideshowChangeAtMs = SystemClock.elapsedRealtime()
                _wallpaperState.value = WallpaperState(
                    mode = mode,
                    currentImage = image,
                    photoCount = files.size,
                    currentIndex = validIdx,
                    currentFileName = validFile.name
                )
                if (mode == WallpaperMode.SLIDESHOW && isInForeground) {
                    stopSlideshowLoop()
                    ensureSlideshowLoopRunning()
                }
            } else {
                showNotice(str(R.string.notice_wallpaper_read_failed))
            }
        }
    }

    private fun refreshWallpapers(advanceIfSlideshowDue: Boolean = false) {
        wallpaperLoadJob?.cancel()
        wallpaperLoadJob = viewModelScope.launch {
            val mode = _wallpaperState.value.mode
            val files = wallpaperRepo.scanWallpapers()
            if (!isActive) return@launch

            if (mode == WallpaperMode.GRADIENT) {
                _wallpaperState.value = WallpaperState(
                    mode = WallpaperMode.GRADIENT,
                    currentImage = null,
                    photoCount = files.size,
                    currentIndex = 0,
                    currentFileName = null
                )
                syncFocusedAccentIfGradient()
                stopSlideshowLoop()
                return@launch
            }

            if (files.isEmpty()) {
                _wallpaperState.value = WallpaperState(
                    mode = mode,
                    currentImage = null,
                    photoCount = 0,
                    currentIndex = 0,
                    currentFileName = null
                )
                syncFocusedAccentIfGradient()
                stopSlideshowLoop()
                return@launch
            }

            val currentImg = _wallpaperState.value.currentImage
            val savedFileName = prefs.getSelectedWallpaperFile()

            var targetIndex = when {
                currentImg != null -> {
                    val idx = files.indexOfFirst { it.path == currentImg.path }
                    if (idx >= 0) idx else files.indexOfFirst { it.name == savedFileName }.coerceAtLeast(0)
                }
                savedFileName != null -> {
                    files.indexOfFirst { it.name == savedFileName }.coerceAtLeast(0)
                }
                else -> 0
            }

            val elapsedSinceChange = SystemClock.elapsedRealtime() - lastSlideshowChangeAtMs
            if (advanceIfSlideshowDue &&
                mode == WallpaperMode.SLIDESHOW &&
                files.size > 1 &&
                currentImg != null &&
                elapsedSinceChange >= SLIDESHOW_INTERVAL_MS
            ) {
                targetIndex = (targetIndex + 1) % files.size
                lastSlideshowChangeAtMs = SystemClock.elapsedRealtime()
            }

            val targetFile = files[targetIndex]
            val alreadyLoadedAndFresh = currentImg != null &&
                currentImg.path == targetFile.path &&
                currentImg.lastModified == targetFile.lastModified

            if (alreadyLoadedAndFresh) {
                _wallpaperState.update { state ->
                    state.copy(
                        mode = mode,
                        photoCount = files.size,
                        currentIndex = targetIndex,
                        currentFileName = targetFile.name
                    )
                }
            } else {
                val decoded = decodeFirstValidFrom(files, targetIndex)
                if (!isActive) return@launch

                if (decoded != null) {
                    val (validIdx, validFile, image) = decoded
                    prefs.saveSelectedWallpaperFile(validFile.name)
                    if (mode == WallpaperMode.SLIDESHOW && currentImg == null) {
                        lastSlideshowChangeAtMs = SystemClock.elapsedRealtime()
                    }
                    _wallpaperState.value = WallpaperState(
                        mode = mode,
                        currentImage = image,
                        photoCount = files.size,
                        currentIndex = validIdx,
                        currentFileName = validFile.name
                    )
                } else {
                    _wallpaperState.value = WallpaperState(
                        mode = mode,
                        currentImage = null,
                        photoCount = files.size,
                        currentIndex = 0,
                        currentFileName = null
                    )
                    syncFocusedAccentIfGradient()
                }
            }

            if (mode == WallpaperMode.SLIDESHOW && files.size > 1 && isInForeground) {
                ensureSlideshowLoopRunning()
            } else {
                stopSlideshowLoop()
            }
        }
    }

    private fun ensureSlideshowLoopRunning() {
        if (slideshowJob?.isActive == true) return
        slideshowJob = viewModelScope.launch {
            while (isActive && isInForeground) {
                val elapsed = SystemClock.elapsedRealtime() - lastSlideshowChangeAtMs
                val waitMs = (SLIDESHOW_INTERVAL_MS - elapsed).coerceIn(1_000L, SLIDESHOW_INTERVAL_MS)
                delay(waitMs)
                if (!isActive || !isInForeground) break
                if (_wallpaperState.value.mode != WallpaperMode.SLIDESHOW) break
                advanceSlideshowStep()
            }
        }
    }

    private fun stopSlideshowLoop() {
        slideshowJob?.cancel()
        slideshowJob = null
    }

    private suspend fun advanceSlideshowStep() {
        val files = wallpaperRepo.scanWallpapers()
        if (files.isEmpty()) {
            _wallpaperState.update { state ->
                state.copy(
                    currentImage = null,
                    photoCount = 0,
                    currentIndex = 0,
                    currentFileName = null
                )
            }
            syncFocusedAccentIfGradient()
            return
        }

        if (files.size == 1) {
            lastSlideshowChangeAtMs = SystemClock.elapsedRealtime()
            val single = files.first()
            val curr = _wallpaperState.value.currentImage
            if (curr == null || curr.path != single.path || curr.lastModified != single.lastModified) {
                val decoded = wallpaperRepo.decodeWallpaper(single)
                _wallpaperState.update { state ->
                    state.copy(
                        currentImage = decoded,
                        photoCount = 1,
                        currentIndex = 0,
                        currentFileName = if (decoded != null) single.name else null
                    )
                }
            }
            return
        }

        val currentPath = _wallpaperState.value.currentImage?.path
        val currentIdx = currentPath?.let { p -> files.indexOfFirst { it.path == p } } ?: -1
        val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % files.size else 0
        val decoded = decodeFirstValidFrom(files, nextIdx)
        lastSlideshowChangeAtMs = SystemClock.elapsedRealtime()

        if (decoded != null) {
            val (validIdx, validFile, image) = decoded
            prefs.saveSelectedWallpaperFile(validFile.name)
            _wallpaperState.update { state ->
                if (state.mode != WallpaperMode.SLIDESHOW) return@update state
                WallpaperState(
                    mode = WallpaperMode.SLIDESHOW,
                    currentImage = image,
                    photoCount = files.size,
                    currentIndex = validIdx,
                    currentFileName = validFile.name
                )
            }
        }
    }

    private suspend fun decodeFirstValidFrom(
        files: List<WallpaperFile>,
        startIndex: Int
    ): Triple<Int, WallpaperFile, WallpaperImage>? {
        if (files.isEmpty()) return null
        val size = files.size
        val safeStart = ((startIndex % size) + size) % size
        for (offset in 0 until size) {
            val idx = (safeStart + offset) % size
            val file = files[idx]
            val decoded = wallpaperRepo.decodeWallpaper(file)
            if (decoded != null) {
                return Triple(idx, file, decoded)
            }
        }
        return null
    }

    fun refreshQuickSettingsTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            val inputs = systemController.loadTvInputs()
            val netStatus = systemController.getNetworkStatusLabel()
            val volume = systemController.getVolumePercent()
            _uiState.update {
                it.copy(
                    tvInputs = inputs,
                    networkStatus = netStatus,
                    volumePercent = volume
                )
            }
        }
    }

    fun selectTvInput(item: TvInputItem) {
        val ok = systemController.openTvInput(item)
        if (!ok) {
            showNotice(str(R.string.notice_input_open_failed))
        }
    }

    fun openSystemInputPicker() {
        val ok = systemController.openSystemInputPicker()
        if (!ok) {
            showNotice(str(R.string.notice_input_picker_not_found))
        }
    }

    fun openSoundSettings() {
        if (!systemController.openSoundSettings()) {
            showNotice(str(R.string.notice_sound_settings_failed))
        }
    }

    fun openNetworkSettings() {
        if (!systemController.openNetworkSettings()) {
            showNotice(str(R.string.notice_network_settings_failed))
        }
    }

    fun openAllSettings() {
        if (!systemController.openAllSettings()) {
            showNotice(str(R.string.notice_settings_failed))
        }
    }

    fun selectSleepTimer(minutes: Int?) {
        when (val result = systemController.applySleepTimer(minutes)) {
            is SleepTimerApplyResult.AppliedSystemTimeout -> {
                _uiState.update {
                    it.copy(
                        sleepTimer = SleepTimerState(
                            activeMinutes = result.minutes,
                            statusNote = str(R.string.sleep_timer_applied, result.minutes)
                        )
                    )
                }
            }
            SleepTimerApplyResult.Cancelled -> {
                _uiState.update {
                    it.copy(sleepTimer = SleepTimerState(activeMinutes = null, statusNote = null))
                }
            }
            SleepTimerApplyResult.OpenedSystemSettings -> {
                _uiState.update {
                    it.copy(
                        sleepTimer = SleepTimerState(
                            activeMinutes = null,
                            statusNote = str(R.string.sleep_timer_opened_settings)
                        )
                    )
                }
            }
        }
    }

    private fun startWeatherRefreshLoop() {
        weatherLoopJob?.cancel()
        weatherLoopJob = viewModelScope.launch {
            while (isActive) {
                weatherRepo.fetchIfNeeded(force = false)?.let { fresh ->
                    _weatherState.value = fresh
                }
                delay(WeatherRepository.CACHE_TTL_MS)
            }
        }
    }

    private fun str(resId: Int, vararg formatArgs: Any): String {
        val app = getApplication<Application>()
        return if (formatArgs.isEmpty()) app.getString(resId) else app.getString(resId, *formatArgs)
    }

    private fun showNotice(message: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(bannerNotice = message) }
        noticeJob = viewModelScope.launch {
            delay(2_200L)
            _uiState.update { it.copy(bannerNotice = null) }
        }
    }

    companion object {
        private const val SLIDESHOW_INTERVAL_MS = 10L * 60L * 1_000L
    }
}
