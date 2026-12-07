package io.github.alikose35.cekiciasistan.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionsTest {
    @Test fun parse() {
        assertEquals(listOf(1, 2, 0), Versions.parse("v1.2.0"))
        assertEquals(listOf(1, 2), Versions.parse("1.2"))
        assertNull(Versions.parse("beta"))
    }

    @Test fun newer() {
        assertTrue(Versions.isNewer("v1.2.0", "1.1.9"))
        assertTrue(Versions.isNewer("v1.10.0", "1.9.0"))
    }

    @Test fun notNewer() {
        assertFalse(Versions.isNewer("v1.2.0", "1.2.0"))
        assertFalse(Versions.isNewer("v1.2", "1.2.0"))
        assertFalse(Versions.isNewer("v1.0.0", "1.0.1"))
        assertFalse(Versions.isNewer("garbage", "1.0.0"))
    }
}
