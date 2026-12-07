package io.github.alikose35.cekiciasistan.call

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.PhoneLookup
import androidx.core.content.ContextCompat

object ContactsChecker {
    /** Numara rehberde kayıtlı mı? İzin yoksa veya okunamazsa null (kurallar bunu "kişi" sayar). */
    fun isContact(context: Context, rawNumber: String): Boolean? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        return try {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(rawNumber))
            context.contentResolver.query(uri, arrayOf(PhoneLookup._ID), null, null, null)?.use { it.count > 0 }
        } catch (e: Exception) {
            null
        }
    }
}
