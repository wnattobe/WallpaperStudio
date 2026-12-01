# Wallpaper Studio — Android Design Kit

**Amaç:** Android telefonlar için statik duvar kâğıdı, günlük sanat galerisi, canlı/hareketli arka plan ve 3D derinlik efektlerini tek uygulamada birleştiren premium bir uygulama tasarlamak ve geliştirmek.

Bu paket; görsel tasarım referanslarını, ürün kapsamını, ekran tanımlarını ve Codex / ADCode için hazırlanmış ana geliştirme promptunu içerir.

## Paket içeriği

- `design_refs/` — Oluşturulmuş UI konsept görselleri ve çoklu ekran tasarım panoları.
- `prompts/ANDROID_IMPLEMENTATION_PROMPT_TR.md` — Android projesini oluşturmak/geliştirmek için ana prompt.
- `prompts/ART_AND_LIVE_WALLPAPER_PROMPTS.md` — Uygulama içindeki örnek görsel içerikleri üretmek için promptlar.
- `docs/PRODUCT_BRIEF.md` — Ürün vizyonu ve özellik kapsamı.
- `docs/SCREEN_SPEC.md` — Ekran ekran UI/UX gereksinimleri.
- `docs/TECHNICAL_NOTES.md` — Android mimarisi ve platform uygulama notları.
- `docs/ACCEPTANCE_CHECKLIST.md` — Tamamlanma ve test kontrol listesi.
- `docs/DESIGN_TOKENS.md` — Renk, tipografi, boşluk ve bileşen rehberi.

## Tasarım yönü

- Koyu lacivert / indigo yüzeyler; tam siyah olmayan, katmanlı arka plan.
- Ana vurgu mor; ikincil vurgu cyan; sanat modunda ölçülü sıcak altın tonu.
- Görsel içerik büyük ve ön planda; kartlar sade, köşeleri yumuşak.
- Material 3 tabanlı, Android'e doğal gelen gezinme ve etkileşimler.
- Ana navigasyon: Ana Sayfa, Keşfet, Canlı, Favoriler, Profil.

## Önemli not

`design_refs/` içindeki görseller konsept/referans görselleridir; doğrudan çalışan Android ekranları veya Figma kaynak dosyaları değildir. Bazı tasarım panolarında yapay zekâ tarafından oluşturulan küçük metinler hatalı olabilir. Gerçek uygulamada ekran metinleri bu paketteki ekran tanımlarına göre uygulanmalıdır. Tekil “Günlük Sanat” ve “Canlı” ekran görselleri ayrıca üretilemediği için bu ekranların yönü panolardaki örneklerden ve metinsel spesifikasyondan alınmalıdır.

## Önerilen geliştirme sırası

1. Mevcut Android proje yapısını incele; varsa mevcut mimariyi koru.
2. Tasarım sistemi ve alt navigasyonu kur.
3. Statik duvar kâğıdı keşif, detay, favori ve koleksiyon akışını tamamla.
4. Günlük sanat eseri ve sanatçı/eser bilgi ekranını ekle.
5. Android `WallpaperService` tabanlı canlı duvar kâğıdı MVP'sini oluştur.
6. Otomatik değiştirme, çift hedef (ana ekran/kilit ekranı), indirme ve pil tasarrufunu ekle.
7. 3D/parallax modunu desteklenen içeriklerle aşamalı olarak uygula.
8. Gerçek cihazda izin, arka plan, pil, yeniden başlatma ve sistem önizleme akışlarını test et.

Başlangıç için `prompts/ANDROID_IMPLEMENTATION_PROMPT_TR.md` dosyasını Codex veya ADCode'a ver.
