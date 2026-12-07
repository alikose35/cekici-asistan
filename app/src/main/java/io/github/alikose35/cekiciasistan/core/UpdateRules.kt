package io.github.alikose35.cekiciasistan.core

/** Ana ekran açıldığında GitHub'a en fazla bu sıklıkla bakılır (elle kontrol bu sınıra takılmaz). */
const val UPDATE_CHECK_INTERVAL_MS = 60L * 60 * 1000

fun updateCheckDue(lastCheckMs: Long?, nowMs: Long, force: Boolean): Boolean =
    force || lastCheckMs == null || nowMs - lastCheckMs >= UPDATE_CHECK_INTERVAL_MS

/**
 * Ekran güncelleme bildirimiyle mi açıldı? Yeniden oluşturulan ekran ([restored]) ve son uygulamalardan
 * geri açılan ekran ([fromHistory]) aynı intent'i tekrar alır; onlarda indirme yeniden başlamaz.
 */
fun startUpdateFromIntent(hasExtra: Boolean, restored: Boolean, fromHistory: Boolean): Boolean =
    hasExtra && !restored && !fromHistory
