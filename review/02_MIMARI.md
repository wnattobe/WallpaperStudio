# 02 — Mimari

## Teknoloji yığını

- Kotlin 1.9.24, AGP 8.7.2, Java 17, compileSdk/targetSdk 35, minSdk 26.
- Jetpack Compose + Material 3 + Navigation Compose, BOM 2024.06.00.
- Room 2.6.1 (kapt), DataStore Preferences 1.1.1, WorkManager 2.9.0.
- Coil 2.6.0 (paylaşılan ImageLoader, OkHttp interceptor), Media3 ExoPlayer 1.3.1.
- OkHttp (MuseumHttp ve Coil), Android Keystore + AES/GCM, MiniJson (özel JSON okuyucu).
- JUnit 4 birim testleri; instrumented test iskeleti mevcut.

## Klasör yapısı (app/src/main/java/com/wallpaperstudio/app)

```text
app/
  MainActivity.kt              Tek Activity, NavHost, alt navigasyon
  WallpaperStudioApp.kt        Application, servis locator, ImageLoaderFactory
  QaTestReceiver.kt            Debug-only broadcast köprüsü
  credentials/                 ApiProvider registry, Keystore depolama, bağlantı testi
  data/
    local/                     Room entity/DAO/database ve migrasyonlar
    prefs/                     DataStore ayarları, RotationStatusStore
    SampleArtwork.kt, SampleWallpapers.kt, FavoritesRepository.kt
  domain/model/                WallpaperItem, MuseumArtwork, DailyWallpaperConfig, ThemeMode, migrasyon
  live/                        LiveWallpaperService, LiveConfig
  motion/                      MotionMedia, Wikimedia video kaynağı
  museum/                      Katalog, HTTP, mapper'lar, metadata cache, arama kaynakları
  ui/
    components/                DesignSystem, WallpaperAsyncImage, LiveWallpaperControls
    navigation/                Destination/Routes, ViewModels factory'leri
    screens/                   Home, Explore, Museum, Daily*, Profile, Detail, Source, Theme dialog
    theme/                     Color/Type/Theme
    viewmodel/                 Home, Catalog, Detail, Settings, Daily
  wallpaper/                   DailyWallpaperRepository, Static/Artwork applier, DownloadRepository
  worker/                      AutoChangeScheduler/Worker, DailyRotationEngine, DailyLiveScheduler/Worker
```

## Modül bağımlılıkları (mermaid)

```mermaid
graph TD
    App[WallpaperStudioApp] --> Graph[MuseumGraph]
    App --> Sched[AutoChangeScheduler]
    App --> LiveSched[DailyLiveScheduler]
    App --> Act[MainActivity / NavHost]
    Graph --> Registry[ApiProviderRegistry]
    Graph --> Catalog[MuseumCatalogRepository]
    Registry --> Sources[ArtworkSource uygulamaları]
    Sources --> Http[HttpFetcher / CachingFetcher / UrlFetcher]
    Graph --> Media[ArtworkMediaStore / MetadataCache]
    Act --> Screens[Compose ekranları]
    Screens --> VMs[ViewModeller]
    VMs --> Repos[SettingsRepository / DailyWallpaperRepository]
    Worker[AutoChangeWorker] --> DailyRepo[DailyWallpaperRepository]
    Sched --> Worker
    DailyRepo --> Catalog
    DailyRepo --> Media
    DailyRepo --> Room[(Room: rotation_history)]
    DailyRepo --> WM[WallpaperManager / StaticWallpaperApplier]
    LiveSched --> LiveWorker[DailyLiveWorker]
    LiveWorker --> LiveService[LiveWallpaperService + Media3]
    Repos --> DS[(DataStore)]
    Creds[ApiCredentialRepository] --> KS[Keystore + şifreli dosya]
    Creds --> Registry
```

## Veri akışı — günlük rotasyon (mermaid)

```mermaid
sequenceDiagram
    participant K as Kullanıcı
    participant UI as DailyWallpaperScreen
    participant VM as DailyViewModel
    participant DS as SettingsRepository
    participant WMGR as WorkManager
    participant R as DailyWallpaperRepository
    participant API as Sağlayıcı API
    participant WM as Android WallpaperManager
    participant DB as Room

    K->>UI: Kaynak/hedef/sıklık seç
    UI->>VM: updateWallpaper { ... }
    VM->>DS: setDailyWallpaper
    VM->>WMGR: sync(config signature)
    WMGR->>R: periyodik doWork()
    R->>DS: config oku
    R->>R: kısıt/pil/ağ kontrolü
    R->>API: seçili sağlayıcılardan metadata
    API-->>R: JSON
    R->>R: URL çöz, indir, MIME/boyut/decode doğrula
    R->>DB: son 30 gün geçmişi oku
    R->>R: DailyRotationEngine.pick (tekrar yok, dengeli)
    R->>WM: önce FLAG_LOCK, sonra FLAG_SYSTEM (BOTH için)
    WM-->>R: wallpaperId onayı
    R->>DB: rotation_history + appliedAt
    R->>DS: RotationStatusStore (son aşama/mesaj)
```

## Mimari kararlar

- **Tek Activity, tek NavHost.** Tüm ekranlar Compose composable'ıdır; alt sekmeler `Scaffold`
  içinde yönetilir.
- **DI framework yok.** `WallpaperStudioApp` basit bir service locator (`lateinit var app`) ve
  `by lazy` repository'ler kullanır. ViewModeller `ViewModels` nesnesindeki factory'lerle kurulur.
- **Tek rotasyon modeli.** Eski `AutoChangeSettings` yalnızca bir kez okunup canonik
  `DailyWallpaperConfig`'e taşınır; worker/scheduler çalışma zamanında sadece canonik modeli okur.
- **Sağlayıcı izolasyonu.** Her sağlayıcı `ArtworkSource`-e mapper'lar; bir sağlayıcı hata
  verdiğinde `MuseumFeed.failedSources` veya pipeline `failures` listesiyle diğerleri çalışmaya devam eder.
- **İki ayrı kalıcılık katmanı.** Room (favori/koleksiyon/geçmiş) ve DataStore (ayarlar); API
  anahtarları ise Keystore + özel şifreli dosyada tutulur.
- **Canlı duvar kâğıdı tek motor.** `WallpaperService` hem parçacık efektlerini hem Media3
  video oynatmayı yönetir; Daily Live mevcut sistem bileşenini sessizce değiştirmez.
