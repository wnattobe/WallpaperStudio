# 07 — Harici İnceleyici İçin Sorular

Aşağıdaki sorular `05_KOD_KESITLERI.md` ve diğer belgelere dayanır. Lütfen tek tek, net
cevaplayın. Bir bilgi kesitlerde görünmüyorsa "bu kesitte görünmüyor" deyip varsayım üretmeyin.

## Mimari

1. `WallpaperStudioApp.kt:30-54` servis locator ve `appScope` kullanıyor. Bu yaklaşım, tek
   Activity'li bir Compose uygulamasında test edilebilirlik ve yaşam döngüsü açısından kabul
   edilebilir mi, yoksa hangi somut senaryoda kırılır?
2. `AutoChangeScheduler.kt:38-42` yapılandırma imzası hedef (ana/kilit) alanlarını içermiyor.
   Kullanıcı "yalnızca kilit"den "ikisi"ne geçtiğinde mevcut periyodik iş yeniden kurulmadan
   doğru davranış garanti ediliyor mu? WorkManager `UPDATE` politikası ile etkileşimi nasıl?
3. `RotationMigration.kt:74-88` yeni alanlara kullanıcı dokunduysa eski değerler taşınmıyor.
   Bir kullanıcının eski "Müze fotoğrafları" seçimi varken yeni ekranda hiç kaynak seçmediği
   durumda hangi davranış ortaya çıkar? Bu kasıtlı mı, yoksa kaynak havuzu boş kalabilir mi?

## Güvenlik

4. `EncryptedApiKeyStorage.kt:20-32,101-145` Keystore + AES-GCM kullanıyor. Backup/restored
   cihazda Keystore anahtarı kaybolursa kod şifreli satırı sessizce siliyor. Bu "self-heal"
   kullanıcı için güvenli mi, yoksa sessiz veri kaybı mı sayılmalı? Daha iyi bir geri bildirim
   nasıl olurdu?
5. Debug build'de `QaTestReceiver` dışa açık (`AndroidManifest.xml:47-49`,
   `app/build.gradle.kts:30-33`) ve `QA_PROVIDER_SAVE_FILE` bir dosya yolundan anahtar okuyup
   kaydedebiliyor. Debug APK'nın physical device'da kullanıldığı senaryoda bu kabul edilebilir
   bir risk mi? Önerilen sertleştirme nedir?
6. `MainActivity.kt:79-82,112` `qa_route` extra'sını her build'de kabul ediyor. Bu,
   `exported=true` Activity için makul bir saldırı yüzeyi mi? Nasıl kısıtlanmalı?

## Performans

7. `MuseumHttp.kt:42-88` paylaşılan OkHttp, 12 istek/3 host, 429/5xx retry, iptal var;
   `ArtworkMediaStore.kt:94-96` ise tam indirmede kendi `HttpURLConnection`'ını açıyor. Bu
   ikilik hangsı somut hataları doğurur ve tek istemciye birleştirmek için hangi adımlar gerekir?
8. `MuseumHttp.kt:170-177` cache 300 girdi sınırı ama bayt sınırı yok. Coil cache'i bayt
   bazında sınırlı (`WallpaperStudioApp.kt:65-108`). Ham JSON cache'i için benzer bir bayt
   bütçesi gerekli mi? Ölçmeden karar verilebilir mi?
9. `DailyViewModel.kt:117-137` test rotasyonu IO'ya alındı. Aynı hatayı üretebilecek başka
   ViewModel/screen çağrıları kesitlerde görünmüyor mu? Görünmüyorsa hangi dosyaların incelenmesi
   gerekir?

## Kod kalitesi / iş mantığı

10. `MetMuseumSource.kt:61,84` arama URL'si `BASE + "/v1.1/search"` üretiyor ve BASE zaten
    `/v1` ile bitiyor. Bu gerçek bir hata mı? featured() setinin çalışması sorunu maskeliyor mu?
11. `MuseumRotation.kt:9-11` yorum "yalnızca gerçek müzeler" diyor ama set
    `WALLHAVEN/WIKIMEDIA/OPENVERSE` içeriyor. Kullanıcı "müze" seçtiğinde hangi davranış
    beklenmeli? İki kod yolu (`DailyWallpaperRepository` ve `MuseumRotation`) birbirinden
    ayrışıyor mu?
12. `StaticWallpaperApplier.kt:71-86` "BOTH" için iki ayrı `setBitmap` çağrısı yapıyor ve kilit
    ID'si ≤ 0 ise başarısız sayıyor. Bu OEM bağımlı kontrol nasıl iyileştirilebilir? Yanlış
    negatifleri azaltacak, ama yine de "başarısız uygulamayı başarı yazmayacak" bir strateji önerin.

## Test stratejisi

13. `QaTestReceiver.kt:283-323` duvar kâğıdı ID'lerini okuyor ve gerçek pipeline'ı çağırıyor.
    Bu debug köprüsü yerine kalıcı bir instrumented test nasıl tasarlanmalı? Özellikle kilit
    ekranı güvenliği korunarak hangi iddialar doğrulanabilir?
14. Pakette 75 birim test olduğu belirtiliyor ancak kod kesitlerinde test dosyaları yok.
    Hangi davranışlar için ek testler istersiniz (en az üç somut örnek)?

Cevaplarınızda çelişki bulursanız (örneğin belge–kesit uyuşmazlığı) bunu ayrı bir "bulgu" olarak
işaretleyin.
