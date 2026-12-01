# MANIFEST — İnceleme Paketi

Bu dosya, paketteki her belgenin neden üretildiğini ve kod kesitlerinin hangi satır
aralıklarından alındığını listeler. Kaynak kod değiştirilmemiştir; her şey kopya/dokümandır.

## Belge seçimleri

| Dosya | Satır | Neden |
|---|---:|---|
| `00_OKUBENI.md` | 33 | Paketin sınırlarını, okuma sırasını ve gizlilik politikasını tanımlar. |
| `01_GENEL_BAKIS.md` | 55 | Uygulamanın amacı, özellikleri, çalıştırma adımları ve ortam yapılandırması. |
| `02_MIMARI.md` | 112 | Modül bağımlılıkları ve iki mermaid şeması; harici AI için sistem haritası. |
| `03_VERI_MODELI.md` | 113 | Room/DataStore/dosya şemaları, migration'lar ve ilişkiler. |
| `04_AKISLAR.md` | 102 | Yetkilendirme, ana akışlar, API uçları ve hata yönetimi. |
| `05_KOD_KESITLERI.md` | 3217 | Kaynak koddan birebir alınmış satır aralıklı kesitler. |
| `06_BILINEN_SORUNLAR.md` | 70 | Paket hazırlayanın tespit ettiği risk/şüpheler, dosya+satır referanslı. |
| `07_INCELEME_SORULARI.md` | 64 | Harici inceleyicinin cevaplaması gereken 14 somut soru. |

## Kod kesitleri

| # | Dosya | Satırlar | Neden |
|---:|---|---:|---|
| 1 | `app/build.gradle.kts` | 1–103 | Bağımlılıklar, SDK seviyeleri ve debug QA receiver placeholder'ı. |
| 2 | `gradle/libs.versions.toml` | 1–40 | Sürüm kataloğu; harici inceleyici bağımlılık sürümlerini görmeden yargılayamaz. |
| 3 | `app/src/main/AndroidManifest.xml` | 1–81 | İzinler ve dört giriş noktası: Activity, QA receiver, FileProvider, WallpaperService. |
| 4 | `app/src/main/java/com/wallpaperstudio/app/WallpaperStudioApp.kt` | 1–54 | Application giriş noktası, servis locator ve başlangıç migrasyon/scheduler akışı. |
| 5 | `app/src/main/java/com/wallpaperstudio/app/WallpaperStudioApp.kt` | 65–108 | Paylaşılan Coil ImageLoader, bellek/disk cache sınırları ve başlık interceptor'u. |
| 6 | `app/src/main/java/com/wallpaperstudio/app/MainActivity.kt` | 58–85 | Compose setContent, tema ve QA rota extra'sı. |
| 7 | `app/src/main/java/com/wallpaperstudio/app/MainActivity.kt` | 95–138 | AppRoot, NavHost ve ilk rota seçimi. |
| 8 | `app/src/main/java/com/wallpaperstudio/app/MainActivity.kt` | 139–230 | Kalan tüm composable rotalar ve argüman tanımları. |
| 9 | `app/src/main/java/com/wallpaperstudio/app/MainActivity.kt` | 262–305 | Alt navigasyonun tema token'larıyla boyanması. |
| 10 | `app/src/main/java/com/wallpaperstudio/app/ui/navigation/NavDestinations.kt` | 1–86 | Uygulamanın tüm rota sabitleri ve sekme tanımları. |
| 11 | `app/src/main/java/com/wallpaperstudio/app/QaTestReceiver.kt` | 26–41 | Debug-only QA köprüsünün release build'de devre dışı kalması. |
| 12 | `app/src/main/java/com/wallpaperstudio/app/QaTestReceiver.kt` | 283–323 | Duvar kâğıdı kimliği, hedef denemesi ve üretim rotasyon çağrısı. |
| 13 | `app/src/main/java/com/wallpaperstudio/app/QaTestReceiver.kt` | 438–467 | QA broadcast action ve extra sabitleri (güvenlik yüzeyi). |
| 14 | `app/src/main/java/com/wallpaperstudio/app/domain/model/Models.kt` | 1–80 | WallpaperItem, içerik tipi ve sahiplik modelleri. |
| 15 | `app/src/main/java/com/wallpaperstudio/app/domain/model/Models.kt` | 150–221 | Yedi temalı ThemeMode registry ve eski değer dönüşümü. |
| 16 | `app/src/main/java/com/wallpaperstudio/app/domain/model/MuseumArtwork.kt` | 1–57 | Sağlayıcı kimlikleri ve hak durumu modeli. |
| 17 | `app/src/main/java/com/wallpaperstudio/app/domain/model/MuseumArtwork.kt` | 145–230 | İçerik sınıflandırması ve birleşik eser modeli. |
| 18 | `app/src/main/java/com/wallpaperstudio/app/domain/model/DailyRotation.kt` | 1–87 | Tek otomasyon yapılandırması, yerel kaynaklar ve stratejiler. |
| 19 | `app/src/main/java/com/wallpaperstudio/app/domain/model/RotationMigration.kt` | 1–88 | Eski ayarlardan tek modele tek seferlik geçişin saf modeli. |
| 20 | `app/src/main/java/com/wallpaperstudio/app/data/local/Entities.kt` | 1–91 | Altı Room tablosunun alanları ve tipleri. |
| 21 | `app/src/main/java/com/wallpaperstudio/app/data/local/AppDatabase.kt` | 1–85 | Veritabanı sürümü, DAO'lar ve 1→4 migrasyonları. |
| 22 | `app/src/main/java/com/wallpaperstudio/app/credentials/EncryptedApiKeyStorage.kt` | 20–97 | API anahtarlarının Keystore + AES-GCM ile saklanması ve self-heal. |
| 23 | `app/src/main/java/com/wallpaperstudio/app/credentials/EncryptedApiKeyStorage.kt` | 99–186 | Anahtar üretimi, şifreleme ve dosya biçimi. |
| 24 | `app/src/main/java/com/wallpaperstudio/app/credentials/ApiCredentialRepository.kt` | 16–78 | Runtime credential state'i ve masked UI durumu. |
| 25 | `app/src/main/java/com/wallpaperstudio/app/credentials/ApiCredentialRepository.kt` | 80–137 | Anahtar kaydetme/test etme/silme ve maskelenmiş değer. |
| 26 | `app/src/main/java/com/wallpaperstudio/app/credentials/ApiProvider.kt` | 28–72 | Provider kayıt şeması ve anahtar isteyen sağlayıcılar. |
| 27 | `app/src/main/java/com/wallpaperstudio/app/credentials/ApiProvider.kt` | 125–181 | Ek sağlayıcılar, bloklananlar ve keyless kaynaklar. |
| 28 | `app/src/main/java/com/wallpaperstudio/app/credentials/ApiProviderRegistry.kt` | 21–55 | Anahtara göre aktif sağlayıcı listesinin kurulması. |
| 29 | `app/src/main/java/com/wallpaperstudio/app/credentials/ApiProviderConnectionTester.kt` | 32–67 | Gerçek bağlantı testi ve hata sınıflandırması. |
| 30 | `app/src/main/java/com/wallpaperstudio/app/museum/MuseumHttp.kt` | 42–88 | Paylaşılan OkHttp fetcher, retry ve iptal davranışı. |
| 31 | `app/src/main/java/com/wallpaperstudio/app/museum/MuseumCatalogRepository.kt` | 35–107 | Sağlayıcıları birleştiren, hatayı izole eden katalog. |
| 32 | `app/src/main/java/com/wallpaperstudio/app/museum/sources/ArtworkSource.kt` | 1–31 | Tüm sağlayıcıların uyması gereken sözleşme. |
| 33 | `app/src/main/java/com/wallpaperstudio/app/museum/MiniJson.kt` | 147–185 | Harici JSON kütüphanesi olmadan veri çıkarma yardımcıları. |
| 34 | `app/src/main/java/com/wallpaperstudio/app/museum/NewProviderMappers.kt` | 1–52 | Metadata→model dönüşümü, URL ve hak doğrulaması. |
| 35 | `app/src/main/java/com/wallpaperstudio/app/wallpaper/DailyWallpaperRepository.kt` | 58–129 | Üretim rotasyon hattı: config, kısıtlar, kaynak ve aday toplama. |
| 36 | `app/src/main/java/com/wallpaperstudio/app/wallpaper/DailyWallpaperRepository.kt` | 200–259 | Hedef seçimi, fallback, uygulama ve geçmiş yazımı. |
| 37 | `app/src/main/java/com/wallpaperstudio/app/wallpaper/StaticWallpaperApplier.kt` | 1–96 | FLAG_LOCK/FLAG_SYSTEM uygulama mantığı ve OEM workaround'u. |
| 38 | `app/src/main/java/com/wallpaperstudio/app/worker/AutoChangeScheduler.kt` | 17–83 | Unique periodic WorkManager işi ve config imzası. |
| 39 | `app/src/main/java/com/wallpaperstudio/app/worker/AutoChangeWorker.kt` | 1–62 | Tek worker, yeniden tetikleme kilidi ve sonuç eşlemesi. |
| 40 | `app/src/main/java/com/wallpaperstudio/app/worker/DailyRotationEngine.kt` | 1–55 | 30 günlük tekrar önleme ve dengeli seçim algoritması. |
| 41 | `app/src/main/java/com/wallpaperstudio/app/data/prefs/SettingsRepository.kt` | 165–217 | Canonical DailyWallpaperConfig okuma ve yazma. |
| 42 | `app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt` | 36–82 | Canlı duvar kâğıdı config'i ve sistem preview kaydı. |
| 43 | `app/src/main/java/com/wallpaperstudio/app/live/LiveWallpaperService.kt` | 214–257 | Çalışan engine'in config değişimini güvenli yeniden yüklemesi. |
| 44 | `app/src/main/java/com/wallpaperstudio/app/live/LiveConfig.kt` | 1–65 | Canlı duvar kâğıdı kalıcı config'i. |
| 45 | `app/src/main/java/com/wallpaperstudio/app/ui/theme/Color.kt` | 37–129 | ThemePalette şeması ve saf siyah AMOLED token'ları. |
| 46 | `app/src/main/java/com/wallpaperstudio/app/ui/theme/Color.kt` | 239–308 | Neon Cyber paleti ve yedi temalı registry. |
| 47 | `app/src/main/java/com/wallpaperstudio/app/ui/theme/Theme.kt` | 20–108 | MaterialTheme + sistem barlarının tema uygulaması. |
| 48 | `app/src/main/java/com/wallpaperstudio/app/ui/viewmodel/DailyViewModel.kt` | 90–137 | Teşhis ve test rotasyonunun IO dispatcher'a alınması. |

## Toplam istatistik

- Markdown belge: **8** (MANIFEST hariç) + bu dosya = 9.
- Kod kesiti: **48**.
- Farklı kaynak dosyası: **34**.
- Kesitlerdeki kaynak kodu satırı: **2972**.
- Belge satırı (MANIFEST hariç): **3766**.
- Gizli bilgi taraması: **yok**. `local.properties` (SDK yolu) pakete alınmadı;
  API anahtarları yalnızca parametre adı (`api_key`, `wskey`, `apikey`) veya
  `***REDACTED***` olarak geçti; cihazdan alınmış kullanıcı/kayıt verisi ve log çıktısı yok.
- Not: `06_BILINEN_SORUNLAR.md` içindeki maddeler doğrulanmış bulgu ile
  `belirsiz:` işaretli şüpheleri ayırır; şüpheler düzeltme olarak sunulmaz.
