package io.github.alikose35.cekiciasistan.update

import android.content.Context
import android.widget.Toast
import io.github.alikose35.cekiciasistan.BuildConfig
import io.github.alikose35.cekiciasistan.appScope
import io.github.alikose35.cekiciasistan.core.Versions
import io.github.alikose35.cekiciasistan.core.updateCheckDue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Güncelleme durumu uygulama genelinde tek yerde: ana ekrandan çıkılınca indirme yarıda kalmaz,
 * ana ekran her açıldığında GitHub'a gidilmez (saatte en fazla bir kez, elle kontrol hariç).
 */
object UpdateManager {
    private val _available = MutableStateFlow<ReleaseInfo?>(null)

    /** Kurulu sürümden yeni bir yayın varsa o; yoksa null. */
    val available: StateFlow<ReleaseInfo?> = _available

    private val _downloading = MutableStateFlow(false)
    val downloading: StateFlow<Boolean> = _downloading

    private var lastCheckMs: Long? = null

    /**
     * GitHub'daki son yayına bakar ve [available]'ı günceller. [force] değilse saatte en fazla bir kez bakar.
     * Dönen değer en son yayın; bakılmadıysa veya ağ hatasında null.
     */
    suspend fun check(force: Boolean): ReleaseInfo? {
        val now = System.currentTimeMillis()
        synchronized(this) {
            if (!updateCheckDue(lastCheckMs, now, force)) return null
            lastCheckMs = now
        }
        val latest = UpdateChecker.fetchLatest()
        if (latest == null) {
            synchronized(this) { lastCheckMs = null } // ağ yoksa sonraki açılışta yeniden dene
            return null
        }
        _available.value = latest.takeIf { Versions.isNewer(it.tag, BuildConfig.VERSION_NAME) }
        return latest
    }

    /** Ana ekran açıldı: gerekiyorsa arka planda bakar. */
    fun checkInBackground() {
        appScope.launch { check(force = false) }
    }

    /** İndirip kurulum onayını açar. Zaten indiriliyorsa bir şey yapmaz. */
    fun startDownload(context: Context, info: ReleaseInfo) {
        if (!_downloading.compareAndSet(expect = false, update = true)) return
        val app = context.applicationContext
        appScope.launch {
            try {
                val apk = UpdateInstaller.download(app, info.apkUrl)
                if (apk == null) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(app, "İndirilemedi, internet bağlantısını kontrol edin", Toast.LENGTH_LONG).show()
                    }
                } else {
                    UpdateInstaller.install(app, apk)
                }
            } finally {
                _downloading.value = false
            }
        }
    }

    /** Güncelleme bildirimine dokunuldu: yeni sürümü (bilinmiyorsa bakıp) indirir. */
    fun startFromNotification(context: Context) {
        val app = context.applicationContext
        appScope.launch {
            if (_available.value == null) check(force = true)
            _available.value?.let { startDownload(app, it) }
        }
    }
}
