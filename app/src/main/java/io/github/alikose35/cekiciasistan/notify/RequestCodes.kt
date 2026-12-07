package io.github.alikose35.cekiciasistan.notify

/**
 * PendingIntent istek kodları. Hepsi farklı olmalı: aynı kodla aynı ekrana giden iki PendingIntent
 * Android'de tek kayıt sayılır ve biri ötekinin içeriğini ezer.
 */
object RequestCodes {
    const val SERVICE_OPEN_APP = 1
    const val UPDATE_OPEN_APP = 2
    const val INSTALL_RESULT = 3
    const val PENDING_OPEN_POPUP = 4
    const val PENDING_DISMISS = 5

    /** Bildirimdeki şablon tuşları: [SEND_BASE] + sıra, en fazla [MAX_SEND_ACTIONS] tane. */
    const val SEND_BASE = 100
    const val MAX_SEND_ACTIONS = 2

    val all: List<Int> =
        listOf(SERVICE_OPEN_APP, UPDATE_OPEN_APP, INSTALL_RESULT, PENDING_OPEN_POPUP, PENDING_DISMISS) +
            (0 until MAX_SEND_ACTIONS).map { SEND_BASE + it }
}
