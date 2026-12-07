package io.github.alikose35.cekiciasistan.notify

import org.junit.Assert.assertEquals
import org.junit.Test

class RequestCodesTest {
    // Aynı istek koduyla aynı ekrana giden iki PendingIntent birbirinin içeriğini ezer
    // ("çalışıyor" bildirimine dokununca güncelleme indirmesi başlıyordu).
    @Test fun requestCodesAreDistinct() = assertEquals(RequestCodes.all.size, RequestCodes.all.toSet().size)
}
