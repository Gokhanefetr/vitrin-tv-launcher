<p align="center">
  <a href="README.md">English</a> | <strong>Türkçe</strong>
</p>

<h1 align="center">Vitrin</h1>

<p align="center">
  Android TV ve Google TV için hızlı, reklamsız ana ekran.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="Lisans: GPL-3.0"></a>
  <a href="https://github.com/Gokhanefetr/vitrin-tv-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/Gokhanefetr/vitrin-tv-launcher?label=s%C3%BCr%C3%BCm" alt="Son Sürüm"></a>
  <img src="https://img.shields.io/badge/Platform-Android%20TV%20%7C%20Google%20TV-3DDC84?logo=android&logoColor=white" alt="Android TV">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-TV%20Material3-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/minSdk-28%20(Android%209)-555555" alt="minSdk 28">
</p>

<p align="center">
  <img src="docs/screenshot.png" alt="Android TV üzerinde Vitrin ana ekranı" width="100%">
</p>

---

## Neden Vitrin?

- **Reklam ve öneri kalabalığı yok:** Sponsorlu satırlar, otomatik oynayan fragmanlar veya tanıtım afişleri olmadan doğrudan uygulamalarına açılır.
- **TV kumandası için tasarlandı:** Net odak vurgusu, tutarlı Geri tuşu davranışı ve ana ekrandan yanlışlıkla çıkmayan D-pad odaklı akış sunar.
- **Kasmayan fotoğraflı arka planlar:** Kişisel duvar kağıtları ana iş parçacığı dışında tek seferde hazırlanır; mütevazı TV donanımlarında dahi akıcı gezinme sağlar.
- **Açık kaynak ve gizlilik odaklı:** Hesap, telemetri veya API anahtarı gerektirmez. Hava durumu anahtarsız Open-Meteo üzerinden çevrimdışı önbellekle çalışır.

## Özellikler

- **Devam et kartı:** Son açtığın uygulamayı ana ekranın üstünde öne çıkarır; tek `OK` tuşuyla kaldığın yerden devam edersin.
- **Favoriler satırı:** Büyük 16:9 TV kutucukları. `OK` tuşuna uzun basarak (veya kumandada `MENU` ile) sola/sağa taşıyabilir ya da favoriden çıkarabilirsin.
- **Tüm Uygulamalar görünümü:** Leanback ve standart uygulamaları alfabetik sıralayan 5 sütunlu ızgara, favori yıldız rozeti ve uzun basarak hızlı favori ekleme/çıkarma.
- **Hızlı Ayarlar çekmecesi:** TV giriş kaynakları (HDMI / Uydu), arka plan modu seçimi, ses düzeyi ve ses ayarları, uyku zamanlayıcısı (`15 / 30 / 60 / 90 dk`), ağ durumu ve sistem ayarlarına tek panelden erişim.
- **Ortam degradeli, fotoğraflı ve slayt arka planlar:** Odaktaki uygulamanın tonuna uyumlu koyu degrade, tek fotoğraf veya her 10 dakikada bir yumuşak geçiş yapan slayt modu.
- **Cihaz diline uyumlu saat, tarih ve hava durumu:** Saat/tarih biçimini cihaz diline göre gösterir; Open-Meteo sıcaklık ve hava durumu bilgisi 30 dakika önbellekli çalışır, internet yoksa sessizce son değeri korur.
- **İki dilli arayüz:** Cihaz diline göre otomatik olarak İngilizce (varsayılan) ve Türkçe desteği sunar.

## Performans

Gerçek bir **Google TV (Android 14)** cihazında fotoğraf arka planı aktifken `adb shell dumpsys gfxinfo app.vitrin.tv` ile ölçülen değerler:

| Ölçüm | Değer | Not |
| --- | --- | --- |
| Takılan kare (janky frames) | **%4,4** | Fotoğraf modu aktifken D-pad gezintisi |
| Medyan kare süresi (50. yüzdelik) | **22 ms** | Gerçek Google TV (Android 14) |
| Release APK boyutu | **~1,8 MB** | R8 full mode, kaynak küçültme ve gömülü ART Baseline Profile ile tek DEX |

Duvar kağıtları `Dispatchers.IO` üzerinde ekran çözünürlüğüne (en fazla `1920×1080`) center-crop edilir ve okunabilirlik katmanıyla birlikte tek seferde opak `RGB_565` bitmap olarak hazırlanır. Arka plan katmanı odak durumundan yalıtıldığı için D-pad gezintisinde yeniden oluşturulmaz.

## Kurulum

> **APK imzalama notu:** [Releases](https://github.com/Gokhanefetr/vitrin-tv-launcher/releases) sayfasında paylaşılan hazır APK dosyaları şu anda **debug-signed** (Android'in standart debug anahtarı ile imzalı) olarak üretilmektedir. Farklı bir anahtarla imzalanmış eski bir sürüm yüklüyse güncellemeden önce kaldırmanız veya APK'yı kendi anahtarınızla kaynaktan derlemeniz gerekebilir.

1. [Releases](https://github.com/Gokhanefetr/vitrin-tv-launcher/releases) sayfasından en güncel `vitrin-*.apk` dosyasını indir.
2. Android TV / Google TV cihazında **Geliştirici seçenekleri** ve **USB / Ağ hata ayıklama** ayarını aç.
3. ADB ile bağlanıp APK'yı kur:

```bash
adb connect <TV_IP>:5555
adb install vitrin-1.3.0.apk
```

## Varsayılan Ana Ekran Yapma / Geri Dönme

Vitrin'i varsayılan ana ekran (Home) olarak ayarla:

```bash
adb shell cmd package set-home-activity app.vitrin.tv/.MainActivity
```

İstediğin zaman sistemin kendi ana ekranına geri dön:

```bash
# Google TV için
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity

# Klasik Android TV için
adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
```

Vitrin'i kaldırdığında da sistem otomatik olarak önceki varsayılan ana ekrana döner:

```bash
adb uninstall app.vitrin.tv
```

## Özel Duvar Kağıtları

Vitrin, ek depolama iznine gerek duymadan kendi uygulama klasöründeki `.jpg`, `.jpeg`, `.png` ve `.webp` dosyalarını okur:

```bash
adb push foto.jpg /sdcard/Android/data/app.vitrin.tv/files/wallpapers/
```

1. `wallpapers` klasörü ilk açılışta otomatik oluşturulur (henüz yoksa `adb shell mkdir -p /sdcard/Android/data/app.vitrin.tv/files/wallpapers` ile oluşturabilirsin).
2. Ana ekranda **Hızlı ayarlar → Arka plan** bölümünden **Fotoğraf** veya **Slayt (her 10 dk değişir)** modunu seç.
3. En iyi görünüm için 16:9 yatay görseller önerilir.

> **Geriye uyumluluk:** Daha önce eski `duvar` klasörüne (`/sdcard/Android/data/app.vitrin.tv/files/duvar/`) fotoğraf eklediysen Vitrin bu klasördeki görselleri de otomatik olarak okumaya devam eder.

## Yapılandırma (Hava Durumu Konumu)

Repoda sabit kişisel konum bulunmaz. Özel bir ayar yapılmazsa varsayılan olarak **Istanbul (`41.01`, `28.97`)** kullanılır.

Kendi şehrini tanımlamak için proje kökündeki `local.properties` dosyasına (Git tarafından yok sayılır) şu satırları ekle ve yeniden derle:

```properties
weather.city=Ankara
weather.lat=39.93
weather.lon=32.85
```

Değerler derleme sırasında `BuildConfig.WEATHER_CITY`, `BuildConfig.WEATHER_LAT` ve `BuildConfig.WEATHER_LON` alanlarına aktarılır. Hava durumu [Open-Meteo](https://open-meteo.com/) üzerinden `timezone=auto` parametresiyle alınır ve 30 dakika boyunca yerel önbellekte tutulur.

## Kaynaktan Derleme

Gereksinimler: **JDK 17+** ve **Android SDK** (`compileSdk 36`, `minSdk 28`).

Linux / macOS:

```bash
./gradlew assembleRelease
```

Windows PowerShell:

```powershell
.\gradlew.bat assembleRelease
```

Derlenen APK dosyası `app/build/outputs/apk/release/app-release.apk` yolunda oluşur.

## Yol Haritası

- [x] İngilizce ve Türkçe dil desteği (`values` / `values-tr`)
- [x] Standart `wallpapers` klasörü ve eski `duvar` klasörüyle geriye uyumluluk
- [ ] Uygulama içi hava durumu şehir/koordinat seçimi
- [ ] Üst şeritte saat ve hava durumunu isteğe bağlı gizleme
- [ ] Kişiselleştirilebilir kart yoğunluğu ve favori grupları
- [ ] Sorunsuz güncellemeler için kalıcı release imza anahtarı kurulumu

## Katkı

Hata bildirimleri, özellik önerileri ve Pull Request'ler memnuniyetle karşılanır. Başlamadan önce [CONTRIBUTING.md](CONTRIBUTING.md) ve [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) dosyalarını inceleyebilirsin. Güvenlik açıklarını özel olarak bildirmek için [SECURITY.md](SECURITY.md) dosyasına bak.

## Lisans

Copyright (C) 2026 Gokhanefetr.

Vitrin, [GNU General Public License v3.0](LICENSE) ile lisanslanmıştır. Kodu GPL-3.0 koşulları altında kullanabilir, inceleyebilir, değiştirebilir ve dağıtabilirsin; Vitrin'den türetilen ve dağıtılan her proje de orijinal projeye atıf yaparak GPL-3.0 altında açık kaynak olarak paylaşılmalıdır.
