package io.github.alikose35.cekiciasistan.call

import kotlinx.coroutines.flow.MutableStateFlow

/** Arka plan servisinin çalışıp çalışmadığı (ana ekrandaki durum kartı için). */
object ServiceStatus {
    val running = MutableStateFlow(false)

    /** Servisin bu sefer başladığı an (ms); çalışmıyorsa 0. Ana ekran "kaç saattir kesintisiz" bilgisini buradan gösterir. */
    val startedAt = MutableStateFlow(0L)
}
