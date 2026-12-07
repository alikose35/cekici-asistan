package io.github.alikose35.cekiciasistan.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object Channels {
    const val SERVICE = "service"
    const val PENDING = "pending"
    const val UPDATE = "update"

    fun createAll(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(SERVICE, "Arka plan servisi", NotificationManager.IMPORTANCE_MIN).apply {
                    description = "Çekici Asistan'ın çalıştığını gösteren sessiz bildirim"
                    setShowBadge(false)
                },
                NotificationChannel(PENDING, "Bekleyen aramalar", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Mesaj atılmayı bekleyen aramalar"
                },
                NotificationChannel(UPDATE, "Güncellemeler", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Yeni sürüm bildirimleri"
                },
            ),
        )
    }
}
