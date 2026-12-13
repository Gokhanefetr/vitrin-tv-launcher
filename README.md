<p align="center">
  <strong>English</strong> | <a href="README.tr.md">Türkçe</a>
</p>

<h1 align="center">Vitrin</h1>

<p align="center">
  Fast, ad-free home screen for Android TV and Google TV.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License: GPL-3.0"></a>
  <a href="https://github.com/Gokhanefetr/vitrin-tv-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/Gokhanefetr/vitrin-tv-launcher?label=release" alt="Latest Release"></a>
  <img src="https://img.shields.io/badge/Platform-Android%20TV%20%7C%20Google%20TV-3DDC84?logo=android&logoColor=white" alt="Android TV">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-TV%20Material3-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/minSdk-28%20(Android%209)-555555" alt="minSdk 28">
</p>

<p align="center">
  <img src="docs/screenshot.png" alt="Vitrin home screen on Android TV" width="100%">
</p>

---

## Why Vitrin?

- **No ads or recommendation clutter:** Launches straight into your apps without sponsored rows, auto-playing trailers, or promotional banners.
- **Built for TV remotes:** Designed around D-pad navigation with clear focus states, instant Back handling, and zero accidental exits from the home screen.
- **Smooth photo wallpapers:** Custom backgrounds are pre-composited once off the UI thread so browsing favorites stays fluid even on modest TV hardware.
- **Open source and privacy-minded:** No accounts, no telemetry, and no API keys required. Weather uses keyless Open-Meteo requests with offline caching.

## Features

- **Continue card:** Highlights your most recently opened app at the top of the home screen so a single `OK` press picks up where you left off.
- **Favorites row:** Large 16:9 TV tiles. Long-press `OK` (or press `MENU` on the remote) to move tiles left/right or remove them.
- **All Apps overlay:** 5-column alphabetically sorted grid of Leanback and standard apps with a favorite badge and quick long-press toggling.
- **Quick Settings drawer:** Slide-over panel for TV input sources (HDMI / Live TV), wallpaper mode switching, audio volume and sound settings, sleep timer (`15 / 30 / 60 / 90 min`), network status, and Android TV system settings.
- **Ambient gradient, photo, and slideshow wallpapers:** Choose between a dark ambient gradient tinted by the focused app, a single custom photo, or a 10-minute crossfade slideshow.
- **Locale-aware clock, date, and weather:** Displays time and date in your device locale alongside cached Open-Meteo temperature and weather conditions. Falls back silently when offline.
- **Bilingual UI:** Automatically adapts to English (default) and Turkish based on the device language.

## Performance

Measured on a real **Google TV (Android 14)** device with photo wallpaper mode active using `adb shell dumpsys gfxinfo app.vitrin.tv`:

| Metric | Value | Notes |
| --- | --- | --- |
| Janky frames | **4.4%** | Photo wallpaper mode active during D-pad navigation |
| Median frame time (50th percentile) | **22 ms** | Real Google TV (Android 14) |
| Release APK size | **~1.8 MB** | Single DEX with R8 full mode, resource shrinking, and embedded ART Baseline Profile |

Wallpapers are decoded on `Dispatchers.IO`, center-cropped to screen resolution (up to `1920×1080`), and baked once with their readability scrim into an opaque `RGB_565` bitmap. The wallpaper layer is isolated from focus state so D-pad navigation does not recompose the background.

## Installation

> **Note on APK signing:** Prebuilt APKs published under [Releases](https://github.com/Gokhanefetr/vitrin-tv-launcher/releases) are currently **debug-signed** (Android's standard debug keystore). Because of this, you may need to uninstall a previous build signed with a different key before installing, or build and sign your own APK from source.

1. Download the latest `vitrin-*.apk` from the [Releases](https://github.com/Gokhanefetr/vitrin-tv-launcher/releases) page.
2. Enable **Developer options** and **USB / Network debugging** on your Android TV / Google TV device.
3. Connect over ADB and install the APK:

```bash
adb connect <TV_IP>:5555
adb install vitrin-1.3.0.apk
```

## Set as Default Launcher / Revert

Set Vitrin as the default Home screen:

```bash
adb shell cmd package set-home-activity app.vitrin.tv/.MainActivity
```

Revert to the stock launcher at any time:

```bash
# Google TV
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity

# Classic Android TV
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

Uninstalling Vitrin also restores the previous default launcher automatically:

```bash
adb uninstall app.vitrin.tv
```

## Custom Wallpapers

Vitrin reads custom wallpapers (`.jpg`, `.jpeg`, `.png`, `.webp`) from its app-specific external directory, requiring no extra storage permissions:

```bash
adb push photo.jpg /sdcard/Android/data/app.vitrin.tv/files/wallpapers/
```

1. The `wallpapers` folder is created automatically on first launch (or create it manually with `adb shell mkdir -p /sdcard/Android/data/app.vitrin.tv/files/wallpapers`).
2. Open **Quick settings → Wallpaper** on the home screen and choose **Photo** or **Slideshow (every 10 min)**.
3. 16:9 landscape images are recommended for best framing.

> **Backward compatibility:** If you already placed photos in the legacy `duvar` folder (`/sdcard/Android/data/app.vitrin.tv/files/duvar/`), Vitrin continues to read them automatically.

## Configuration (Weather Location)

No personal location is hardcoded in the repository. When no override is provided, Vitrin defaults to **Istanbul (`41.01`, `28.97`)**.

To configure your own city before building, add these properties to `local.properties` in the project root (ignored by Git):

```properties
weather.city=London
weather.lat=51.507
weather.lon=-0.128
```

These values are injected at compile time into `BuildConfig.WEATHER_CITY`, `BuildConfig.WEATHER_LAT`, and `BuildConfig.WEATHER_LON`. Weather data is fetched from [Open-Meteo](https://open-meteo.com/) with `timezone=auto` and cached locally for 30 minutes.

## Build from Source

Requirements: **JDK 17+** and **Android SDK** (`compileSdk 36`, `minSdk 28`).

Linux / macOS:

```bash
./gradlew assembleRelease
```

Windows PowerShell:

```powershell
.\gradlew.bat assembleRelease
```

The compiled APK is generated at `app/build/outputs/apk/release/app-release.apk`.

## Roadmap

- [x] English and Turkish localization (`values` / `values-tr`)
- [x] Standard `wallpapers` directory with legacy `duvar` compatibility
- [ ] In-app city and coordinate picker for weather
- [ ] Optional toggle to hide clock and weather in the top bar
- [ ] Configurable tile density and custom favorite groups
- [ ] Release signing key setup for seamless Play/GitHub upgrades

## Contributing

Bug reports, feature ideas, and pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and our [Code of Conduct](CODE_OF_CONDUCT.md) before getting started. To report a security vulnerability privately, see [SECURITY.md](SECURITY.md).

## License

Copyright (C) 2026 Gokhanefetr.

Vitrin is licensed under the [GNU General Public License v3.0](LICENSE). You are free to use, study, modify, and redistribute it under the terms of the GPL-3.0; any distributed derivative must also be released as open source under GPL-3.0 with attribution to the original project.
