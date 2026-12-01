## 1. Uygulamayı Nasıl Anladım

**Wallpaper Studio**, hesap/oturum veya harici bir backend sunucusu bulunmayan, tamamen cihaz üzerinde çalışan tek aktiviteli (Jetpack Compose + Material 3) bir Android duvar kâğıdı keşif, yönetim ve otomasyon uygulamasıdır. Uygulamanın temel yapı taşları şunlardır:

* **İçerik ve Katalog Katmanı:** The Met, Cleveland, NGA, Art Institute, V&A, Rijksmuseum, Smithsonian, Harvard, Europeana, Library of Congress, Wikimedia Commons, Openverse, NPS, Flickr ve Wallhaven kaynaklarını `ArtworkSource` sözleşmesi altında birleştirir; USGS ve NOAA kayıtlarını ise doğrulanabilir resmî JSON medya ucu bulunamadığı için bloklu (`blockedReason`) tutar.
* **Çalışma Zamanı Anahtar Yönetimi:** Anahtar gerektiren sağlayıcılar (Smithsonian, Europeana, Harvard, NPS, Flickr) için API anahtarları `BuildConfig` yerine çalışma zamanında kullanıcıdan alınır, Android Keystore destekli `AES/GCM/NoPadding` ile şifrelenerek `files/secure_credentials/api_keys.bin` dosyasına yazılır ve UI'ya yalnızca maskelenmiş hâli sunulur.
* **Otomasyon (Günlük Duvar Kâğıdı ve Günlük Canlı):** Eski `AutoChangeSettings` yapısından tek seferlik geçişle üretilen kanonik `DailyWallpaperConfig` modelini DataStore'da tutar. Tek bir periyodik WorkManager işi (`auto_change_work`), 30 günlük tekrar önleme (`rotation_history`) ve strateji seçimi (`DailyRotationEngine`) ile hem çevrimiçi hem yerel kaynaklardan (`local:favorites`, `local:downloads`, `local:daily_art`, `local:collection:<id>`) aday toplayıp `StaticWallpaperApplier` üzerinden uygular.
* **Canlı Duvar Kâğıdı ve Tema:** `LiveWallpaperService` tek bir `WallpaperService` motoru içinde hem parçacık/gradient efektlerini hem Media3 ExoPlayer video oynatmayı yönetir. Yedi tam Material 3 paleti (`ThemeMode`) `WallpaperStudioTheme` ve `LocalAppPalette` ile aktivite yeniden başlatılmadan anında uygulanır.



---

## 2. Güçlü ve Zayıf Yönleri

### Güçlü Yönler

* **Kanonik konfigürasyon ve tek sorumluluklu rotasyon hattı:** Eski/yeni ayar karmaşasının saf, Android bağımsız `RotationSettingsMigrator` ile tek kanonik `DailyWallpaperConfig` modeline indirilmesi ve hem periyodik worker'ın hem manuel tetikleyicilerin aynı `DailyWallpaperRepository.rotate()` hattını paylaşması doğru bir mimari yönelimdir.
* **Aşama bazlı gözlemlenebilirlik:** `RotationStage` enum'u ve `RotationStatusStore` ile rotasyon hattının her adımı (config → kısıtlar → kaynaklar → URL → doğrulama → uygulama → sonuç) izlenebilir hâle getirilmiş, başarısız uygulamaların geçmişe başarı olarak yazılmaması hedeflenmiştir.
* **Keystore + AES-GCM ve maskeleme disiplini:** API anahtarlarının kaynak koda/BuildConfig'e gömülmemesi, çalışma zamanında AES-256 GCM ile şifrelenmesi, UI katmanına yalnızca `maskApiKey` çıktısının verilmesi ve istemci tarafı güvenlik sınırının kod yorumunda dürüstçe belgelenmesi olumludur.
* **Hata izolasyonu ve saf domain parçaları:** `MuseumCatalogRepository` ve `DailyWallpaperRepository` içinde sağlayıcı hatalarının diğer sağlayıcıları düşürmemesi, `DailyRotationEngine` ve `RotationSettingsMigrator` gibi kritik iş kurallarının Android bağımsız saf Kotlin olarak yazılması test edilebilirliği destekler.
* **Explicit Room migrasyonları ve kontrollü Coil bütçesi:** `fallbackToDestructiveMigration` kullanılmadan 1→2→3→4 migrasyonlarının yazılması ve Coil için 32–64 MB bellek / 64–250 MB uyarlanabilir disk cache sınırı konulması üretim farkındalığı gösterir.



### Zayıf Yönler

* **Eşzamanlılık ve yaşam döngüsü yarış koşulları:** Soğuk başlangıçta asenkron yüklenen API anahtarlarının `AutoChangeWorker`/`DailyWallpaperRepository` tarafından beklenmemesi, `runCatching` bloklarının `CancellationException` yutması ve `AutoChangeWorker.RUNNING` kilidinin manuel tetikleyicilerce atlanması üretimde gerçek arızalara açık alanlardır.
* **Parçalanmış ağ ve kalıcılık katmanları:** Belgelerde "tek paylaşılan OkHttp/Coil yükleyici" denmesine rağmen kodda iki ayrı `OkHttpClient` ve bir `HttpURLConnection` bulunması; canlı duvar kâğıdı ayarlarının hem DataStore hem `SharedPreferences` arasında bölünmesi ve iki ayrı kaydetme metodunun tekrarlanması tutarsızlık üretir.
* **OEM ve Android 15 uyumluluk kırılganlıkları:** `StaticWallpaperApplier`'da `FLAG_LOCK`'un her seferinde koşulsuz iki kez uygulanması ve `targetSdk = 35` altında sistem barlarının kullanımdan kaldırılmış `statusBarColor`/`navigationBarColor` ile boyanmaya çalışılması doğrudan platform riski taşır.
* **Güvenlik yüzeyi ve release sertleştirme eksikleri:** `qa_route` intent extra'sının release build'de de açık kalması, debug `QaTestReceiver`'ın izinsiz `exported=true` olması, `isMinifyEnabled = false` ayarı ve Keystore geçici hatalarında anahtarların sessizce silinmesi önemli açık/risklerdir.



---

## 3. Tespit Edilen Buglar, Güvenlik Riskleri ve Dokümantasyon Çelişkileri

Aşağıdaki bulgularda paketteki kodla **doğrudan kanıtlanan sorunlar** ile yalnızca belge/eksik kesit üzerinden işaret edilen **olası riskler** açıkça ayrılmıştır.

### Doğrulanmış Sorunlar (Kod Kesitleriyle Kanıtlı)

1. **Soğuk başlangıçta API anahtarı yükleme yarış koşulu (Race Condition)**
* **Önem derecesi:** Yüksek
* **Dosya ve satır referansı:** `WallpaperStudioApp.kt:41`, `ApiCredentialRepository.kt:40-41, 71-75`, `AutoChangeWorker.kt:23-39`, `DailyWallpaperRepository.kt:107-113`
* **Teknik kanıt ve sorunun nedeni:** `Application.onCreate()` içinde `MuseumGraph.init(this)` çağrıldığında `ApiCredentialRepository.init` anahtarları `Dispatchers.IO` üzerinde **asenkron** olarak (`scope.launch { load(); loaded.value = true }`) çözer. `ready: StateFlow<Boolean>` alanı tanımlanmış olsa da, `AutoChangeWorker.doWork()` ve `DailyWallpaperRepository.rotate()` `ready.first { it }` beklemeden doğrudan `MuseumGraph.catalog.sourceFor(it)` çağırır. WorkManager uygulamayı arka planda soğuk başlattığında `keys` haritası henüz dolmamış olabilir.
* **Olası etkisi:** Kullanıcının geçerli API anahtarıyla yapılandırdığı Smithsonian, Europeana, Harvard, NPS ve Flickr kaynakları arka plan rotasyonunda `source == null` dönerek `"etkin değil veya anahtar yok"` hatasıyla atlanır; yalnızca anahtarlı kaynaklar seçiliyse günlük rotasyon tamamen başarısız olur/boş döner.
* **Somut çözüm önerisi:** `DailyWallpaperRepository.rotate()` (ve katalog başlangıç çağrıları) sağlayıcıları sorgulamadan önce `MuseumGraph.credentials.ready.first { it }` ile anahtar deposunun hazır olmasını beklemelidir.




2. **`runCatching` bloklarının `CancellationException` yutması (Structured Concurrency ihlali)**
* **Önem derecesi:** Yüksek
* **Dosya ve satır referansı:** `MuseumCatalogRepository.kt:80-85`, `DailyWallpaperRepository.kt:118-123`, `ApiCredentialRepository.kt:121, 124`, `AutoChangeScheduler.kt:51-53`
* **Teknik kanıt ve sorunun nedeni:** Kotlin'de `runCatching` tüm `Throwable` türlerini yakalar ve `CancellationException`'ı yeniden fırlatmaz. `MuseumCatalogRepository.page()` içinde `async { val outcome = runCatching { source.search(...) } }` iptal edilen aramayı sağlayıcı hatası olarak loglar; `DailyWallpaperRepository.kt:118` ise WorkManager işi durdurduğunda (`onStopped`) iptali yutup `break` ile yalnızca iç döngüden çıkar, dış `for (key in config.sourceKeys)` döngüsü kalan sağlayıcılar için çalışmaya devam eder.
* **Olası etkisi:** Kullanıcı arama yazarken veya ekranı terk ettiğinde hayalet ağ çağrıları ve yanlış `failedSources` raporları oluşur; WorkManager kısıt ihlalinde (ör. Wi-Fi koptuğunda) iptal edilen iş arka planda kaynak tüketmeye ve duvar kâğıdı uygulamaya devam edebilir.
* **Somut çözüm önerisi:** Coroutine içinde `runCatching` kullanmak yerine `CancellationException`'ı yeniden fırlatan bir yardımcı (`suspendRunCatching`) veya açık `try { ... } catch (e: CancellationException) { throw e } catch (e: Exception) { ... }` yapısı kullanılmalıdır.




3. **Eşzamanlı rotasyon kilidinin manuel tetikleyici ve QA yoluyla atlanması**
* **Önem derecesi:** Yüksek
* **Dosya ve satır referansı:** `AutoChangeWorker.kt:24-27, 60`, `DailyViewModel.kt:118-127`, `QaTestReceiver.kt:313-314`
* **Teknik kanıt ve sorunun nedeni:** `AutoChangeWorker` eşzamanlı çalışmayı önlemek için yalnızca kendi içinde `private val RUNNING = AtomicBoolean(false)` tutar. Oysa `DailyViewModel.testRotationNow()` ve `QaTestReceiver` `ACTION_ROTATION_RUN` doğrudan `DailyWallpaperRepository(...).rotate()` çağırır. Ayrıca `testRotationNow()` hızlı çift tıklamaya karşı korunmamıştır.
* **Olası etkisi:** Periyodik worker ile "Şimdi Test Et" (veya çift tıklama) aynı anda çalışabilir; iki farklı duvar kâğıdının `FLAG_LOCK`/`FLAG_SYSTEM` çağrıları birbirine karışabilir, aynı eser çift kez uygulanabilir ve `RotationStatusStore` / `rotation_history` tutarsız duruma düşebilir.
* **Somut çözüm önerisi:** Kilidi `AutoChangeWorker` dışına çıkarıp `DailyWallpaperRepository` içinde süreç genelinde paylaşılan bir `Mutex` (`tryLock()` veya `withLock`) olarak konumlandırın; `DailyViewModel`'da aktif test sürerken butonu devre dışı bırakın.




4. **`StaticWallpaperApplier.apply()` içinde `FLAG_LOCK`'un koşulsuz iki kez uygulanması**
* **Önem derecesi:** Yüksek
* **Dosya ve satır referansı:** `StaticWallpaperApplier.kt:71-80`
* **Teknik kanıt ve sorunun nedeni:** `repeat(2)` bloğu içinde `manager.setBitmap(safeBitmap, null, true, WallpaperManager.FLAG_LOCK)` çağrıldıktan sonra `lockId > 0` olsa dahi döngüden çıkılmamaktadır (`break` / erken çıkış yok).
* **Olası etkisi:** Kilit ekranı içeren her duvar kâğıdı uygulamasında tam çözünürlüklü bitmap sisteme **iki kez** kodlanıp yazılır; gereksiz CPU/I/O tüketimi, pil kaybı, gecikme ve kilit ekranında görsel titreme oluşur. Ayrıca `BOTH` modunda `FLAG_LOCK` başarılı olup `FLAG_SYSTEM` başarısız olursa sistem kısmi uygulanmış tutarsız durumda kalır.
* **Somut çözüm önerisi:** İlk çağrıdan dönen ID veya `getWallpaperId(FLAG_LOCK)` pozitifse (`> 0`) döngüyü hemen sonlandırın; yalnızca başarısızlıkta ikinci denemeyi yapın.




5. **`qa_route` intent extra'sının release build'de de aktif olması**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `MainActivity.kt:79-83, 112-113`, `AndroidManifest.xml:36-44`, `NavDestinations.kt:75-82`
* **Teknik kanıt ve sorunun nedeni:** `MainActivity` `android:exported="true"` olarak tanımlıdır ve `intent.getStringExtra(EXTRA_QA_ROUTE)` okumasında `BuildConfig.DEBUG` kontrolü yoktur. `NavDestinations.kt:75` KDoc'u bunun "debug-only" olduğunu belirtmesine rağmen release build'de de çalışır.
* **Olası etkisi:** Cihazdaki herhangi bir üçüncü parti uygulama `MainActivity`'yi doğrudan `api-providers`, `daily-wallpaper` veya `sources` gibi iç ekranlarda başlatabilir (yetkisiz derin bağlantı / UI redressing yüzeyi).
* **Somut çözüm önerisi:** `val initialRoute = if (BuildConfig.DEBUG) intent.getStringExtra(EXTRA_QA_ROUTE) else null` şeklinde yalnızca debug derlemeleriyle sınırlandırın.




6. **Keystore geçici hatalarında şifreli API anahtarlarının kalıcı ve sessiz silinmesi**
* **Önem derecesi:** Yüksek
* **Dosya ve satır referansı:** `EncryptedApiKeyStorage.kt:66-70, 86-93, 128-145`
* **Teknik kanıt ve sorunun nedeni:** `decrypt()` metodu `GeneralSecurityException`, `IllegalArgumentException` ve `IOException` istisnalarının tamamını yakalayıp `null` döndürür. `get()` ve `configured()` ise `null` gördüğü anda `writeEntries(entries - providerKey)` ile şifreli girdiyi diskten kalıcı olarak siler.
* **Olası etkisi:** Geçici bir Keystore servisi/kilitli cihaz (`Direct Boot`) veya I/O hatasında kullanıcının geçerli tüm API anahtarları geri döndürülemez biçimde silinir; gerçek backup/restore senaryosunda ise kullanıcıya hiçbir bildirim yapılmadan sağlayıcılar sessizce devre dışı kalır.
* **Somut çözüm önerisi:** Yalnızca kalıcı kriptografik/biçim hatalarında (`AEADBadTagException`, `KeyPermanentlyInvalidatedException`, geçersiz `v1:` formatı) temizleme yapın; `IOException` gibi geçici hatalarda dosyayı silmeyin. Silme durumunda UI'ya gösterilecek bir "anahtar yenilenmeli" durumu kaydedin ve `secure_credentials/` klasörünü yedekleme kurallarından hariç tutun.




7. **Geçersiz (401) API anahtarının test edilmeden önce kalıcı ve aktif hâle getirilmesi**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `ApiCredentialRepository.kt:87-105`, `ApiProviderRegistry.kt:24-25`
* **Teknik kanıt ve sorunun nedeni:** `save()` önce `store.put(...)`, `keys[provider] = clean`, `publish()` ve `onSourcesChanged()` çağırarak sağlayıcıyı aktif kataloğa ve `activeSources`'a ekler; `test(provider)` çağrısını en sonda yapar ve test `INVALID_KEY` (401/403) dönse bile kaydı geri almaz veya pasif işaretlemez.
* **Olası etkisi:** `ApiProviderRegistry.kt:24-25`'teki *"galeri asla yalnızca 401 verecek bir çip sunmaz"* garantisi bozulur; hatalı anahtar girilen sağlayıcı katalogda ve rotasyonda sürekli 401 üretir.
* **Somut çözüm önerisi:** Çevrimiçi durumda anahtarı önce `tester.test()` ile doğrulayıp `INVALID_KEY` ise kaydetmeyin (ağ hatası `NETWORK` ise "doğrulanmamış/beklemede" olarak saklanabilir) veya `activeSources` filtresine son sağlık durumunu (`health != INVALID_KEY`) dâhil edin.




8. **`ArtClassifier.category` içinde yanlış pozitif alt dize eşleşmeleri ve tekrar eden koşul**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `MuseumArtwork.kt:149-151, 169`
* **Teknik kanıt ve sorunun nedeni:** `titleText.contains("view of")` 149 ve 150. satırlarda iki kez yazılmıştır. Daha önemlisi `all.contains("car")` (satır 169) ve `titleText.contains("sea")` (satır 151) kelime sınırı olmadan arama yapar; `all` alanı `medium` ve `department` metinlerini de kapsar.
* **Olası etkisi:** Müze kataloglarında son derece yaygın olan *"Oil on cardboard"*, *"Carved wood"*, *"Postcard"*, *"Cardinal"* kayıtları `ArtCategory.AUTOMOTIVE` olarak; *"Seated Woman"*, *"Four Seasons"* gibi başlıklar `ArtCategory.LANDSCAPE` olarak yanlış sınıflandırılır. Bu hata hem keşif filtrelerini hem `RotationStrategy.CATEGORY` dengesini bozar.
* **Somut çözüm önerisi:** Kısa köklü kelimeler (`car`, `sea`, `park`, `3d`) için `\b...\b` regex kelime sınırı kullanın ve yinelenen `"view of"` koşulunu kaldırın.




9. **`targetSdk = 35` (Android 15) sistem çubuğu boyama uyumsuzluğu ve güvensiz `Activity` cast'i**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `app/build.gradle.kts:13`, `MainActivity.kt:74-76`, `Theme.kt:85-93`
* **Teknik kanıt ve sorunun nedeni:** `targetSdk = 35` ile Android 15 cihazlarda edge-to-edge zorunlu olarak etkinleşir ve `window.statusBarColor` / `window.navigationBarColor` çağrıları kullanımdan kaldırılmış olup sistem tarafından yok sayılır. Ayrıca `Theme.kt:85`'teki `(view.context as Activity)` cast'i `ContextWrapper` sarmalayıcısı geldiğinde `ClassCastException` fırlatır. Satır 90'daki `SDK_INT >= O` kontrolü ise `minSdk = 26` nedeniyle ölü koddur.
* **Olası etkisi:** Android 15 cihazlarda Pure AMOLED Black ve Neon Cyber temalarında sistem çubukları beklenen opak tema rengiyle boyanmaz; `ContextWrapper` senaryolarında çökme yaşanabilir.
* **Somut çözüm önerisi:** `enableEdgeToEdge()` ile Compose `WindowInsets` (`statusBarsPadding`/`navigationBarsPadding` ve opak scrim `Box`) kullanarak çubuk arka planlarını çizdirin; `ContextWrapper` döngüsüyle güvenli `findActivity()` yardımcısı ekleyin.




10. **Debug build'de `QaTestReceiver`'ın izinsiz dışa açık (`exported=true`) olması**
* **Önem derecesi:** Yüksek (debug APK fiziksel cihazda kullanılıyorsa) / Düşük (release build'de `exported=false` ve `if (!BuildConfig.DEBUG) return`)
* **Dosya ve satır referansı:** `AndroidManifest.xml:46-48`, `app/build.gradle.kts:18, 30-33`, `QaTestReceiver.kt:31-41, 283-323, 438-467`
* **Teknik kanıt ve sorunun nedeni:** Debug derlemesinde `qaReceiverExported="true"` set edilir ve receiver üzerinde hiçbir `android:permission` koruması yoktur. Ayrıca sınıf release APK bytecode'una da derlenmektedir.
* **Olası etkisi:** Fiziksel geliştirme/test cihazındaki herhangi bir kötü amaçlı uygulama `QA_ROTATION_RUN`, `QA_TARGET_PROBE`, `QA_DAILY_CONFIGURE` ve (`06`/`07`'de belirtilen) `QA_PROVIDER_SAVE_FILE` broadcast'lerini göndererek uygulama ayarlarını, duvar kâğıdını ve API anahtarlarını değiştirebilir.
* **Somut çözüm önerisi:** `QaTestReceiver`'ı yalnızca `src/debug/` kaynak setine taşıyın, `signature`-level izin veya derleme zamanı rastgele paylaşım token'ı ile koruyun ve kalıcı `androidTest` testlerine geçerek bu köprüyü kaldırın.




11. **`AutoChangeScheduler.enqueue()` içinde main-safe olmayan bloklayıcı `ListenableFuture.get()**`
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `AutoChangeScheduler.kt:44-53`
* **Teknik kanıt ve sorunun nedeni:** `suspend fun sync()` → `enqueue()` içinde `manager.getWorkInfosForUniqueWork(WORK_NAME).get()` çağrısı `withContext(Dispatchers.IO)` veya `await()` olmadan doğrudan yapılmaktadır.
* **Olası etkisi:** `DailyViewModel.updateWallpaper` gibi herhangi bir ViewModel metodu `sync()`'i `Dispatchers.Main` üzerinden çağırırsa ana iş parçacığı WorkManager SQLite sorgusu tamamlanana kadar bloke olur (jank/ANR riski).
* **Somut çözüm önerisi:** `work-runtime-ktx` ile gelen `await()` uzantısını kullanın veya `enqueue()` gövdesini `withContext(Dispatchers.IO)` ile main-safe hâle getirin.




12. **`DailyWallpaperRepository.rotate()` içinde sağlayıcıların sıralı (sequential) sorgulanması**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `DailyWallpaperRepository.kt:107-129`
* **Teknik kanıt ve sorunun nedeni:** `MuseumCatalogRepository` sağlayıcıları `async + awaitAll` ile eşzamanlı sorgularken, `DailyWallpaperRepository.rotate()` `for (key in config.sourceKeys)` döngüsüyle her sağlayıcıdan 2 sayfaya kadar **sıralı** istek atmaktadır.
* **Olası etkisi:** 8–10 kaynak seçili olduğunda ve 1–2 kaynak yavaşladığında/zaman aşımına uğradığında (25 sn okuma zaman aşımı × 2 yeniden deneme), arka plan worker'ı veya "Şimdi Test Et" işlemi dakikalarca sürebilir ve WorkManager çalışma bütçesini zorlar.
* **Somut çözüm önerisi:** Sağlayıcı sorgularını sınırlı eşzamanlılıkla (`async` + `Semaphore` veya `withTimeoutOrNull`) paralel çalıştırın.




13. **`StaticWallpaperApplier.apply()` içinde decode/scale edilen bitmap'lerin serbest bırakılmaması**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `StaticWallpaperApplier.kt:62-92`, `DailyWallpaperRepository.kt:220-237`
* **Teknik kanıt ve sorunun nedeni:** `decodeForApply` ve `constrainToSupportedSize` sonucunda üretilen yüksek çözünürlüklü (3840px'e kadar, ARGB_8888'de ~56 MB) bitmap'ler `apply()` bitiminde `recycle()` edilmemektedir (yalnızca `QaTestReceiver.kt:302` kendi ürettiği küçük bitmap'i recycle ediyor).
* **Olası etkisi:** Özellikle `DailyWallpaperRepository`'deki 4 adaya kadar fallback döngüsünde arka plan bellek baskısı artar; düşük RAM'li cihazlarda OOM veya agresif GC duraklamalarına yol açabilir.
* **Somut çözüm önerisi:** `apply()` içinde oluşturulan (çağıranın sahiplenmediği) `bitmap` ve farklı referanssa `safeBitmap` nesnelerini `try / finally` bloğunda güvenli biçimde `recycle()` edin.




14. **`EncryptedApiKeyStorage.writeEntries()` içinde atomik olmayan yedek yazma yolu**
* **Önem derecesi:** Düşük
* **Dosya ve satır referansı:** `EncryptedApiKeyStorage.kt:168-178`
* **Teknik kanıt ve sorunun nedeni:** `temp.renameTo(file)` başarısız olursa `file.writeText(temp.readText())` ile doğrudan hedef dosyanın üzerine yazar.
* **Olası etkisi:** Yazma sırasında süreç sonlanırsa veya depolama dolarsa `api_keys.bin` yarı yazılmış/bozuk kalabilir.
* **Somut çözüm önerisi:** AndroidX `AtomicFile` sınıfını kullanın.




15. **Release derlemesinde R8/ProGuard küçültme ve karmaşıklaştırmanın kapalı olması**
* **Önem derecesi:** Orta
* **Dosya ve satır referansı:** `app/build.gradle.kts:34-39`
* **Teknik kanıt ve sorunun nedeni:** `release` bloğunda `isMinifyEnabled = false` bırakılmıştır.
* **Olası etkisi:** Gereksiz büyük APK (özellikle `material-icons-extended` tüm ikon setiyle derlenir), daha yavaş soğuk başlangıç ve kolay tersine mühendislik.
* **Somut çözüm önerisi:** `isMinifyEnabled = true` ve `isShrinkResources = true` açılıp Room/Media3/Coil/OkHttp için gerekli `proguard-rules.pro` kuralları doğrulandıktan sonra release test edilmelidir.




16. **Doğrudan kullanılan `OkHttp` bağımlılığının geçişli (transitive) bağımlılığa dayanması**
* **Önem derecesi:** Düşük
* **Dosya ve satır referansı:** `app/build.gradle.kts:59-97`, `WallpaperStudioApp.kt:20-22`, `MuseumHttp.kt:59-71`
* **Teknik kanıt ve sorunun nedeni:** Uygulama kodu doğrudan `okhttp3.*` sınıflarını içe aktarıp kullanmasına rağmen `dependencies {}` bloğunda açık bir `okhttp` bağımlılığı yoktur; muhtemelen Coil üzerinden geçişli olarak gelmektedir.
* **Olası etkisi:** Coil sürüm yükseltmelerinde (ör. Coil 3 / farklı ağ motoru) derleme kırılır veya OkHttp sürümü kontrolsüz değişir.
* **Somut çözüm önerisi:** `okhttp` kütüphanesini `libs.versions.toml` ve `app/build.gradle.kts` içine açık bağımlılık olarak ekleyin.





---

### Olası Riskler (Kısmi Kod / Paketteki Raporlar Üzerinden — Ek Doğrulama Gerektirir)

* **The Met arama URL'sinde çift sürüm segmenti (`.../public/collection/v1/v1.1/search`):** *Önem: Yüksek.* `MetMuseumSource.kt:61,84` kod kesitlerinde yoktur ancak `04_AKISLAR.md` tablosu ve `06_BILINEN_SORUNLAR.md` #1'e göre `BASE` (`/v1`) ile `/v1.1/search` birleşip hatalı URL üretmekte ve QA'da boş sonuç dönmektedir. `MetMuseumSource.kt` doğrulanıp düzeltilmelidir.


* **Tam indirme yolunda paylaşılan OkHttp yerine `HttpURLConnection` kullanımı:** *Önem: Yüksek.* `ArtworkMediaStore.kt:94-96` kod kesitlerinde yoktur, `06` #5 ve `07` S7'de belirtilmiştir; QA'da TLS `"Connection reset"` hatalarına yol açtığı kaydedilmiştir.


* **`RotationMigration.kt` satır 89+ kaynak havuzu kaybı riski:** *Önem: Yüksek.* Kesit satır 88'de kesilmektedir. `newUsable = newHasSources || newHasAnyPreference` ifadesi nedeniyle, kullanıcı yeni ekranda kaynak seçmeden başka bir ayara dokunursa (`explicitKeys` boş değil) eski `MUSEUM` kaynaklarının taşınıp taşınmadığı satır 89+ görülmeden kesinleştirilemez.


* **`MuseumHttp.kt` içinde sınırsız baytlı 300 girdilik JSON cache ve sınırsız `Retry-After`:** *Önem: Orta.* `MuseumHttp.kt:170-177` kesitte yoktur (`06` #10). 300 büyük müze JSON yanıtı onlarca/yüzlerce MB heap tüketebilir. Ayrıca `MuseumHttp.kt:85`'teki `delay(e.retryAfterMillis ?: ...)` değerinin üst sınırla (`coerceAtMost`) kısıtlanıp kısıtlanmadığı (satır 1–41 kesitte yok) doğrulanmalıdır.


* **`LiveWallpaperService.reloadConfig()` içinde `KEY_PAUSE_ON_BATTERY` değişikliğinin algılanmaması ve zayıf dinleyici riski:** *Önem: Orta.* `LiveWallpaperService.kt:216-225` `KEY_PAUSE_ON_BATTERY` değişimini kontrol etmez; 83–213. satırlar kesitte olmadığı için `pauseOnBattery`'nin nasıl okunduğu ve `OnSharedPreferenceChangeListener` referansının güçlü tutulup tutulmadığı doğrulanmalıdır.


* **`AndroidManifest.xml` yedekleme kuralları (`allowBackup="true"`):** *Önem: Orta.* `backup_rules.xml` ve `data_extraction_rules.xml` pakette yoktur; `secure_credentials/api_keys.bin` dosyasının yedeklemeden hariç tutulup tutulmadığı doğrulanmalıdır.


* **`rotation_history` tablosunda bileşik indeks ve yabancı anahtar eksikliği:** *Önem: Düşük–Orta.* `Entities.kt` ve `AppDatabase.kt` içinde `(contentType, selectedAt)` için `@Index` ve `collection_wallpapers`/`favorites` için `@ForeignKey` yoktur. Tablo büyüdükçe tam tablo taraması ve koleksiyon silindiğinde yetim satır riski (DAO kodları görülmediği için kesinleştirilemedi) doğar.



---

### Dokümantasyon / Yorum ile Kod Çelişkileri

| # | Doküman / Yorum İddiası | Gerçek Kod / Durum | Referanslar |
| --- | --- | --- | --- |
| 1 | *"tek paylaşılan OkHttp/Coil yükleyici"* | Coil ayrı bir `OkHttpClient`, `UrlFetcher` ikinci ayrı `OkHttpClient` kuruyor; `ArtworkMediaStore` ise `HttpURLConnection` kullanıyor. | `01_GENEL_BAKIS.md`, `WallpaperStudioApp.kt:67-73`, `MuseumHttp.kt:59-71`, `06` #5

 |
| 2 | *"A manual trigger and the periodic job must never rotate simultaneously."* | `RUNNING` kilidi `AutoChangeWorker` içinde private; `DailyViewModel.testRotationNow()` ve `QaTestReceiver` bu kilidi tamamen atlıyor. | `AutoChangeWorker.kt:24-27`, `DailyViewModel.kt:120-126`, `QaTestReceiver.kt:313`

 |
| 3 | *"content hash so 30-day duplicate prevention works across providers"* / *"the URL is the best available content hash"* | `contentHash` ne URL ne bayt hash'i; `"$providerId:$remoteItemId"` saklanıyor. Sağlayıcı ön eki içerdiği için sağlayıcılar arası tekrar önleme çalışmaz. | `Entities.kt:64-66`, `DailyRotationEngine.kt:52-54`, `DailyWallpaperRepository.kt:244`

 |
| 4 | *"the gallery never offers a chip that can only answer 401"* | `ApiCredentialRepository.save()` geçersiz anahtarı testten önce kaydedip aktif kaynaklara ekliyor; 401 alsa da geri almıyor. | `ApiProviderRegistry.kt:24-25`, `ApiCredentialRepository.kt:99-104`

 |
| 5 | *"Routes safe to use as a debug-only initial destination"* / *"Debug QA bridge"* | `MainActivity.kt:82` `EXTRA_QA_ROUTE` değerini `BuildConfig.DEBUG` kontrolü olmadan tüm build'lerde kabul ediyor. | `NavDestinations.kt:75`, `MainActivity.kt:81-82`

 |
| 6 | *"System bars are painted by WallpaperStudioTheme... Edge-to-edge transparency would let the live wallpaper bleed through"* | `targetSdk = 35` (Android 15) edge-to-edge'i zorlar ve `statusBarColor`/`navigationBarColor` çağrılarını yok sayar. | `MainActivity.kt:74-76`, `app/build.gradle.kts:13`, `Theme.kt:86-87`

 |
| 7 | *"The four museum Open Access providers"* | `MuseumSourceId` enum'u 4 değil 17 sağlayıcı içeriyor. | `MuseumArtwork.kt:4, 15-39`

 |
| 8 | `03_VERI_MODELI.md`: `rotation_history` bileşik indeks eksikliği için *"bkz. `06_BILINEN_SORUNLAR.md`"* | `06_BILINEN_SORUNLAR.md` içinde bu indeks eksikliğine dair hiçbir madde yok. | `03_VERI_MODELI.md`, `06_BILINEN_SORUNLAR.md`

 |
| 9 | *"squared for terminal/industrial, rounded elsewhere"* | `shapesFor()` her zaman `RoundedCornerShape` döndürüyor; terminal/industrial temaları kaldırılmış. | `Theme.kt:65-70`, `Models.kt:215-217`, `06` #9

 |
| 10 | *"yalnızca gerçek müzeler"* (`MuseumRotation.kt:9-11`) | Aynı sette `WALLHAVEN`, `WIKIMEDIA`, `OPENVERSE` bulunuyor (kod kesiti pakette yok; `06` #8 ve `07` S11 kaynaklı). | `06_BILINEN_SORUNLAR.md` #8, `07_INCELEME_SORULARI.md` S11

 |
| 11 | `libs.versions.toml` içinde `ksp = "1.9.24-1.0.20"` tanımlı | `app/build.gradle.kts` KSP değil `kapt` kullanıyor; KSP atıl durumda. | `gradle/libs.versions.toml:4`, `app/build.gradle.kts:4, 79`

 |

---

## 4. Performans ve Mimari Değerlendirmesi

### Mimari Değerlendirme

* **Modül ve bağımlılık yapısı:** Tek modüllü, DI kütüphanesiz MVVM + service locator yapısı küçük/orta ölçekli bir uygulama için başlangıçta sade olsa da, büyüme sürecinde sınırlar gevşemiştir. Örneğin `WallpaperStudioApp` içinde `settingsRepository` singleton olarak tanımlanmasına rağmen `AutoChangeScheduler.kt:45` ve `AutoChangeWorker.kt:29` doğrudan `SettingsRepository(context)` örneği üretmektedir. `MuseumGraph` (statik singleton) + `WallpaperStudioApp.app` (`lateinit var`) ikiliği test edilebilirliği kısıtlamakta ve soğuk başlangıç bağımlılık sırasını (özellikle `ApiCredentialRepository.ready`) örtük hâle getirmektedir.


* **Tek kaynak (Single Source of Truth) sızıntıları:** Statik rotasyon tek `DailyWallpaperConfig` modelinde başarıyla birleştirilmişken; canlı duvar kâğıdı ayarları DataStore (`DailyLiveConfig`) ve `SharedPreferences` (`live_wallpaper_config`) arasında bölünmüş, üstelik `LiveWallpaperService.saveConfig()` ve `LiveConfigStore.write()` aynı işi kopyalamıştır. Benzer biçimde `DailyWallpaperConfig` içindeki `wifiOnly` ve `mobileDataAllowed` ikili bayrakları çelişkili durumlar (`wifiOnly=false, mobileDataAllowed=false`) üretebilmektedir.


* **Veri yönetimi:** `SettingsRepository` kaynak ve kategori kümelerini DataStore'un yerleşik `stringSetPreferencesKey` tipi yerine CSV metin olarak saklamaktadır. `AppDatabase`'de `exportSchema = false` olması otomatik şema doğrulamasını engellemektedir.



### Performans Değerlendirmesi

* **Ağ kaynakları:** İki ayrı `OkHttpClient` (Coil ve `UrlFetcher`) ayrı bağlantı havuzları ve iş parçacığı havuzları açmakta, üçüncü yol olan `HttpURLConnection` ise bağlantı paylaşımı, retry ve iptal avantajlarını tamamen kaybetmektedir. `DailyWallpaperRepository`'deki sıralı sağlayıcı sorguları arka plan çalışma süresini doğrusal olarak uzatmaktadır.


* **Bellek (RAM) ve CPU:** Coil tarafında 32–64 MB bellek ve uyarlanabilir 64–250 MB disk bütçesi iyi düşünülmüştür. Buna karşın `StaticWallpaperApplier`'ın büyük bitmap'leri `recycle()` etmemesi, `FLAG_LOCK`'u her seferinde iki kez uygulaması, `ApiCredentialRepository.load()`'un açılışta her anahtarı iki kez çözmesi (`configured()` + döngüde `get()`) ve `MuseumHttp` tarafındaki bayt sınırsız 300 girdilik JSON cache'i gereksiz bellek/CPU yükü oluşturmaktadır.


* **Ana iş parçacığı (Main Thread):** `DailyViewModel.testRotationNow()` IO'ya alınarak ANR düzeltilmiş olsa da, `AutoChangeScheduler.enqueue()` içindeki bloklayıcı `.get()` çağrısı ve `MainActivity.kt:100`'deki gereksiz liste tahsisi (`Destination.entries.map { it.route }` yerine zaten mevcut olan `Destination.tabRoutes` kullanılmalı) dikkat edilmesi gereken noktalardır.



---

## 5. `07_INCELEME_SORULARI.md` Sorularının Cevapları

### Mimari

1. **`WallpaperStudioApp.kt:30-54` servis locator ve `appScope` kabul edilebilir mi, hangi somut senaryoda kırılır?**
* Küçük tek-Activity'li bir uygulamada kurulum basitliği açısından geçici olarak kabul edilebilir, ancak şu dört somut senaryoda kırılır veya sorun üretir:
* **Soğuk başlangıç yarış koşulu:** `MuseumGraph.init(this)` API anahtarlarını `Dispatchers.IO`'da asenkron yüklerken WorkManager'ın tetiklediği `AutoChangeWorker` aynı anda `MuseumGraph.catalog`'a erişip anahtarlı sağlayıcıları boş görebilir.
* **Başlatma sırası / `UninitializedPropertyAccessException`:** `Application.onCreate()` tamamlanmadan çalışan bir `ContentProvider` (ör. `androidx.startup`), `WallpaperService` veya özel test runner `WallpaperStudioApp.app`'e erişirse çöker.
* **Tutarsız tekillik:** `AutoChangeScheduler.kt:45` ve `AutoChangeWorker.kt:29` servis locator'ı kullanmayıp `SettingsRepository(context)` oluşturmaktadır.
* **Test edilebilirlik:** ViewModel ve Worker sınıfları somut `DailyWallpaperRepository(getApplication())` ve global `MuseumGraph` nesnelerine sıkı bağlı olduğu için Android bağlamı olmadan sahte bağımlılık enjekte edilemez.






2. **`AutoChangeScheduler.kt:38-42` imzası hedef alanlarını içermiyor; "LOCK"→"BOTH" geçişinde doğru davranış garanti mi, `UPDATE` politikası ile etkileşimi nasıl?**
* **Sonraki çalışmada doğruluk:** `AutoChangeWorker.doWork()` her tetiklendiğinde güncel `DailyWallpaperConfig`'i DataStore'dan taze okuduğu için (`AutoChangeWorker.kt:29`), mevcut iş yeniden kurulmasa bile bir sonraki periyodik çalışmada yeni hedef (`BOTH`) uygulanır.
* **`UPDATE` ile etkileşim:** İmza değişmediği için `if (active != null && wanted in active.tags) return` erken çıkar ve `ExistingPeriodicWorkPolicy.UPDATE` çağrılmaz. Bu sayede kullanıcının hedef değişikliği 24 saatlik periyot sayacını sıfırlamaz (bu yönüyle kasıtlı ve mantıklıdır).
* **Eksikler:** (a) WorkManager tag'i ve teşhis ekranındaki özet güncel hedefi göstermez; (b) kullanıcı `mobileDataAllowed`'ı kapatsa dahi imza ve `NetworkType` kısıtı yalnızca `wifiOnly`'ye baktığı için kısıt güncellenmez; (c) kullanıcı hedefi değiştirir değiştirmez ekranın güncellenmesini bekliyorsa periyot dolana kadar değişim görmez.




3. **`RotationMigration.kt:74-88`: Eski "Müze fotoğrafları" varken kullanıcı yeni ekranda kaynak seçmediyse ne olur? Kasıtlı mı, kaynak havuzu boş kalabilir mi?**
* **Kesit sınırı notu:** `05_KOD_KESITLERI.md` içinde `RotationMigration.kt` **88. satırda kesilmektedir**; `if (newUsable)` bloğunun gövdesi (satır 89+) bu kesitte görünmüyor.
* **Görünenden çıkan teknik analiz:** Satır 81–83'te `newUsable = newHasSources || newHasAnyPreference` tanımlıdır. Kullanıcı yeni ekranda hiç kaynak seçmese (`newHasSources == false`) ama herhangi bir başka ayara (ör. `wifiOnly` veya `frequency`) dokunsa `explicitKeys.isNotEmpty()` true olur ve `if (newUsable)` dalına girilir. Satır 73–75'teki KDoc eski değerlerin yalnızca yeni modelde açıkça set edilmemiş alanları dolduracağını söyler; ancak satır 89+ içinde `KEY_SOURCES`/`KEY_LOCAL_SOURCES` için eski müze kaynaklarını birleştirme mantığı yoksa kaynak havuzu **boş kalır** ve rotasyon `RotationStage.SOURCES` aşamasında durur. Kesin yargı için `RotationMigration.kt:89+` incelenmelidir.





### Güvenlik

4. **`EncryptedApiKeyStorage.kt:20-32,101-145` "self-heal" güvenli mi, yoksa sessiz veri kaybı mı? Daha iyi geri bildirim nasıl olur?**
* **Sessiz veri kaybı riskidir.** İki nedenden ötürü mevcut hâli güvenli değildir: (1) `decrypt()` geçici olabilecek `IOException` ve genel `GeneralSecurityException` istisnalarını kalıcı anahtar kaybıyla aynı kefeye koyup şifreli kaydı diskten kalıcı olarak siler; (2) gerçek backup/restore sonrası anahtarlar silindiğinde kullanıcıya hiçbir uyarı verilmez ve sağlayıcılar sessizce kaybolur.
* **Önerilen iyileştirme:** `secure_credentials/` klasörünü yedekleme kurallarından hariç tutun; geçici I/O hatalarında asla silme yapmayın; yalnızca kalıcı şifre çözme hatasında (`AEADBadTagException` / `KeyPermanentlyInvalidatedException`) girdiyi silip `ApiProviderHealthStore`'a `REENTRY_REQUIRED` gibi bir durum kaydederek Profil/API Sağlayıcıları ekranında kullanıcıya açık bildirim gösterin.




5. **Debug build'de `QaTestReceiver` dışa açık ve `QA_PROVIDER_SAVE_FILE` dosyadan anahtar kaydedebiliyor. Fiziksel cihazda kabul edilebilir mi? Sertleştirme önerisi nedir?**
* **Kabul edilebilir değildir.** Fiziksel test/kişisel cihazda kurulu başka bir uygulama izinsiz broadcast göndererek rotasyonu/duvar kâğıdını değiştirebilir ve `QA_PROVIDER_SAVE_FILE` üzerinden (uygulama içi kod kesitinde görünmediği için yol doğrulaması teyit edilememektedir) keyfi dosya okuma/anahtar ezme/HTTP isteğiyle veri sızdırma riski doğurabilir.
* **Sertleştirme:** Receiver'ı yalnızca `src/debug/` kaynak setine taşıyıp release APK'dan tamamen çıkarın; `signature`-level izin veya derleme zamanı rastgele `BuildConfig.QA_TOKEN` doğrulaması ekleyin; `QA_PROVIDER_SAVE_FILE` için sabit bir `cacheDir` altı dosya yolu zorunlu kılın ve uzun vadede receiver yerine `androidTest` kullanın.




6. **`MainActivity.kt:79-82,112` `qa_route` extra'sı her build'de kabul ediliyor. Makul bir saldırı yüzeyi mi? Nasıl kısıtlanmalı?**
* **Makul değildir ve KDoc ile çelişir** (`NavDestinations.kt:75` "debug-only" demektedir). `exported=true` aktivitede harici uygulamaların iç rotaları (`api-providers`, `daily-wallpaper` vb.) doğrudan açabilmesi gereksiz saldırı ve phishing/UI-redressing yüzeyi yaratır.
* **Kısıtlama:** `initialRoute = if (BuildConfig.DEBUG) intent.getStringExtra(EXTRA_QA_ROUTE) else null` olarak sınırlandırılmalı veya yalnızca `src/debug` altındaki bir yardımcıya taşınmalıdır.





### Performans

7. **`MuseumHttp.kt:42-88` (OkHttp) ile `ArtworkMediaStore.kt:94-96` (`HttpURLConnection`) ikiliği hangi somut hataları doğurur? Tek istemciye birleştirme adımları nelerdir?**
* **Bulgu / Çelişki:** Yalnızca ikilik değil **üçlük** mevcuttur: `01_GENEL_BAKIS.md` tek paylaşılan OkHttp/Coil yükleyici dese de `WallpaperStudioApp.kt:67-73` (Coil) ayrı bir `OkHttpClient`, `MuseumHttp.kt:59-71` (`UrlFetcher`) ikinci bir `OkHttpClient`, `ArtworkMediaStore.kt:94-96` ise `HttpURLConnection` kullanmaktadır (`ArtworkMediaStore.kt` kesitte yoktur, `06` #5'e dayanır).
* **Doğurduğu somut hatalar:** Bağlantı havuzu/HTTP2 paylaşımı olmadığı için ek TCP/TLS el sıkışmaları ve QA'da gözlenen TLS `"Connection reset"` hataları; 429/5xx için retry/backoff eksikliği; coroutine iptalinde soketin anında kapanmaması; `User-Agent`/müze başlıklarının tutarsızlığı nedeniyle CDN'lerden 403/429 alınması.
* **Birleştirme adımları:** (1) Uygulama genelinde tek bir temel `OkHttpClient` (`ConnectionPool` ve `Dispatcher` paylaşımlı) oluşturun; (2) Coil ve `UrlFetcher` istemcilerini bu temel istemciden `.newBuilder()` ile türetin; (3) `HttpFetcher`'a `maxBytes` sınırlı, iptal edilebilir akışlı dosya indirme (`downloadToFile`) metodu ekleyip `ArtworkMediaStore`'u `HttpURLConnection`'dan bu metoda geçirin.




8. **`MuseumHttp.kt:170-177` 300 girdilik JSON cache'i için bayt bütçesi gerekli mi? Ölçmeden karar verilebilir mi?**
* **Kesit sınırı notu:** `MuseumHttp.kt:170-177` kesitlerde görünmüyor; değerlendirme `06` #10 ve soru metnine dayanır.
* **Değerlendirme:** Evet, bir üst bayt bütçesi mimari olarak **gereklidir**. Müze API yanıtları (Linked Art, Smithsonian, Art Institute) yüzlerce KB ile birkaç MB arasında değişebilir; 300 adet büyük JSON yanıtı bellek bütçesini Coil'in 32–64 MB bitmap limitinin üzerine çıkararak OOM riski yaratır. Bayt tabanlı `LruCache` (`sizeOf = { _, s -> s.length * 2 }`) ekleme kararı ölçmeden verilebilir (güvenli üst sınır olarak ör. 4–8 MB); ancak ideal kapasite ve TTL değeri gerçek sağlayıcı yanıt boyutları ve cache isabet oranı ölçülerek ayarlanmalıdır.




9. **`DailyViewModel.kt:117-137` IO'ya alındı. Aynı hatayı üretebilecek başka ViewModel/ekran çağrıları kesitlerde görünüyor mu? Hangi dosyalar incelenmeli?**
* **Kesitlerde görünenler:** `AutoChangeScheduler.kt:51` içindeki `getWorkInfosForUniqueWork(...).get()` çağrısı `withContext(Dispatchers.IO)` olmadan yapıldığı için Main thread'den `sync()` çağrılırsa ANR/jank riski taşır. Ayrıca `LiveConfigStore.read()` (`LiveConfig.kt:35-46`) ve `LiveWallpaperService.onCreateEngine()` senkron `SharedPreferences` okuması yapar.
* **Kesitlerde görünmeyen ve incelenmesi gereken dosyalar:** `DailyViewModel.kt:1-89` (özellikle `updateWallpaper`), `HomeViewModel.kt`, `CatalogViewModel.kt`, `DetailViewModel.kt`, `SettingsViewModel.kt`, `ArtworkMediaStore.kt`, `DownloadRepository.kt`, `StaticWallpaperApplier.kt:97+` (`decodeForApply`, `constrainToSupportedSize`), `DailyLiveWorker.kt` ve detay/canlı Compose ekranları.





### Kod Kalitesi / İş Mantığı

10. **`MetMuseumSource.kt:61,84` `BASE + "/v1.1/search"` (`.../v1/v1.1/search`) gerçek bir hata mı? `featured()` sorunu maskeliyor mu?**
* **Kesit sınırı notu:** `MetMuseumSource.kt` kesitlerde görünmüyor; değerlendirme `04_AKISLAR.md` tablosu ve `06` #1'e dayanır.
* **Değerlendirme:** Evet, `/public/collection/v1/v1.1/search` tipik bir sürüm yolu birleştirme (çift segment) hatasıdır ve QA'da The Met aramasının sürekli "kullanılabilir eser yok" dönmesiyle tutarlıdır. `featured()` muhtemelen doğrudan `/public/collection/v1/objects/{objectId}` ucunu çağırdığı için öne çıkan satır dolu görünür ve arama bozukluğunu tamamen maskeler (bağlantı testi de `featured()` çağırıyorsa sağlık kontrolü de yeşil kalır).




11. **`MuseumRotation.kt:9-11` yorum "yalnızca gerçek müzeler" diyor ama sette `WALLHAVEN/WIKIMEDIA/OPENVERSE` var. Beklenen davranış nedir? İki yol ayrışıyor mu?**
* **Kesit sınırı notu:** `MuseumRotation.kt` kesitlerde görünmüyor; analiz `06` #8, `RotationMigration.kt:55-60` ve `DailyWallpaperRepository.kt:107-110`'a dayanır.
* **Bulgu / Çelişki:** Yorum ile kod açıkça çelişmektedir. Kullanıcı "müze" seçtiğinde yalnızca gerçek müze açık erişim koleksiyonları gelmeli; `RotationMigration.kt:57-58`'in de belirttiği gibi topluluk/duvar kâğıdı kaynakları (Wallhaven vb.) sessizce müze yerine ikame edilmemelidir.
* **Ayrışma:** Evet, `DailyWallpaperRepository` kullanıcının `config.sourceKeys` kümesini (ve migrasyonda `MUSEUM_KEYS`'i) kullanırken `MuseumRotation.candidates()` kendi ayrı sabit listesini kullanmaktadır. Tek doğru kaynak olarak `ApiProviderId.group == ProviderGroup.ART_AND_MUSEUMS` kullanılmalı ve `MuseumRotation` içindeki yinelenen liste kaldırılmalıdır.




12. **`StaticWallpaperApplier.kt:71-86` OEM bağımlı kilit kontrolü nasıl iyileştirilebilir (yanlış negatif azaltma + başarısızı başarı yazmama)?**
* Öncelikle satır 73'teki `repeat(2)` bloğunun ilk deneme başarılı olsa bile `setBitmap(..., FLAG_LOCK)`'u **koşulsuz iki kez çağırması** doğrulanmış bir bug'dır; başarıda hemen çıkılmalıdır.
* **Önerilen strateji:**
1. Uygulamadan önce `manager.isWallpaperSupported` ve `manager.isSetWallpaperAllowed` kontrolü yapın; `beforeLock = getWallpaperId(FLAG_LOCK)` ve `beforeHome = getWallpaperId(FLAG_SYSTEM)` değerlerini okuyun.
2. `setBitmap(safeBitmap, null, true, FLAG_LOCK)` çağrısının **dönüş değerini** (`returnedId: Int`, API 24+'da doğrudan yeni ID veya 0 döner) yakalayın; `afterLock = getWallpaperId(FLAG_LOCK)` ile birlikte değerlendirin.
3. Yalnızca `returnedId <= 0 && afterLock <= 0` ise ikinci denemeyi yapın.
4. `ApplyResult` modeline `PartialSuccess` (ör. ana ekran başarılı, kilit ekranı cihaz/OEM tarafından onaylanmadı) veya açık hata nedeni ekleyin: `LOCK` hedefinde onay yoksa asla başarı yazmayın; `BOTH` hedefinde yalnızca biri başarılıysa kullanıcıya doğru durumu raporlayın ve yanlış pozitif üretmeyin.







### Test Stratejisi

13. **`QaTestReceiver.kt:283-323` yerine kalıcı instrumented test (`androidTest`) nasıl tasarlanmalı ve kilit ekranı güvenliği nasıl korunmalı?**
* **Mimari:** `WorkManagerTestInitHelper`, `Room.inMemoryDatabaseBuilder`, geçici test `DataStore` ve sahte HTTP yanıtları için OkHttp `MockWebServer` kullanan JUnit4 `androidTest` sınıfı oluşturun. `WallpaperManager` erişimini küçük bir `WallpaperPlatform` arayüzüyle sararak birim testlerde OEM senaryolarını deterministik test edin.
* **Kilit ekranı güvenliği:** Varsayılan enstrümantasyon testleri `homeOnly = true` (veya `targetHome = true, targetLock = false`) ile çalışmalı ve test öncesinde/sonrasında `assertEquals(lockIdBefore, wm.getWallpaperId(FLAG_LOCK))` iddiasıyla kilit ekranına dokunulmadığını doğrulamalıdır. `LOCK`/`BOTH` testleri ayrı bir `@RequiresLockTest` / `InstrumentationRegistry` argümanı arkasına alınarak yalnızca izole emülatör/CI cihazlarında koşturulmalıdır.
* **Doğrulanacak iddialar:** `homeIdAfter != homeIdBefore && homeIdAfter > 0`, `rotation_history` tablosuna `appliedAt != null` ile tam 1 satır eklenmesi, `RotationStatusStore`'da `stage == SUCCESS && ok == true` kalıcılığı, 404/bozuk MIME/aşırı boyut senaryolarında mevcut duvar kâğıdının ve ID'sinin korunması (`homeIdAfter == homeIdBefore`) ve `FAILED` aşamasında worker'ın `Result.retry()` dönmesi.




14. **Pakette belirtilen 75 birim testine ek olarak hangi davranışlar için test istersiniz (en az 3 somut örnek)?**
* Test dosyaları pakette yer almadığı için mevcut 75 testin kapsamını doğrulayamamaktayım; ancak kodda tespit edilen kritik riskler doğrultusunda şu ek testler yazılmalıdır:
1. **Soğuk başlangıç anahtar yarış testi:** `ApiCredentialRepository.load()` geciktirildiğinde `DailyWallpaperRepository.rotate()`'un `ready` olmasını bekleyip anahtarlı sağlayıcıları başarıyla kullandığını doğrulayan test.
2. **Eşzamanlı rotasyon dışlama testi:** `AutoChangeWorker` ve `DailyViewModel.testRotationNow()` (veya iki eşzamanlı `rotate()`) aynı anda çağrıldığında yalnızca birinin çalışıp diğerinin güvenli atlandığını/sıraya girdiğini doğrulayan test.
3. **Coroutine iptal yayılım testi:** `MuseumCatalogRepository.page()` ve `DailyWallpaperRepository.rotate()` ortasında coroutine iptal edildiğinde `CancellationException`'ın yutulmayıp yukarı fırlatıldığını doğrulayan test.
4. **Keystore geçici vs kalıcı hata testi:** `KeystoreApiKeyStore` üzerinde `IOException` simüle edildiğinde `api_keys.bin` dosyasının silinmediğini, `AEADBadTagException` durumunda ise kullanıcıya bildirilecek durumun üretildiğini doğrulayan test.
5. **`ArtClassifier.category` yanlış pozitif regresyon testi:** *"Oil on cardboard"*, *"Carved wood"*, *"Seated Woman"*, *"Four Seasons"* başlık/materyallerinin `AUTOMOTIVE` veya `LANDSCAPE` olarak etiketlenmediğini doğrulayan test.
6. **Room 1→2→3→4 şema migrasyon testi:** `exportSchema = true` açıldıktan sonra `MigrationTestHelper` ile tüm sürümler arası veri korunumunun doğrulanması.







---

## 6. Eksik Bilgiler ve İhtiyaç Duyulan Ek Kodlar

Bağımsız denetimin eksiksiz tamamlanabilmesi için pakette yer almayan veya yarım kesilen şu dosya ve bölümlerin incelenmesi gerekmektedir:

* **`RotationMigration.kt` (satır 89–sonu):** `if (newUsable)` dalının eksik kaynak havuzunda eski müze kaynaklarını koruyup korumadığını kesinleştirmek için.


* **`MuseumHttp.kt` (satır 1–41 ve 89–sonu):** `Retry-After` üst sınırı, `getBytes()` iptal/bellek yönetimi ve `CachingFetcher` (satır 170–177) bellek stratejisini incelemek için.


* **`DailyWallpaperRepository.kt` (satır 1–57, 130–199, 260–sonu):** `applyRemote()`, boyut/MIME doğrulaması, `isOnline(config)` (`wifiOnly` + `mobileDataAllowed` etkileşimi) ve geçmiş sorgulama penceresini görmek için.


* **`StaticWallpaperApplier.kt` (satır 97–sonu):** `decodeForApply` (`inSampleSize` kullanımı) ve `constrainToSupportedSize` bitmap tahsislerini doğrulamak için.


* **`MetMuseumSource.kt` ve `MuseumRotation.kt`:** Bildirilen URL yolu hatasını ve müze listesi çelişkisini birebir kod üzerinden doğrulamak için.


* **`ArtworkMediaStore.kt` ve `DownloadRepository.kt`:** `HttpURLConnection` kullanımı, dosya yolu güvenliği ve depolama temizliğini denetlemek için.


* **`LiveWallpaperService.kt` (satır 83–213, 258–sonu):** `OnSharedPreferenceChangeListener` yaşam döngüsü, `KEY_PAUSE_ON_BATTERY` işlenişi, Media3 player serbest bırakma ve hata kurtarma akışı için.


* **`MuseumGraph.kt` ve tüm ViewModel/DAO dosyaları (`DailyViewModel.kt:1-89`, `CatalogViewModel`, `DetailViewModel`, `HomeViewModel`, `SettingsViewModel`, `Dao` dosyaları):** Main thread güvenliği, cache invalidation bağlantısı ve silme işlemlerinde yetim kayıt yönetimi için.


* **`res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/file_paths.xml`, `proguard-rules.pro`:** Yedekleme kapsamı (şifreli dosya hariç mi?), `FileProvider` paylaşım sınırları ve R8 hazırlığı için.


* **`QaTestReceiver.kt` (satır 42–282, 324–437):** Özellikle `QA_PROVIDER_SAVE_FILE` dosya okuma mantığının güvenlik incelemesi için.


* **Birim ve enstrümantasyon test dosyaları (`app/src/test`, `app/src/androidTest`):** Mevcut 75 testin gerçek kapsamını ve eksiklerini doğrulamak için.



---

## 7. P0–P3 Öncelikli Düzeltme Planı

| Öncelik | İş Kalemi | İlgili Dosya(lar) | Beklenen Kazanç |
| --- | --- | --- | --- |
| **P0 (Acil)** | Soğuk başlangıçta `ApiCredentialRepository.ready.first { it }` beklemesi ekle. | `DailyWallpaperRepository.kt`, `AutoChangeWorker.kt`, `MuseumGraph.kt` | Arka plan rotasyonunda anahtarlı sağlayıcıların sessizce düşmesini önler.

 |
| **P0 (Acil)** | `runCatching` bloklarında `CancellationException`'ı yeniden fırlat (`suspendRunCatching`). | `MuseumCatalogRepository.kt`, `DailyWallpaperRepository.kt`, `ApiCredentialRepository.kt` | İptal edilen arama ve WorkManager işlerinin hayalet çalışma/hata üretmesini durdurur.

 |
| **P0 (Acil)** | `qa_route` intent extra'sını `BuildConfig.DEBUG` ile kapat; `QaTestReceiver`'ı `src/debug/` altına taşı ve token/izinle koru. | `MainActivity.kt`, `QaTestReceiver.kt`, `AndroidManifest.xml`, `app/build.gradle.kts` | Release ve fiziksel debug cihazlarındaki dış saldırı yüzeyini kapatır.

 |
| **P0 (Acil)** | `MetMuseumSource.kt` `/v1/v1.1/search` yol hatasını doğrula ve düzelt. | `MetMuseumSource.kt` | The Met aramasını ve rotasyon aday üretimini çalışır hâle getirir.

 |
| **P1 (Yüksek)** | Rotasyon dışlama kilidini `DailyWallpaperRepository` içinde paylaşılan `Mutex`'e taşı. | `DailyWallpaperRepository.kt`, `AutoChangeWorker.kt`, `DailyViewModel.kt` | Manuel test ile periyodik işin çarpışmasını engeller.

 |
| **P1 (Yüksek)** | `StaticWallpaperApplier.apply()` içindeki `repeat(2)` bug'ını düzelt (`lockId > 0` ise çık), bitmap'leri `finally`'de `recycle()` et ve dönüş ID'sini kontrol et. | `StaticWallpaperApplier.kt` | Çift kilit ekranı yazımını, bellek sızıntısını ve OEM yanlış negatiflerini azaltır.

 |
| **P1 (Yüksek)** | `EncryptedApiKeyStorage`'da geçici hataları kalıcı hatalardan ayır, sessiz silme yerine UI uyarısı ver ve `secure_credentials/`'ı backup'tan hariç tut. | `EncryptedApiKeyStorage.kt`, `backup_rules.xml`, `data_extraction_rules.xml` | Geçici Keystore/I/O hatalarında kullanıcı anahtarlarının kalıcı kaybını önler.

 |
| **P1 (Yüksek)** | Tek temel `OkHttpClient` paylaşımı kur (Coil + `UrlFetcher` + `ArtworkMediaStore` akışlı indirme) ve `DailyWallpaperRepository`'de paralel sağlayıcı sorgusuna geç. | `WallpaperStudioApp.kt`, `MuseumHttp.kt`, `ArtworkMediaStore.kt`, `DailyWallpaperRepository.kt` | TLS reset hatalarını, indirme tutarsızlığını ve yavaş arka plan rotasyonunu giderir.

 |
| **P1 (Yüksek)** | `targetSdk = 35` edge-to-edge uyumluluğunu ve güvenli `Activity` çözümlemesini uygula. | `Theme.kt`, `MainActivity.kt` | Android 15 cihazlarda tema çubuğu bozulmasını ve cast çökmesini önler.

 |
| **P2 (Orta)** | `ApiCredentialRepository.save()` geçersiz (401) anahtar aktivasyonunu düzelt; `load()` içindeki çift şifre çözmeyi tek geçişe indir. | `ApiCredentialRepository.kt`, `EncryptedApiKeyStorage.kt` | 401 çiplerini önler, soğuk başlangıç disk/kripto yükünü yarıya indirir.

 |
| **P2 (Orta)** | `AutoChangeScheduler.enqueue()` `.get()` çağrısını `await()`/`Dispatchers.IO` ile main-safe yap; `DailyWallpaperConfig`'de `wifiOnly`/`mobileDataAllowed` çelişkisini sadeleştir. | `AutoChangeScheduler.kt`, `DailyRotation.kt` | Main thread bloklanma riskini ve çelişkili ağ ayarlarını ortadan kaldırır.

 |
| **P2 (Orta)** | `ArtClassifier.category` kelime sınırı düzeltmesi, `MuseumRotation` tek kaynak birleştirmesi ve `CachingFetcher` bayt bütçesi ekle. | `MuseumArtwork.kt`, `MuseumRotation.kt`, `MuseumHttp.kt` | Yanlış kategori eşleşmelerini, müze/topluluk karışımını ve JSON bellek büyümesini önler.

 |
| **P2 (Orta)** | Release build'de R8 (`isMinifyEnabled = true`) etkinleştir; `okhttp`'yi doğrudan bağımlılık ekle; `rotation_history(contentType, selectedAt)` indeksi ve `exportSchema = true` ekle. | `app/build.gradle.kts`, `libs.versions.toml`, `Entities.kt`, `AppDatabase.kt` | APK boyutunu düşürür, bağımlılık güvenliğini ve veritabanı sürdürülebilirliğini artırır.

 |
| **P3 (Düşük)** | `LiveWallpaperService.saveConfig` / `LiveConfigStore.write` tekrarını kaldır; `AtomicFile` kullan; bayat yorumları (`Theme.kt`, `MuseumArtwork.kt`, `Entities.kt`) ve ölü SDK kontrollerini (`>= N`, `>= O`) temizle; `Destination.tabRoutes` kullan. | `LiveWallpaperService.kt`, `LiveConfig.kt`, `EncryptedApiKeyStorage.kt`, `Theme.kt`, `MainActivity.kt` | Kod tekrarını ve dokümantasyon/kod sürüklenmesini azaltır.

 |

---

## 8. Genel Teknik Değerlendirme

Wallpaper Studio, tek geliştirici/küçük ekip ölçeğinde **oldukça düşünceli ürün ve mühendislik kararları** barındıran (Keystore + AES-GCM anahtar saklama, tek kanonik rotasyon modeli, aşama tabanlı teşhis, explicit Room migrasyonları, OEM kilit ekranı farkındalığı, uyarlanabilir Coil cache bütçesi) bir Android uygulamasıdır. Özellikle dış kaynak güvenilirliği ve gizlilik sınırları konusunda ekip farkındalığı yüksektir.

Buna karşın mevcut sürüm **üretim öncesi sertleştirme (pre-production hardening)** aşamasında görünmektedir: soğuk başlangıçtaki asenkron anahtar yükleme yarışı, coroutine iptallerinin `runCatching` ile yutulması, manuel/periyodik rotasyon kilidinin ayrışması, `FLAG_LOCK`'un koşulsuz çift uygulanması, `qa_route`'un release'de açık kalması, parçalı HTTP istemcileri ve Android 15 (`targetSdk = 35`) sistem çubuğu uyumluluğu üretim kararlılığını doğrudan etkileyecek niteliktedir. P0 ve P1 maddelerinin kapatılması, eksik kesitlerdeki kritik dosyaların (`RotationMigration.kt`, `ArtworkMediaStore.kt`, `MetMuseumSource.kt`, `MuseumHttp.kt`) doğrulanması ve `QaTestReceiver` yerine kalıcı `androidTest` paketinin devreye alınmasıyla uygulama güvenilir bir 1.0 üretim kalitesine ulaşacaktır.