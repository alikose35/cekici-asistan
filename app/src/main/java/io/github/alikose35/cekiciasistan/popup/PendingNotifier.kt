package io.github.alikose35.cekiciasistan.popup

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.alikose35.cekiciasistan.R
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.PhoneNumbers
import io.github.alikose35.cekiciasistan.notify.Channels

/** Bekleyen aramaları bildirim çubuğunda gösterir (telefon kilitliyken popup yerine). */
object PendingNotifier {
    const val NOTIFICATION_ID = 1001
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    @Volatile private var lastNumbers: Set<String> = emptySet()

    /** [alert] false ise ses/titreşim yok (popup zaten ekrandaysa). Yeni numara yoksa da sessizdir. */
    fun update(context: Context, state: AppState, alert: Boolean = true) {
        val nm = NotificationManagerCompat.from(context)
        val numbers = state.pending.map { it.number }.toSet()
        val hasNew = (numbers - lastNumbers).isNotEmpty()
        lastNumbers = numbers
        if (state.pending.isEmpty()) {
            nm.cancel(NOTIFICATION_ID)
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return

        val openPopup = PendingIntent.getActivity(context, 0, PopupActivity.intent(context), FLAGS)
        val builder = NotificationCompat.Builder(context, Channels.PENDING)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openPopup)
            .setSilent(!(alert && hasNew))

        if (state.pending.size == 1) {
            val p = state.pending.first()
            builder.setContentTitle("Çekici işi miydi? ${PhoneNumbers.display(p.number)}")
                .setContentText("${kindLabel(p.kind)} · ${timeLabel(p.timeMs)}")
            state.templates.take(2).forEachIndexed { i, t ->
                val send = PendingIntent.getActivity(context, 100 + i, PopupActivity.sendIntent(context, p.number, t.id), FLAGS)
                builder.addAction(0, t.title, send)
            }
            val dismiss = PendingIntent.getBroadcast(
                context, 200,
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
