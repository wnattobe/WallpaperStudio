# Wallpaper Studio — 24 Kasım 2026 Güncelleme Doğrulama Raporu

Cihaz: **Samsung Galaxy S20 FE — SM-G780G**, ADB serial `RF8T31E6J1J` (Android 13, 1080×2400, 480 dpi, `font_scale=1.1`).
İkinci bağlı cihaz (SM-S901E / `R5CT90ERNCD`) kullanılmadı.

## 1. Yapılan değişiklikler

1. **Otomatik değiştirme yalnızca müze fotoğraflarını kullanıyor.**
   - `AutoChangeSource.MUSEUM` ("Müze fotoğrafları") eklendi, varsayılan kaynak yapıldı.
   - Eski `DAILY_ART` değeri okunurken `MUSEUM`'a göç ediliyor; worker'da da aynı müze yolu çalışıyor. Mevcut kurulumlar paketlenmiş örnekleri değil müze eserlerini döndürüyor.
   - `MuseumRotation` sadece gerçek müze sağlayıcılarını seçiyor (Met, Cleveland, NGA, Art Institute, V&A). Wikimedia/Openverse görsel arama kaynakları dahil edilmiyor.
   - Worker seçilen eseri `ArtworkMediaStore` ile indirip `ArtworkWallpaperApplier` ile uyguluyor; en fazla dört aday deneniyor, başarısızlıkta `Result.retry()`.
2. **Ana ekrana "Müze Fotoğrafları" bölümü eklendi.** Yatay kart listesi + "Tümünü gör"; kartlar eser detayına açılıyor. Yükleme sırasında ilerleme göstergesi, gerçek hata durumunda açıklama gösteriliyor.
3. **UI hataları düzeltildi.**
   - Müze API'lerinden gelen HTML parçaları (`<div class="fn">…`) temizleniyor: `MuseumText.cleanMuseumText()` etiketleri söküyor/entity çözüyor, `cleanArtistName()` "(Amerikan, 1824–1879)" gibi katalog eklerini kaldırıyor.
   - Kartlar `heightIn(min=…)` kullanıyor; sanatçı ve kaynak/tarih 2 satıra kadar sarılıyor. Filtre chip'leri tek satır + ellipsis; arama yer tutucusu kısaltıldı. `font_scale=1.1` olmasına rağmen isimler taşmıyor.
4. **Mevcut özellikler korundı:** favoriler, koleksiyonlar, Canlı/3D, tema, Photo Picker, manuel uygulama ve debug QA kancası değiştirilmedi.

## 2. Derleme ve test komutları

```powershell
.\gradlew.bat --version
.\gradlew.bat clean --no-daemon
.\gradlew.bat testDebugUnitTest --no-daemon
.\gradlew.bat lintDebug --no-daemon
.\gradlew.bat assembleDebug --no-daemon
adb -s RF8T31E6J1J install -r artifacts\release\WallpaperStudio-debug.apk
```

Sonuçlar: dört Gradle komutu da **BUILD SUCCESSFUL**; **30/30 birim testi geçti**; lint **0 error**; kurulum **Success**.
Loglar: `artifacts/build-logs/08-final-*.log`, `artifacts/build-logs/07-museum-requests.log`.

APK: `artifacts/release/WallpaperStudio-debug.apk`
SHA-256: `9E0B25FDB9AF093D846D5C0EDC4F0C60D86DF54681A4CD75131F2455FB81259A`

## 3. S20 FE gerçek cihaz doğrulaması

| Test | Sonuç | Kanıt |
|---|---|---|
| Ana ekran müze bölümü | PASS | `25-home-museum.png`, `26-home-museum-wait.png`, `29-after-back.png` — gerçek Van Gogh/Monet eserleri, isimler 2 satırda |
| Müze galerisi, arama, filtreler | PASS | `27-museum-gallery-fixed.png`, `35-gallery-check.png` |
| HTML kaçağı | PASS | `33-vam-search-clean.png`, `34-final-clean-names.png`, `36-final-vam-clean.png` — "William Morris Hunt" tam görünüyor, `<div class=…` yok; `VamMapperTest` birim testi de geçti |
| Otomatik değiştirme kaynağı | PASS | `30-auto-museum.png` — "Müze fotoğrafları", açıklama, Açık, 6 saat |
| Otomatik değiştirmenin gerçek müze eseri uygulaması | PASS | Logcat: `Applied museum artwork nga:46626 to HOME` ve `Worker result SUCCESS`; `dumpsys wallpaper` ID 86 → 87; ana ekran duvar kağıdı müze tablosu (`34-final-clean-names.png`) |
| Çökme / FATAL EXCEPTION | PASS | İlgili Logcat filtresi boş; yeniden başlatmada `topResumedActivity=com.wallpaperstudio.app/.MainActivity` |

Not: Oturum sırasında başka bir ADB istemcisi cihazı dönemsel olarak ORBIT launcher / app drawer'a aldı. Bazı ekran görüntüleri bu yüzden alınamadı; testler tekrar edilerek doğrulandı, doğrulanamayanlar PASS işaretlenmedi.

## 4. Bilinen sınırlamalar

- Müze otomatik değiştirmesi her çalıştırmada ağdan tam çözünürlüklü görsel indirir; çevrimdışıyken `Result.retry()` döner, WorkManager daha sonra tekrar dener.
- Filtre chip'leri yatay listede kaydırılabilir; çok uzun sanatçı adları tek satırda ellipsis ile kısalır, detay ekranında tam ad görünür.
- "Müze fotoğrafları" kaynağında kullanıcı elle eser seçmez; eser seçimi/filtreleme galeride mevcuttur.

Ekran görüntüleri: `artifacts/device-test/screenshots/25…36-*.png`.
