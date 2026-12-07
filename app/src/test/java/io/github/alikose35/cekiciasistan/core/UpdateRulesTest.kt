package io.github.alikose35.cekiciasistan.core

import io.github.alikose35.cekiciasistan.H
import io.github.alikose35.cekiciasistan.NOW
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRulesTest {
    @Test fun firstCheckIsDue() = assertTrue(updateCheckDue(lastCheckMs = null, nowMs = NOW, force = false))
    @Test fun notDueWithinAnHour() = assertFalse(updateCheckDue(lastCheckMs = NOW - 30 * 60_000, nowMs = NOW, force = false))
    @Test fun dueAfterAnHour() = assertTrue(updateCheckDue(lastCheckMs = NOW - H, nowMs = NOW, force = false))
    @Test fun forcedIsAlwaysDue() = assertTrue(updateCheckDue(lastCheckMs = NOW - 1_000, nowMs = NOW, force = true))

    // Güncelleme bildirimiyle açılış: ekran döndürülünce/yeniden oluşturulunca ya da son uygulamalardan
    // geri açılınca aynı intent tekrar gelir; indirme ikinci kez başlamamalı.
    @Test fun notificationTapStartsUpdate() = assertTrue(startUpdateFromIntent(hasExtra = true, restored = false, fromHistory = false))
    @Test fun recreatedActivityDoesNotRestart() = assertFalse(startUpdateFromIntent(hasExtra = true, restored = true, fromHistory = false))
    @Test fun reopenedFromRecentsDoesNotRestart() = assertFalse(startUpdateFromIntent(hasExtra = true, restored = false, fromHistory = true))
    @Test fun normalLaunchDoesNotUpdate() = assertFalse(startUpdateFromIntent(hasExtra = false, restored = false, fromHistory = false))
}
