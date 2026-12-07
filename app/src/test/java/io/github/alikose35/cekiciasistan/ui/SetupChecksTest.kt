package io.github.alikose35.cekiciasistan.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupChecksTest {
    @Test fun okWhenAllBlockingOk() = assertTrue(
        SetupChecks.overallOk(listOf(SetupCheck(CheckId.OVERLAY, true, true), SetupCheck(CheckId.INSTALL_SOURCES, false, false))),
    )

    @Test fun notOkWhenABlockingFails() = assertFalse(SetupChecks.overallOk(listOf(SetupCheck(CheckId.CONTACTS, false, true))))
}
