package io.github.alikose35.cekiciasistan.call

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.CallLog
import android.telecom.TelecomManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.R
import io.github.alikose35.cekiciasistan.core.AppState
import io.github.alikose35.cekiciasistan.core.addPending
import io.github.alikose35.cekiciasistan.core.callActive
import io.github.alikose35.cekiciasistan.core.decidePopup
import io.github.alikose35.cekiciasistan.core.expirePending
import io.github.alikose35.cekiciasistan.core.guardedScope
import io.github.alikose35.cekiciasistan.core.selectNewEntries
import io.github.alikose35.cekiciasistan.data.appStore
import io.github.alikose35.cekiciasistan.data.edit
import io.github.alikose35.cekiciasistan.notify.Channels
import io.github.alikose35.cekiciasistan.notify.RequestCodes
import io.github.alikose35.cekiciasistan.popup.PopupLauncher
import io.github.alikose35.cekiciasistan.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sürekli çalışan servis: arama kaydına düşen yeni aramaları kurallardan geçirip bekleyen listeye ekler,
 * arama bitince / kilit açılınca popup'ı tetikler.
 */
class CallWatcherService : Service() {
    private val scope = guardedScope(Dispatchers.Default) { Log.e(LOG_TAG, "servis işi hata verdi", it) }
    private val mutex = Mutex()
    private var observer: ContentObserver? = null
    private var callback: TelephonyCallback? = null
    private var receiver: BroadcastReceiver? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!goForeground()) {
            stopSelf()
            return
        }
        ServiceStatus.running.value = true
        ServiceStatus.startedAt.value = System.currentTimeMillis()
        Log.i(LOG_TAG, "servis başladı")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Bildirim izni servis başladıktan sonra verildiyse "çalışıyor" bildirimi ancak yeniden gönderilince görünür.
        goForeground()
        registerListeners()
        scope.launch { processCallLog() }
        return START_STICKY
    }

    override fun onDestroy() {
        observer?.let { contentResolver.unregisterContentObserver(it) }
        callback?.let { getSystemService(TelephonyManager::class.java).unregisterTelephonyCallback(it) }
        receiver?.let { unregisterReceiver(it) }
        scope.cancel()
        ServiceStatus.running.value = false
        ServiceStatus.startedAt.value = 0
        Log.i(LOG_TAG, "servis durdu")
        super.onDestroy()
    }

    private fun goForeground(): Boolean {
        val open = PendingIntent.getActivity(
            this, RequestCodes.SERVICE_OPEN_APP, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, Channels.SERVICE)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Çekici Asistan çalışıyor")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .build()
        return try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            true
        } catch (e: Exception) {
            Log.e(LOG_TAG, "ön plan servisi başlatılamadı", e)
            false
        }
    }

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    /** Tekrar çağrılabilir: izinler sonradan verilirse eksik dinleyiciler eklenir. */
    private fun registerListeners() {
        if (observer == null && granted(Manifest.permission.READ_CALL_LOG)) {
            val o = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    scope.launch { processCallLog() }
                }
            }
            contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, o)
            observer = o
        }
        if (callback == null && granted(Manifest.permission.READ_PHONE_STATE)) {
            val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    if (state == TelephonyManager.CALL_STATE_IDLE) scope.launch { refresh() }
                }
            }
            getSystemService(TelephonyManager::class.java).registerTelephonyCallback(mainExecutor, cb)
            callback = cb
        }
        if (receiver == null) {
            val r = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == Intent.ACTION_USER_PRESENT) PopupLauncher.markDue()
                    scope.launch { refresh() }
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            // USER_PRESENT'i SystemUI gönderir; NOT_EXPORTED alıcıya ulaşmaz. İki eylem de korumalı sistem yayını,
            // başka uygulama taklit edemez.
            ContextCompat.registerReceiver(this, r, filter, ContextCompat.RECEIVER_EXPORTED)
            receiver = r
        }
    }

    private suspend fun processCallLog() = mutex.withLock {
        if (!CallLogReader.hasPermission(this)) {
            Log.w(LOG_TAG, "arama kaydı izni yok, işlenmedi")
            return@withLock
        }
        val entries = CallLogReader.readRecent(this)
        val before = appStore.data.first()
        val (fresh, _) = selectNewEntries(before.lastHandledCallId, entries)
        // Rehber sorgusu depo kilidinin dışında yapılır.
        val contacts = fresh.associate { e -> e.id to e.rawNumber?.let { ContactsChecker.isContact(this, it) } }
        val now = System.currentTimeMillis()
        val after = appStore.edit { st ->
            val (toHandle, cursor) = selectNewEntries(st.lastHandledCallId, entries)
            var s = st
            for (e in toHandle) {
                val decision = decidePopup(e, contacts[e.id], s, now)
                Log.i(
                    LOG_TAG,
                    "id=${e.id} tür=${e.type} no=…${e.rawNumber?.takeLast(2)} kişi=${contacts[e.id]} " +
                        "karar=${if (decision != null) "eklendi" else "atlandı"}",
                )
                if (decision != null) {
                    s = s.addPending(decision)
                    PopupLauncher.markDue()
                }
            }
            s.copy(lastHandledCallId = cursor).expirePending(now)
        }
        refreshWith(after)
    }

    private suspend fun refresh() {
        refreshWith(appStore.edit { it.expirePending(System.currentTimeMillis()) })
    }

    private fun refreshWith(state: AppState) {
        val phoneState = granted(Manifest.permission.READ_PHONE_STATE)
        val inCall = callActive(
            phoneStateGranted = phoneState,
            telecomInCall = phoneState && getSystemService(TelecomManager::class.java).isInCall,
            audioMode = getSystemService(AudioManager::class.java).mode,
        )
        PopupLauncher.refresh(this, state, callIdle = !inCall)
    }

    companion object {
        const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, CallWatcherService::class.java))
            } catch (e: Exception) {
                Log.e(LOG_TAG, "servis başlatılamadı", e)
            }
        }
    }
}
