package io.github.alikose35.cekiciasistan.update

import android.util.Log
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.core.Versions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {
    const val REPO = "alikose35/cekici-asistan"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"

    /** GitHub'daki en son sürüm. Ağ hatası, sınır aşımı veya yayın yoksa null. */
    suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "cekici-asistan")
            }
            try {
                if (conn.responseCode != 200) null else parseLatestRelease(conn.inputStream.bufferedReader().readText())
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(LOG_TAG, "güncelleme kontrolü başarısız", e)
            null
        }
    }

    suspend fun checkForUpdate(currentVersion: String): ReleaseInfo? =
        fetchLatest()?.takeIf { Versions.isNewer(it.tag, currentVersion) }
}
