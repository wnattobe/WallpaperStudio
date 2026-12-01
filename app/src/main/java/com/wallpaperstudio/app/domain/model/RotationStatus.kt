package com.wallpaperstudio.app.domain.model

/** The exact stage reached by the most recent automatic rotation attempt. */
enum class RotationStage(val label: String) {
    IDLE("Beklemede"),
    CONFIG("Ayarlar okunuyor"),
    CONSTRAINTS("Kısıtlar kontrol ediliyor"),
    SOURCES("Kaynaklar doğrulanıyor"),
    METADATA("Eser bilgileri alınıyor"),
    URL("Görsel adresi çözümleniyor"),
    DOWNLOAD("Görsel indiriliyor"),
    VALIDATE("Görsel doğrulanıyor"),
    APPLY("Duvar kâğıdı uygulanıyor"),
    HISTORY("Geçmiş kaydediliyor"),
    SUCCESS("Başarılı"),
    SKIPPED("Atlandı"),
    FAILED("Başarısız")
}

/**
 * A non-secret, human-readable record of the last rotation attempt. It is used
 * by the diagnostics screen and by logcat; it never contains a credential.
 */
data class RotationStatus(
    val stage: RotationStage = RotationStage.IDLE,
    val ok: Boolean = false,
    val at: Long = 0L,
    val message: String = "Henüz otomatik değişim çalışmadı.",
    val providerId: String = "",
    val itemId: String = "",
    val target: String = ""
)
