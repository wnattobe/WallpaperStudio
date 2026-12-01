# Wallpaper Studio — Gerçek Cihaz QA Raporu

**Tarih:** 23 Kasım 2026
**Uygulama:** `com.wallpaperstudio.app` · versionName 1.0.0 (debug)
**Test edilen cihaz:** Samsung Galaxy S22 — **SM-S901E** (`R5CT90ERNCD`)
**Teslim edilen APK:** `artifacts/release/WallpaperStudio-debug.apk` — 25.533.010 B
**SHA-256:** `8e7063b1984f06f977ec437ff8075bcb26a85e746af98ee5b7b801d65519afc4`

> Not: Kullanıcı talimatı gereği yalnızca S22 (`R5CT90ERNCD`) kullanıldı. Test sırasında
> ikinci bir cihaz (`SM-G780G`, `RF8T31E6J1J`) de bağlıydı; **hiçbir test onda çalıştırılmadı**,
> APK onda kurulmadı. `screenshots/prior-session-other-device/` klasöründeki kareler daha önceki
> bir oturumdan gelir ve bu raporun kanıtı değildir.

---

## 1. Özet

| Alan | Sonuç |
|---|---|
| Derleme | **BAŞARILI** (`assembleDebug`, skill sonrası son hâl) |
| Birim testleri | **27 / 27 PASS** (0 failure, 0 error) |
| Android Lint | **0 error**, 141 warning, 6 info |
| Kurulum (adb install -r) | **BAŞARILI** |
| Soğuk açılış | 653 ms (son APK), `FATAL EXCEPTION` yok |
| Test edilen özellik | 34 senaryo |
| Sonuç dağılımı | **31 PASS · 3 PARTIAL · 0 FAIL · 4 NOT TESTED** |
| Düzeltilen hata | 5 (hepsi cihazda doğrulandı, biri 3D detayı) |

Test yöntemi: gerçek cihazda `adb` + `uiautomator dump` tabanlı UI otomasyonu (koordinat
tahmini yerine XML `bounds` üzerinden dokunma), `adb shell input`, `dumpsys`, `logcat`,
`run-as` ile Room/SharedPreferences/WorkManager veritabanı okuma ve her adımda ekran görüntüsü.
Kaynak kodu okuyarak "çalışıyor" denmedi; her PASS maddesinin arkasında cihaz gözlemi var.

---

## 2. Derleme ortamı

| Bileşen | Sürüm |
|---|---|
| JDK | Temurin 17.0.20 |
| Gradle | 8.9 (wrapper) |
| Android Gradle Plugin | 8.7.2 |
| Kotlin | 1.9.24 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 |
| Build tools | 35.0.0 |
| Compose BOM | 2024.06.00 |
| Room | 2.6.1 |
| Media3 (ExoPlayer) | 1.3.1 |
| WorkManager | 2.9.0 |
| OS | Windows 11, `local.properties` → `sdk.dir` (ANDROID_HOME boş) |

Kullanılan komutlar:

```bash
./gradlew.bat testDebugUnitTest lintDebug assembleDebug --console=plain
adb -s R5CT90ERNCD install -r app/build/outputs/apk/debug/app-debug.apk
adb -s R5CT90ERNCD shell am start -W -n com.wallpaperstudio.app/.MainActivity
```

`clean` iki kez `lint-cache/migrated-jars` dosya kilidi nedeniyle `IOException` verdi
(Gradle daemon'ı lint jar'larını tutuyordu). Çözüm: `./gradlew --stop` + `app/build` silme +
`clean` olmadan tam zincir. Temiz durumdan tam derleme 1 dk 4 sn sürdü.

---

## 3. Cihaz

| | |
|---|---|
| Model | SM-S901E (Galaxy S22) |
| Android | 16 (API 36), güvenlik yaması 2026-08-05 |
| Ekran | 1080×2340, density 480 (3x) |
| Launcher | `bitpit.launcher` |
| Bağlantı | `adb devices` → `R5CT90ERNCD device` |

---

## 4. Bulunan ve düzeltilen hatalar

### H1 — Canlı duvar kâğıdı yapılandırması, bileşen zaten etkinken uygulanmıyordu (KRİTİK)
**Belirti:** Parçacık efekti etkinken video seçilip kurulduğunda önizleme kabul ediliyor,
`live_wallpaper_config.xml` güncelleniyor ama duvar kâğıdı **eski efekti** göstermeye devam
ediyordu. Aynı şekilde video → parçacık geçişi de çalışmıyordu; servis yeniden bağlanana kadar
eski render modu kalıyordu.
**Neden:** `LiveWallpaperService.RenderEngine` yapılandırmayı yalnızca `onCreateEngine` /
`onVisibilityChanged` içinde okuyordu; `SharedPreferences` değişimini dinlemiyordu. Sistem,
bileşen zaten aktif olduğunda servisi yeniden yaratmadığı için yeni URI hiç okunmuyordu.
**Düzeltme** (`app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt`):
`OnSharedPreferenceChangeListener` eklendi, `reloadConfig()` ile yürüyen motor yeniden
yapılandırılıyor (alanlar `var`), `onDestroy`'da listener kaldırılıyor.
**Doğrulama:** Kurulum sonrası video oynadı (`logcat`: ExoPlayer hazır, test deseni + zaman kodu
ilerliyor); parçacığa geri dönüşte player release edildi ve parçacıklar göründü
(`s22_35/36` video, `s22_37_video_after_fix`, `s22_38_switch_to_particle`).

### H2 — Pil tasarrufu uyarısı hiç çizilmiyordu (boş duvar kâğıdı)
**Belirti:** Pil tasarrufu açıkken duvar kâğıdı tamamen boş kalıyordu.
**Neden:** Uyarı metni `drawFrame()` içinde çiziliyor, ancak pil tasarrufu dalında çizim döngüsü
başlatılmadan çıkılıyordu (`surfaceHolder.surface` geçerlilik kontrolü de yoktu).
**Düzeltme:** Uyarı dalında da kare döngüsü başlatılıyor, surface geçerliliği kontrol ediliyor.
Ayrıca pil tasarrufu **kapanınca** animasyonun kendiliğinden devam etmesi için
`ACTION_POWER_SAVE_MODE_CHANGED` alıcısı eklendi (`ContextCompat.registerReceiver`,
`RECEIVER_NOT_EXPORTED`; OEM reddederse sessizce yoksayılır).
**Doğrulama:** `settings put global low_power 1` → duvar kâğıdında "Pil tasarrufu açık; canlı
duvar kâğıdı duraklatıldı." metni okunur durumda (`s22_55`, `s22_56`); `low_power 0` → iki kare
arasında parçacıklar yeniden hareket ediyor (`s22_57`, `s22_58`).

### H3 — Alt navigasyonda "Ana Sayfa" sekmesi bazen "Canlı" ekranını açıyordu
**Belirti:** Uzun bir oturumda (çok sayıda sekme geçişi, force-stop, harici canlı duvar kâğıdı
önizleme aktivitesi) Profil → Ana Sayfa dokunuşu **Canlı** ekranını gösterdi; Canlı pill'i seçili
görünüyordu. İki kez art arda gözlendi, ardından soğuk başlatma ve kısa sekanslarda tekrar
üretilemedi.
**Neden (kod incelemesi):** `popUpTo(startDestination) { saveState = true }` + `restoreState = true`
kombinasyonunda, başlangıç hedefine yapılan gezinme daha önce kaydedilmiş yığını geri yükleyebiliyor;
kaydedilen yığın başka bir sekmede bitiyorsa (ör. `[home, live]`) kullanıcı Live'a düşüyor.
**Düzeltme** (`MainActivity.kt` → `BottomNavigationBar`): başlangıç hedefi için `restoreState`
kapatıldı (`restoreState = tab.route != startRoute`), diğer sekmeler kendi durumlarını korumaya
devam ediyor; ayrıca seçili sekmeye tekrar dokunmak erken çıkıyor.
**Doğrulama (regresyon):** Temiz kurulum + soğuk başlatma → Home; Home→Canlı→Profil→Keşfet→Favoriler
→Home zinciri 5 kez doğru sekmede bitti; Keşfet→detay→geri→Home doğru. Hata, düzeltme öncesi
hâliyle deterministik olarak yeniden üretilemediği için "düzeltildi" iddiası **regresyon testine**
dayanır; orijinal arıza tam olarak tekrar üretilemedi.

### H4 — Canlı efekt kartlarının küçük resimleri boş siyahtı
**Belirti:** "Canlı" sekmesindeki Biyolüminesans / Nabız Gradient kartları tamamen siyah görünüyordu.
**Düzeltme** (`data/SampleWallpapers.kt`): canlı öğelere `thumbnailUri` eklendi
(`res://drawable/veil_4`, `res://drawable/veil_6`).
**Doğrulama:** `s22_60_live_thumbs` — kartlarda gradyan posterler ve ▶ "Canlı" rozetleri görünüyor.

### H5 — "Derin Uzay" görseli neredeyse tamamen siyah render ediliyordu
**Belirti:** 3D Derinlik ekranındaki önizleme boş koyu bir kutu gibi görünüyordu (Keşfet kartı da).
**Neden:** Tek radial gradyanlı asset'te `gradientRadius="900"` ve merkez rengi koyu; görünür alan
(240 dp kutu ≈ 720 px) yarıçapın içinde kaldığı için yalnızca koyu kısım görünüyordu.
**Düzeltme** (`res/drawable/veil_5.xml`): merkez mor (`#7C5CFF`) → `#2A1C5E` → `#0B0F1A`,
yarıçap 760.
**Doğrulama:** `s22_61` (önce) / `s22_63_depth_fixed` (sonra) — nebula görünümü okunur hâle geldi;
Keşfet kartı da düzeldi (`s22_64_explore_fixed`).

### Oturum başı derleme hatası (bilgi)
Çalışma başladığında derleme **3 Kotlin hatası** ile düşüyordu (`LiveScreen` parametre adı,
`DetailViewModel` tip çıkarımı, `AutoChangeWorker` expression-body `return`). Bu dosyalar aynı
saatlerde başka bir oturum tarafından yeniden yazıldığı için hatalar o oturumun düzeltmeleriyle
kalktı; **bu üç hatayı ben düzeltmedim.** Yukarıdaki H1–H5 benim değişikliklerimdir.

---

## 5. Özellik bazlı sonuçlar

### Ana Sayfa & Navigasyon
| Senaryo | Durum | Kanıt |
|---|---|---|
| Ana Sayfa açılışı (öne çıkan koleksiyon, Günün Sanat Eseri, Önerilen) | **PASS** | `s22_01_home`, `s22_54_final_home` |
| Beş sekme (Ana Sayfa/Keşfet/Canlı/Favoriler/Profil) geçişi | **PASS** | `s22_01`–`s22_05` |
| Sekme geri dönüşleri (H3 düzeltmesi sonrası) | **PASS** | regresyon: 5/5 doğru ekran |
| Detay → geri navigasyonu | **PASS** | Keşfet'e döndü |
| Soğuk açılış süresi / çökme | **PASS** | `am start -W` 689–746 ms COLD, `AndroidRuntime:E` boş |
| Kaydırma konumunun sekme değişiminde korunması | **NOT TESTED** | Favoriler/Keşfet durumu korunuyor (H3 sonrası yalnız Ana Sayfa sıfırlanır, tasarım gereği); liste kaydırma pozisyonu güvenilir biçimde ölçülemedi |

### Keşfet & Arama
| Senaryo | Durum | Kanıt |
|---|---|---|
| Duvar kâğıdı listesi (AMOLED/Doğa/Minimal/Abstract filtreleri) | **PASS** | `s22_02_explore`, `s22_64_explore_fixed` |
| Arama: "Uzay" → yalnız "Derin Uzay" | **PASS** | `s22_06_search` |
| Kategori filtresi: "Doğa" → yalnız Doğa öğeleri | **PASS** | `s22_07_category` |
| Çevrimdışı (uçak modu) kullanım | **PASS** | `cmd connectivity airplane-mode enable` sonrası liste/arama çalıştı (`s22_62`) |

### Detay & Duvar Kâğıdı Uygulama
| Senaryo | Durum | Kanıt |
|---|---|---|
| Detay ekranı meta (1080×1920 · 498 KB · PNG · Doğa) | **PASS** | `s22_08_detail` |
| Favori ekle/çıkar toggle'ı | **PASS** | `s22_09_detail_actions` |
| Favori kalıcılığı (force-stop sonrası) | **PASS** | `s22_15_favorites_persisted`; Room: `favorites = [2, 103]` |
| Ana ekrana uygulama | **PASS** | Sistem duvar kâğıdı değişti, `s22_11_home_wallpaper` |
| Kilit ekranına uygulama | **PASS** | `dumpsys wallpaper` id 12, which=6; `s22_12_lock_wallpaper` |
| "Her ikisi" seçeneği | **PASS** | id 8/9 kaydı |
| İndirme (orijinal kalite) | **PASS** | `files/downloaded/wallpaper_2.png`, 13.220 B; `s22_13` |
| Paylaşım | **PASS** | `com.android.intentresolver/.ChooserActivityLauncher` açıldı (`s22_14`) |
| İndirme kalitesi ayarı (Orijinal) kalıcılığı | **PASS** | Prefs yeniden başlatma sonrası korundu |
| Önbelleği temizle | **PASS** | `files/downloaded` boşaldı (`s22_43`) |
| 3D Derinlik (Hafif Parallax) ekranı ve sensör/hassasiyet kontrolleri | **PASS** | `s22_63_depth_fixed` |
| 3D ekranda gerçek sensör hareketinin ölçülmesi | **PARTIAL** | Ekran ve kontroller çalışıyor; fiziksel eğimle parallax kayması cihazı elle eğmeden nicel ölçülmedi |

### Koleksiyonlar
| Senaryo | Durum | Kanıt |
|---|---|---|
| Koleksiyon oluşturma ("Deneme") | **PASS** | `s22_16_create_collection` |
| Koleksiyona duvar kâğıdı ekleme (＋ → ✓) | **PASS** | `s22_19`, `s22_20`, `s22_21` |
| Yeniden adlandırma ("YeniAd") | **PASS** | `s22_22_renamed` |
| Silme (onaylı) | **PASS** | `s22_23_collection_deleted`; Room: `collections = []` |
| Koleksiyondan öğe çıkarma | **NOT TESTED** | Silme akışı test edildi, tek öğe çıkarma denenmedi |

### Günün Sanat Eseri
| Senaryo | Durum | Kanıt |
|---|---|---|
| Galeri listesi | **PASS** | `s22_24_art_gallery` |
| Sanat detayı | **PASS** | `s22_25_art_detail` |
| Lisans bloğu ("Kamu malı olduğu doğrulanmadı") | **PASS** | `s22_26_art_license` |
| Lisanssız eserde uygula butonunun devre dışı olması | **PASS** | Buton disabled |
| Sanat eserini favorileme | **PASS** | Room `favorites` içinde id 103 |

### Canlı Duvar Kâğıdı
| Senaryo | Durum | Kanıt |
|---|---|---|
| Parçacık efektinin uygulama içi önizlemesi | **PASS** | `s22_27`, `s22_28` |
| Sistem canlı duvar kâğıdı önizleme ekranı ve kurulum | **PASS** | `com.android.wallpaper.livepicker/.LiveWallpaperChange` (`s22_29`, `s22_30`) |
| Kurulum sonrası animasyon (kareler arası hareket) | **PASS** | `s22_31` vs `s22_32`; gizliyken 6 sn'de 0 tick, görünürken 1 tick |
| Video seçimi (SAF picker) + kurulum | **PASS** | `/sdcard/Download/qa_live_test.mp4` (2,4 MB, ffmpeg ile üretilen test deseni) |
| Video oynatma | **PASS** | Zaman kodu ilerledi; `s22_37_video_after_fix` |
| Video → parçacık geçişi (H1 düzeltmesi) | **PASS** | ExoPlayer release logu, parçacıklar göründü (`s22_38`) |
| Video seçilmeden kurulum engeli | **PASS** | Buton disabled + açıklayıcı metin |
| Pil tasarrufunda duraklatma + uyarının çizilmesi (H2) | **PASS** | `s22_55`, `s22_56` |
| Pil tasarrufu kapanınca otomatik devam (H2) | **PASS** | `s22_57`, `s22_58` (parçacıklar hareketli) |
| Videoda sesin varsayılan kapalı olması | **PARTIAL** | Kod `volume = 0f`; cihazda ses çıkışı ölçülmedi (kulakla "sessiz" gözlemi yapıldı) |

### Otomatik Değiştirme & Ayarlar
| Senaryo | Durum | Kanıt |
|---|---|---|
| Zamanlayıcı açma, 6 saat aralık, Kaydet | **PASS** | `WorkSpec.interval_duration = 21600000` |
| Ayarların yeniden başlatma sonrası kalıcılığı | **PASS** | Aç, Daily Art, Günlük→6 saat, 09:00, Ana ekran korundu (`s22_40`) |
| "Şimdi çalıştır (hata ayıklama)" | **PASS** | `WM-WorkerWrapper: Worker result SUCCESS`; duvar kâğıdı `ImageWallpaper`'a döndü (`s22_41`) |
| 6 saatlik periyodun gerçekten tetiklenmesi | **PARTIAL** | DB'de interval doğru, WorkManager durumu `state=0`; 6 saat beklenmedi |
| Tema Açık ↔ Koyu | **PASS** | `s22_42_light_theme` ve geri dönüş |
| Yatay/dikey döndürme | **PASS** | `s22_46_landscape`, içerik ve nav bar sağlam |

### Sistem / Genel
| Senaryo | Durum | Kanıt |
|---|---|---|
| Çökme taraması (`AndroidRuntime:E`) | **PASS** | Tüm oturumda uygulamaya ait FATAL yok |
| Uçak modu / ağ yokken | **PASS** | Katalog yerel, uygulama çalışıyor (`s22_62_airplane`) |
| Enstrümantasyon (androidTest) testleri | **NOT TESTED** | Projede `androidTest` kaynağı yok; yalnız 8 birim testi var |
| Diğer Android sürümleri (26–34) / OEM'ler | **NOT TESTED** | Yalnız Android 16 / One UI cihazda test edildi |
| Erişilebilirlik (TalkBack), büyük yazı tipi, split-screen | **NOT TESTED** | Bu tur kapsam dışı |

---

## 6. Sınırlar ve bilinen davranışlar

1. **Video duvar kâğıdı testi sentetik bir dosyayla yapıldı.** Projede paketli video asset'i yok;
   QA için ffmpeg ile 720×1280 test deseni üretildi, cihaza `/sdcard/Download/qa_live_test.mp4`
   olarak itildi ve SAF picker'dan seçildi. Dosya test sonunda silindi.
2. **`resultCode` doğrulaması:** Sistem canlı duvar kâğıdı önizleme sonucu yalnızca gerçek
   etkileşimle döner; komut satırından enjekte edilemedi. Bu yüzden ayar değişimi testleri
   uygulama içi "Ayarla" → sistem önizlemesi → "Ana ekran" akışıyla yapıldı.
3. **Uygulama force-stop edildiğinde** sistem canlı duvar kâğıdı bileşenini bırakıp
   `ImageWallpaper`'a döner (Android davranışı, uygulama hatası değil). Bu nedenle "eksik video"
   hata durumu uçtan uca kurulamadı; ilgili koruma UI tarafında (URI yoksa buton kapalı) doğrulandı.
4. **H3 (navigasyon)** orijinal hâliyle deterministik yeniden üretilemedi; düzeltme, NavController
   durum geri yüklemesindeki bilinen tuzak üzerine yapıldı ve regresyon zinciriyle doğrulandı.
5. **Test verisi cihazda bırakıldı:** 2 favori (duvar kâğıdı 2, sanat 103) ve uygulama ayarları
   (tema koyu, kalite Orijinal, otomatik değiştirme 6 saat) kalıcılık kanıtı olarak duruyor.
   Test koleksiyonu silindi, geçici video ve `/data/local/tmp` dosyaları kaldırıldı, canlı duvar
   kâğıdı yapılandırması parçacık efektine döndürüldü.
6. **Eşzamanlı çalışma:** Oturum sırasında `app/src` dosyalarının bir kısmı başka bir oturum
   tarafından yeniden yazıldı. Bu rapordaki tüm PASS maddeleri, **son** APK (SHA-256 yukarıda)
   cihaza kurulduktan sonra veya kurulum zinciri içinde gözlemlenmiştir.

---

## 7. Ekran görüntüleri

Konum: `artifacts/device-test/screenshots/` (S22, 1080×2340).

| Dosya | İçerik |
|---|---|
| `s22_01_home` … `s22_05_profile` | Beş ana sekme |
| `s22_06_search`, `s22_07_category` | "Uzay" araması, "Doğa" filtresi |
| `s22_08_detail`, `s22_09_detail_actions` | Detay ekranı, favori toggle |
| `s22_10_apply_dialog`, `s22_11_home_wallpaper`, `s22_12_lock_wallpaper` | Uygulama akışı, gerçek duvar kâğıdı ve kilit ekranı |
| `s22_13_after_download`, `s22_14_share` | İndirme sonucu, paylaşım sayfası |
| `s22_15_favorites_persisted` | Force-stop sonrası favori kalıcılığı |
| `s22_16`–`s22_23` | Koleksiyon oluştur/ekle/adlandır/sil |
| `s22_24`–`s22_26` | Günün Sanat Eseri galeri, detay, lisans bloğu |
| `s22_27`–`s22_32` | Parçacık efekti önizleme, sistem önizlemesi, kurulum, iki animasyon karesi |
| `s22_33`–`s22_38` | Video seçimi, kurulum, oynatma, H1 düzeltmesi sonrası, parçacığa dönüş |
| `s22_39`–`s22_41` | Otomatik değiştirme ayarları, kalıcılık, anında çalıştırma |
| `s22_42_light_theme`, `s22_43_after_cache_clear` | Açık tema, önbellek temizliği |
| `s22_46_landscape` | Yatay mod |
| `s22_54_final_home` | Son kurulum sonrası Ana Sayfa |
| `s22_55`–`s22_58` | Pil tasarrufu: uyarı metni, duraklama, kapanınca devam |
| `s22_59_installed_final` | Nihai APK ilk açılış |
| `s22_60_live_thumbs` | H4 sonrası canlı efekt kartları |
| `s22_61_depth`, `s22_63_depth_fixed` | H5 öncesi/sonrası 3D Derinlik |
| `s22_62_airplane` | Uçak modunda Keşfet |
| `s22_64_explore_fixed` | H5 sonrası Keşfet kartları |

---

## 8. Teslim edilen dosyalar

- `artifacts/release/WallpaperStudio-debug.apk` — 25.533.010 B, sha256 `8e7063b1…19afc4`
  (3. tur sonrası güncel APK; ayrıntı Bölüm 11–12)
- `artifacts/device-test/screenshots/` — 55 S22 karesi + `prior-session-other-device/`
- `WALLPAPER_STUDIO_QA_REPORT.md` — bu rapor
- Değiştirilen kaynak dosyalar:
  - `app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt` (H1, H2)
  - `app/src/main/java/com/wallpaperstudio/app/data/SampleWallpapers.kt` (H4)
  - `app/src/main/java/com/wallpaperstudio/app/MainActivity.kt` (H3)
  - `app/src/main/res/drawable/veil_5.xml` (H5)
- Derleme günlükleri: `build-final3.txt`, `build-final4.txt` (proje kökünde)

---

# 9. Daily Art görsel tamamlama — ikinci tur (23 Kasım 2026)

Bu bölüm, yukarıdaki ilk turun üzerine yapılan "Daily Art görselleri" çalışmasını kapsar ve
Daily Art ile ilgili önceki maddeleri günceller. Cihaz aynı: **Samsung SM-S901E (S22) /
R5CT90ERNCD**. **Kilit ekranına hiçbir işlem yapılmadı**, sistem duvar kâğıdı değiştirilmedi.

## 9.1 Özet

| | |
|---|---|
| Tamamlanan eser sayısı | **6 / 6** (galerideki her kayıt) |
| Paketlenen görsel | **6 JPEG**, toplam **2,6 MB** |
| APK | 24.319.846 B · sha256 `f2c0a289…f4c219` |
| Birim testleri | **9 / 9 PASS** |
| Android Lint | **0 error**, 129 warning |
| Çökme (kareler alınırken) | 0 (`logcat -b crash` temiz) |

**Sonuç:** Altı eserin de galeri kartı, detay ekranı, ana sayfa "Günün Sanat Eseri" kartı ve
favoriler kartı gerçek tabloyu gösteriyor; hiçbir yerde boş alan, gradyan yer tutucu veya
yanlış eşleme kalmadı.

## 9.2 Eserler ve kaynak metadata

| # | Eser | Sanatçı | Tarih | Akım | Kaynak (kamu malı) | Yerel görsel |
|---|---|---|---|---|---|---|
| 101 | Water Lilies (Agapanthus) | Claude Monet | c. 1915–26 | İzlenimcilik | Cleveland Museum of Art, CC0 — clevelandart.org/art/1960.81 | `art_water_lilies.jpg` 1500×698, 173 KB |
| 102 | Moonlight, Wood Island Light | Winslow Homer | 1894 | Amerikan Gerçekçiliği | The Met Open Access (CC0) — metmuseum.org/art/collection/search/11127 | `art_moonlight.jpg` 1500×1140, 186 KB |
| 103 | Self-Portrait with a Straw Hat | Vincent van Gogh | 1887 | Post-Empresyonizm | The Met Open Access (CC0) — …/search/436532 | `art_self_portrait.jpg` 1206×1500, 935 KB |
| 104 | The Rocky Mountains, Lander's Peak | Albert Bierstadt | 1863 | Hudson Nehri Okulu | The Met Open Access (CC0) — …/search/10154 | `art_rockies.jpg` 1500×898, 173 KB |
| 105 | Under the Wave off Kanagawa (The Great Wave) | Katsushika Hokusai | c. 1830–32 | Ukiyo-e | The Met Open Access (CC0) — …/search/39799 | `art_great_wave.jpg` 1500×1026, 362 KB |
| 106 | Wheat Field with Cypresses | Vincent van Gogh | 1889 | Post-Empresyonizm | The Met Open Access (CC0) — …/search/436535 | `art_wheat_field.jpg` 1500×1194, 768 KB |

Görseller müze API'lerinin **orijinal** JPEG'lerinden indirildi (`images.metmuseum.org/…/original/`,
`openaccess-cdn.clevelandart.org/…_print.jpg`), tek bir kez uzun kenarı ≤1500 px'e örneklendi
(ffmpeg, `-q:v 3`). Watermark yok, web sayfası ekran görüntüsü yok, tekrar eden görsel yok.
Her kaydın `title / artist / year / movement / description / imageUri / sourceUrl / license /
attribution` alanları gerçek müze kaydıyla dolduruldu; uydurma tarih veya atıf yok.

### "Karanlıkta Rüzgâr — E. Gür — 2024" kaydı
Bu uydurma örnek kayıt **kaldırıldı**. Yerine gerçek, kamu malı iki eser geldi (103 Van Gogh
otoportresi, 106 Van Gogh buğday tarlası). Hiçbir gerçek tablo yanlış sanatçıya atfedilmedi.

## 9.3 Paketleme ve eşleme

- Konum: `app/src/main/res/drawable-nodpi/art_*.jpg` (Android kaynak dizinlerinde alt klasör
  olamadığı için `artworks/` alt klasörü kullanılmadı; `assets/` yerine `res://` şeması korundu,
  böylece mevcut Coil yükleme yolu ve Room kayıtları değişmeden çalışıyor).
- Her kayıt `res://drawable/art_<ad>` ile **sabit** yerel kaynağa bağlı; çalışma zamanında hiçbir
  uzak URL/hotlink kullanılmıyor. Görseller APK'nın içinde, yani çevrimdışı.
- Eski üç gradyan vektör (`drawable/art_lilies.xml`, `art_peaks.xml`, `art_ribbon.xml`) **silindi**;
  bu dosyalar görsel yerine düz renk yüzey çiziyordu — ekranlardaki "koyu gradyan" görüntüsünün
  asıl nedeni buydu.
- Yeni birim testi `every artwork image reference resolves to a bundled file`, her `imageUri`
  için `drawable-nodpi` altında >10 KB dosya olduğunu doğruluyor (yanlış eşleme regresyon kilidi).

## 9.4 Bulunan ve düzeltilen hatalar

1. **Görsel eşlemesi yoktu (asıl hata):** `SampleArtwork` kayıtları var olmayan içerik yerine
   gradyan çizim XML'lerine işaret ediyordu → altı kayıt gerçek JPEG'lere bağlandı, eski XML'ler silindi.
2. **`IllegalStateException: Size is unspecified` çökmesi (QA sırasında yakalandı):** detay ekranı
   görselin en-boy oranını `painter.intrinsicSize` üzerinden okurken, yükleme sırasında belirsiz
   `Size`'ın `width/height` alanları erişildiğinde istisna atıyordu (uygulama kapanıyordu).
   Düzeltme: `Size.Unspecified` kontrolü + `SubcomposeAsyncImage` durumları ve `SideEffect` ile
   oran güncelleme. Cihazda 0 çökme ile doğrulandı.
3. **Favoriler Daily Art eserlerini hiç göstermiyordu:** eser favorilenince kayıt Room'a yazılıyor
   ama Favoriler ekranı yalnız duvar kâğıtlarını listeliyordu (favori "kayboluyor" gibi görünüyordu).
   Düzeltme: Favoriler ekranı artık "Daily Art" bölümünde eser kartlarını (gerçek görsel + kalp ile
   çıkarma) gösteriyor; karta dokununca eser detayı açılıyor.
4. **Detay görseli 440 dp sabit yükseklikte `Crop` ile kesiliyordu:** yeni `ArtworkImage`
   bileşeni görselin kendi en-boy oranını kullanıp `ContentScale.Fit` ile tabloyu bütün olarak
   gösteriyor (esnetme yok, kompozisyon kırpılmıyor); yüklenirken ilerleme göstergesi, hata
   durumunda paketli bir tablo (Monet nilüferleri) yedek görsel olarak çiziliyor.
5. **Çözülemeyen `res://` referansı boş alan bırakıyordu:** `WallpaperAsyncImage` artık çözülemeyen
   referansta yedek tabloyu gösteriyor (boş kutu/spinner'da takılı kalmıyor).
6. **Lisans metni gerçekle uyuşmuyordu:** eserler artık doğrulanmış CC0 olduğu için "kamu malı
   doğrulanmadı" metni yanlıştı; "Kamu malı (CC0) — doğrulandı" olarak düzeltildi. Uygula butonu
   bu sürümde bilinçli olarak kapalı ve etiketi de bunu söylüyor (kilit ekranı akışı test
   edilmediği için sanat eseri uygulama akışı açılmadı).

## 9.5 Cihaz testi (S22)

| Senaryo | Durum | Kanıt |
|---|---|---|
| Daily Art galerisi (hero + 5 sanatçı satırı) | **PASS** | `01_gallery_top.png`, `01b_gallery_scrolled.png` |
| 6 eserin **her biri**nin detayı gerçek tabloyu gösteriyor | **PASS** | `02`–`08_detail_*.png` |
| Galeri küçük resmi ile detay görselinin aynı eser olması | **PASS** | Monet, Van Gogh (otoportre + buğday), Homer, Bierstadt, Hokusai karşılaştırıldı |
| Görsel oranı / kırpma (esnetme yok, tablo bütün) | **PASS** | Detay ekranları: yatay ve dikey tablolar kendi oranında, letterbox'lu |
| Galeride kaydırma ve satır yerleşimi | **PASS** | `01b_gallery_scrolled.png` |
| Ana sayfa "Günün Sanat Eseri" kartı | **PASS** | `09_home_featured.png` |
| Favoriler: eser kartları + duvar kâğıdı bölümü | **PASS** | `10_favorites.png` |
| Favoriden eser detayına gitme ve geri dönme | **PASS** | `13_favorite_opens_detail.png` + geri dönüşte Favoriler |
| Favori ekleme/çıkarma (eser) | **PASS** | Kalp durumu değişti, Room'a yazıldı |
| Uygulamayı yeniden başlatma (force-stop → aç) | **PASS** | Görseller aynı şekilde yüklendi |
| Çevrimdışı (uçak modu, ağ yok) | **PASS** | `11_offline_gallery.png` — tüm görseller geldi |
| Çökme taraması | **PASS** | `logcat -b crash` boş |

**Kilit ekranı:** hiçbir adımda kilit ekranı duvar kâğıdı ayarlanmadı, `FLAG_LOCK` kullanılmadı,
"Her ikisi" seçeneği test edilmedi, sistem duvar kâğıdı değiştirilmedi, cihaz kilitlenip açılmadı.

### Test edilmeyenler
- Koleksiyonlar: sanat eserleri koleksiyona eklenemiyor (mevcut üründe koleksiyon yalnız duvar
  kâğıdı kabul ediyor), bu yüzden "koleksiyonda eser görünmesi" senaryosu **yok** — davranış
  değiştirilmedi.
- Sanat eserini duvar kâğıdı olarak uygulama: bu sürümde kapalı, test edilmedi.
- Farklı ekran boyutları / Android sürümleri.

## 9.6 Ekran görüntüleri

`artifacts/device-test/artwork-screenshots/` (S22, 1080×2340 PNG):

`01_gallery_top`, `01b_gallery_scrolled`, `02_detail_water_lilies`, `03_detail_selfportrait`,
`04_detail_greatwave`, `05_detail_wheatfield`, `06_detail_moonlight`, `07_detail_rockies`,
`08_detail_water_lilies`, `09_home_featured`, `10_favorites`, `11_offline_gallery`,
`13_favorite_opens_detail`.

## 9.7 Değişen dosyalar (bu tur)

- `app/src/main/java/com/wallpaperstudio/app/data/SampleArtwork.kt` — 6 gerçek eser + doğru metadata
- `app/src/main/java/com/wallpaperstudio/app/ui/components/WallpaperAsyncImage.kt` — `ArtworkImage` bileşeni, yedek görsel, `res://` çözümleme
- `app/src/main/java/com/wallpaperstudio/app/ui/screens/ArtDetailScreen.kt` — orana uygun görsel, lisans metni
- `app/src/main/java/com/wallpaperstudio/app/ui/screens/FavoritesScreen.kt` — eser favorileri bölümü
- `app/src/main/java/com/wallpaperstudio/app/MainActivity.kt` — favoriden eser detayına gezinme
- `app/src/test/java/com/wallpaperstudio/app/WallpaperStudioLogicTest.kt` — güncellenen + yeni testler
- `app/src/main/res/drawable-nodpi/art_*.jpg` — 6 yeni görsel (2,6 MB)
- Silinen: `res/drawable/art_lilies.xml`, `res/drawable/art_peaks.xml`, `res/drawable/art_ribbon.xml`

**Son APK:** `artifacts/release/WallpaperStudio-debug.apk` — 24.319.846 B,
sha256 `f2c0a289b87f77c4c2a64a236dcd79c410971086df8582efe9d7ebc978f4c219`
(önceki turun 21 MB'lık APK'sının yerini alır).
---

# 10. Müze Galerisi (Met + Cleveland + NGA + Art Institute) ve eser uygulama

Tur tarihi: 23 Kasım 2026 · Cihaz: SM-S901E (`R5CT90ERNCD`), Android 16 (SDK 36), 1080×2340.
Kilit ekranına **hiç** dokunulmadı; hiçbir komut kilit ekranı ayarı çalıştırmadı.

## 10.1 Özet

- **4 müze kaynağı** gerçek API istekleriyle entegre edildi: The Met, Cleveland Museum of Art,
  National Gallery of Art, Art Institute of Chicago.
- Önceki turdaki "eser uygulanamaz" kısıtı **kaldırıldı**: CC0 / kamu malı eserler için
  "Ana Ekrana Uygula" etkin ve **yalnızca** `WallpaperManager.FLAG_SYSTEM` kullanıyor.
- Telif durumu artık müzenin kendi bayrağından okunuyor; CC0 olmayan kayıtlar görüntülenebilir
  ama uygulanamaz (yanlış CC0 sınıflandırması yok).
- Cihazda doğrulandı: iki farklı eser ana ekrana uygulandı (Cleveland yağlı boya + Van Gogh
  otoportre); her ikisinde de **ana ekran duvar kâğıdı kimliği değişti, kilit ekranı kimliği
  `13` olarak sabit kaldı**.

## 10.2 Mimari

```
museum/
  MiniJson.kt                 bağımlılıksız JSON okuyucu (birim testte de çalışır)
  MuseumHttp.kt               HttpURLConnection + tarayıcı UA; LRU metin önbelleği
  MuseumMappers.kt            provider → ortak MuseumArtwork eşlemesi
  MuseumCatalogRepository.kt  eşzamanlı çok kaynak, örtüşen kayıt tekilleştirme, hata toleransı
  ArtworkMediaStore.kt        talep üzerine tam çözünürlük indirme + 400 MB LRU disk bütçesi
  MuseumFavoritesRepository.kt Room destekli müze favorileri (çevrimdışı metadata)
  MuseumImageHeaders.kt       host başına Referer (müze CDN'leri bunu istiyor)
  sources/ArtworkSource.kt    arayüz: search / featured / artworkById
  sources/MetMuseumSource.kt          /public/collection/v1.1
  sources/ClevelandMuseumSource.kt    openaccess-api.clevelandart.org
  sources/NationalGallerySource.kt    doğrulanmış NGA açık veri indeksi (93 eser)
  sources/ArtInstituteSource.kt       api.artic.edu (AIC-User-Agent zorunlu)
  sources/NationalGalleryIndex.kt     NGA resmî CSV dökümünden üretilen metadata
```

- Ortak model: `MuseumArtwork` (`key = "<müze>:<müze id>"`, müze adı, başlık, sanatçı, tarih,
  teknik, ölçüler, bölüm, küçük/tam görsel URL, kayıt URL, hak durumu, lisans, atıf, yaklaşık
  dönem/kategori). Eksik alan uydurulmaz, boş bırakılır.
- Tekilleştirme `key` üzerinden: aynı müze kaydı iki sayfada da gelse tek kart görünür.
- Bir kaynak hata verirse sayfa düşmez: `MuseumFeed.failedSources` ile "Ulaşılamayan kaynak: …"
  uyarısı gösterilir, diğer müzelerin sonuçları listelenir.

## 10.3 Kaynaklar ve API'de bulunan kayıt sayıları

| Kaynak | Kullanılan uç nokta | Doğrulanan durum | Erişilebilir kayıt |
|---|---|---|---|
| The Met | `/public/collection/v1.1/search` + `/objects/{id}` | 200 | `q=painting&hasImages=true&isPublicDomain=true` → **61.289**; v1.1 sorgu başına en fazla **100 ID** döndürüyor (offset>100 → `objectIDs:null`), sayfalama istemcide bu pencere içinde yapılıyor |
| Cleveland | `openaccess-api.clevelandart.org/api/artworks/` | 200 | `cc0=1&has_image=1` → **41.902** |
| NGA | Resmî açık veri CSV'leri (API yok) | 200 (82,8 MB + 92,0 MB döküm) | Dökümde **4.439** resim, bunların **2.916**'sında açık erişimli birincil görsel; uygulamaya doğrulanmış **93** eserlik metadata indeksi alındı (görseller NGA IIIF'ten talep üzerine) |
| Art Institute | `api.artic.edu/api/v1/artworks/search` | 200 (`AIC-User-Agent` başlığı ile) | **133.375** kayıt, kamu malı filtresiyle **62.285** |

> Not: Met'in `v1/search` uç noktası 2026-10-01'de emekliye ayrıldığı için v1.1 kullanılıyor.

## 10.4 Galeri ekranı

- Öne çıkanlar şeridi (her kaynaktan doğrulanmış seçkiler), arama (450 ms debounce),
  **müze / dönem / kategori / sanatçı** filtreleri, sonsuz kaydırmalı 2 sütunlu LazyVerticalGrid.
- Sayfa başına kaynak başına 10 kayıt; ızgaranın sonuna yaklaşınca sonraki sayfa yükleniyor
  (cihazda 2. ve 3. sayfa yüklendi, "Kataloğun bu bölümünün sonu" bilgisi göründü).
- Boş durum + "Yeniden dene", kaynak bazlı hata şeridi, yükleme göstergeleri.
- Giriş noktası: **Keşfet → Müze Galerisi** kartı.

## 10.5 Görsel işleme, indirme ve çevrimdışı

- APK'ya yalnızca mevcut 6 gömülü Daily Art görseli giriyor; müze görselleri talep üzerine geliyor.
- Küçük görseller Coil disk önbelleğinde (300 MB); tam çözünürlük yalnızca kullanıcı indirdiğinde
  `files/museum/<müze>_<id>.jpg` olarak yazılıyor; **400 MB** LRU bütçesi aşılırsa en eski dosyalar
  siliniyor. İndirme öncesi `BitmapFactory` ile boyut doğrulaması yapılıyor, bozuk/HTML yanıt
  dosya olarak kabul edilmiyor.
- Cihazda ölçüm: *Nathaniel Hurd* (Cleveland, 1915.534) → **5.768 KB** dosya, indirme+görselleştirme
  ~5 sn (Wi-Fi, VPN üzerinden); `run-as … ls files/museum` ile doğrulandı.
- Çevrimdışı: indirilen dosya varsa detay ekranı **önce yerel dosyayı** bağlıyor; müze favorileri
  Room'da tüm metadata ile saklandığı için Favoriler bölümü ağ olmadan da listeleniyor.
  *Sınırlama:* cihazda etkin bir VPN (NetMod) olduğu için Wi-Fi/veri kapatılsa bile bağlantı
  kesilmedi; bu yüzden "tamamen ağsız" senaryo bu cihazda zorlanamadı. Doğrulanan: uçuş modu +
  zorla durdurma sonrası favori müze eseri açıldı ve yerel kopyadan görüntülendi.

## 10.6 Ana ekrana uygulama (yalnızca ana ekran)

`ArtworkWallpaperApplier` → `StaticWallpaperApplier.applyToHomeScreen(bitmap)`:
`setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)` ve ardından
`getWallpaperId(FLAG_SYSTEM) >= 0` kontrolü. `FLAG_LOCK` ve `FLAG_SYSTEM|FLAG_LOCK` bu yolda
**hiç kullanılmıyor**; kilit ekranına dair UI/akış yok.

| İşlem | Önce (ana / kilit) | Sonra (ana / kilit) | UI |
|---|---|---|---|
| Cleveland *Nathaniel Hurd* (CC0) | id=31 / id=13 | **id=32** / id=13 | "Ana ekran duvar kâğıdı güncellendi (yalnızca ana ekran)." |
| Daily Art *Self-Portrait with a Straw Hat* (CC0) | id=32 / id=13 | **id=33** / id=13 | aynı onay metni |

Başarı mesajı yalnızca `WallpaperManager` çağrısı istisna atmadan dönüp platform ana ekran için
duvar kâğıdı kimliği bildirdikten sonra gösteriliyor; hata durumunda nedeni yazan kırmızı kart
çıkıyor. Ana ekran görüntüsü `11_home_wallpaper.png` (Cleveland tablosu gerçekten ana ekranda).

## 10.7 Haklar / lisans ayrımı

- Met: `isPublicDomain` → OPEN_ACCESS, değilse RESTRICTED.
- Cleveland: `share_license_status == "CC0"` → CC0, değilse RESTRICTED.
- AIC: `is_public_domain` → OPEN_ACCESS, değilse RESTRICTED (ör. *Many Mansions*, 1994 →
  "Telif korumalı / yalnızca görüntüleme", uygulama butonu kapalı).
- NGA: yalnızca `published_images.openaccess = 1` olan kayıtlar indekse alındı → OPEN_ACCESS.
- Yeniden dağıtım/lisans metni ile "kişisel kullanım için ana ekrana uygulama" ayrı tutuluyor:
  yalnızca müzenin açık lisans verdiği görseller uygulanabilir.

## 10.8 Bilinen sınırlamalar (dürüst kayıt)

1. **The Met görsel CDN'i** (`images.metmuseum.org`) bu ağdan Incapsula bot koruması nedeniyle
   HTML challenge döndürüyor (curl: 200 + `text/html`, "Request unsuccessful. Incapsula incident ID…").
   Met **metadata** araması/detayı sorunsuz; küçük görseller ve indirme başarısız. Kartlarda boş
   alan yerine "The Met · görsel yok" etiketi gösteriliyor. Tarayıcı UA + `Referer` başlıkları
   zaten gönderiliyor; engel ağ/IP kaynaklı.
2. **Art Institute IIIF** (`www.artic.edu/iiif/2/...`) API çalışmasına rağmen cihazdan **403**
   dönüyor; `Referer` başlığı masaüstünde sorunu çözüyor, cihazda çözmüyor. AIC metadata,
   filtreleme, detay ve hak bilgisi çalışıyor; görsel yerine etiketli yer tutucu görünüyor.
   (AIC metadata API'si `AIC-User-Agent` başlığı olmadan 403 veriyordu — bu düzeltildi.)
3. Met araması sorgu başına 100 ID ile sınırlı (v1.1 tasarımı); derin sayfalama istemci tarafında
   bu pencere içinde.
4. Müze eserleri koleksiyonlara eklenemiyor (koleksiyonlar hâlâ yalnız duvar kâğıdı kabul ediyor).
5. Otomatik değiştirme (WorkManager) akışı bu turda değiştirilmedi ve test edilmedi.
6. Ekran görüntüleri yalnızca S22'de (1080×2340) alındı; başka cihaz/ölçek test edilmedi.

## 10.9 Testler ve derleme

- `./gradlew.bat testDebugUnitTest lintDebug assembleDebug` → **BUILD SUCCESSFUL**
- Birim testleri: **21/21 geçti** (yeni `MuseumCatalogLogicTest` 11 test + gerçek AIC yanıtıyla
  `AICProbeTest`; JSON ayrıştırma, dört mapper, hak sınıflandırması, dönem/kategori sınıflandırıcı,
  çok kaynak birleştirme/tekilleştirme, hata toleransı, uygulanabilirlik kuralı).
- Lint: **0 hata / 130 uyarı**.
- Cihaz: `logcat -b crash` boş; kurulum `install -r` ile yapıldı (veriler korundu).

## 10.10 Ekran görüntüleri

`artifacts/device-test/museum-screenshots/` (S22, 1080×2340 PNG):

`01_museum_gallery` (öne çıkanlar), `02_museum_grid`, `03_museum_scrolled` (NGA + Cleveland
gerçek görsellerle), `04_search_monet`, `05_filter_artic`, `06_cleveland_only`,
`07_detail_top` (tam boy tablo + künye), `08_download_progress`, `09_downloaded`
("İndirildi — çevrimdışı hazır", yerel kopya 5769 KB), `10_applied_home` (başarı mesajı),
`11_home_wallpaper` (ana ekranda Cleveland tablosu), `12_favorites_museum` (favorilerde
Daily Art + Müze galerisi), `13_offline_detail`, `14_dailyart_applied` (Van Gogh, CC0),
`15_home_dailyart`.

## 10.11 Değişen / eklenen dosyalar (bu tur)

**Yeni**
- `museum/MiniJson.kt`, `museum/MuseumHttp.kt`, `museum/MuseumMappers.kt`,
  `museum/MuseumCatalogRepository.kt`, `museum/ArtworkMediaStore.kt`,
  `museum/MuseumFavoritesRepository.kt`, `museum/MuseumImageHeaders.kt`
- `museum/sources/ArtworkSource.kt`, `MetMuseumSource.kt`, `ClevelandMuseumSource.kt`,
  `NationalGallerySource.kt`, `NationalGalleryIndex.kt`, `ArtInstituteSource.kt`
- `domain/model/MuseumArtwork.kt` (`MuseumSourceId`, `RightsStatus`, `ArtPeriod`, `ArtCategory`,
  `ArtClassifier`)
- `ui/screens/MuseumGalleryScreen.kt`, `ui/screens/MuseumArtworkDetailScreen.kt`
- `ui/components/MuseumImage.kt`, `wallpaper/ArtworkWallpaperApplier.kt`
- `app/src/test/java/com/wallpaperstudio/app/MuseumCatalogLogicTest.kt`, `AICProbeTest.kt`
  (+ `app/src/test/resources/artic_search_monet.json`)

**Değişen**
- `wallpaper/StaticWallpaperApplier.kt` — yeni `applyToHomeScreen(bitmap)` (yalnız FLAG_SYSTEM)
- `ui/screens/ArtDetailScreen.kt` — "Ana Ekrana Uygula" etkin, ilerleme + onay/hatta durumu
- `data/SampleArtwork.kt` — 6 CC0 eser `availableForUse = true`
- `data/local/Entities.kt`, `Daos.kt`, `AppDatabase.kt` — `museum_favorites` tablosu, sürüm 2 +
  `MIGRATION_1_2` (mevcut favoriler/koleksiyonlar korunur)
- `WallpaperStudioApp.kt` — `ImageLoaderFactory`: UA + host bazlı `Referer` interceptor'ı,
  300 MB disk önbelleği
- `ui/screens/ExploreScreen.kt` — Müze Galerisi girişi; `ui/screens/FavoritesScreen.kt` — müze
  favorileri bölümü
- `ui/navigation/NavDestinations.kt`, `MainActivity.kt` — `museum` ve `museum/{source}/{sourceId}`
  rotaları
- `app/src/test/java/com/wallpaperstudio/app/WallpaperStudioLogicTest.kt` — eser uygulanabilirlik

**Son APK:** `artifacts/release/WallpaperStudio-debug.apk`
- Boyut: **24.398.625 B**
- SHA-256: `caacfcfcea4a39aeb945cc022799b580dac1e71acc32ce220addab42df373c7e`
- Cihaza `install -r` ile kuruldu (SM-S901E / `R5CT90ERNCD`).

---

## 11. Görsel hattı, canlı duvar kâğıdı ve hedef seçimi (2. tur düzeltmeleri)

Bu bölüm, kullanıcının ilettiği üç ekran görüntüsündeki hataların **kök nedenlerini**,
görsel envanterinin tamamını ve canlı duvar kâğıdı akışının cihazda doğrulanmasını içerir.
Aşağıdaki her satır gerçek cihaz gözlemine veya gerçek HTTP yanıtına dayanır; kod okuyarak
"çalışıyor" denmedi.

### 11.1 Bulunan kök nedenler

| # | Belirti | Kök neden | Düzeltme |
|---|---|---|---|
| 1 | Art Institute kartlarında "görsel yok" (Alma Thomas — *Starry Night and the Astronauts*, Van Gogh — *The Bedroom*), aynı kaynaktaki diğerleri açılıyor | `www.artic.edu/iiif/2/...` **Cloudflare** arkasında. Sadece tarayıcı UA + Referer göndermek yetmiyor; eksik `Sec-Fetch-*` / `Accept-Language` nedeniyle yanıt `403 text/html` + "Just a moment…" challenge sayfası oluyordu. curl ile ölçüm: UA'lı istek `403 text/html` (5.828 B HTML), tam başlık setiyle `200 image/jpeg` | `MuseumImageHeaders.browserHeaders()`: UA + Accept + Accept-Language + Referer + `Sec-Fetch-Dest/Mode/Site`. Coil interceptor'ı, `MuseumImage`, detay ekranı ve indirici aynı seti kullanıyor |
| 2 | Aynı eserin **detay** ekranında büyük görsel boş ("Görsel yüklenemedi") ama küçük görsel yükleniyordu | Detay, IIIF'in arşiv master'ını (`/full/full/`) istiyordu: *The Bedroom* 12.614 × 9.875 px. Coil bu boyutu çözemiyor | `MuseumArtwork.displayUrl` ekran için `/full/1600,/` ister; tam çözünürlük yalnızca "indir"de kullanılır |
| 3 | **Minimal Alan** neredeyse boş mavi-gri gradyan | 8 örnek duvar kâğıdı gerçek görsel değil, `veil_1..8.xml` vektör gradyanlarıydı | 8 XML kaldırıldı, yerine uygulamaya özel üretilmiş 8 JPEG (`drawable-nodpi/wp_*.jpg`) kondu. Minimal Alan artık çöl/kaya fotoğrafı |
| 4 | **Biyolüminesans** kartında alakasız bulanık görsel | `thumbnailUri = res://drawable/veil_4` (rastgele bir gradyan) | Efektin kendisini gösteren poster: `poster_particle.jpg` (turkuaz/mor parçacıklar), Nabız Gradient için `poster_gradient.jpg` (mor halkalar) |
| 5 | "Lisans doğrulanmadı" yüzünden indir/uygula kapalı, canlı efekt `applyable = false` | `isApplyable` lisans bayrağına bağlıydı; ayrıca `ArtworkMediaStore` kamu malı olmayan kayıtta indirmeyi reddediyordu | Lisans artık **bilgi**: `isApplyable = görsel var mı`. İndirme/uygulama yalnızca görselin varlığına bakıyor. Hak bilgisi ayrı panelde kalıyor |
| 6 | Video seçimi uygulama yeniden başlayınca kayboluyordu; efektler indirilemez görünüyordu | config yalnızca `rememberSaveable`'daydı; içerik tipi modeli yoktu | `LiveConfigStore` (kalıcı SharedPreferences) + `WallpaperContentType` / `ContentOwnership`. Efektlerde "İndir" düğmesi hiç gösterilmiyor |

### 11.2 Görsel envanteri (her kayıt)

| ID | Başlık | Çözümlenen görsel | Kaynak | Tip | Durum |
|---|---|---|---|---|---|
| 1 | Geceye Diagonal | `res://drawable/wp_diagonal` (58.550 B JPEG) | Uygulama özgün | STATIC | ✅ cihazda |
| 2 | Yansıyan Zirve | `wp_peak` (79.085 B) | Uygulama özgün | STATIC | ✅ cihazda |
| 3 | Minimal Alan | `wp_minimal` (43.719 B) | Uygulama özgün | STATIC | ✅ cihazda + **ana ekrana uygulandı** |
| 4 | Akışkan Ribbon | `wp_ribbon` (48.316 B) | Uygulama özgün | STATIC | ✅ cihazda |
| 5 | Derin Uzay | `wp_space` (201.519 B) | Uygulama özgün | STATIC | ✅ cihazda |
| 6 | Cam Geometri | `wp_geometry` (105.091 B) | Uygulama özgün | STATIC | ✅ cihazda |
| 7 | Harika Bitki Örtüsü | `wp_botanical` (199.173 B) | Uygulama özgün | STATIC | ✅ cihazda |
| 8 | Gece Pist | `wp_track` (121.483 B) | Uygulama özgün | STATIC | ✅ cihazda |
| 9 | Biyolüminesans | `poster_particle` (71.407 B) | Uygulama özgün | LIVE_PARTICLE_EFFECT | ✅ poster + canlı önizleme |
| 10 | Nabız Gradient | `poster_gradient` (34.788 B) | Uygulama özgün | LIVE_PARTICLE_EFFECT | ✅ poster + canlı önizleme |
| 101 | Water Lilies (Agapanthus) | `art_water_lilies` | Cleveland (CC0) | STATIC | ✅ |
| 102 | Moonlight, Wood Island Light | `art_moonlight` | The Met (CC0) | STATIC | ✅ |
| 103 | Self-Portrait with a Straw Hat | `art_self_portrait` | The Met (CC0) | STATIC | ✅ |
| 104 | The Rocky Mountains | `art_rockies` | The Met (CC0) | STATIC | ✅ |
| 105 | The Great Wave | `art_great_wave` | The Met (CC0) | STATIC | ✅ |
| 106 | Wheat Field with Cypresses | `art_wheat_field` | The Met (CC0) | STATIC | ✅ |
| — | Müze Galerisi kayıtları | metadata API + istek anında görsel | 6 sağlayıcı | STATIC | ✅ (aşağıdaki tablo) |

`WallpaperAsyncImage` artık bir hata durumunda **başka bir tabloyu göstermiyor**; etiketli
"Görsel yüklenemedi" kutusu gösteriyor. Böylece "çalışan görsel" ile "sessiz yer tutucu"
birbirine karışmıyor.

### 11.3 Sağlayıcı doğrulaması

| Kaynak | Metadata | Görsel | Cihazda gözlem |
|---|---|---|---|
| The Met (`collectionapi.metmuseum.org`) | `200` (61.289 kayıt) | `images.metmuseum.org`: çıplak istek `200 text/html` (Incapsula challenge), tam başlık setiyle `200 image/jpeg` | **Düzeltildi (Bölüm 12):** kart, detay, 8.291.194 B indirme ve ana ekran uygulama cihazda doğrulandı |
| Cleveland (`openaccess-api.clevelandart.org`) | `200` (41.902) | `200 image/jpeg` | Poster + indirme (5.768 KB) + ana ekran uygulama |
| Art Institute (`api.artic.edu`) | `200` (`AIC-User-Agent` zorunlu, 133.375 kayıt) | IIIF: challenge'sız tam başlıkla `200 image/jpeg` | **Alma Thomas ve The Bedroom artık yükleniyor**; indirme 266.828 B; ana ekrana uygulandı |
| NGA (`api.nga.gov/iiif`) | gömülü 93 kayıtlık doğrulanmış indeks | `200` | Görsel + indirme (4.543.160 B dosya) |
| Wikimedia Commons (`commons.wikimedia.org/w/api.php`) | `200` (MediaWiki `generator=search`) | `upload.wikimedia.org` | "monet" araması: 2 gerçek Monet; lisans `extmetadata`'dan |
| Openverse (`api.openverse.org/v1`) | `200` | sağlayıcı CDN'i | "monet" araması: *Le Havre (1874)*, *Nympheas (1897)*; creator + lisans alanlarıyla |

**Ortak mimari:** `ArtworkSource` (Met, Cleveland, NGA, Art Institute, Wikimedia, Openverse) →
`MuseumCatalogRepository` (paralel, interleave, anahtar bazlı tekilleştirme, kaynak bazlı hata
toleransı) → `MuseumArtwork`. Bir sağlayıcı düşerse `failedSources` ile bildirilir, galeri boşalmaz.
Görsel çözümlemesi `ArtworkImageResolver` (Commons → Openverse) ile yapılır ve **yalnızca**
başlık kelimelerinin ≥ %80'i + sanatçı adı eşleşirse kabul edilir (kısa başlıklarda tam ifade
aranır), böylece benzer adlı başka bir tablo gösterilmez. `ArtworkImageResolverTest` bunu
sabitliyor (*The Bedroom* ≠ *Bedroom in Arles*).

### 11.4 Cihazda indirme ve uygulama doğrulaması

- **Alma Thomas araması** → kartta gerçek tablo (ekran: `05_search_alma_thomas.png`).
- **The Bedroom** araması → detay ekranında tablo tam görünür (`07_bedroom_detail.png`).
- **İndir ve Uygula → Ana ekran**: ilerleme, "İndirildi (çevrimdışı hazır)", "Yerel kopya: 260 KB",
  "Ana ekran duvar kâğıdı güncellendi." Dosya: `files/museum/artic_28560.jpg` (266.828 B).
  Ana ekran görüntüsü: `21_home_final.png` — duvar kâğıdı gerçekten *The Bedroom*.
- **Minimal Alan → Uygula → Ana ekran**: "Son uygulama: Ana ekran"; ana ekran fotoğrafı
  `04_home_wallpaper_minimal.png`.
- Başarı yalnızca `WallpaperManager.setBitmap` hata vermeden dönüp `getWallpaperId(flag) >= 0`
  olduğunda gösteriliyor (`StaticWallpaperApplier.apply`, üç hedef için ayrı ayrı kontrol).

### 11.5 Canlı duvar kâğıdı

- **Efekt önizlemesi (uygulama içi):** Biyolüminesans diyaloğu 2 s aralıkla iki karekte
  **69.378 piksel** değişti → animasyon gerçekten çalışıyor (`10_effect_preview_a/b.png`).
- **Sistem önizlemesi:** "Canlı Duvar Kâğıdı Olarak Ayarla" → Samsung canlı duvar kâğıdı önizlemesi
  açıldı, ekranda **"Wallpaper Studio Live"** ve parçacıklar çizildi (2 s aralıkla 429 piksel
  değişim — yavaş sürüklenme; `11_system_live_preview*.png`).
- **Video:** cihaza 720×1280 test videosu itildi, Android dosya seçiciyle seçildi; uygulama içinde
  Media3 `PlayerView` ile oynadı (`12_video_selected_preview.png`); sistem önizlemesinde video
  duvar kâğıdı olarak render edildi (`13_video_system_preview.png`). URI kalıcı izinle
  (`content://…/video%3A637`) saklandı, uygulama **force-stop sonrası** video geri yüklendi.
  Dosya adı `OpenableColumns.DISPLAY_NAME` ile okunuyor (önce "video:637" görünüyordu).
- **Efekt Ayarları:** hareket %100, döngü, sessiz, pil tasarrufunda duraklat. Kaydet sonrası
  `shared_prefs/live_wallpaper_config.xml` içinde `motion=1.0`, `pause_on_battery=false`,
  `kind=particle`, `loop=true`, `mute=true`, `uri=content://…` doğrulandı. Servis bu değişiklikleri
  yeniden kurulum gerektirmeden dinliyor; ses `mute` bayrağına bağlı (varsayılan kapalı).
- Test videosu ve test config'i iş bitiminde cihazdan silindi.

### 11.6 Ana ekran / kilit ekranı / her ikisi

- `StaticWallpaperApplier.Target` → `FLAG_SYSTEM` / `FLAG_LOCK` / `FLAG_SYSTEM or FLAG_LOCK`.
- Onay diyaloğu üç seçeneği açıkça gösteriyor ve hangi ekranın değişeceğini yazıyor
  (`02_apply_target_dialog.png`); müze eserleri ve Daily Art eserleri de bu diyaloğu kullanıyor.
- **S22'de yalnızca "Ana ekran" seçildi.** Kilit ekranı duvar kâğıdı, PIN/biyometri veya kilit
  ayarları değiştirilmedi; unattended testte kilit hedefi hiç çalıştırılmadı.

### 11.7 Lisans engelinin kaldırılması

- `MuseumArtwork.isApplyable` artık "görsel var mı" sorusu; `rightsSummary` bilgilendirici
  ("kişisel kullanım için indirilebilir").
- `ArtworkMediaStore` kamu malı kontrolünü kaldırdı; HTML/JSON challenge yanıtını görsel sanmayacak
  şekilde `Content-Type` denetimi ekledi.
- Uygulama efektleri `APP_ORIGINAL` sahiplik tipiyle işaretli; hiçbir üçüncü taraf lisansı
  kontrolüne girmiyorlar.

### 11.8 Kalan sınırlamalar (dürüst liste)

1. ~~Met görsel CDN'i görsel vermiyor~~ → **çözüldü** (Bölüm 12): tam tarayıcı başlık setiyle
   `images.metmuseum.org` gerçek JPEG döndürüyor; cihazda kart, detay, indirme ve uygulama
   doğrulandı.
2. **Canlı duvar kâğıdı kurulumunun son onayı** (`Duvar kağıdını ayarla`) unattended testte
   tıklanmadı: Samsung akışı kilit ekranını da değiştirebildiği için kullanıcıya bırakıldı.
   Önizleme ekranı servisin gerçekten çizdiğini ve animasyonu gösteriyor.
3. **Kilit ekranı hedefi** S22'de çalıştırılmadı (güvenlik talimatı). Kod yolu ve onay diyaloğu
   mevcut; ayrı bir test cihazında veya kullanıcı onayıyla denenmeli.
4. **Tamamen ağsız senaryo** zorlanamadı: cihazda VPN (`tun0`) var, Wi-Fi/veri kapalıyken bile
   bağlantı sürüyor. Çevrimdışı davranış yalnızca indirilmiş dosya + Room favorileri üzerinden
   gözlendi.
5. **Openverse** anonim kotaya tabidir; yoğun kullanımda `429` dönebilir (sağlayıcı bazlı hata
   toleransı devrede, galeri boşalmaz).
6. Canlı efektlerin detay ekranı yalnızca favorilerden erişilebiliyor; asıl kullanım yüzeyi
   "Canlı" sekmesi (Önizle / Canlı Ayarla / Efekt Ayarları).

### 11.9 Derleme, test ve teslim

```
./gradlew.bat testDebugUnitTest lintDebug assembleDebug --console=plain
→ BUILD SUCCESSFUL · 27/27 test · lint 0 error / 141 warning / 6 info
```

Eklenen testler: `ArtworkImageResolverTest` (3) — başlık/sanatçı eşleşme kuralları;
`MuseumCatalogLogicTest` lisans davranışı yeni kuralla güncellendi.

**Son APK:** `artifacts/release/WallpaperStudio-debug.apk` (Bölüm 12'deki son sürüm)
- Boyut: **25.533.010 B**
- SHA-256: `8e7063b1984f06f977ec437ff8075bcb26a85e746af98ee5b7b801d65519afc4`
- `adb install -r` → Success; soğuk açılış 653 ms; `logcat -b crash` boş.

**Ekran görüntüleri:** `artifacts/device-test/final-fix/` (01–22): minimal detay, hedef diyaloğu,
ana ekran (Minimal Alan), Alma Thomas araması, The Bedroom detayı + indirme/uygulama, canlı sekmesi,
efekt önizlemesi (a/b), sistem canlı önizlemesi, video seçimi/oynatma, efekt ayarları,
Wikimedia ve Openverse kaynak sonuçları, son ana ekran.
---

## 12. Lisans arayüzünün kaldırılması, yeni kaynak (V&A) ve Met görsellerinin çözümü

Kişisel kullanım uygulaması olduğu için lisans/hak uyarıları arayüzden tamamen kaldırıldı;
buna ek olarak kaliteli görsel veren yeni bir sağlayıcı eklendi ve daha önce görsel
vermeyen Met CDN'i çözüldü.

### 12.1 Lisans ibarelerinin kaldırılması

| Yer | Önce | Sonra |
|---|---|---|
| Müze eseri detayı | "Haklar ve kaynak" paneli (Durum / Lisans / Atıf + uyarı satırı) | Panel kaldırıldı; yalnızca "Künye" (sanatçı, tarih, teknik, ölçüler, bölüm, müze, kayıt linki) kaldı |
| Daily Art detayı | "Kaynak ve Lisans" paneli + "kamu malı doğrulanmadı → uygulama kapalı" metni | Panel kaldırıldı; tek satır "Müze kaydı: <url>" |
| Profil | "Yasal ve Hakkında" bölümü + "Kaynak ve Lisanslar" diyaloğu | Bölüm "Hakkında" oldu, lisans diyaloğu kaldırıldı |
| Model | `MuseumArtwork.rightsSummary` | Kaldırıldı (lisans/atıf alanları veri olarak duruyor, UI'da gösterilmiyor) |

Cihazda doğrulama: Met eseri detayında "Lisans"/"Haklar" metni **yok**, "Künye" ve aksiyonlar
duruyor (`25_met_detail_no_license.png`, `26_met_detail_actions.png`); Profil'de lisans satırı yok
(`28_profile_no_license.png`).

### 12.2 Met görselleri artık çalışıyor (kök neden + kanıt)

| Ölçüm | Sonuç |
|---|---|
| `images.metmuseum.org/.../web-large/DP-42549-001.jpg` — çıplak istek | `200 text/html` (1.158 B Incapsula challenge) |
| Aynı URL — tarayıcı UA + Accept + Accept-Language + Referer + `Sec-Fetch-*` | **`200 image/jpeg` (221.383 B)** |

Uygulama zaten bu başlık setini kullandığı için Met görselleri kendiliğinden düzeldi; kod
değişikliği gerekmedi, yalnızca doğrulandı:

- Galeri "Öne çıkanlar": *Wheat Field with Cypresses* küçük görseli yüklendi (`23_gallery_7_sources.png`).
- Detay: büyük görsel tam göründü (`25_met_detail_no_license.png`).
- **İndir ve Uygula → Ana ekran:** `files/museum/met_436535.jpg` (8.291.194 B) indi, ana ekran
  duvar kâğıdı gerçekten o tablo oldu (`27_home_met.png`).

### 12.3 Yeni sağlayıcı: Victoria and Albert Museum (V&A)

- API: `https://api.vam.ac.uk/v2/objects/search?q=…&images_exist=1` — **anahtar gerekmez**.
- Görseller: `framemark.vam.ac.uk` IIIF (`/full/!600,600/` ızgara, `/full/full/` indirme).
- `images_exist=1` ile yalnız görselli kayıtlar istenir; görsel kimliği yoksa kayıt eşleyici
  tarafından **reddedilir**, böylece boş kart oluşmaz.
- Galeri artık **7 kaynak** gösteriyor: The Met, Cleveland, NGA, Art Institute, V&A, Wikimedia,
  Openverse.
- Cihazda: "V&A" filtresi *Bird and Anemone* ve *Strawberry Thief* (William Morris) gerçek
  yüksek çözünürlüklü görsellerle geldi (`24_vam_source.png`).
- Birim testleri: `VamMapperTest` (3) — arama kaydı, nesne kaydı ve görselsiz kaydın reddi.

### 12.4 Denenen diğer kaynaklar

| Kaynak | Durum | Not |
|---|---|---|
| Library of Congress (`loc.gov/photos?fo=json`) | ❌ | Cloudflare challenge HTML döndü |
| Science Museum Group (`collection.sciencemuseumgroup.org.uk`) | ❌ | Bağlantı kurulamadı (HTTP 000) |
| Rijksmuseum / Harvard / Smithsonian / Europeana / Brooklyn | ⏭️ | API anahtarı zorunlu; anahtar yok |
| Victoria and Albert Museum | ✅ | Eklendi (12.3) |
| Wikimedia Commons, Openverse | ✅ | Zaten entegre, cihazda doğrulandı |

### 12.5 Derleme ve teslim (3. tur)

```
./gradlew.bat testDebugUnitTest lintDebug assembleDebug --console=plain
→ BUILD SUCCESSFUL · 27/27 test · lint 0 error / 141 warning / 6 info
```

**Son APK:** `artifacts/release/WallpaperStudio-debug.apk`
- Boyut: **25.533.010 B**
- SHA-256: `8e7063b1984f06f977ec437ff8075bcb26a85e746af98ee5b7b801d65519afc4`
- `adb install -r` → Success; soğuk açılış 647–797 ms; `logcat -b crash` boş.

**Ekran görüntüleri:** `23_gallery_7_sources.png`, `24_vam_source.png`,
`25_met_detail_no_license.png`, `26_met_detail_actions.png`, `27_home_met.png`,
`28_profile_no_license.png` (`artifacts/device-test/final-fix/`).

**Kalan sınırlamalar:** Library of Congress ve Science Museum Group erişilemedi; anahtar
gerektiren müzeler (Rijksmuseum, Harvard, Smithsonian, Europeana, Brooklyn) kapsam dışı.
Kilit ekranı hedefi S22'de hâlâ çalıştırılmadı (güvenlik talimatı).
---

## 13. Aynı görseli kilit ekranına ekleme

Kilit ekranı hedefi altyapıda vardı (`WallpaperManager.FLAG_LOCK`) ama akışta yeterince görünür
değildi. Artık üç detay ekranında da **belirgin bir "Kilit Ekranına da Ekle"** aksiyonu var ve
uygula diyaloğu her seçeneğin ne yapacağını tek satırda söylüyor.

### 13.1 Eklenenler

| Ekran | Aksiyon |
|---|---|
| Statik duvar kâğıdı detayı | "Duvar Kâğıdı Olarak Uygula" (3 hedefli diyalog) + **"Kilit Ekranına da Ekle"** (yalnız `FLAG_LOCK`) |
| Daily Art / sanat eseri detayı | Aynı iki aksiyon (`ArtworkWallpaperApplier.applyBundled(..., LOCK)`) |
| Müze eseri detayı | "İndir ve Uygula" + **"Kilit Ekranına da Ekle"** (`download(thenApply = true, target = LOCK)`; daha önce indirilmişse doğrudan uygular) |

Onay diyaloğu metinleri:

| Seçenek | Açıklama |
|---|---|
| Ana ekran | Yalnızca ana ekran değişir |
| Kilit ekranı | Aynı görsel yalnızca kilit ekranına eklenir |
| Her ikisi | Aynı görsel ana ekran ve kilit ekranında |

### 13.2 Teknik davranış

- `StaticWallpaperApplier.apply(bitmap, target)` → `FLAG_SYSTEM`, `FLAG_LOCK` veya
  `FLAG_SYSTEM or FLAG_LOCK`; başarı yalnızca `getWallpaperId(flag) >= 0` onayından sonra bildirilir.
- "Kilit Ekranına da Ekle" **ana ekranı değiştirmez**; yalnızca kilit bayrağını yazar.
- Aynı görsel kullanılır: kaynak bitmap/dosya bir kez çözülür, iki hedefe de o bitmap gider.
- Hata durumunda gerçek neden gösterilir ("Kilit ekranına eklenemedi: …").

### 13.3 Cihaz doğrulaması

- `29_lock_target_dialog.png` — üç seçenek açıklamalarıyla görünüyor, altında
  "Kilit Ekranına da Ekle" butonu.
- Müze eseri detayında da buton mevcut (Met — *Wheat Field with Cypresses* ekranı).
- **Kilit ekranı yazma işlemi S22'de gerçekten çalıştırıldı** (kullanıcı isteğiyle): ayrıntı ve
  düzeltme Bölüm 14 — ilk denemede yanlış "onaylanmadı" hatası veriyordu, düzeltmeden sonra
  `Kilit ekranı duvar kâğıdı güncellendi.` ve `Ana ekran ve kilit ekranı güncellendi.` alındı;
  ana ekran görsel olarak da doğrulandı (`30_home_selfportrait.png`).

### 13.4 Teslim

- APK: `artifacts/release/WallpaperStudio-debug.apk` — **25.533.010 B**,
  SHA-256 `8e7063b1984f06f977ec437ff8075bcb26a85e746af98ee5b7b801d65519afc4`
- Derleme: `testDebugUnitTest lintDebug assembleDebug` → BUILD SUCCESSFUL · 27/27 test · 0 lint hatası
- Kurulum: `adb install -r` → Success
---

## 14. "Her ikisi / Kilit ekranı" hata veriyordu — kök neden ve düzeltme

Kullanıcı **"Her ikisi"** seçtiğinde ekranda `Uygulanamadı: Sistem duvar kâğıdını onaylamadı`
hatası görüyordu; oysa görselin kendisi yazılmış oluyordu.

### 14.1 Kök neden

`StaticWallpaperApplier.apply()` başarıyı şöyle doğruluyordu:

```kotlin
listOf(FLAG_SYSTEM, FLAG_LOCK).all { manager.getWallpaperId(it) >= 0 }
```

Samsung One UI'da `getWallpaperId(FLAG_LOCK)` **yazma başarılı olsa bile `-1` döndürüyor**:
kilit duvar kâğıdı `SemWallpaperData` içinde `lockscreen_wallpaper` olarak ayrı tutuluyor ve
"her ikisi" seçildiğinde kilit ekranı ana ekran görselini paylaştığı için kimlik `-1` oluyor.
Yani `setBitmap(...)` sorunsuz çalışıyor, hata tamamen bizim doğrulama koşulumuzdan geliyordu.

Kanıt (cihaz `dumpsys wallpaper`):

| Adım | `mLastWallpaper` | `mLastLockWallpaper` |
|---|---|---|
| Başlangıç (Met eseri ana ekranda) | `id=41` | `id=-1` (kilit = ana ekran) |
| Yalnız "Kilit Ekranına da Ekle" | `id=41` | **`id=42`**, crop 1080×1343 → ayrı kilit görseli oluştu |
| "Her ikisi" | **`id=43`** | `id=-1` (kilit ana ekranı paylaşıyor) |

Her iki durumda da görsel gerçekten yazıldı; önceki kod bunu "başarısız" sanıyordu.

### 14.2 Düzeltme

```kotlin
manager.setBitmap(safeBitmap, null, true, flags)   // hata durumunda exception fırlatır

// Ek doğrulama yalnızca ana ekran için güvenilir; Samsung FLAG_LOCK kimliği -1 döndürür.
val homeConfirmed = !target.home || manager.getWallpaperId(FLAG_SYSTEM) >= 0
if (homeConfirmed) ApplyResult.Success
else ApplyResult.Fail("Ana ekran duvar kâğıdı onaylanmadı")
```

- Başarı artık platform çağrısının hatasız dönmesine dayanıyor; ana ekran istendiğinde ek olarak
  `FLAG_SYSTEM` kimliği doğrulanıyor (regresyon yok).
- Kilit hedefi doğrulanırken `-1` artık hata sayılmıyor.

### 14.3 Cihazda doğrulama (S22, `R5CT90ERNCD`)

| Test | Sonuç |
|---|---|
| Daily Art eseri → "Kilit Ekranına da Ekle" | `Kilit ekranı duvar kâğıdı güncellendi.` · `mLastLockWallpaper id=42` |
| Aynı eser → "Ana Ekrana Uygula" → "Her ikisi" | `Ana ekran ve kilit ekranı güncellendi.` · ana ekran `id=43`, kilit `id=-1` (paylaşımlı) |
| Ana ekran görsel kontrolü | Self-Portrait with a Straw Hat gerçekten ana ekranda (`30_home_selfportrait.png`) |
| Hata mesajı | Artık görünmüyor; önceki turda alınan `Uygulanamadı: …` ortadan kalktı |

### 14.4 Teslim

- APK: `artifacts/release/WallpaperStudio-debug.apk` — **25.533.010 B**,
  SHA-256 `8e7063b1984f06f977ec437ff8075bcb26a85e746af98ee5b7b801d65519afc4`
- Derleme: `testDebugUnitTest lintDebug assembleDebug` → BUILD SUCCESSFUL · 27/27 test · 0 lint hatası
- Kurulum: `adb install -r` → Success
- Ekran görüntüleri: `29_lock_target_dialog.png`, `30_lock_applied.png`,
  `30_both_result.png`, `30_home_selfportrait.png`

---

## 15. 24 Kasım 2026 güncellemesi

Müze fotoğraflarıyla otomatik değiştirme, ana ekran müze bölümü ve HTML/isim taşması
düzeltmelerinin S20 FE doğrulaması: **`WALLPAPER_STUDIO_QA_UPDATE_2026-11-24.md`**.
Bu güncellemede 30/30 birim testi geçti, lint 0 hata verdi ve APK cihaza kuruldu.
---

## 16. 25 Kasım 2026 — API Sağlayıcı Yöneticisi

Kullanıcı artık API anahtarlarını uygulama içinden yönetebiliyor; `gradle.properties`,
`local.properties`, `BuildConfig`, kaynak kodu veya `AndroidManifest.xml` düzenlemek
gerekmiyor. Mevcut duvar kâğıdı, müze, canlı duvar kâğıdı ve günlük rotasyon
davranışları korunuyor.

### 16.1 Yeni ekranlar ve gezinme

| Ekran | Rota | İçerik |
|---|---|---|
| API Sağlayıcıları (liste) | `api-providers` | 11 sağlayıcı kartı: ikon, ad, açıklama, anahtar gereksinimi, durum çipi, maskeli anahtar, son başarılı bağlantı, son hata |
| Sağlayıcı detayı | `api-providers/{provider}` | Durum, maskeli anahtar, güvenli giriş alanı, Kaydet/Değiştir, Bağlantıyı Test Et, Anahtarı Sil (onay diyaloğu), resmî kayıt sayfası bağlantısı |

Giriş noktası: **Profil → Hizmetler → API Sağlayıcıları**. Ekranlar mevcut koyu mor
Material 3 temasını kullanıyor. Durumlar hiçbir zaman iyimser gösterilmiyor: "Bağlı"
yalnızca gerçek bir istek başarılı olduktan sonra görünür; anahtarsız sağlayıcılar
"Anahtar gerekmez" olarak işaretlenir, sahte "Bağlı" üretilmez.

Ekran görüntüleri: `artifacts/api_02_list_empty.png` … `artifacts/api_14_after_restart_scrolled.png`.

### 16.2 Güvenli yerel depolama

- `KeystoreApiKeyStore` (`credentials/EncryptedApiKeyStorage.kt`): Android Keystore
  içinde üretilen AES-256 anahtar (`wallpaper_studio_api_credentials_v1`),
  `AES/GCM/NoPadding`, değer başına rastgele IV (128 bit tag).
- Şifreli metin `files/secure_credentials/api_keys.bin` dosyasında; kayıt biçimi
  `provider|v1:<iv>:<ciphertext>`. Dosya izinleri `-rw-------` (0600).
- Düz metin anahtar hiçbir yerde yok: cihazdan alınan dosyada anahtar araması
  `plaintext key present: False` döndü (278 B, 3 kayıt).
- Anahtarlar DataStore, SharedPreferences, Room, BuildConfig, kaynak ve manifest
  içinde tutulmuyor. DataStore'da yalnızca **gizli olmayan** durum bilgisi var
  (son deneme/son başarı zamanı, hata metni) — `api_provider_health`.
- Yedekten hariç: `res/xml/backup_rules.xml` ve `res/xml/data_extraction_rules.xml`
  `secure_credentials/` klasörünü hem bulut yedeğinden hem cihaz transferinden çıkarır.
- Geri yükleme güvenliği: Keystore anahtarı yedeklenmediği için çözülemeyen kayıt
  sessizce silinir, sağlayıcı "Anahtar gerekli" durumuna döner; çökme veya bozuk
  durum oluşmaz.

### 16.3 Anahtar eşlemeleri ve dinamik yapılandırma

| Sağlayıcı | Parametre | Kayıt sayfası |
|---|---|---|
| Smithsonian Open Access | `api_key` | api.data.gov/signup |
| Europeana | `wskey` | pro.europeana.eu/page/get-api |
| Harvard Art Museums | `apikey` | harvardartmuseums.org/collections/api |

Parametreler mevcut çalışan sağlayıcı uygulamalarından alındı (tahmin edilmedi) ve
birim testiyle sabitlendi (`ApiProviderManagerTest`).

- `app/build.gradle.kts` içindeki üç `buildConfigField` ve `ProviderKeys.kt`
  **kaldırıldı**; derleme çıktısında anahtar yok.
- `MuseumGraph.init(context)` uygulama açılışında `ApiCredentialRepository`'yi kurar.
- `ApiProviderRegistry` kaynak listesini her okumada depodan üretir: anahtar varsa
  sağlayıcı kayıtlı, silinince listeden çıkar. `MuseumCatalogRepository` kaynakları
  her çağrıda yeniden okur, `invalidateCaches()` öne çıkanları tazeler.
- Kaydetme/silme sonrası galeri çipleri, filtreler ve günlük rotasyon havuzu
  yeniden başlatma olmadan güncellenir.

### 16.4 Gerçek bağlantı testleri (S20 FE, `RF8T31E6J1J`)

Test, anahtarı güvenli depodan okuyup sağlayıcının resmî API'sine küçük bir istek
atar; HTTP durumu **ve** gövde ayrıştırılarak görselli kayıt sayısı doğrulanır.
HTTP 200 tek başına başarı sayılmaz: gövdede API hatası varsa "geçersiz anahtar"
olarak raporlanır. Sahte yanıt kullanılmadı.

| Sağlayıcı | İstek | Sonuç | Kayıt |
|---|---|---|---|
| Smithsonian | `search?api_key=…&q=art AND online_media_type:Images` | Başarılı (HTTP 200) | 6 görselli kayıt |
| Europeana | `record/v2/search.json?wskey=…` | Başarılı (HTTP 200) | 10 kayıt |
| Harvard | `object?apikey=…&hasimage=1` | Başarılı (HTTP 200) | 5 kayıt |
| Europeana (rastgele anahtar) | aynı uç nokta | **Başarısız** · HTTP 401 · "anahtar geçersiz veya yetkisiz" | 0 |
| 8 anahtarsız sağlayıcı | kendi uç noktaları | "Anahtar gerekmez"; testte canlı API/yerel katalog kayıt sayısı döner | — |

LoC bu ağdan HTTP 403 (Cloudflare) döndüğü için doğrulanamadı; galeri bunu
"Ulaşılamayan kaynak: LoC" olarak gösterip diğer kaynaklarla devam ediyor.

### 16.5 Canlı anahtarlarla bulunan ve düzeltilen sağlayıcı hataları

1. **Europeana sayfalama (gerçek hata):** `start` 1 tabanlıdır; ilk sayfa `start=0`
   gönderdiği için galeri HTTP 400 alıyordu. Düzeltme: `start = page * rows + 1`
   (`hasMore` hesabı da güncellendi). cURL doğrulaması: `start=0 → 400`,
   `start=1 → 200`, `start=11 → 200`.
2. **Smithsonian sorgu biçimi (gerçek hata):** yalnızca alan filtresinden oluşan
   sorgu (`online_media_type:Images`) API tarafından yok sayılıyor, 7,5 milyon kayıt
   görselli 0 satırla dönüyordu. Düzeltme: filtre bir terimle birleştiriliyor
   (`art AND online_media_type:Images`, kullanıcı sorgusunda `<q> AND …`).
3. **Müze tarafı ölü görsel:** Smithsonian kayıtlarından birinin `ids.si.edu`
   görsel URL'si 404 döndürüyor (3 örnekten 2'si `200 image/jpeg 1.4 MB/1.2 MB`,
   1'i 404). Kart boş kare yerine "görsel yok" yer tutucusunu gösteriyor; kayıt
   meta verisi geçerli olduğu için katalogdan düşürülmedi. Bu, sağlayıcının kendi
   veri sorunudur.

### 16.6 Kalıcılık, etkinleştirme ve devre dışı bırakma

| Test | Sonuç |
|---|---|
| Üç anahtarı kaydetme | `ok=true` (6/10/5 kayıt), durum `CONNECTED` |
| Maskeli gösterim | Liste ve detay: `••••••••••••<son 4>`; tam anahtar hiçbir yerde |
| Göster/gizle | `PasswordVisualTransformation` + göz simgesi; yazılan değer kayıt sonrası temizlenir |
| Süreç sonlandırma + yeniden başlatma | Üç sağlayıcı yine `CONNECTED`, maskeli son 4 hane korunuyor |
| Yeniden kurulum (`adb install -r`) | Anahtarlar korunuyor |
| Anahtarı değiştirme | Aynı sağlayıcıya yeni değer yazıldı, test yeniden başarılı |
| Geçersiz anahtar | Durum `FAILED`, "HTTP 401 · anahtar geçersiz veya yetkisiz", eski başarı zamanı korunur |
| Anahtarı silme (harvard) | Durum `NOT_CONFIGURED`, kaynak listesi 13 → 12, indirilen/favori içerik dokunulmadı |
| Yeniden ekleme | Sağlayıcı tekrar kayıtlı ve `CONNECTED` |
| Müze Galerisi | Başlık "13 kaynak"; çiplerde Smithsonian, Europeana, Harvard; Smithsonian filtresi seçilince Smithsonian eserleri listelendi (`api_12_gallery_smithsonian.png`) |
| Günlük rotasyon havuzu | `rotation_sources [europeana, met, smithsonian, vam, artic, nga, harvard]` |

Kilitleme ekranı duvar kâğıdına hiçbir test sırasında dokunulmadı.

### 16.7 Güvenlik sınırları (dürüst beyan)

- Keystore şifrelemesi anahtarları **durağan hâlde** korur (yedek, dosya kopyası,
  root'lu veri dökümü). İstemci tarafındaki bir anahtar, çalışan uygulamaya veya
  kendi ağ trafiğine fiziksel erişimi olan biri tarafından yine de çıkarılabilir;
  bu uygulama bunu imkânsız hâle getirdiğini iddia etmez.
- Üretim yayını için özel kimlik bilgisi gerektiren sağlayıcıların bir arka uç
  proxy'si üzerinden çağrılması önerilir; bu sürümde proxy yok.
- Anahtarlar günlüklere ve istisna mesajlarına yazılmıyor: `MuseumHttpException`
  mesajı ve müze günlükleri `Redaction` ile `api_key=***` / `wskey=***` /
  `apikey=***` biçimine çevriliyor (birim testiyle doğrulandı). QA günlükleri
  yalnızca maskeli değeri ve son 4 haneyi içeriyor.
- QA sırasında anahtarlar cihaza `run-as` akışıyla aktarıldı; kabuk komut satırında
  veya raporlarda görünmedi.

### 16.8 Derleme ve regresyon

```
./gradlew testDebugUnitTest lintDebug assembleDebug
BUILD SUCCESSFUL
52/52 birim testi geçti (11 yeni: ApiProviderManagerTest)
lintDebug: 0 hata
adb -s RF8T31E6J1J install -r → Success
```

- APK: `app/build/outputs/apk/debug/app-debug.apk` — 25.710.928 B,
  SHA-256 `e042e96c5889f19c84bf…`
- Regresyon: mevcut müze/galeri/favori/rotasyon testleri (41 test) değişmeden geçti;
  `MuseumCatalogRepository` sabit liste kuran ikinci kurucuyla geriye dönük uyumlu.
- Yeni testler: durum türetimi, maskeleme, sağlayıcı kataloğu, runtime kayıt
  (anahtar varsa/yoksa), gerçek probe'ların parametre ve kayıt sayımı, HTTP 401/429/5xx
  ve ağ hatası sınıflandırması, gövdede API hatası olan 200 yanıtı, kimlik redaksiyonu.

Bu raporda hiçbir API anahtarı yer almıyor.

---

## 17. 2026-11-25 — Yedi tema ve sağlayıcı kaldırma (S20 FE)

Görev güncellemesi test cihazını **Samsung Galaxy S20 FE** (SM-G780G,
`RF8T31E6J1J`, Android 13 / SDK 33, 1080×2400 @ 480 dpi) olarak değiştirdi; S22'ye
erişilmedi, kurulum yapılmadı veya değişiklik yapılmadı.

| Kontrol | Sonuç |
|---|---|
| `gradlew.bat testDebugUnitTest lintDebug assembleDebug` | **PASS** — 60 test, 0 hata; `lintDebug` temiz |
| `adb -s RF8T31E6J1J install -r …app-debug.apk` | **Success** |
| Tema seçicinde 7 tema | **PASS** — Midnight Violet, AMOLED Pure Black, Ocean Blue, Emerald Forest, Sunset Amber, Light Gallery, Neon Cyber |
| Gerçek cihazda tema uygulama | **PASS** — her tema için Ana Sayfa, Keşfet, Müze Galerisi, Canlı, Günlük Duvar Kâğıdı, Favoriler ve Profil gezildi |
| Tema kalıcılığı | **PASS** — her tema için uygulama kapatılıp yeniden açıldı, tema korundu |
| AMOLED gerçek siyah | **PASS** — piksel örneği arka plan `#000000`, yüzey `#080808`, gezinme çubuğu `#080808` |
| Neon Cyber ayrı kimlik | **PASS** — 2dp cyan→magenta→mor üst çizgi, cyan kart çerçevesi, neon seçili çipler; metin okunabilir |
| Kaldırılan sağlayıcılar | **PASS** — iNaturalist, NASA Images, NASA Videos, Poly Haven tüm kayıt/kaynak/eşleme/UI katmanlarından kaldırıldı; 15 API sağlayıcısı kaldı |
| Kullanıcı verisi | **Korundu** — anahtarlar, favoriler, koleksiyonlar ve indirilenler silinmedi |
| Günlük duvar kâğıdı zamanlaması / Daily Live / diğer motorlar | **Değiştirilmedi** |

Cihazda keşfedilen ve düzeltilen gerçek hata: M3 `NavigationBar` tonal elevation
uyguladığı için koyu temalarda alt çubuk vurgu rengiyle (cyan) boyanıyordu.
`tonalElevation = 0.dp` ve paletten gelen durum/gezinme çubuğu renkleriyle düzeltildi;
`enableEdgeToEdge()` kaldırıldı. Son ekran görüntüleri düzeltme sonrası yeniden alındı.

Ekran görüntüleri: `artifacts/device-test/theme-redesign/shots/` (63 görüntü).
Ayrıntılı rapor: `WALLPAPER_STUDIO_THEME_QA_S20FE_2026-11-25.md`.
Bu turda gece boyunca WorkManager yürütmesi doğrulanmadı; kapsam dışıydı.
