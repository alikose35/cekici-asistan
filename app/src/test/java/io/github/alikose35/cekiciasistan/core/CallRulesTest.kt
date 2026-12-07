package io.github.alikose35.cekiciasistan.core

import io.github.alikose35.cekiciasistan.B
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
    @Test fun answeredUnknown() = assertEquals(PendingCall(N, CallKind.ANSWERED, NOW), decidePopup(e(), false, AppState(), NOW))

    // Ali'nin kararı (2026-12-08): herkes çekici için aramaz; sadece konuşulan aramalar sorulur.
    @Test fun missedSkipped() = assertNull(decidePopup(e(type = LogType.MISSED), false, AppState(), NOW))
    @Test fun rejectedSkipped() = assertNull(decidePopup(e(type = LogType.REJECTED), false, AppState(), NOW))

    @Test fun outgoingBlockedOtherSkipped() =
        listOf(LogType.OUTGOING, LogType.BLOCKED, LogType.OTHER).forEach { assertNull(decidePopup(e(type = it), false, AppState(), NOW)) }

    @Test fun corporateLandlineAndForeignSkipped() =
        listOf("0212 555 12 34", "0850 222 12 34", "0800 123 45 67", "+49 151 2345 6789", "+1 202 555 0100").forEach {
            assertNull(it, decidePopup(e(number = it), false, AppState(), NOW))
        }

    @Test fun corporateSkippedEvenInTestMode() = assertNull(decidePopup(e(number = "08502221234"), true, AppState(testMode = true), NOW))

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
    @Test fun cursorResetsWhenLogIdsGoBack() =
        assertEquals(Pair(emptyList<CallLogEntry>(), 4L), selectNewEntries(500, listOf(e(3), e(4))))
    @Test fun emptyLogKeepsCursor() = assertEquals(Pair(emptyList<CallLogEntry>(), 7L), selectNewEntries(7, emptyList()))

    // canShowPopupNow
    @Test fun showOnlyWhenIdleUnlockedOn() {
        assertTrue(canShowPopupNow(callIdle = true, keyguardLocked = false, screenOn = true, hasPending = true, overlayAllowed = true, popupEnabled = true))
        assertFalse(canShowPopupNow(false, false, true, true, true, true))
        assertFalse(canShowPopupNow(true, true, true, true, true, true))
        assertFalse(canShowPopupNow(true, false, false, true, true, true))
        assertFalse(canShowPopupNow(true, false, true, false, true, true))
    }
    @Test fun noPopupWithoutOverlayPermission() = assertFalse(canShowPopupNow(true, false, true, true, overlayAllowed = false, popupEnabled = true))
    @Test fun noPopupWhenSwitchedOff() = assertFalse(canShowPopupNow(true, false, true, true, overlayAllowed = true, popupEnabled = false))

    // callActive (AudioManager modları: 0 normal, 2 GSM araması, 3 internet araması)
    @Test fun withoutPhoneStatePermissionAssumeCall() = assertTrue(callActive(phoneStateGranted = false, telecomInCall = false, audioMode = 0))
    @Test fun telecomCallIsActive() = assertTrue(callActive(phoneStateGranted = true, telecomInCall = true, audioMode = 0))
    @Test fun gsmAudioModeIsActive() = assertTrue(callActive(phoneStateGranted = true, telecomInCall = false, audioMode = 2))
    @Test fun whatsAppCallIsActive() = assertTrue(callActive(phoneStateGranted = true, telecomInCall = false, audioMode = 3))
    @Test fun idleWhenNoCall() = assertFalse(callActive(phoneStateGranted = true, telecomInCall = false, audioMode = 0))

    // notificationRing
    @Test fun ringsForNewNumber() = assertEquals(true to setOf(N), notificationRing(setOf(N), emptySet(), alert = true))
    @Test fun silentWhenAlreadyAnnounced() = assertEquals(false to setOf(N), notificationRing(setOf(N), setOf(N), alert = true))
    @Test fun silentUpdateLeavesNumberUnannounced() = assertEquals(false to emptySet<String>(), notificationRing(setOf(N), emptySet(), alert = false))
    @Test fun forgetsRemovedNumbers() = assertEquals(false to setOf(B), notificationRing(setOf(B), setOf(N, B), alert = true))

    // mapCallLogType
    @Test fun typeMapping() = assertEquals(
        listOf(LogType.INCOMING, LogType.OUTGOING, LogType.MISSED, LogType.OTHER, LogType.REJECTED, LogType.BLOCKED, LogType.OTHER, LogType.OTHER),
        listOf(1, 2, 3, 4, 5, 6, 7, 99).map(::mapCallLogType),
    )
}
