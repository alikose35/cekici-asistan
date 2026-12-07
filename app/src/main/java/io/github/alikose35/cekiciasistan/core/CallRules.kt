package io.github.alikose35.cekiciasistan.core

enum class LogType { INCOMING, MISSED, REJECTED, OUTGOING, BLOCKED, OTHER }

/** Arama kaydından okunan tek satır. [numberAllowed] false ise numara gizlidir. */
data class CallLogEntry(
    val id: Long,
    val rawNumber: String?,
    val type: LogType,
    val timeMs: Long,
    val numberAllowed: Boolean,
)

/** `CallLog.Calls.TYPE` değerlerini eşler (1 gelen, 2 giden, 3 cevapsız, 5 reddedilen, 6 engellenen). */
fun mapCallLogType(type: Int): LogType = when (type) {
    1 -> LogType.INCOMING
    2 -> LogType.OUTGOING
    3 -> LogType.MISSED
    5 -> LogType.REJECTED
    6 -> LogType.BLOCKED
    else -> LogType.OTHER
}

/**
 * Bu arama için popup gösterilecek mi? Gösterilecekse bekleyen listeye eklenecek kaydı döner.
 * [isContact] null ise rehber okunamamıştır; arkadaşlara popup çıkmaması için kişi sayılır.
 */
fun decidePopup(entry: CallLogEntry, isContact: Boolean?, state: AppState, nowMs: Long): PendingCall? {
    if (!state.popupEnabled) return null
    val kind = when (entry.type) {
        LogType.INCOMING -> CallKind.ANSWERED
        LogType.MISSED -> CallKind.MISSED
        LogType.REJECTED -> CallKind.REJECTED
        else -> return null
    }
    if (!entry.numberAllowed) return null
    val number = PhoneNumbers.normalize(entry.rawNumber) ?: return null
    if (nowMs - entry.timeMs > PENDING_TTL_MS) return null
    if (isContact != false && !state.testMode) return null
    if (number in state.ignored) return null
    val lastMessaged = state.lastMessagedAt[number]
    if (lastMessaged != null && nowMs - lastMessaged < REPEAT_SUPPRESS_MS) return null
    return PendingCall(number, kind, entry.timeMs)
}

/**
 * [lastHandledId]'den sonraki kayıtları id sırasıyla ve yeni imleci döner.
 * İlk çalıştırmada (imleç < 0) geçmiş kayıtlar işlenmez, sadece imleç en son kayda taşınır.
 */
fun selectNewEntries(lastHandledId: Long, entries: List<CallLogEntry>): Pair<List<CallLogEntry>, Long> {
    val maxId = entries.maxOfOrNull { it.id }
    if (lastHandledId < 0) return Pair(emptyList(), maxId ?: 0L)
    val fresh = entries.filter { it.id > lastHandledId }.sortedBy { it.id }
    return Pair(fresh, maxOf(lastHandledId, maxId ?: lastHandledId))
}

/** Popup sadece arama yokken, ekran açık ve kilit açıkken gösterilir. */
fun canShowPopupNow(callIdle: Boolean, keyguardLocked: Boolean, screenOn: Boolean, hasPending: Boolean): Boolean =
    callIdle && !keyguardLocked && screenOn && hasPending
