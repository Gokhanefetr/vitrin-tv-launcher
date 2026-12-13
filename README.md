# Vitrin — Android TV için reklamsız, hızlı ve şık ana ekran

![Vitrin ana ekran](docs/ekran.png)

**Vitrin**, Android TV ve Google TV cihazlar için geliştirilmiş; reklam, öneri kalabalığı ve ağır animasyonlar olmadan doğrudan izlemek istediğin içeriğe odaklanan hafif bir ana ekran (launcher) uygulamasıdır.

## Özellikler

- **Devam et kartı:** Son açtığın uygulamayı ana ekranın merkezinde büyük kart olarak öne çıkarır; tek `OK` tuşuyla kaldığın yerden devam edersin.
- **Favoriler satırı:** 16:9 büyük TV kutucukları. Uzun basarak (veya kumandada `MENU` tuşuyla) sola/sağa taşıyabilir ya da favoriden çıkarabilirsin.
- **Canlı saat ve hava durumu:** Üst şeritte Türkçe saat/tarih ve Open-Meteo üzerinden (kayıt ve anahtar gerektirmeden) anlık sıcaklık ve hava durumu bilgisi. 30 dakika önbellekli çalışır; internet yoksa son değeri korur, hata ekranı göstermez.
- **Hızlı ayarlar paneli:** Sağdan kayan çekmece içinde giriş kaynakları (HDMI / Uydu), arka plan seçimi, ses düzeyi, uyku zamanlayıcısı (`15 / 30 / 60 / 90 dk`), ağ durumu ve sistem ayarlarına tek tıkla erişim.
- **Fotoğraflı ve slayt arka plan:** Düz koyu degrade (odaktaki uygulamanın renginden hafif ortam tonuyla), tek fotoğraf veya her 10 dakikada bir yumuşak geçişle değişen slayt modu.
- **Kumanda (D-pad) odaklı tasarım:** Tüm ekranlar ve paneller TV kumandası için tasarlanmıştır. Geri tuşu açık panelleri kapatır, ana ekrandan yanlışlıkla çıkmaz.
- **R8 + Baseline Profile ile yüksek hız:** Jetpack Compose for TV, tam R8 kod/kaynak küçültme ve gömülü ART Baseline Profile ile ~1,8 MB tek DEX boyutunda hızlı açılış ve akıcı gezinme.

## Performans Notu

Gerçek bir Google TV cihazında (Android 14) fotoğraf arka planı aktifken yapılan `dumpsys gfxinfo` ölçümünde:

- **Takılan kare (janky frames):** `%4,4`
- **Medyan kare süresi (50. yüzdelik):** `22 ms`

Fotoğraflar `Dispatchers.IO` üzerinde ekran çözünürlüğünde (en fazla `1920×1080`) okunabilirlik katmanıyla tek seferde `RGB_565` bitmap olarak hazırlanır ve odak değişimlerinde arka plan yeniden oluşturulmadan izole GPU katmanında çizilir.

## Kurulum

1. **Releases** sayfasından en güncel `vitrin.apk` dosyasını indir.
2. TV'de USB/Ağ hata ayıklamayı açıp bilgisayardan ADB ile bağlan ve uygulamayı kur:

```bash
adb install vitrin.apk
```

3. Vitrin'i varsayılan ana ekran (Home) olarak ayarla:

```bash
adb shell cmd package set-home-activity app.vitrin.tv/.MainActivity
```

### Varsayılan Ana Ekrana Geri Dönme

İstediğin zaman Google TV / Android TV'nin kendi ana ekranına tek komutla dönebilirsin:

```bash
# Google TV için
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity

# Klasik Android TV için
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

Alternatif olarak Vitrin'i kaldırdığında sistem otomatik olarak önceki varsayılan ana ekrana döner:

```bash
adb uninstall app.vitrin.tv
```

## Kendi Fotoğrafını Ekleme

Depolama izni gerekmeden kendi duvar kağıtlarını (`.jpg`, `.jpeg`, `.png`, `.webp`) uygulamanın özel klasörüne gönderebilirsin:

```bash
adb push foto.jpg /sdcard/Android/data/app.vitrin.tv/files/duvar/
```

1. Klasör, Vitrin ilk kez açıldığında otomatik olarak oluşturulur (henüz yoksa `adb shell mkdir -p /sdcard/Android/data/app.vitrin.tv/files/duvar` ile oluşturabilirsin).
2. Ana ekranda **Hızlı ayarlar → Arka plan** bölümünden **Fotoğraf** veya **Slayt (her 10 dk değişir)** modunu seç.
3. En iyi görünüm için 16:9 yatay fotoğraflar önerilir.

## Hava Durumu Konumu Ayarı

Konum bilgisi kaynak kodda sabit değildir. `local.properties` dosyasında özel bir değer verilmezse varsayılan olarak **İstanbul (`41.01`, `28.97`)** kullanılır.

Kendi şehrini tanımlamak için proje kökündeki `local.properties` dosyasına (bu dosya `.gitignore` içindedir, sürüme girmez) şu satırları ekle ve yeniden derle:

```properties
weather.city=Ankara
weather.lat=39.93
weather.lon=32.85
```

Değerler derleme sırasında `BuildConfig.WEATHER_CITY`, `BuildConfig.WEATHER_LAT` ve `BuildConfig.WEATHER_LON` alanlarına aktarılır.

## Kaynaktan Derleme

Gereksinimler: **JDK 17+** ve **Android SDK** (`compileSdk 36`, `minSdk 28`).

```bash
./gradlew assembleRelease
```

Windows PowerShell üzerinde:

```powershell
.\gradlew.bat assembleRelease
```

Derlenen APK dosyası `app/build/outputs/apk/release/app-release.apk` yolunda oluşur.

## Yol Haritası

- [ ] Uygulama içi ayarlardan şehir/koordinat seçimi
- [ ] İngilizce / Türkçe çoklu dil desteği
- [ ] Üst şeritte saat ve hava durumunu isteğe bağlı gizleme
- [ ] Kişiselleştirilebilir kart yoğunluğu ve favori grupları

## Katkı

Hata bildirimleri, özellik önerileri ve Pull Request'ler memnuniyetle karşılanır. Değişiklik göndermeden önce `./gradlew assembleRelease` komutunun hatasız tamamlandığından emin ol.

---

## Lisans

Copyright (C) 2026 Gokhanefetr. Vitrin [GNU GPL v3.0](LICENSE) ile lisanslanmıştır: kodu kullanabilir, inceleyebilir ve geliştirebilirsin; ancak Vitrin'den türetilen ve dağıtılan her uygulama da kaynak koduyla birlikte GPL-3.0 altında açık olmalı ve orijinal projeye atıf yapmalıdır. Kapalı kaynak/ücretli kopyalar lisansı ihlal eder.

## English

**Vitrin** is a clean, ad-free, fast, and remote-first launcher for Android TV and Google TV, built with Jetpack Compose for TV.

### Highlights

- **Continue card:** Jump straight back into your last opened app with a single `OK` press.
- **Favorites row:** 16:9 TV tiles with long-press (or remote `MENU`) reordering and management.
- **Clock & weather:** Live date/time and keyless Open-Meteo weather with 30-minute caching and silent offline fallback.
- **Quick settings drawer:** Slide-over access to TV inputs (HDMI / Live TV), wallpaper modes, volume, sleep timer, network status, and system settings.
- **Photo & slideshow wallpapers:** Supports dark ambient gradient, single photo, and 10-minute crossfade slideshow modes.
- **Performance:** Optimized with R8 full mode, resource shrinking, and an embedded ART Baseline Profile (~1.8 MB single-DEX APK). Measured at **4.4% janky frames** and **22 ms median frame time** in photo mode on a real Google TV device.

### Installation & Usage

```bash
# Install APK from Releases
adb install vitrin.apk

# Set Vitrin as the default Home launcher
adb shell cmd package set-home-activity app.vitrin.tv/.MainActivity

# Push custom wallpapers (.jpg, .jpeg, .png, .webp) - "duvar" means "wallpaper"
adb push photo.jpg /sdcard/Android/data/app.vitrin.tv/files/duvar/

# Revert to Google TV default launcher
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
```

### Weather Location & Building

By default, Vitrin uses **Istanbul (`41.01`, `28.97`)**. To set your own city before building, add the following to your local `local.properties` (ignored by Git):

```properties
weather.city=Istanbul
weather.lat=41.01
weather.lon=28.97
```

Then build the release APK with JDK 17+ and Android SDK (`compileSdk 36`):

```bash
./gradlew assembleRelease
```

### License

Copyright (C) 2026 Gokhanefetr. Licensed under the [GNU GPL v3.0](LICENSE): you may use, study and modify Vitrin, but any distributed derivative must also be released as open source under GPL-3.0 with credit to the original project.
