package io.github.alikose35.cekiciasistan.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import io.github.alikose35.cekiciasistan.call.ServiceStatus
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.WhatsApp

enum class CheckId { PHONE_PERMS, CONTACTS, NOTIFICATIONS, OVERLAY, BATTERY, WHATSAPP, SERVICE, INSTALL_SOURCES }

/** [blocking] false olan kontroller (güncelleme izni) "Çalışıyor" durumunu etkilemez. */
data class SetupCheck(val id: CheckId, val ok: Boolean, val blocking: Boolean)

/** Durum kartında her eksik ayarın altında görünen sade açıklama: bu izin ne işe yarıyor. */
fun checkWhy(id: CheckId): String = when (id) {
    CheckId.PHONE_PERMS -> "Aramanın bittiğini ve numarayı görmek için. Android buna \"telefon aramalarını yönetme\" der; uygulama arama yapmaz, sadece bakar."
    CheckId.CONTACTS -> "Rehberdeki arkadaşlarınıza popup çıkmasın diye. Rehber okunamazsa kimse için popup çıkmaz."
    CheckId.NOTIFICATIONS -> "Telefon kilitliyken bekleyen aramaları bildirimde göstermek için."
    CheckId.OVERLAY -> "Arama bitince popup'ın ekrana kendiliğinden çıkabilmesi için."
    CheckId.BATTERY -> "Samsung'un pil tasarrufu uygulamayı uyutmasın, aramaları kaçırmasın diye."
    CheckId.WHATSAPP -> "Mesajlar WhatsApp'ta açılır; WhatsApp veya WhatsApp Business kurulu olmalı."
    CheckId.SERVICE -> "Aramaları arka planda takip eden kısım. Kapalıysa popup çıkmaz."
    CheckId.INSTALL_SOURCES -> "Yeni sürümü uygulamanın kendisinin kurabilmesi için. Sadece güncellemede gerekir."
}

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS

/** Arka plan servisi ne zamandan beri durmadan çalışıyor; başlangıç bilinmiyorsa null. */
fun serviceUptimeText(startedAtMs: Long, nowMs: Long): String? {
    if (startedAtMs <= 0) return null
    val minutes = (nowMs - startedAtMs) / MINUTE_MS
    return when {
        minutes < 1 -> "Arka plan servisi az önce başladı"
        minutes < 60 -> "Arka plan servisi $minutes dakikadır kesintisiz çalışıyor"
        minutes < 24 * 60 -> "Arka plan servisi ${minutes / 60} saattir kesintisiz çalışıyor"
        else -> "Arka plan servisi ${minutes / (24 * 60)} gündür kesintisiz çalışıyor"
    }
}

/**
 * Servis bir saatten kısa süredir çalışıyor. Telefon yeniden başlatılmadıysa bu, servisin durmuş olduğunu
 * (Samsung'un uygulamayı uyuttuğunu) ve uygulama açılınca yeniden başladığını gösterir.
 */
fun serviceRecentlyRestarted(startedAtMs: Long, nowMs: Long): Boolean = startedAtMs > 0 && nowMs - startedAtMs < HOUR_MS

object SetupChecks {
    fun overallOk(checks: List<SetupCheck>): Boolean = checks.filter { it.blocking }.all { it.ok }

    fun evaluate(context: Context, @Suppress("UNUSED_PARAMETER") state: AppState): List<SetupCheck> {
        fun granted(vararg perms: String) =
            perms.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        val power = context.getSystemService(PowerManager::class.java)
        return listOf(
            SetupCheck(CheckId.PHONE_PERMS, granted(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG), true),
            SetupCheck(CheckId.CONTACTS, granted(Manifest.permission.READ_CONTACTS), true),
            SetupCheck(CheckId.NOTIFICATIONS, granted(Manifest.permission.POST_NOTIFICATIONS), true),
            SetupCheck(CheckId.OVERLAY, Settings.canDrawOverlays(context), true),
            SetupCheck(CheckId.BATTERY, power.isIgnoringBatteryOptimizations(context.packageName), true),
            SetupCheck(CheckId.WHATSAPP, installedWhatsApps(context).isNotEmpty(), true),
            SetupCheck(CheckId.SERVICE, ServiceStatus.running.value, true),
            SetupCheck(CheckId.INSTALL_SOURCES, context.packageManager.canRequestPackageInstalls(), false),
        )
    }

    fun installedWhatsApps(context: Context): Set<String> =
        listOf(WhatsApp.PKG_PERSONAL, WhatsApp.PKG_BUSINESS).filter { pkg ->
            try {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
        }.toSet()
}
