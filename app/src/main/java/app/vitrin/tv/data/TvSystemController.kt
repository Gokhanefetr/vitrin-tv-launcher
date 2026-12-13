package app.vitrin.tv.data

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import app.vitrin.tv.R

sealed interface SleepTimerApplyResult {
    data class AppliedSystemTimeout(val minutes: Int) : SleepTimerApplyResult
    data object Cancelled : SleepTimerApplyResult
    data object OpenedSystemSettings : SleepTimerApplyResult
}

class TvSystemController(
    private val context: Context,
    private val prefs: LauncherPrefs
) {

    fun loadTvInputs(): List<TvInputItem> {
        return runCatching {
            val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
                ?: return emptyList()
            val list = manager.tvInputList ?: return emptyList()

            list.asSequence()
                .filter { info ->
                    !info.isHidden(context) && (
                        info.isPassthroughInput ||
                            info.type == TvInputInfo.TYPE_TUNER ||
                            info.type == TvInputInfo.TYPE_HDMI ||
                            info.type == TvInputInfo.TYPE_COMPOSITE ||
                            info.type == TvInputInfo.TYPE_COMPONENT ||
                            info.type == TvInputInfo.TYPE_VGA ||
                            info.type == TvInputInfo.TYPE_DISPLAY_PORT
                        )
                }
                .map { info ->
                    val custom = runCatching { info.loadCustomLabel(context)?.toString() }.getOrNull()
                    val label = custom?.takeIf { it.isNotBlank() }
                        ?: runCatching { info.loadLabel(context)?.toString() }.getOrNull()
                        ?: defaultTypeLabel(info.type)
                    TvInputItem(
                        id = info.id,
                        label = label,
                        type = info.type,
                        isPassthrough = info.isPassthroughInput
                    )
                }
                .distinctBy { it.id }
                .sortedWith(compareBy<TvInputItem> { inputSortRank(it.type) }.thenBy { it.label })
                .toList()
        }.getOrDefault(emptyList())
    }

    fun openTvInput(item: TvInputItem): Boolean {
        val intent = if (item.isPassthrough) {
            Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(item.id))
        } else {
            Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI).apply {
                putExtra(TvInputInfo.EXTRA_INPUT_ID, item.id)
            }
        }
        return startSafe(intent) || openSystemInputPicker()
    }

    fun openSystemInputPicker(): Boolean {
        val candidates = listOf(
            Intent("com.android.tv.action.VIEW_INPUTS"),
            Intent("android.media.tv.action.SETUP_INPUTS"),
            Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI),
            Intent("android.settings.TV_INPUT_SETTINGS"),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return candidates.any { startSafe(it) }
    }

    fun openSoundSettings(): Boolean {
        val candidates = listOf(
            Intent("android.settings.TV_SOUND_SETTINGS"),
            Intent(Settings.ACTION_SOUND_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return candidates.any { startSafe(it) }
    }

    fun openNetworkSettings(): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_WIFI_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return candidates.any { startSafe(it) }
    }

    fun openAllSettings(): Boolean {
        return startSafe(Intent(Settings.ACTION_SETTINGS))
    }

    fun applySleepTimer(minutes: Int?): SleepTimerApplyResult {
        val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        if (minutes == null) {
            if (canWrite) {
                val orig = prefs.getSavedOriginalScreenTimeout()
                if (orig != null) {
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            Settings.System.SCREEN_OFF_TIMEOUT,
                            orig
                        )
                    }
                    prefs.clearOriginalScreenTimeout()
                }
            }
            return SleepTimerApplyResult.Cancelled
        }

        if (canWrite) {
            val applied = runCatching {
                if (prefs.getSavedOriginalScreenTimeout() == null) {
                    val current = Settings.System.getInt(
                        context.contentResolver,
                        Settings.System.SCREEN_OFF_TIMEOUT,
                        30 * 60 * 1000
                    )
                    prefs.saveOriginalScreenTimeout(current)
                }
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_OFF_TIMEOUT,
                    minutes * 60 * 1000
                )
            }.getOrDefault(false)
            if (applied) {
                return SleepTimerApplyResult.AppliedSystemTimeout(minutes)
            }
        }

        openSleepSystemSettings()
        return SleepTimerApplyResult.OpenedSystemSettings
    }

    fun openSleepSystemSettings(): Boolean {
        val candidates = listOf(
            Intent("com.android.tv.settings.ENERGY_SAVER"),
            Intent("android.settings.ENERGY_SAVER_SETTINGS"),
            Intent(Settings.ACTION_DREAM_SETTINGS),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return candidates.any { startSafe(it) }
    }

    fun getVolumePercent(): Int {
        return runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            ((current * 100f) / max).toInt().coerceIn(0, 100)
        }.getOrDefault(0)
    }

    fun getNetworkStatusLabel(): String {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return ""
            val active = cm.activeNetwork ?: return context.getString(R.string.network_offline)
            val caps = cm.getNetworkCapabilities(active) ?: return context.getString(R.string.network_offline)
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                    context.getString(R.string.network_ethernet_connected)
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                    context.getString(R.string.network_wifi_connected)
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ->
                    context.getString(R.string.network_connected)
                else -> context.getString(R.string.network_offline)
            }
        }.getOrDefault("")
    }

    private fun startSafe(intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun inputSortRank(type: Int): Int = when (type) {
        TvInputInfo.TYPE_HDMI -> 0
        TvInputInfo.TYPE_TUNER -> 1
        TvInputInfo.TYPE_DISPLAY_PORT -> 2
        TvInputInfo.TYPE_COMPONENT -> 3
        TvInputInfo.TYPE_COMPOSITE -> 4
        else -> 5
    }

    private fun defaultTypeLabel(type: Int): String = when (type) {
        TvInputInfo.TYPE_HDMI -> context.getString(R.string.input_type_hdmi)
        TvInputInfo.TYPE_TUNER -> context.getString(R.string.input_type_tuner)
        TvInputInfo.TYPE_DISPLAY_PORT -> context.getString(R.string.input_type_display_port)
        TvInputInfo.TYPE_COMPOSITE -> context.getString(R.string.input_type_composite)
        TvInputInfo.TYPE_COMPONENT -> context.getString(R.string.input_type_component)
        TvInputInfo.TYPE_VGA -> context.getString(R.string.input_type_vga)
        else -> context.getString(R.string.input_type_generic)
    }
}
