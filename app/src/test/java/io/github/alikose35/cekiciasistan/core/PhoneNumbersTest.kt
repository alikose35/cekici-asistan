package io.github.alikose35.cekiciasistan.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumbersTest {
    @Test fun trMobileWithZero() = assertEquals("905321234567", PhoneNumbers.normalize("0532 123 45 67"))
    @Test fun trWithPlus() = assertEquals("905321234567", PhoneNumbers.normalize("+90 532 123 45 67"))
    @Test fun trWith00() = assertEquals("905321234567", PhoneNumbers.normalize("00905321234567"))
    @Test fun trAlreadyIntl() = assertEquals("905321234567", PhoneNumbers.normalize("905321234567"))
    @Test fun trTenDigits() = assertEquals("905321234567", PhoneNumbers.normalize("5321234567"))
    @Test fun trLandline() = assertEquals("902125551234", PhoneNumbers.normalize("(0212) 555-12-34"))
    @Test fun foreign() = assertEquals("4915123456789", PhoneNumbers.normalize("+49 151 2345 6789"))

    @Test fun hiddenOrJunk() =
        listOf(null, "", "-1", "-2", "PRIVATE", "4441234").forEach { assertNull(it, PhoneNumbers.normalize(it)) }

    @Test fun displayTr() = assertEquals("0532 123 45 67", PhoneNumbers.display("905321234567"))
    @Test fun displayForeign() = assertEquals("+4915123456789", PhoneNumbers.display("4915123456789"))
}
