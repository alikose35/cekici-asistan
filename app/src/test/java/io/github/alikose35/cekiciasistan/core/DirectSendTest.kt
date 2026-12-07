package io.github.alikose35.cekiciasistan.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectSendTest {
    @Test fun knownTemplateFound() = assertEquals(DEFAULT_TEMPLATES[1], directSendTemplate(DEFAULT_TEMPLATES, DEFAULT_TEMPLATES[1].id))

    // Bildirimdeki şablon tuşu eski kalmış olabilir (şablon sonradan silindi):
    // başka bir şablonun mesajı gitmesin, popup açılsın (null).
    @Test fun unknownTemplateGivesNull() = assertNull(directSendTemplate(DEFAULT_TEMPLATES, "silinmis-sablon"))
}
