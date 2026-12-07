package io.github.alikose35.cekiciasistan.core

/** Duyurulmuş numaraların kalıcı kaydı: servis yeniden başlasa da aynı arama ikinci kez ses çıkarmasın. */
interface AnnouncedStore {
    fun load(): Set<String>
    fun save(numbers: Set<String>)
}

/** Bekleyen aramalardan hangilerinin artık sesle duyurulmuş sayılacağını tutar (kural: [notificationRing]). */
class Announcer(private val store: AnnouncedStore) {
    private var announced: Set<String> = store.load()

    /** Bildirim sesli mi çıksın? Sesli çıkarsa bekleyen numaraların hepsi duyurulmuş sayılır. */
    @Synchronized
    fun ring(pending: Set<String>, alert: Boolean): Boolean {
        val (ring, nowAnnounced) = notificationRing(pending, announced, alert)
        set(nowAnnounced)
        return ring
    }

    /** Popup ekranda göründü: bu numaralar için artık ses çıkmaz. */
    @Synchronized
    fun markSeen(numbers: Set<String>) = set(announced + numbers)

    private fun set(numbers: Set<String>) {
        if (numbers == announced) return
        announced = numbers
        store.save(numbers)
    }
}
