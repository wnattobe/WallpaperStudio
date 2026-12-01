# 03 — Veri Modeli

## Kalıcılık katmanları

| Katman | Konum | İçerik |
|---|---|---|
| Room | `wallpaper_studio.db` (v4) | Favoriler, koleksiyonlar, indirilen duvar kâğıdı metadata'sı, müze favorileri, rotasyon geçmişi. |
| DataStore | `settings.preferences_pb` | Tema, rotasyon/live ayarları, migrasyon bayrağı/notları. |
| SharedPreferences | `live_wallpaper_config` | Canlı duvar kâğıdı motorunun kind/URI/loop/mute/motion ayarları. |
| SharedPreferences | `rotation_status` | Son rotasyonun aşaması, mesajı, sağlayıcı/ürün/hedef bilgisi. |
| Şifreli dosya | `files/secure_credentials/api_keys.bin` | Sağlayıcı anahtarları; `v1:<iv>:<ciphertext>` biçiminde AES-GCM. |
| Sidecar | `files/museum/*.meta` | İndirilen eserlerin çevrimdışı rotasyon için metabolik metadata'sı (TSV). |
| Disk cache | `cache/image_cache` | Coil thumbnail cache'i, bayt sınırı var. |

## Room şeması

### `favorites`
`wallpaperId: Long` (PK), `addedAt: Long`. Bir kullanıcının favori duvar kâğıdı kimliği.

### `collections`
`id: Long` (PK, autoGenerate), `name: String`, `createdAt: Long`.

### `collection_wallpapers`
`collectionId: Long` + `wallpaperId: Long` (bileşik PK), `addedAt: Long`. Koleksiyon–duvar kâğıdı eşlemesi.

### `museum_favorites`
`key: String` (PK, `<source>:<id>`), `source`, `sourceId`, `title`, `artist`, `date`, `medium`,
`dimensions`, `department`, `thumbUrl?`, `imageUrl?`, `sourceUrl`, `license`, `attribution`,
`rights`, `year?`, `addedAt`. Görüntü verisi tutulmaz; ekran çevrimdışı bu satırdan çizilir.

### `rotation_history`
`id: Long` (PK, autoGenerate), `contentType: String` (`static` / `live`), `providerId: String`,
`remoteItemId: String`, `contentHash: String`, `category: String`, `selectedAt: Long`,
`appliedAt: Long?`. 30 günlük tekrar önleme ve dengeli seçim bu tablodan beslenir.

### `wallpapers`
`id: Long` (PK), `title`, `type`, `uri`, `thumbnailUri`, `width: Int`, `height: Int`,
`fileSizeBytes: Long`, `mimeType`, `category`, `isDownloaded: Boolean`. Gerçek dosyalar app
depolamasındadır; satır yalnızca metadata tutar.

**İndeksler:** Kodda ek `@Index` yoktur; birincil anahtarlar ve `collection_wallpapers` bileşik
anahtarı tek indeksleri oluşturur. `rotation_history` üzerinde `contentType + selectedAt` için
sorgu vardır ama bileşik indeks tanımlı değildir — bkz. `06_BILINEN_SORUNLAR.md`.

## İlişkiler (mermaid)

```mermaid
erDiagram
    COLLECTIONS ||--o{ COLLECTION_WALLPAPERS : "ollectionId (mantıksal)"
    WALLPAPERS ||--o{ COLLECTION_WALLPAPERS : "wallpaperId (mantıksal)"
    FAVORITES ||--o| WALLPAPERS : "wallpaperId (mantıksal)"
    MUSEUM_FAVORITES {
        string key PK
        string source
        string sourceId
        string title
        string rights
    }
    ROTATION_HISTORY {
        long id PK
        string contentType
        string providerId
        string contentHash
        string category
        long selectedAt
        long appliedAt
    }
    WALLPAPERS {
        long id PK
        string title
        string uri
        boolean isDownloaded
    }
```

Not: Room'da yabancı anahtar kısıtı tanımlanmamıştır; ilişkiler DAO sorgularıyla mantıksal olarak
kurulur. `MuseumArtwork` ve `MotionMedia` domain modelleri Room'da tutulmaz; yalnızca favoriler
ve geçiş geçmişi kopyalanır.

## DataStore anahtarları (`SettingsRepository`)

- Eski/uyumluluk: `auto_enabled`, `auto_source`, `auto_source_id`, `auto_interval_hours`,
  `auto_preferred_hour`, `auto_target_home`, `auto_target_lock`, `auto_wifi_only`, `auto_pause_battery`,
  `live_loop`, `live_mute`, `live_motion_intensity`, `live_pause_battery`, `download_quality`,
  `theme`, `default_target_home`, `default_target_lock`, `cache_bytes`.
- Rotasyon migrasyonu: `rotation_migrated_v1`, `rotation_migration_notes`.
- Kanonik `DailyWallpaperConfig`: `daily_enabled`, `daily_sources`, `daily_local_sources`,
  `daily_categories`, `daily_frequency_hours`, `daily_strategy`, `daily_wifi_only`,
  `daily_mobile_data`, `daily_max_bytes`, `daily_max_res`, `daily_pause_battery`,
  `daily_target_home`, `daily_target_lock`.
- `DailyLiveConfig`: `live_daily_enabled`, `live_daily_sources`, `live_daily_frequency`,
  `live_daily_effects`, `live_daily_user`, `live_daily_pause`.

Kaynaklar ve kategoriler CSV string olarak saklanır; koleksiyon kimlikleri `local:collection:<id>`
biçiminde yerel kaynak anahtarıdır.

## Migrasyonlar

| Sürüm | İşlem |
|---|---|
| 1 → 2 | `museum_favorites` tablosu oluşturuldu; mevcut favori/koleksiyon/indirme verisi korundu. |
| 2 → 3 | `rotation_history` tablosu oluşturuldu (30 günlük tekrar önleme). |
| 3 → 4 | `rotation_history.category` kolonu eklendi (`TEXT NOT NULL DEFAULT ''`). |

`fallbackToDestructiveMigration` kullanılmaz; `exportSchema = false` olduğu için şema geçmişi
kodda tutulur (bkz. `AppDatabase.kt` 34–73).

## Eski değer dönüşümü

`ThemeMode.fromPersisted`: `DARK`/`SYSTEM` → `MIDNIGHT_VIOLET`, `LIGHT` → `LIGHT_GALLERY`,
emekli tema kimlikleri → `MIDNIGHT_VIOLET`. `RotationSettingsMigrator`: eski `AutoChangeSettings`
yeni alanlara yalnızca kullanıcı yeni alana dokunmadıysa taşınır; `rotation_migrated_v1` bayrağı
geçişi tek seferlik yapar.
