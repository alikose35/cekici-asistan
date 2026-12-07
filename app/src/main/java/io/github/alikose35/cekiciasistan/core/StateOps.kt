package io.github.alikose35.cekiciasistan.core

/** Aynı numaranın eski kaydını çıkarır, yenisini ekler; liste en yeni üstte. */
fun AppState.addPending(call: PendingCall): AppState =
    copy(pending = (pending.filterNot { it.number == call.number } + call).sortedByDescending { it.timeMs })

fun AppState.removePending(number: String): AppState = copy(pending = pending.filterNot { it.number == number })

fun AppState.clearPending(): AppState = copy(pending = emptyList())

fun AppState.expirePending(nowMs: Long): AppState =
    copy(pending = pending.filter { nowMs - it.timeMs <= PENDING_TTL_MS })

/** Mesaj tuşuna basıldı: tekrar sormama süresini başlatır, bekleyenden çıkarır, eski kayıtları temizler. */
fun AppState.markMessaged(number: String, nowMs: Long): AppState = copy(
    pending = pending.filterNot { it.number == number },
    lastMessagedAt = lastMessagedAt.filterValues { nowMs - it < REPEAT_SUPPRESS_MS } + (number to nowMs),
)

fun AppState.ignoreNumber(number: String): AppState =
    copy(ignored = ignored + number, pending = pending.filterNot { it.number == number })

fun AppState.unignore(number: String): AppState = copy(ignored = ignored - number)

fun AppState.upsertTemplate(t: MessageTemplate): AppState =
    if (templates.any { it.id == t.id }) copy(templates = templates.map { if (it.id == t.id) t else it })
    else copy(templates = templates + t)

/** Popup'ta en az bir mesaj tuşu kalsın diye son şablon silinmez. */
fun AppState.removeTemplate(id: String): AppState =
    if (templates.size <= 1) this else copy(templates = templates.filterNot { it.id == id })

fun AppState.moveTemplate(id: String, delta: Int): AppState {
    val from = templates.indexOfFirst { it.id == id }
    if (from < 0) return this
    val to = (from + delta).coerceIn(0, templates.lastIndex)
    if (to == from) return this
    val list = templates.toMutableList()
    list.add(to, list.removeAt(from))
    return copy(templates = list)
}
