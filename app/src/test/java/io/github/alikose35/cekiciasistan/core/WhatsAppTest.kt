package io.github.alikose35.cekiciasistan.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsAppTest {
    @Test fun url() = assertEquals(
        "https://api.whatsapp.com/send?phone=905321234567&text=Merhaba%2C%20konum%3F",
        WhatsApp.buildSendUrl("905321234567", "Merhaba, konum?"),
    )

    @Test fun urlUtf8AndNewline() = assertEquals(
        "https://api.whatsapp.com/send?phone=905321234567&text=%C5%9F%0A%2B",
        WhatsApp.buildSendUrl("905321234567", "ş\n+"),
    )

    @Test fun preferredInstalled() = assertEquals(
        WhatsApp.PKG_PERSONAL,
        WhatsApp.choosePackage(setOf(WhatsApp.PKG_PERSONAL, WhatsApp.PKG_BUSINESS), WhatsApp.PKG_PERSONAL),
    )

    @Test fun bothNoPreferenceBusiness() = assertEquals(
        WhatsApp.PKG_BUSINESS,
        WhatsApp.choosePackage(setOf(WhatsApp.PKG_PERSONAL, WhatsApp.PKG_BUSINESS), null),
    )

    @Test fun preferredMissingFallsBack() = assertEquals(
        WhatsApp.PKG_PERSONAL,
        WhatsApp.choosePackage(setOf(WhatsApp.PKG_PERSONAL), WhatsApp.PKG_BUSINESS),
    )

    @Test fun noneInstalled() = assertNull(WhatsApp.choosePackage(emptySet(), null))
}
