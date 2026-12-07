package io.github.alikose35.cekiciasistan.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupChecksTest {
    @Test fun okWhenAllBlockingOk() = assertTrue(
        SetupChecks.overallOk(listOf(SetupCheck(CheckId.OVERLAY, true, true), SetupCheck(CheckId.INSTALL_SOURCES, false, false))),
    )

    @Test fun notOkWhenABlockingFails() = assertFalse(SetupChecks.overallOk(listOf(SetupCheck(CheckId.CONTACTS, false, true))))

    @Test fun everyCheckExplainsWhy() = CheckId.entries.forEach { assertTrue(it.name, checkWhy(it).isNotBlank()) }

    @Test fun explanationsAreDistinct() = assertEquals(CheckId.entries.size, CheckId.entries.map(::checkWhy).toSet().size)
}
