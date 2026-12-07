package io.github.alikose35.cekiciasistan.core

import io.github.alikose35.cekiciasistan.H
import io.github.alikose35.cekiciasistan.N
import io.github.alikose35.cekiciasistan.NOW
import io.github.alikose35.cekiciasistan.e
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallRulesTest {
    // decidePopup
    @Test fun missedUnknown() = assertEquals(PendingCall(N, CallKind.MISSED, NOW), decidePopup(e(), false, AppState(), NOW))
    @Test fun incomingIsAnswered() = assertEquals(CallKind.ANSWERED, decidePopup(e(type = LogType.INCOMING), false, AppState(), NOW)?.kind)
    @Test fun rejected() = assertEquals(CallKind.REJECTED, decidePopup(e(type = LogType.REJECTED), false, AppState(), NOW)?.kind)

    @Test fun outgoingBlockedOtherSkipped() =
        listOf(LogType.OUTGOING, LogType.BLOCKED, LogType.OTHER).forEach { assertNull(decidePopup(e(type = it), false, AppState(), NOW)) }

    @Test fun hiddenNumberSkipped() = assertNull(decidePopup(e(allowed = false), false, AppState(), NOW))
    @Test fun contactSkipped() = assertNull(decidePopup(e(), true, AppState(), NOW))
    @Test fun contactUnknownTreatedAsContact() = assertNull(decidePopup(e(), null, AppState(), NOW))

    @Test fun testModeShowsContacts() {
        assertNotNull(decidePopup(e(), true, AppState(testMode = true), NOW))
        assertNotNull(decidePopup(e(), null, AppState(testMode = true), NOW))
    }

    @Test fun ignoredSkipped() = assertNull(decidePopup(e(), false, AppState(ignored = setOf(N)), NOW))
    @Test fun messagedRecentlySkipped() = assertNull(decidePopup(e(), false, AppState(lastMessagedAt = mapOf(N to NOW - 48 * H)), NOW))
    @Test fun messagedLongAgoShown() = assertNotNull(decidePopup(e(), false, AppState(lastMessagedAt = mapOf(N to NOW - 96 * H)), NOW))
    @Test fun disabledSkipped() = assertNull(decidePopup(e(), false, AppState(popupEnabled = false), NOW))
    @Test fun olderThan24hSkipped() = assertNull(decidePopup(e(time = NOW - 25 * H), false, AppState(), NOW))

    // selectNewEntries
    @Test fun firstRunSkipsHistory() = assertEquals(Pair(emptyList<CallLogEntry>(), 7L), selectNewEntries(-1, listOf(e(5), e(7))))
    @Test fun firstRunEmptyLog() = assertEquals(Pair(emptyList<CallLogEntry>(), 0L), selectNewEntries(-1, emptyList()))
    @Test fun newOnesAscending() = assertEquals(Pair(listOf(e(6), e(7)), 7L), selectNewEntries(5, listOf(e(7), e(5), e(6))))
    @Test fun nothingNew() = assertEquals(Pair(emptyList<CallLogEntry>(), 7L), selectNewEntries(7, listOf(e(7))))

    // canShowPopupNow
    @Test fun showOnlyWhenIdleUnlockedOn() {
        assertTrue(canShowPopupNow(callIdle = true, keyguardLocked = false, screenOn = true, hasPending = true))
        assertFalse(canShowPopupNow(false, false, true, true))
        assertFalse(canShowPopupNow(true, true, true, true))
        assertFalse(canShowPopupNow(true, false, false, true))
        assertFalse(canShowPopupNow(true, false, true, false))
    }

    // mapCallLogType
    @Test fun typeMapping() = assertEquals(
        listOf(LogType.INCOMING, LogType.OUTGOING, LogType.MISSED, LogType.OTHER, LogType.REJECTED, LogType.BLOCKED, LogType.OTHER, LogType.OTHER),
        listOf(1, 2, 3, 4, 5, 6, 7, 99).map(::mapCallLogType),
    )
}
