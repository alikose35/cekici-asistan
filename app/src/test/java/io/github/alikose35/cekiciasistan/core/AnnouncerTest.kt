package io.github.alikose35.cekiciasistan.core

import io.github.alikose35.cekiciasistan.B
import io.github.alikose35.cekiciasistan.N
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncerTest {
    private class MemoryStore : AnnouncedStore {
        var saved: Set<String> = emptySet()
        override fun load() = saved
        override fun save(numbers: Set<String>) {
            saved = numbers
        }
    }

    // Her yeni Announcer, servisin yeniden başlamasını (yeni süreç) temsil eder.
    @Test fun ringsOnceAcrossRestart() {
        val store = MemoryStore()
        assertTrue(Announcer(store).ring(setOf(N), alert = true))
        assertFalse(Announcer(store).ring(setOf(N), alert = true))
    }

    @Test fun seenOnScreenSurvivesRestart() {
        val store = MemoryStore()
        Announcer(store).markSeen(setOf(N))
        assertFalse(Announcer(store).ring(setOf(N), alert = true))
    }

    @Test fun newNumberAfterRestartStillRings() {
        val store = MemoryStore()
        Announcer(store).ring(setOf(N), alert = true)
        assertTrue(Announcer(store).ring(setOf(N, B), alert = true))
    }
}
