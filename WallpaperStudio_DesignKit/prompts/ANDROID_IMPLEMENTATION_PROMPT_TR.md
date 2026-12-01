# Codex / ADCode Ana Geliştirme Promptu — Wallpaper Studio

Aşağıdaki görevi mevcut Android proje klasöründe uygula. Hedef, yalnızca statik bir tasarım maketi değil; çalışan, test edilebilir ve gerçek Android duvar kâğıdı API'lerini kullanan bir uygulama geliştirmektir.

---

## ROL VE HEDEF

Kıdemli Android mühendisi ve ürün arayüz tasarımcısı gibi çalış. **Wallpaper Studio** adında, Android telefonlar için premium bir çok modlu duvar kâğıdı uygulaması geliştir.

Uygulama dört deneyimi tek çatı altında toplamalı:

1. **Classic Mode:** yüksek çözünürlüklü statik duvar kâğıtları.
2. **Daily Art Mode:** her gün değişebilen, sanatçı/eser bilgisi ve hikâyesi olan dijital sanat galerisi.
3. **Live Wallpaper Mode:** video, GIF/animasyon ve parçacık/gradient efektli hareketli duvar kâğıtları.
4. **3D / Depth Mode:** katman tabanlı 2.5D parallax ve hareket sensörü desteği.

Bunlara ek olarak favoriler, koleksiyonlar, otomatik değiştirme, çift duvar kâğıdı (ana ekran/kilit ekranı), kırpma, indirme ve pil tasarrufu özellikleri bulunmalı.

## İLK ADIM — PROJEYİ İNCELE

- Önce açık proje klasörünü, Gradle dosyalarını, package name'i, mevcut ekranları, mimariyi ve mevcut bağımlılıkları incele.
- Proje zaten varsa onu silme, başka projeyle değiştirme veya gereksiz yere yeniden oluşturma.
- Mevcut çalışan mimari ve kod stilini koru; gerekli değişiklikleri küçük ve tutarlı adımlarla yap.
- Android SDK/Gradle/JDK erişimini kontrol et. Erişim yoksa bunu açıkça raporla; build/test yapılmış gibi davranma.
- Tasarım referansları `design_refs/` klasöründedir. Özellikle `01_home_screen_reference.png` ana sayfa yönünü; diğer panolar genel ekran sistemi ve görsel dili gösterir. Bunları piksel piksel kopyalama; gerçek Compose bileşenlerine dönüştür.

## TEKNOLOJİ VE MİMARİ

Tercih edilen yığın:
- Kotlin.
- Jetpack Compose.
- Material 3.
- MVVM veya mevcut projeyle tutarlı katmanlı mimari.
- Room: favoriler, koleksiyonlar ve içerik metadata'sı.
- DataStore: ayarlar ve kullanıcı tercihleri.
- WorkManager: ertelenebilir otomatik değiştirme ve indirme görevleri.
- Coil: görsel yükleme ve önbellek.
- Video canlı duvar kâğıdı için Media3/ExoPlayer veya uygun medya oynatma çözümü.
- Gerçek canlı duvar kâğıdı için Android `WallpaperService` / `Engine`.
- Statik duvar kâğıdı uygulamak için Android `WallpaperManager`.

Mevcut projede çalışan alternatifler varsa gerekçesiz teknoloji değişimi yapma. Gereksiz kütüphane ekleme.

## TASARIM DİLİ

- Material 3 tabanlı, premium, modern Android arayüzü.
- Koyu lacivert/indigo; saf siyah ekran kullanma.
- Renk paleti:
  - Background `#0B0F1A`
  - Surface `#151A2B`
  - Surface variant `#202842`
  - Primary violet `#7C5CFF`
  - Secondary cyan `#00D4FF`
  - Daily Art gold `#FFB86B`
  - Main text `#F3F4FA`
  - Secondary text `#AAB4CC`
  - Outline `#343D58`
- Kart köşeleri 18–24dp aralığında, butonlar ve chip'ler dengeli yuvarlatılmış olmalı.
- Görseller büyük ve odakta; gereksiz gradient, glow ve çerçeve kalabalığı oluşturma.
- Roboto/Material varsayılan tipografi kullan; eser adında gerektiğinde zarif serif vurgu yapılabilir.
- Dokunma hedefleri minimum 48dp, kontrast ve ekran okuyucu etiketleri uygun olmalı.

## ANA NAVİGASYON

Alt navigasyon beş sekme:
1. Ana Sayfa
2. Keşfet
3. Canlı
4. Favoriler
5. Profil

Sekme seçimi, geri navigasyonu ve scroll konumu tutarlı çalışmalı. Her buton gerçek bir işlev yapmalı; placeholder tıklamalar bırakma.

## EKRAN GEREKSİNİMLERİ

### A. Ana Sayfa
- Üstte uygulama ikonu ve adı, arama ikonu.
- Büyük “Günün Sanat Eseri” kartı: eser görseli, başlık, sanatçı, “Hikâyeyi Gör”.
- Dört mod kısayolu: Klasik, Daily Art, Canlı, 3D Derinlik.
- Sana özel/popüler/son eklenen duvar kâğıtları.
- Otomatik değiştirme durum kartı.
- Son koleksiyonlar veya editör seçkileri.

### B. Keşfet
- Arama, kategori filtreleri, sıralama.
- En az iki sütunlu responsive görsel ızgarası.
- Kategori örnekleri: AMOLED, Doğa, Minimal, Abstract, Uzay, Mimari, Anime, Arabalar.
- Favori ikonunun durumu anında güncellenmeli.
- Görseller lazy-load ve cache kullanmalı.

### C. Duvar Kâğıdı Detayı
- Büyük ve oranı bozulmamış görsel önizleme.
- Başlık, çözünürlük, dosya boyutu, format ve kategori.
- İndir, favoriye ekle, koleksiyona ekle, paylaş.
- “Uygula” butonu hedef seçimi açmalı: Ana ekran / Kilit ekranı / İkisi.
- Kırpma/zoom ve odak noktası ayarını sağla.
- Duvar kâğıdı uygulandı mesajı yalnızca platform işlemi başarılı olunca gösterilmeli.

### D. Daily Art — Sanat Galerisi
- Müze/galeri hissi: geniş eser alanı, sakin tipografi, sıcak altın vurgular.
- Eser adı, sanatçı, yıl/tarih, dönem/akım ve kısa hikâye.
- Günün eseri ve sanatçı/akım koleksiyonları.
- Eser detayında kaynak, lisans ve atıf göster.
- “Sanat eseri olarak uygula”, favori ve koleksiyona ekle.
- Otomatik günlük değiştirmeyi aç/kapat ve saat tercihleri.
- İlk sürümde güvenilir lisans metadata'sı bulunan yerel örnek içerik kullan. Gerçek müze/galeri API'si eklenmiyorsa sahte çevrimiçi katalog varmış gibi davranma.

### E. Live Wallpaper
- Filtreler: Önerilen, Video, GIF/Animasyon, Parçacık, Gradient.
- Kartta sessiz kısa loop önizlemesi ve canlı etiketi.
- Detayda çözünürlük, FPS, dosya boyutu, loop bilgisi.
- “Canlı duvar kâğıdı olarak ayarla” Android canlı duvar kâğıdı önizleme/onay ekranını açmalı.
- Gerçek uygulama için `WallpaperService` ve `Engine` kullan. Sadece uygulama içinde video oynatmak canlı duvar kâğıdı özelliği sayılmaz.
- Surface oluşturma/yıkılma, görünürlük, servis kapanışı ve kaynak serbest bırakma yaşam döngüsünü yönet.
- Ekran görünmezken oynatmayı durdur/askıya al. Varsayılan sessiz, pil dostu olsun.

### F. 3D / Depth
- Katmanlı görsel önizleme: ön plan, orta plan, arka plan.
- Hafif parallax ve hareket sensörü desteği.
- Kullanıcı yoğunluğu/hassasiyeti ayarlayabilsin.
- Gerçek derinlik haritası veya katmanlı içerik yoksa bunu “hafif parallax” diye adlandır; gerçek 3D olduğu izlenimi verme.
- Sensör bulunmayan cihazda statik fallback sun.

### G. Favoriler ve Koleksiyonlar
- Favoriler Room'da kalıcı saklanmalı.
- Kullanıcı koleksiyon ekleyebilmeli, yeniden adlandırabilmeli, silebilmeli.
- Koleksiyona wallpaper ekle/çıkar.
- Boş durum ve silme onayı.

### H. Otomatik Değiştirme
- Aç/kapat.
- Kaynak: Daily Art, Favoriler, seçili koleksiyon, indirilenler.
- Sıklık: günlük ve desteklenen aralıklar.
- Hedef: ana ekran/kilit ekranı/ikisi.
- Yalnızca Wi-Fi'de indir.
- Pil tasarrufunda canlı duvar kâğıdını durdur/azalt.
- WorkManager periyodik işlerinin kesin saat garantisi vermediğini UI'da açıkça belirt. Kullanıcıya yanlış kesinlik vaat etme.

### I. Profil / Ayarlar
- Görünüm/tema, dil, indirme kalitesi, önbellek, depolama.
- Otomatik değiştirme ve pil tasarrufu seçenekleri.
- Gizlilik, kaynak/lisans ve hakkında.

## VERİ VE İÇERİK MODELİ

En az şu alanları temsil eden model oluştur:
- Wallpaper: id, title, type, local/remote URI, thumbnail, width, height, fileSize, mimeType, category.
- Art metadata: artist, year, movement, description, sourceUrl, license, attribution, publicDomainVerified.
- Favorite ve Collection ilişkileri.
- AutoChangeSettings: enabled, source, interval, preferredHour, target, wifiOnly, pauseOnBatterySaver.
- LiveSettings: wallpaperId, loop, mute, quality, motionIntensity, pauseOnBatterySaver.

İndirilmiş içerik çevrimdışı görüntülenebilmeli. Büyük bitmap'leri gereksiz yere belleğe alma. Photo Picker ile kullanıcının seçtiği görselleri içeri aktar.

## PLATFORM VE GÜVENLİK KURALLARI

- Statik arka plan için WallpaperManager kullan ve `FLAG_SYSTEM` / `FLAG_LOCK` hedeflerini uygun API seviyesinde kontrol et.
- Canlı arka plan için WallpaperService bildirimi ve gerekli metadata/permission tanımları doğru yapılmalı.
- Canlı kurulumda Android sistem önizleme ve kullanıcı onayını atlama.
- Gerekli olmayan izinleri isteme.
- Kullanıcı medyasını topluca tarama; sistem Photo Picker kullan.
- Sanat eserlerinde kaynak, lisans ve atıf kaydı tut. Lisansı bilinmeyen görselleri kamu malı sayma.
- Ağ hatası, bozuk dosya, düşük bellek, desteklenmeyen codec ve uygulama kapatılması durumlarını yönet.

## GELİŞTİRME STRATEJİSİ

1. Önce projeyi analiz et ve kısa bir plan çıkar.
2. Tasarım tokenlarını ve navigasyon kabuğunu uygula.
3. Home, Explore, detail, favorites ve collections ekranlarını tamamla.
4. Room ve DataStore kalıcılığını ekle.
5. WallpaperManager ile statik uygulama akışını gerçek cihazda doğrula.
6. Daily Art ekranı ve metadata akışını ekle.
7. Video WallpaperService MVP'sini ve sistem preview akışını gerçekleştir.
8. WorkManager otomatik değiştirmeyi ekle.
9. 3D/parallax ve pil optimizasyonunu uygula.
10. Build, lint ve testleri çalıştır; hataları düzelt.

Her adımda uygulamayı derlenebilir durumda tut. Tek seferde büyük, doğrulanmamış bir kod yığını üretme.

## TEST VE TAMAMLANMA KRİTERLERİ

- Gradle build başarılı.
- Uygulama başlıyor ve ana navigasyon çalışıyor.
- Favoriler ve koleksiyonlar uygulama yeniden başlatıldığında korunuyor.
- Statik görsel ana ekran/kilit ekranı/ikisine gerçekten uygulanabiliyor.
- Canlı video duvar kâğıdı Android sistem önizlemesine geçiyor ve kullanıcı onayıyla kurulabiliyor.
- Ekran görünmezken canlı oynatıcı kaynaklarını serbest bırakıyor.
- Otomatik değiştirme ayarları kalıcı ve WorkManager işi kayıtlı.
- İndirme/önbellek/büyük görsel yönetimi bellek taşmasına neden olmuyor.
- Hata, boş, çevrimdışı ve izin reddi durumları tasarlandı.
- Lisans bilgisi olmayan örnek sanat eseri gerçek/public-domain eser olarak sunulmuyor.

## RAPORLAMA

İş sonunda şunları raporla:
- Oluşturulan/değiştirilen ekranlar ve dosyalar.
- Gerçek çalışan özellikler ile henüz prototip olan özelliklerin ayrımı.
- Kullanılan Android API/izinleri.
- Build ve test komutları ile gerçek sonuçları.
- Bilinen kısıtlar ve sıradaki geliştirme adımları.

**Önemli:** Build veya cihaz testi yapılamadıysa bunu açıkça söyle; başarılıymış gibi raporlama. Sadece görsel mockup veya statik ekran yaptıysan canlı duvar kâğıdı sistemi tamamlandı deme.
