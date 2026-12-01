# Product Brief — Wallpaper Studio

## 1. Ürün fikri

Wallpaper Studio, telefonun görünümünü kişiselleştirmek isteyen kullanıcılar için bir duvar kâğıdı merkezi ve canlı arka plan stüdyosudur. Uygulamanın farkı yalnızca çok sayıda görsel sunması değil; dört ayrı deneyimi tek yerde birleştirmesidir:

1. **Classic:** Yüksek çözünürlüklü statik duvar kâğıtları.
2. **Daily Art:** Her gün otomatik değişebilen, sanatçı ve eser bilgisiyle sunulan sanat galerisi.
3. **Live:** Video, animasyon ve parçacık efektli hareketli duvar kâğıtları.
4. **3D / Depth:** Katmanlar ve hareket sensörüyle hafif parallax/derinlik hissi.

## 2. Hedef deneyim

Kullanıcı uygulamayı açtığında seçilecek mod açıkça görülmeli. Görsel keşif zahmetsiz olmalı; bir içeriğin ayrıntısına girip tam ekran önizleme yapabilmeli, kırpma/konum ayarı yapabilmeli ve ana ekran, kilit ekranı veya ikisine uygulayabilmeli.

Daily Art modu dijital müze hissi vermeli: eser, sanatçı, yaklaşık tarih, kısa açıklama, koleksiyon/akım ve kaynak/lisans bilgisi gösterilmeli. Kullanıcı günlük eseri manuel seçebilir veya otomatik değiştirmeyi açabilir.

Live modu videoyu sadece uygulama içinde oynatmakla kalmamalı; kullanıcı Android sisteminin canlı duvar kâğıdı önizleme ve onay akışına geçerek seçtiği içeriği gerçekten duvar kâğıdı olarak uygulayabilmeli.

## 3. Modlar

### Classic Mode
- Kategoriler: AMOLED, Abstract, Nature, Minimal, Space, Architecture, Anime, Cars, Landscapes.
- Arama, sıralama, filtre, çözünürlük bilgisi.
- Tam ekran önizleme, favori, indir, koleksiyona ekle.
- Kullanıcı fotoğrafını Photo Picker ile içeri aktarma.

### Daily Art Mode
- Günün eseri için büyük editoryal kart.
- Eser adı, sanatçı, tarih/yıl (biliniyorsa), kısa hikâye, dönem/akım.
- “Bugünün eseri”, sanatçıya göre keşif ve koleksiyonlar.
- Günlük otomatik değiştirme ve tercih edilen saat aralığı.
- Eserin kaynak, telif/lisans ve atıf alanlarını veri modelinde tutma.
- Telif durumu doğrulanmamış eserleri “kullanılabilir” varsayma.

### Live Wallpaper Mode
- Video tabanlı loop.
- GIF desteği (performans sınırlarıyla; gerekiyorsa video ön işleme).
- Uygulama içinde hazırlanmış parçacık, ışık, gradient ve dalga efektleri.
- Önizleme, sessiz oynatma, döngü, kare oranı ve dosya boyutu bilgisi.
- Android WallpaperService üzerinden gerçek canlı duvar kâğıdı kurulumu.
- Sesli video duvar kâğıdı varsayılan olarak desteklenmesin; sessiz ve pil dostu olsun.

### 3D / Depth Mode
- Birden fazla katmana ayrılmış görseller için parallax.
- Accelerometer/gyroscope verisiyle sınırlı ve yumuşak hareket.
- Kullanıcı hareket hassasiyeti ayarı.
- Derinlik katmanı bulunmayan tek görseli gerçek 3D gibi göstermeye çalışma; yalnızca hafif parallax/zoom efekti olarak etiketle.

## 4. Temel çapraz özellikler

- Favoriler ve kullanıcı koleksiyonları.
- Otomatik değiştirme: tek görsel, favoriler, seçili koleksiyon veya Daily Art kaynağı.
- Hedef seçimi: ana ekran, kilit ekranı, ikisi.
- Ekrana göre kırpma, yakınlaştırma ve odak noktası.
- Wi-Fi üzerinden indirme tercihi.
- İndirme kalitesi: veri tasarrufu / yüksek kalite / orijinal.
- Pil tasarrufu: düşük pil veya Battery Saver durumunda canlı efektleri azaltma/durdurma.
- Son görüntülenenler ve son uygulananlar.
- Boş, hata, yükleniyor ve çevrimdışı durumları.

## 5. MVP ve sonraki sürümler

### MVP
- Ana sayfa, keşfet, kategori, detay/önizleme, favoriler, koleksiyonlar, ayarlar.
- Statik duvar kâğıdı uygulama akışı.
- Daily Art için yerel örnek veri + lisans/atıf alanları.
- En az bir video tabanlı canlı duvar kâğıdı ve sistem kurulum akışı.
- Günlük otomatik değiştirme (Android arka plan kısıtları açıklanarak).

### Sonraki sürüm
- Daha kapsamlı canlı efekt editörü.
- Katmanlı 3D/parallax içerik.
- Widget, cihazlar arası senkronizasyon ve opsiyonel hesap sistemi.
- Uzak içerik kataloğu ve yönetilebilir içerik sağlayıcıları.

## 6. Ürün ilkeleri

- Kullanıcı izni olmadan duvar kâğıdını değiştirme.
- İndirme veya duvar kâğıdı uygulama öncesi içerik ve hedefi net göster.
- İçerik telif/lisans bilgisini kaybetme.
- Ağ yokken açılabilen favoriler/indirilmiş içerikler sun.
- Hareketli arka planlarda pil ve ısıyı önceliklendir.
- Sahte buton, sahte indirme veya çalışmayan prototip etkileşimi bırakma.
