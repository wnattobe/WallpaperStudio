# 00 — Paketi Okuma Kılavuzu

Bu klasör, **Document/AI incelemesi için hazırlanmış kopya bir pakettir**.
Kaynak kodda değişiklik yapılmamıştır; `review/` altındaki her dosya yeni üretilmiş bir belgedir.
Harici inceleyici AI yalnızca bu klasörü görür; proje klasörünü, git geçmişini, cihazı veya
çalışma ortamını göremez.

## Paket içeriği ve okuma sırası

| Sıra | Dosya | Rolü |
|---:|---|---|
| 1 | `00_OKUBENI.md` | Bu dosya. Paketin sınırlarını ve okuma düzenini anlatır. |
| 2 | `01_GENEL_BAKIS.md` | Uygulamanın amacı, kullanıcı kitlesi, özellikleri, çalıştırma adımları ve ortam yapılandırması. |
| 3 | `02_MIMARI.md` | Teknoloji yığını, klasör yapısı, modül bağımlılıkları, mimari ve veri akış şemaları (mermaid). |
| 4 | `03_VERI_MODELI.md` | Room tabloları, DataStore anahtarları, dosya tabanlı durumlar, migrasyonlar ve ilişkiler. |
| 5 | `04_AKISLAR.md` | Kimlik doğrulama/yetkilendirme yaklaşımı, ana kullanıcı akışları, API uçları ve hata yönetimi. |
| 6 | `05_KOD_KESITLERI.md` | Kaynak dosyalardan birebir alınmış, satır aralıklı kod kesitleri. |
| 7 | `06_BILINEN_SORUNLAR.md` | Bilinen buglar, teknik borç, belirsizlikler ve riskli kod parçaları (dosya + satır referanslı). |
| 8 | `07_INCELEME_SORULARI.md` | Harici inceleyicinin cevaplaması istenen somut sorular. |
| 9 | `MANIFEST.md` | Dosya seçim gerekçeleri, kesit satır aralıkları ve toplam istatistikler. |

## Önemli notlar

- Belgeler Türkçe; kod, dosya adları ve kod blokları orijinal dilindedir (Kotlin/XML/TOML).
- Kod kesitleri `05_KOD_KESITLERI.md` içinde **hiçbir düzenleme yapılmadan** verilmiştir.
- `06_BILINEN_SORUNLAR.md` paket hazırlayanın şüphelerini içerir; bunlar doğrulanmış hatalar ile
  "belirsiz: ..." olarak işaretlenmiş gözlemler ayrımını korur.
- Gizlilik: API anahtarları, tokenlar, şifreler, gerçek kullanıcı/kayıt verileri ve üretim sunucu
  bilgileri pakete alınmamıştır. `local.properties` içindeki SDK yolu tümüyle hariç tutulmuştur.
  Bir gizli değer bulunsaydı `***REDACTED***` yazılacaktı; tarama sonucu bu paket için
  "gizli değer yok" şeklindedir (bkz. `MANIFEST.md`).
- Uygulama bir Android duvar kâğıdı aracıdır; kullanıcı girişi (login) yoktur. "Kimlik doğrulama"
  başlığı altında API sağlayıcı anahtarlarının saklanması ve yetkilendirme izinleri incelenmelidir.
