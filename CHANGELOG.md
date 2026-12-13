# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.3.0] - Unreleased

### Added
- Full English (default, `values/strings.xml`) and Turkish (`values-tr/strings.xml`) localization for all UI strings, notices, system telemetry labels, and WMO weather conditions.
- Device locale-aware date, time (12h/24h), and alphabetical app sorting using `Locale.getDefault()`.
- Standard `wallpapers` directory (`/sdcard/Android/data/app.vitrin.tv/files/wallpapers/`) for custom photo and slideshow backgrounds.
- Bilingual documentation (`README.md` in English, `README.tr.md` in Turkish), social preview artwork, community health files (`CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`), GitHub issue/PR templates, and GitHub Actions build/release workflows.

### Changed
- Kept full backward compatibility with the legacy `duvar` wallpaper folder: existing photos in `files/duvar/` continue to be scanned alongside `files/wallpapers/`.
- Renamed documentation screenshot from `docs/ekran.png` to `docs/screenshot.png`.

## [1.2.0] - 2026-12-13

### Added
- Initial public open-source release of **Vitrin** (`app.vitrin.tv`) under the GNU GPL v3.0 license.
- Remote-first Android TV / Google TV home screen built with Kotlin and Jetpack Compose for TV (`minSdk 28`).
- **Continue** hero card for instant relaunch of the last opened app.
- **Favorites** row with 16:9 tiles and long-press / `MENU` reordering and removal.
- **All Apps** 5-column grid overlay with favorite toggling and automatic package change detection.
- **Quick Settings** slide-over drawer with TV input sources (HDMI / Live TV), wallpaper controls, volume/sound settings, sleep timer (`15 / 30 / 60 / 90 min`), network status, and system settings.
- Pre-baked `1920×1080` `RGB_565` photo and 10-minute crossfade slideshow wallpaper engine with isolated GPU background layer (measured at 4.4% janky frames and 22 ms median frame time on Google TV, Android 14).
- Keyless Open-Meteo weather indicator with 30-minute caching and compile-time city/coordinate configuration via `local.properties`.
- R8 full mode, resource shrinking, and embedded ART Baseline Profile (~1.8 MB single-DEX APK).
