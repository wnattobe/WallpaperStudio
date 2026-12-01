# 04 — Akışlar

## Kimlik doğrulama / yetkilendirme

Kullanıcı girişi, oturum, JWT veya hesap tabanlı yetkilendirme **yoktur**. Uygulama yerel bir
duvar kâğıdı aracıdır. İki yetkilendirme ekseni vardır:

1. **Android izinleri:** `SET_WALLPAPER` duvar kâğıdı uygulama yetkisi; `READ_MEDIA_VIDEO` /
   `READ_EXTERNAL_STORAGE` kullanıcı videosu seçimi; `INTERNET` sağlayıcı istekleri.
   Canlı duvar kâğıdı kurulumu sistem preview/onay akışından geçer, uygulama mevcut bileşeni
   sessizce değiştirmez.
2. **Sağlayıcı anahtarları:** Kullanıcı Profil → API Sağlayıcıları ekranında anahtar girer.
   Anahtar DataStore/Room/BuildConfig'e yazılmaz; Keystore AES-GCM ile şifrelenip özel dosyaya
   konur. UI yalnızca maskelenmiş değeri görür. Kayıt sonrası gerçek HTTP testi yapılır.

```mermaid
sequenceDiagram
    participant K as Kullanıcı
    participant UI as ApiProviderDetailScreen
    participant R as ApiCredentialRepository
    participant KS as KeystoreApiKeyStore
    participant T as ApiProviderConnectionTester
    participant API as Sağlayıcı API
    participant G as MuseumGraph

    K->>UI: API anahtarını gir
    UI->>R: save(provider, key)
    R->>KS: put(provider.key, key) -> AES/GCM
    KS-->>R: şifreli kayıt
    R->>R: keys[provider]=plain + publish(masked)
    R->>T: test(provider, key)
    T->>API: gerçek istek (anahtar sadece URL/header'da)
    API-->>T: 2xx / hata
    T-->>R: ApiTestResult
    R->>G: onSourcesChanged -> provider listesi yeniden kurulur
```

## Ana kullanıcı akışları

### Açılış
`Application.onCreate` → `MuseumGraph.init` (credential store hazır) → tek seferlik
`migrateRotation()` → `AutoChangeScheduler.sync()` / `DailyLiveScheduler.sync()` → `MainActivity`
Compose `NavHost` (varsayılan `home`, `qa_route` extra'sı verilirse o rota).

### Keşif ve detay
Ana Sayfa → öne çıkan eser + müze rail'i + mod kartları → Keşfet (arama/kategori/grid) veya
Müze Galerisi → detay ekranları → indir / uygula / favori / koleksiyon.

### Günlük rotasyon
Ayarlanan kaynak havuzu ve yerel kaynaklardan adaylar toplanır; 30 günlük geçmiş çıkarılır;
stratejiye göre bir aday seçilir; indirme/MIME/boyut/decode doğrulaması yapılır; `BOTH` için
`FLAG_LOCK` ve `FLAG_SYSTEM` **ayrı ayrı** uygulanır; Room'a geçmiş, RotationStatusStore'a son
aşama yazılır. Detay: `02_MIMARI.md` veri akış şeması.

### Canlı duvar kâğıdı
Kullanıcı efekt/video seçer → `LiveConfigStore.write` → `LiveWallpaperService.reloadConfig` mevcut
engine'i yeniden yapılandırır → Media3 player serbest bırakılıp yeniden kurulur. Görünmezken
frame döngüsü/player durur; pil tasarrufu kontrolü vardır.

## Önemli API uçları

Tüm istekler HTTP **GET** ile yapılır (OkHttp `getText`/`getBytes`). Anahtarlar sorgu parametresi
olarak eklenir; aşağıda gerçek değil **parametre adı** gösterilmiştir (`***REDACTED***`).

| Sağlayıcı | Method + yol | Amaç |
|---|---|---|
| The Met | `GET /public/collection/v1/v1.1/search?q=…&hasImages=true&isPublicDomain=true&limit=100` | ID listesi (şüpheli sürüm yolu — bkz. `06`). |
| The Met | `GET /public/collection/v1/objects/{objectId}` | Nesne metadata'sı ve görsel URL'leri. |
| Cleveland | `GET /api/artworks/?cc0=1&has_image=1&limit=…&skip=…` | CC0 eser listesi. |
| Cleveland | `GET /api/artworks/{id}` | Tek eser. |
| Art Institute | `GET /api/v1/artworks/search?limit=…&page=…&fields=…` | Arama; IIIF görsel ID'si. |
| Art Institute | `GET /api/v1/artworks/{id}?fields=…` | Tek eser. |
| V&A | `GET /v2/objects/search?q=…&page=…` / `GET /v2/museumobject/{id}` | Arama ve detay. |
| Rijksmuseum | `GET /search/collection?...` ve `GET https://id.rijksmuseum.nl/{id}?_profile=la-framed` | Linked Art arama/detay. |
| NGA | Yerel doğrulanmış indeks + `GET https://api.nga.gov/iiif/{uuid}/full/1600,/0/default.jpg` | IIIF görsel. |
| Smithsonian | `GET /openaccess/api/v1.0/search?api_key=***REDACTED***&q=…` | Open Access arama. |
| Smithsonian | `GET /openaccess/api/v1.0/content/{id}?api_key=***REDACTED***` | Kayıt detayı. |
| Europeana | `GET /record/v2/search.json?wskey=***REDACTED***&query=…` | Arama. |
| Harvard | `GET /object?apikey=***REDACTED***&size=…&page=…` | Nesne listesi. |
| Library of Congress | `GET /photos/?fo=json&at=results,pagination&c=…&sp=…` | Fotoğraf arama. |
| Wikimedia Commons | `GET /w/api.php?action=query&generator=search…` | Görsel/motion arama. |
| Openverse | `GET /v1/images/?q=…&page_size=…&page=…` | Açık lisanslı görsel arama. |
| NPS | `GET /api/v1/parks?api_key=***REDACTED***&limit=…&start=…` | Park listesi. |
| Flickr | `GET /services/rest/?method=flickr.photos.search&api_key=***REDACTED***&license=…` | CC lisanslı fotoğraf arama. |
| Wallhaven | `GET /api/v1/search?q=…&categories=110&purity=100&atleast=1920x1080` | SFW duvar kâğıdı arama. |

USGS ve NOAA kayıtları `blockedReason` ile işaretlidir; çalışma zamanı sağlayıcı listesine
alınmaz, bu yüzden aktif bir API uçları yoktur.

## Hata yönetimi yaklaşımı

- `MuseumHttpException` 429/5xx için yeniden dener (üstel geri çekilme + `Retry-After`), 4xx için
  hemen başarısız olur; coroutine iptali OkHttp call'u iptal eder.
- `Redaction.of(url)` loglarda anahtarları maskeler; UI yalnızca `maskApiKey` çıktısını görür.
- `MuseumCatalogRepository.page` her sağlayıcıyı `async + runCatching` ile çağırır; hata
  `failedSources` içinde bildirilir, diğer sonuçlar görüntülenmeye devam eder.
- Rotasyon `RotationStage` enum'u ile aşama aşama ilerler; her aşama hem logcat'e hem
  `RotationStatusStore`'a yazılır. Başarısız uygulama asla başarı olarak kaydedilmez.
- WorkManager `FAILED` aşamasında `Result.retry()`, "paused/offline/no fresh candidate" durumlarında
  mevcut duvar kâğıdını koruyup `Result.success()` döner.
- Geniş `runCatching { }.getOrNull()` kullanımı bazı hataları sessiz yutar; inceleme sorusu olarak
  bırakılmıştır (`07_INCELEME_SORULARI.md`).
