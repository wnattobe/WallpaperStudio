# 06 — Bilinen Sorunlar, Teknik Borç ve Şüpheli Kod

Bu liste paket hazırlayanın kod üzerinde yaptığı gözlemleri içerir. "Doğrulandı" ifadeleri
gerçek cihaz kayıtlarına dayanır; "belirsiz" ifadeleri inceleyicinin doğrulaması beklenen
şüpheleri gösterir. Kaynak kodda düzeltme yapılmamıştır.

## Yüksek öncelik

1. **Met arama URL'sinde sürüm yolu şüphesi** — `museum/sources/MetMuseumSource.kt:61,84`
   `BASE = ".../public/collection/v1"` ve arama `BASE/v1.1/search` kullanıyor; oluşan yol
   `.../public/collection/v1/v1.1/search` görünüyor. Gerçek cihaz QA'sında Met araması tekrar
   "kullanılabilir eser yok" döndürdü, curated `featured()` seti çalıştı. **belirsiz:** resmî API
   `v1.1/search` bekliyorsa bu bir off-by-one yol hatasıdır; doğrulanmalı.
2. **Debug QA receiver dışa açık** — `QaTestReceiver.kt:31-41`, `AndroidManifest.xml:47-49`,
   `app/build.gradle.kts:30-33`. Debug build'de `exported=true`; cihazdaki başka bir uygulama
   `QA_PROVIDER_SAVE_FILE`, `QA_ROTATION_RUN`, `QA_TARGET_PROBE` gibi broadcast'ler gönderebilir.
   Release'de `false` olduğu için üretim etkilenmez, ancak fiziksel cihazda debug APK kullanımı
   bu yüzeyi açar. Kod anahtar değerlerini loglamasa da anahtar kaydettirme eylemi tetiklenebilir.

## Orta öncelik

3. **OEM'e özel kilit ekranı uygulama workaround'u** — `wallpaper/StaticWallpaperApplier.kt:71-86`
   Samsung/One UI'da tek çağrıdaki `FLAG_SYSTEM | FLAG_LOCK` yalnızca ana ekranı güncelliyor ve
   kilit ID'sini 0 yapıyordu. Kod artık önce LOCK, sonra SYSTEM çağrısı yapıyor ve kilit ID'si
   ≤ 0 ise iki denemeden sonra başarısız sayıyor. **belirsiz:** diğer üreticilerde
   `getWallpaperId(FLAG_LOCK)` -1/0 döndürüp uygulama yine de başarılı olabilir; o zaman yanlış
   negatif oluşur.
4. **WorkManager imzası hedef alanlarını içermiyor** — `worker/AutoChangeScheduler.kt:38-42`
   `signature()` yalnızca sıklık, Wi-Fi ve havuzu içerir; `targetHome`/`targetLock` değişirse
   mevcut periyodik iş yeniden kurulmaz. Worker config'i her çalışmada DataStore'dan okuduğu için
   sonraki çalışma yeni hedefi kullanır; ancak WorkManager tag'i eski hedefi yansıtmaz ve mevcut
   çalışma penceresi korunur. **belirsiz:** kullanıcı "anında uygula" bekliyorsa bu kafa karıştırabilir.
5. **İndirme yolu paylaşılan OkHttp istemcisini kullanmıyor** — `museum/ArtworkMediaStore.kt:94-96`
   `URL(url).openConnection() as HttpURLConnection`. Diğer ağ katmanı `MuseumHttp.kt:42-88`
   paylaşılan OkHttp + retry + iptal sağlarken tam indirme kendi bağlantısını açıyor; başlık,
   retry ve iptal tutarlılığı zayıf. QA sırasında TLS "Connection reset" hataları bu yolda görüldü.
6. **İstemci tarafı anahtar güvenliği sınırı** — `credentials/EncryptedApiKeyStorage.kt:28-32`
   Kod bu sınırı açıkça belgeliyor: Keystore + AES/GCM statik koruma sağlar; çalışan uygulama veya
   ağ trafiği fiziksel erişimde anahtarı ele geçirebilir. Daha güçlü garanti için backend proxy gerekir.
7. **`qa_route` extra'sı tüm build'lerde derleniyor** — `MainActivity.kt:79-82,112`. Harici bir
   uygulama `com.wallpaperstudio.app/.MainActivity` için `qa_route` extra'sı ile dahili ekranları
   açabilir. Ekranlar anahtar değeri göstermediği için doğrudan sızıntı yok, ancak saldırı yüzeyi.

## Düşük öncelik / teknik borç

8. **Dokümantasyon–kod çelişkisi** — `museum/MuseumRotation.kt:9-11` yorum "yalnızca gerçek müzeler"
   diyor; aynı setin 32–34. satırlarında `WALLHAVEN`, `WIKIMEDIA`, `OPENVERSE` var. Yeni rotasyon
   hattı `config.sourceKeys` kullandığı için doğrudan etkilenmez, fakat `MuseumRotation.candidates()`
   hâlâ bu seti kullanır (QA dump action'ı da öyle).
9. **Bayat tema yorumu** — `ui/theme/Theme.kt:65` "squared for terminal/industrial" diyor; bu iki
   tema önceki bir adımda kaldırıldı (`ThemeMode` artık yedi değer). Yorum yanıltıcı.
10. **Cache sınırı adet bazlı** — `museum/MuseumHttp.kt:170-177` `CachingFetcher` en fazla 300
    *response string* tutar; bayt sınırı yok. Coil tarafında bayt sınırı var, ham JSON tarafında yok.
11. **Schema export kapalı** — `data/local/AppDatabase.kt:20` `exportSchema = false`; Room şema
    geçmişi repoda tutulmaz. Migrasyonlar elle yazılmış ve doğru görünüyor (1→2, 2→3, 3→4).
12. **Global service locator** — `WallpaperStudioApp.kt:111-113` `lateinit var app`; uygulama
    dışında bir entry point (ör. content provider) onCreate'ten önce erişirse NPE riski.
13. **Kapalı devre hata yutma** — `DailyWallpaperRepository.kt` ve çeşitli kaynaklarda
    `runCatching{}.getOrNull()` yaygın. Kullanıcıya "kaynakta eser yok" mesajı gelse de gerçek
    neden (TLS, 403, JSON bozuk) ayrımı her yerde korunmuyor.
14. **Release küçültme kapalı** — `app/build.gradle.kts:34-39` `isMinifyEnabled = false`; APK
    büyük ve kod obfuscate edilmemiş.
15. **Durum mesajı yanıltıcı olabilir** — `wallpaper/DailyWallpaperRepository.kt:86-89` otomasyon
    kapalıyken `RotationResult(false, CONFIG, ...)` döner; worker bunu `Result.success()`'a çevirir.
    Teşhis ekranı "Başarısız / atlandı" yazabilir; bu normal bir kapalı durumdur.
16. **Çok kullanıcılı cihaz** — Ayarlar uygulama kurulumu genelinde tutulur; Android multi-user
    profilleri ayrı veri alanı kullanıyorsa pakette bunu doğrulayan kod yok. **belirsiz.**
17. **Geriye dönük rapor iddiaları** — Projede eski raporlar 10 tema/S22 ve NASA Videos
    içerebilir; kod artık 7 tema, S20 FE QA ve Wikimedia motion kullanıyor. Harici inceleyici
    rapor–kod çelişkisini bulgu saymalı.
