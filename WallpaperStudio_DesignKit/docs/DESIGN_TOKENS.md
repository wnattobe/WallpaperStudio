# Design Tokens

## Renkler

| Token | Hex | Kullanım |
|---|---|---|
| `background` | `#0B0F1A` | Ana arka plan; tam siyah yerine lacivert |
| `surface` | `#151A2B` | Kart ve panel yüzeyleri |
| `surfaceVariant` | `#202842` | İkincil kart / tonal yüzey |
| `primary` | `#7C5CFF` | Ana vurgu, seçili sekme, CTA |
| `secondary` | `#00D4FF` | İkincil vurgu, canlı/teknik durum |
| `tertiary` | `#FFB86B` | Daily Art için ölçülü sıcak vurgu |
| `onBackground` | `#F3F4FA` | Ana metin |
| `onSurfaceVariant` | `#AAB4CC` | İkincil metin |
| `outline` | `#343D58` | Kart sınırı ve ayraç |
| `error` | `#FF6B78` | Hata durumu |

## Tipografi

- Android sistem fontu/Roboto veya Material 3 varsayılanı.
- Başlıklar kısa, belirgin ve orta/kalın ağırlıkta.
- Sanat eseri adında tasarım uygunsa serif karakter kullanılabilir; metin okunabilirliği korunmalı.
- Uzun açıklamalar 14–16sp; yardımcı etiketler 12–13sp; ana başlıklar 22–30sp.

## Şekil ve boşluk

- Büyük feature kartları: 24dp köşe.
- Standart kartlar: 18–20dp köşe.
- Chip: tam yuvarlatılmış.
- Temel spacing ölçeği: 4, 8, 12, 16, 20, 24, 32dp.
- Dokunma hedefi en az 48dp.

## Bileşen davranışları

- Kartlara gereksiz parlama/ışık efekti ekleme; vurgu yalnızca seçili veya öne çıkan öğelerde.
- Görsel önizlemelerinde `ContentScale.Crop` kullanmadan önce doğru odak ve kırpma davranışını değerlendir.
- İkonlar tutarlı çizgi kalınlığına sahip olmalı.
- Alt navigasyon etiketleri her durumda görünür veya erişilebilir olmalı.
