# 01 — Genel Bakış

## Uygulama adı ve amacı

**Wallpaper Studio** — Android için tek aktiviteli bir **duvar kâğıdı keşif ve kişiselleştirme**
uygulaması. Kullanıcıya statik duvar kâğıtları, müze/open-access eserleri, çevrimiçi görsel
sağlayıcılar, canlı (video/parçacık) duvar kâğıtları, 3D/paralaks önizleme ve otomatik rotasyon
sunar. Uygulama tamamen cihaz üzerinde çalışır; bir kullanıcı hesabı veya backend'i yoktur.

Hedef kullanıcı: telefonunun ana/kilit ekranını sık sık değiştiren, müze ve doğa içeriklerini
özel lisans kaygısı olmadan kullanmak isteyen, AMOLED siyahı ve canlı efektlere ilgi duyan
Android kullanıcıları.

## Temel özellikler

- **Keşif:** arama, kategori çipleri, iki sütunlu grid, favoriler, koleksiyonlar.
- **Müze galerisi:** The Met, Cleveland, NGA, Art Institute, V&A, Rijksmuseum, Smithsonian,
  Harvard, Europeana, Library of Congress, Wikimedia Commons, Openverse için birleşik katalog.
- **İçerik genişletmesi:** NPS ve Flickr (anahtar gerekli), Wallhaven (SFW), NPS/Flickr/Wallhaven
  yanında USGS/NOAA kayıtları bloklanmış olarak gösterilir; iNaturalist, NASA Images/Videos ve
  Poly Haven bu sürümden çıkarılmıştır.
- **Günlük Duvar Kâğıdı:** tek kanonik yapılandırma ile çoklu kaynak, yerel kaynaklar, kategori,
  sıklık, strateji, Wi-Fi/mobil veri, indirme sınırı, ana+kilit hedefi, 30 günlük tekrar önleme,
  çevrimdışı yerel adaylar, "Şimdi Test Et" ve "Şimdi Değiştir".
- **Günlük Canlı:** Wikimedia Motion ve kullanıcı videoları + uygulama içi parçacık efektleri;
  mevcut sistem canlı duvar kâğıdını sessizce değiştirmez.
- **Sağlayıcı yönetimi:** Profil → API Sağlayıcıları; anahtarlar çalışma zamanında girilir,
  Android Keystore + AES-GCM ile şifrelenir, maskeli gösterilir ve gerçek bağlantı testi yapılır.
- **Tema:** Midnight Violet, Pure AMOLED Black, Ocean Blue, Emerald Forest, Sunset Amber,
  Light Gallery, Neon Cyber — yedi tam Material 3 paleti; anında uygulanır ve DataStore'da kalır.
- **Görsel performans:** tek paylaşılan OkHttp/Coil yükleyici, 32–64 MB Coil bellek cache'i,
  uyarlanabilir disk cache, sayfalama, iptal edilebilir istekler.

## Çalıştırma adımları

1. Android Studio / JDK 17 ve Android SDK 35 kurulu olmalı.
2. Proje kökünde: `gradlew.bat testDebugUnitTest lintDebug assembleDebug`
   (Linux/macOS: `./gradlew ...`).
3. Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
4. Cihaza kurulum: `adb install -r app\build\outputs\apk\debug\app-debug.apk`.
5. İlk açılışta API anahtarı gerekmez; anahtar isteyen sağlayıcılar Profil ekranından eklenir.

## Ortam değişkenleri / yapılandırma

| Öğe | Durum |
|---|---|
| `ANDROID_HOME` / `local.properties` `sdk.dir` | Yol `***REDACTED***`; pakete alınmadı. |
| `.env` dosyası | Yok. |
| API anahtarları | BuildConfig/Gradle'da **değil**; cihazda Keystore ile şifreli saklanır. |
| İzinler | `INTERNET`, `ACCESS_NETWORK_STATE`, `SET_WALLPAPER`, `READ_MEDIA_VIDEO`, `READ_EXTERNAL_STORAGE` (≤32). |
| QA receiver | Debug build'de `exported=true`, release build'de `false`. |
| `qa_route` intent extra'sı | Debug ekran görüntüsü alma kolaylığı; tüm build'lerde derlenir (bkz. `06_BILINEN_SORUNLAR.md`). |

Harici inceleyici için kritik bağlam: uygulamanın "giriş" akışı kullanıcı oturumu değil,
**yerel izinler + çalışma zamanı sağlayıcı anahtarları + WorkManager** etrafında döner.
