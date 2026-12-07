package io.github.alikose35.cekiciasistan.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/**
 * Bir işin hatası uygulamayı çökertmesin diye: hata [onError]'a gider, kapsam ve diğer işler çalışmaya devam eder.
 * (Yakalanmayan hata servisi çökertir, START_STICKY onu yeniden başlatıp aynı hataya düşürebilir.)
 */
fun guardedScope(dispatcher: CoroutineDispatcher, onError: (Throwable) -> Unit): CoroutineScope =
    CoroutineScope(SupervisorJob() + dispatcher + CoroutineExceptionHandler { _, e -> onError(e) })
