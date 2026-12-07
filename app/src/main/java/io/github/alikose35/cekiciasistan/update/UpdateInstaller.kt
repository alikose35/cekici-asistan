package io.github.alikose35.cekiciasistan.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.notify.RequestCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object UpdateInstaller {
    /** APK'yı uygulamanın önbellek klasörüne indirir. Hata olursa null. */
    suspend fun download(context: Context, url: String): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val file = File(dir, "cekici-asistan.apk")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 30_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "cekici-asistan")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
            } finally {
                conn.disconnect()
            }
            file
        } catch (e: Exception) {
            Log.w(LOG_TAG, "güncelleme indirilemedi", e)
            null
        }
    }

    /**
     * Kurulum oturumunu açar; Android onay ekranını [InstallResultReceiver] gösterir. Ayarlar ve şablonlar
     * korunur (aynı imza, aynı paket). APK oturuma kopyalandıktan sonra (ya da hata olursa) silinir.
     */
    suspend fun install(context: Context, apk: File) {
        try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                withContext(Dispatchers.Main) {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                    Toast.makeText(context, "Önce bu izni açın, sonra tekrar Güncelle'ye basın", Toast.LENGTH_LONG).show()
                }
                return
            }
            val started = withContext(Dispatchers.IO) { commitSession(context, apk) }
            if (!started) {
                withContext(Dispatchers.Main) { Toast.makeText(context, "Güncelleme kurulamadı", Toast.LENGTH_LONG).show() }
            }
        } finally {
            apk.delete()
        }
    }

    /** APK'yı yeni bir kurulum oturumuna yazar ve onaya gönderir. Hata olursa oturumu yarım bırakmaz. */
    private fun commitSession(context: Context, apk: File): Boolean {
        val installer = context.packageManager.packageInstaller
        var sessionId = -1
        return try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                .apply { setAppPackageName(context.packageName) }
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("cekici-asistan.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val status = PendingIntent.getBroadcast(
                    context, RequestCodes.INSTALL_RESULT, Intent(context, InstallResultReceiver::class.java),
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                session.commit(status.intentSender)
            }
            true
        } catch (e: Exception) {
            Log.e(LOG_TAG, "kurulum başlatılamadı", e)
            if (sessionId != -1) {
                runCatching { installer.abandonSession(sessionId) }.onFailure { Log.w(LOG_TAG, "oturum kapatılamadı", it) }
            }
            false
        }
    }
}
