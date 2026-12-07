package io.github.alikose35.cekiciasistan.core

import io.github.alikose35.cekiciasistan.A
import io.github.alikose35.cekiciasistan.B
import io.github.alikose35.cekiciasistan.C
import io.github.alikose35.cekiciasistan.H
import io.github.alikose35.cekiciasistan.NOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateOpsTest {
    @Test fun addPendingDedupesKeepsNewest() = assertEquals(
        listOf(PendingCall(A, CallKind.REJECTED, NOW)),
        AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW - H))).addPending(PendingCall(A, CallKind.REJECTED, NOW)).pending,
    )

    @Test fun addPendingNewestFirst() = assertEquals(
        listOf(B, A),
        AppState().addPending(PendingCall(A, CallKind.MISSED, NOW - H)).addPending(PendingCall(B, CallKind.MISSED, NOW)).pending.map { it.number },
    )

    @Test fun expire() = assertEquals(
        listOf(B),
        AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW - 25 * H), PendingCall(B, CallKind.MISSED, NOW - H)))
            .expirePending(NOW).pending.map { it.number },
    )

    @Test fun clearPending() = assertTrue(
        AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW), PendingCall(B, CallKind.MISSED, NOW))).clearPending().pending.isEmpty(),
    )

    @Test fun removePending() = assertEquals(
        listOf(B),
        AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW), PendingCall(B, CallKind.MISSED, NOW))).removePending(A).pending.map { it.number },
    )

    @Test fun markMessaged() {
        val s = AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW)), lastMessagedAt = mapOf(C to NOW - 96 * H)).markMessaged(A, NOW)
        assertTrue(s.pending.isEmpty())
        assertEquals(mapOf(A to NOW), s.lastMessagedAt)
    }

    @Test fun ignore() {
        val s = AppState(pending = listOf(PendingCall(A, CallKind.MISSED, NOW))).ignoreNumber(A)
        assertEquals(setOf(A), s.ignored)
        assertTrue(s.pending.isEmpty())
        assertTrue(s.unignore(A).ignored.isEmpty())
    }

    @Test fun cannotRemoveLastTemplate() {
        val one = AppState(templates = listOf(DEFAULT_TEMPLATES[0]))
        assertEquals(one, one.removeTemplate("konum"))
    }

    @Test fun removeTemplate() = assertEquals(listOf("bilgi"), AppState().removeTemplate("konum").templates.map { it.id })

    @Test fun moveTemplate() {
        assertEquals(listOf("bilgi", "konum"), AppState().moveTemplate("bilgi", -1).templates.map { it.id })
        assertEquals(listOf("konum", "bilgi"), AppState().moveTemplate("konum", -1).templates.map { it.id })
    }

    @Test fun upsertTemplate() {
        val t = MessageTemplate("konum", "X", "Y")
        assertEquals(t, AppState().upsertTemplate(t).templates[0])
        assertEquals(3, AppState().upsertTemplate(MessageTemplate("yeni", "Z", "W")).templates.size)
    }
}
