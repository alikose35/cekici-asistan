package io.github.alikose35.cekiciasistan.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog.Calls
import androidx.core.content.ContextCompat
import io.github.alikose35.cekiciasistan.core.CallLogEntry
import io.github.alikose35.cekiciasistan.core.mapCallLogType

object CallLogReader {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    /** En son [limit] arama kaydı, en yeni (en büyük id) önce. İzin yoksa boş liste. */
    fun readRecent(context: Context, limit: Int = 20): List<CallLogEntry> {
        if (!hasPermission(context)) return emptyList()
        val projection = arrayOf(Calls._ID, Calls.NUMBER, Calls.TYPE, Calls.DATE, Calls.NUMBER_PRESENTATION)
        // Arama kaydı sağlayıcısı Bundle'daki QUERY_ARG_LIMIT'i yok sayar, tüm kaydı döndürür; sınırı URI'de veriyoruz.
        val uri = Calls.CONTENT_URI.buildUpon().appendQueryParameter(Calls.LIMIT_PARAM_KEY, limit.toString()).build()
        val result = mutableListOf<CallLogEntry>()
        context.contentResolver.query(uri, projection, null, null, "${Calls._ID} DESC")?.use { c ->
            val iId = c.getColumnIndexOrThrow(Calls._ID)
            val iNumber = c.getColumnIndexOrThrow(Calls.NUMBER)
            val iType = c.getColumnIndexOrThrow(Calls.TYPE)
            val iDate = c.getColumnIndexOrThrow(Calls.DATE)
            val iPres = c.getColumnIndexOrThrow(Calls.NUMBER_PRESENTATION)
            while (c.moveToNext()) {
                result += CallLogEntry(
                    id = c.getLong(iId),
                    rawNumber = c.getString(iNumber),
                    type = mapCallLogType(c.getInt(iType)),
                    timeMs = c.getLong(iDate),
                    numberAllowed = c.getInt(iPres) == Calls.PRESENTATION_ALLOWED,
                )
            }
        }
        return result
    }
}
