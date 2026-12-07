package io.github.alikose35.cekiciasistan.core

/** Arama kaydındaki numaraları WhatsApp'ın beklediği uluslararası biçime (sadece rakam) çevirir. */
object PhoneNumbers {
    private const val MIN_DIGITS = 10

    /** Gizli/bozuk/kısa numaralarda null döner. Türkiye numaraları `90` ile başlar. */
    fun normalize(raw: String?): String? {
        if (raw == null) return null
        val hasPlus = raw.trim().startsWith("+")
        val digits = raw.filter { it in '0'..'9' }
        val n = when {
            hasPlus -> digits
            digits.startsWith("00") -> digits.drop(2)
            digits.length == 11 && digits.startsWith("0") -> "90" + digits.drop(1)
            digits.length == 10 -> "90$digits"
            else -> digits
        }
        return if (n.length < MIN_DIGITS) null else n
    }

    /**
     * Türkiye cep numarası mı (`905…`, 12 hane)? Popup sadece bunlarda çıkar: sabit hatlar, 0850/0800/0900 kurumsal
     * numaralar ve yabancı numaralar Ali'nin kararıyla (2026-12-08) hiç tepki almaz.
     */
    fun isTurkishMobile(normalized: String): Boolean = normalized.length == 12 && normalized.startsWith("905")

    /** Ekranda gösterim: `0532 123 45 67` veya yabancı numaralar için `+49…`. */
    fun display(normalized: String): String =
        if (normalized.length == 12 && normalized.startsWith("90")) {
            val d = normalized.drop(2)
            "0${d.substring(0, 3)} ${d.substring(3, 6)} ${d.substring(6, 8)} ${d.substring(8, 10)}"
        } else {
            "+$normalized"
        }
}
