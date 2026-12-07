package io.github.alikose35.cekiciasistan

import io.github.alikose35.cekiciasistan.core.CallLogEntry
import io.github.alikose35.cekiciasistan.core.LogType

const val A = "905321234567"
const val B = "905441234567"
const val C = "905051234567"
const val N = A
const val NOW = 1_800_000_000_000L
const val H = 3_600_000L

fun e(
    id: Long = 1,
    type: LogType = LogType.INCOMING,
    number: String? = "05321234567",
    allowed: Boolean = true,
    time: Long = NOW,
) = CallLogEntry(id, number, type, time, allowed)
