package io.github.alikose35.cekiciasistan.popup

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.alikose35.cekiciasistan.R
import io.github.alikose35.cekiciasistan.core.AnnouncedStore
import io.github.alikose35.cekiciasistan.core.Announcer
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.PhoneNumbers
import io.github.alikose35.cekiciasistan.notify.Channels
import io.github.alikose35.cekiciasistan.notify.RequestCodes

/** Bekleyen aramaları bildirim çubuğunda gösterir (telefon kilitliyken popup yerine). */
object PendingNotifier {
    const val NOTIFICATION_ID = 1001
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    private const val PREFS = "pending_notifier"
    private const val KEY_ANNOUNCED = "announced"

    /** Ali'ye sesle ya da ekrandaki popup'la duyurulmuş numaralar; telefonda saklanır, servis yeniden başlasa da kalır. */
    @Volatile
    private var announcer: Announcer? = null

    private fun announcer(context: Context): Announcer =
        announcer ?: synchronized(this) {
            announcer ?: Announcer(PrefsAnnouncedStore(context.applicationContext)).also { announcer = it }
        }

    private class PrefsAnnouncedStore(context: Context) : AnnouncedStore {
        private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        override fun load(): Set<String> = prefs.getStringSet(KEY_ANNOUNCED, null)?.toSet() ?: emptySet()
        override fun save(numbers: Set<String>) {
            prefs.edit().putStringSet(KEY_ANNOUNCED, numbers).apply()
        }
    }

    /** Popup ekranda göründü: bu numaralar için artık ses çıkmaz. */
    fun markSeen(context: Context, numbers: Set<String>) = announcer(context).markSeen(numbers)

    /** Bildirim hâlâ duruyorsa yeni duruma göre sessizce yeniler (ör. şablon değişti). Kaldırılmışsa geri getirmez. */
    fun refreshIfShown(context: Context, state: AppState) {
        val shown = context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == NOTIFICATION_ID }
        if (shown) update(context, state, alert = false)
    }

    /** [alert] false ise ses/titreşim yok (popup açılmaya çalışılıyor). Duyurulmamış numara yoksa da sessizdir. */
    @Synchronized
    fun update(context: Context, state: AppState, alert: Boolean = true) {
        val nm = NotificationManagerCompat.from(context)
        val numbers = state.pending.map { it.number }.toSet()
        val ring = announcer(context).ring(numbers, alert)
        if (state.pending.isEmpty()) {
            nm.cancel(NOTIFICATION_ID)
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val openPopup = PendingIntent.getActivity(context, RequestCodes.PENDING_OPEN_POPUP, PopupActivity.intent(context), FLAGS)
        val builder = NotificationCompat.Builder(context, Channels.PENDING)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openPopup)
            .setSilent(!ring)

        if (state.pending.size == 1) {
            val p = state.pending.first()
            builder.setContentTitle("Çekici işi miydi? ${PhoneNumbers.display(p.number)}")
                .setContentText("${kindLabel(p.kind)} · ${timeLabel(p.timeMs)}")
            state.templates.take(RequestCodes.MAX_SEND_ACTIONS).forEachIndexed { i, t ->
                val send = PendingIntent.getActivity(context, RequestCodes.SEND_BASE + i, PopupActivity.sendIntent(context, p.number, t.id), FLAGS)
                builder.addAction(0, t.title, send)
            }
            val dismiss = PendingIntent.getBroadcast(
                context, RequestCodes.PENDING_DISMISS,
                Intent(context, DismissReceiver::class.java).putExtra(DismissReceiver.EXTRA_NUMBER, p.number),
                FLAGS,
            )
            builder.addAction(0, "Kapat", dismiss)
        } else {
            val style = NotificationCompat.InboxStyle()
            state.pending.forEach { style.addLine("${PhoneNumbers.display(it.number)} · ${kindLabel(it.kind)} ${timeLabel(it.timeMs)}") }
            builder.setContentTitle("${state.pending.size} bekleyen arama")
                .setContentText("Mesaj atmak için dokunun")
                .setStyle(style)
        }
        nm.notify(NOTIFICATION_ID, builder.build())
    }
}
