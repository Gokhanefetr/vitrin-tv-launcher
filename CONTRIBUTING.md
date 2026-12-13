# Contributing to Vitrin

Thank you for your interest in contributing to **Vitrin**! Contributions of all kinds — bug reports, translations, documentation improvements, performance fixes, and new features — are welcome.

By participating in this project, you agree to abide by our [Code of Conduct](CODE_OF_CONDUCT.md).

## Ways to Contribute

- **Report a bug:** Open an issue using the [Bug Report](.github/ISSUE_TEMPLATE/bug_report.yml) template with your TV model, Android version, and steps to reproduce.
- **Suggest a feature:** Open an issue using the [Feature Request](.github/ISSUE_TEMPLATE/feature_request.yml) template. Keep in mind Vitrin's core goal: fast, ad-free, remote-first simplicity.
- **Add or improve translations:** String resources live in `app/src/main/res/values/strings.xml` (English default) and `app/src/main/res/values-tr/strings.xml` (Turkish). Adding new `values-<lang>/strings.xml` locales is always welcome.
- **Submit code:** Fork the repository, create a feature branch, and open a pull request.

## Development Setup

### Requirements

- **JDK 17+**
- **Android SDK** (`compileSdk 36`, `minSdk 28`)
- Optional: An Android TV / Google TV device or Android TV emulator for D-pad testing

### Optional Weather Configuration

You do not need any API keys to build or run Vitrin. By default, weather uses Istanbul (`41.01`, `28.97`). To test with another city locally, add these lines to your git-ignored `local.properties`:

```properties
weather.city=Berlin
weather.lat=52.52
weather.lon=13.405
```

Never commit `local.properties`, keystores, personal IP addresses, or personal paths.

### Building Locally

```bash
./gradlew assembleRelease
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleRelease
```

## Coding & Design Guidelines

- Follow `.editorconfig` and official Kotlin formatting (`kotlin.code.style=official`).
- **Keep D-pad navigation first-class:** Every interactive element must be reachable with a standard TV remote (`Up / Down / Left / Right / OK / Back`) and preserve clear focus restoration when overlays close.
- **Protect frame pacing:** Avoid per-frame blur, heavy alpha overdraw over wallpapers, or unnecessary recompositions in `LauncherScreen` and `WallpaperBackgroundLayer`.
- **Localize all user-facing strings:** Place new UI text in `values/strings.xml` and keep `values-tr/strings.xml` in sync.
- **Keep dependencies minimal:** Vitrin aims to remain small and fast (~1.8 MB single-DEX APK).

## Pull Request Checklist

Before opening a pull request:

1. Verify `./gradlew assembleRelease` succeeds with zero errors and warnings.
2. Confirm any new user-visible strings are added to `values/strings.xml` (and `values-tr/strings.xml` where possible).
3. Update `CHANGELOG.md` and `README.md` / `README.tr.md` if user-facing behavior changes.
4. Keep commits focused and descriptive.

## License

By contributing to Vitrin, you agree that your contributions will be licensed under the [GNU General Public License v3.0](LICENSE).
