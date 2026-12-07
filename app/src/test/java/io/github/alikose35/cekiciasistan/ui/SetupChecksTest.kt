package io.github.alikose35.cekiciasistan.ui

import io.github.alikose35.cekiciasistan.H
import io.github.alikose35.cekiciasistan.NOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupChecksTest {
    @Test fun okWhenAllBlockingOk() = assertTrue(
        SetupChecks.overallOk(listOf(SetupCheck(CheckId.OVERLAY, true, true), SetupCheck(CheckId.INSTALL_SOURCES, false, false))),
    )

    @Test fun notOkWhenABlockingFails() = assertFalse(SetupChecks.overallOk(listOf(SetupCheck(CheckId.CONTACTS, false, true))))

    // Servis kesintisi göstergesi: servis ne zamandan beri durmadan çalışıyor.
    @Test fun uptimeUnknown() = assertNull(serviceUptimeText(startedAtMs = 0, nowMs = NOW))
    @Test fun uptimeJustStarted() = assertEquals("Arka plan servisi az önce başladı", serviceUptimeText(NOW - 30_000, NOW))
    @Test fun uptimeMinutes() = assertEquals("Arka plan servisi 5 dakikadır kesintisiz çalışıyor", serviceUptimeText(NOW - 5 * 60_000, NOW))
    @Test fun uptimeHours() = assertEquals("Arka plan servisi 3 saattir kesintisiz çalışıyor", serviceUptimeText(NOW - 3 * H, NOW))
    @Test fun uptimeDays() = assertEquals("Arka plan servisi 2 gündür kesintisiz çalışıyor", serviceUptimeText(NOW - 50 * H, NOW))

    // Uygulama açılınca servis ölmüşse yeniden başlar; kısa süre = Samsung uyutmuş olabilir uyarısı.
    @Test fun recentStartWarns() = assertTrue(serviceRecentlyRestarted(NOW - 10 * 60_000, NOW))
    @Test fun longRunDoesNotWarn() = assertFalse(serviceRecentlyRestarted(NOW - 2 * H, NOW))
    @Test fun unknownStartDoesNotWarn() = assertFalse(serviceRecentlyRestarted(0, NOW))

    @Test fun everyCheckExplainsWhy() = CheckId.entries.forEach { assertTrue(it.name, checkWhy(it).isNotBlank()) }

    @Test fun explanationsAreDistinct() = assertEquals(CheckId.entries.size, CheckId.entries.map(::checkWhy).toSet().size)
}
