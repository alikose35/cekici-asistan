package io.github.alikose35.cekiciasistan.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardedScopeTest {
    @Test fun failingJobIsReportedAndLaterJobsStillRun() {
        val errors = mutableListOf<Throwable>()
        val scope = guardedScope(Dispatchers.Unconfined) { errors += it }
        scope.launch { error("arama kaydı okunamadı") }
        var ran = false
        scope.launch { ran = true }
        assertEquals(listOf("arama kaydı okunamadı"), errors.map { it.message })
        assertTrue(ran)
    }
}
