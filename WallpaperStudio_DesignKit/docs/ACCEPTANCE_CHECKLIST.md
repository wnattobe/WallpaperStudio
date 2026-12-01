# Acceptance Checklist

## UI ve gezinme
- [ ] Alt navigasyondaki beş ana alan açılıyor ve seçili durum doğru.
- [ ] Ana sayfa dört modu anlaşılır biçimde ayırıyor.
- [ ] Liste/ızgara kaydırması akıcı; görseller tembel yükleniyor.
- [ ] Boş, yükleniyor, hata ve çevrimdışı durumları mevcut.
- [ ] Ekran okuyucu etiketleri ve en az 48dp dokunma alanları var.

## Classic
- [ ] Kategori ve arama filtreleri çalışıyor.
- [ ] Detay ekranında çözünürlük, boyut ve format gösteriliyor.
- [ ] İndirme ve favori işlemleri gerçek çalışıyor.
- [ ] Ana ekran/kilit ekranı/ikisi hedefi seçilebiliyor.
- [ ] Kırpma ve odak konumu doğru uygulanıyor.

## Daily Art
- [ ] Eser, sanatçı, yıl/tarih ve hikâye doğru alanlardan gösteriliyor.
- [ ] Kaynak, lisans ve atıf kaydı her eser için tutuluyor.
- [ ] Günün eseri değişim kuralı test ediliyor.
- [ ] Günlük otomatik değiştirme kullanıcı tarafından açılıp kapatılabiliyor.

## Live
- [ ] Video canlı duvar kâğıdı Android sistem önizlemesini açıyor.
- [ ] Kullanıcı sistem ekranından onay vererek uygulayabiliyor.
- [ ] Ekran görünmezken oynatma duruyor veya askıya alınıyor.
- [ ] Surface/engine lifecycle kaynak sızıntısı oluşturmuyor.
- [ ] Düşük bellek ve desteklenmeyen format hataları yönetiliyor.
- [ ] Pil tasarrufu seçeneği işlevsel.

## Otomatik değiştirme ve veri
- [ ] Ayarlar uygulama yeniden başlatıldığında korunuyor.
- [ ] Favoriler ve koleksiyonlar Room'da kalıcı.
- [ ] WorkManager işi yeniden başlatma/uygulama güncellemesi sonrası doğru yönetiliyor.
- [ ] Zamanlama için kesinlik garantisi verilmediği kullanıcıya açıklanıyor.

## Son doğrulama
- [ ] Gradle build başarılı.
- [ ] Lint ve temel testler çalıştırılmış.
- [ ] En az bir gerçek Android cihazda statik ve canlı uygulama akışları test edilmiş.
- [ ] Kullanılan tüm demo/örnek içeriklerin lisansları kontrol edilmiş.
