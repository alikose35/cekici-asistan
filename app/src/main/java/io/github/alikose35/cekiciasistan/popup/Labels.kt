package io.github.alikose35.cekiciasistan.popup

import io.github.alikose35.cekiciasistan.core.CallKind
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

fun kindLabel(kind: CallKind): String = when (kind) {
    CallKind.ANSWERED -> "Cevaplandı"
    CallKind.MISSED -> "Cevapsız"
    CallKind.REJECTED -> "Reddedildi"
}

fun timeLabel(ms: Long): String = timeFormat.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))
