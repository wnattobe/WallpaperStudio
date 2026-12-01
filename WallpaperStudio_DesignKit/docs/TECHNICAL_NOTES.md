# Technical Notes — Android

## Önerilen teknoloji yığını

- Kotlin.
- Jetpack Compose + Material 3.
- MVVM veya temiz, modüler bir UI/domain/data ayrımı.
- Room: favoriler, koleksiyonlar, duvar kâğıdı metadata ve son kullanılanlar.
- DataStore: kullanıcı tercihleri ve tema/otomatik değiştirme ayarları.
- WorkManager: ertelenebilir indirme ve periyodik otomatik değiştirme işleri.
- Coil: görsel yükleme ve önbellek.
- Media3/ExoPlayer: canlı duvar kâğıdı video decode/loop hattı için uygun Surface bağlantısı.
- Android `WallpaperManager` ve `WallpaperService` platform entegrasyonları.
- Photo Picker / Storage Access Framework: kullanıcının kendi dosyalarını seçmesi.

Mevcut projede farklı fakat çalışan bir teknoloji kararı varsa sırf bu listeye uymak için projeyi yeniden yazma. Önce depoyu incele ve mevcut yapıyla tutarlı ilerle.

## Statik duvar kâğıdı

- `WallpaperManager` ile bitmap uygulama akışı kur.
- API seviyesine göre `FLAG_SYSTEM` / `FLAG_LOCK` desteğini kontrol et.
- Sistem sürümü veya üretici farklılıklarına karşı hata yakala ve kullanıcıya açıklayıcı geri bildirim ver.
- Çok büyük görselleri doğrudan belleğe yükleme; örnekleme/ölçekleme ve dosya tabanlı işlem kullan.
- Ana ekran, kilit ekranı veya ikisi hedefini kullanıcı seçsin.

## Live Wallpaper

- Gerçek kurulum için Android `WallpaperService` ve `Engine` kullan.
- Video gösteriminde `SurfaceHolder` yüzeyini medya oynatıcıya bağla; Surface oluşturulma/yıkılma ve engine görünürlük yaşam döngüsünü yönet.
- Ekran görünmezken oynatmayı durdur/askıya al; `onVisibilityChanged`, `onSurfaceDestroyed` ve `onDestroy` olaylarını dikkate al.
- Loop, sessiz oynatma, çözünürlük/fps ve dosya boyutu limitleri koy.
- Parçacık/gradient gibi uygulama içi efektlerde düşük maliyetli Canvas/Shader çizimi kullan; sürekli ağır render yapma.
- Android'in canlı duvar kâğıdı sistem önizleme/onay akışını kullan; uygulamanın kullanıcı onayı olmadan sessizce değiştirmesine çalışma.

## Otomatik değiştirme

- WorkManager periyodik işleri ertelenebilir; kesin saat garantisi vermez. UI'da bunu açıkça belirt.
- Günlük mod için günlük iş planla; iş koşulları olarak ağ/batarya tercihlerini değerlendir.
- Kesin alarm gerekiyorsa Android sürümü, özel izin ve Google Play politika etkilerini ayrı değerlendir; varsayılan çözüm olarak exact alarm kullanma.
- İş yeniden denemelerinde aynı görseli tekrar tekrar uygulamayı engelleyecek idempotent davranış kur.

## Veri modeli önerisi

`WallpaperItem`: id, title, type, localUri/remoteId, thumbnailUri, width, height, fileSize, mimeType, category, artist, artworkYear, description, sourceUrl, license, attribution, isFavorite, createdAt.

`Collection`: id, name, createdAt.

`CollectionWallpaper`: collectionId, wallpaperId, addedAt.

`AutoChangeSettings`: enabled, sourceType, sourceId, interval, preferredHour, targetFlags, wifiOnly, pauseOnBatterySaver.

`LiveWallpaperSettings`: wallpaperId, loopEnabled, mute, playbackQuality, motionIntensity, pauseOnBatterySaver.

## İçerik kaynakları ve lisans

- İlk sürüm yerel demo verilerle çalışabilir; ağ API'si zorunlu kılınmasın.
- Gerçek sanat eserleri eklendiğinde yalnızca lisansı ve kaynak koşulları doğrulanmış görseller kullan.
- Her sanat eseri için kaynak URL, lisans adı, atıf metni ve sanatçı bilgisini veriyle birlikte sakla.
- “Ünlü eser” olması görsel dosyasının otomatik olarak kamu malı olduğu anlamına gelmez; dijital fotoğraf/scan lisansını ayrıca doğrula.

## Pil, gizlilik ve güvenlik

- Ağ erişimi, indirme depolaması ve duvar kâğıdı servisi için yalnızca gerekli izinleri iste.
- Tüm kullanıcının medya dosyalarını tarama; Photo Picker ile kullanıcının seçtiklerini kullan.
- Canlı arka planı pil tasarrufunda azalt/durdur.
- İndirme klasörünü, önbelleği ve depolama kullanımını kullanıcıya göster.
- Hesap veya bulut senkronizasyonu MVP için zorunlu değildir.
