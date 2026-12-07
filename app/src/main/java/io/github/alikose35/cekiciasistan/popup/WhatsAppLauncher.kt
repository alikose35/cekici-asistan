package io.github.alikose35.cekiciasistan.popup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import io.github.alikose35.cekiciasistan.LOG_TAG
import io.github.alikose35.cekiciasistan.core.WhatsApp
import io.github.alikose35.cekiciasistan.ui.SetupChecks

object WhatsAppLauncher {
    /** WhatsApp'ı o numaranın sohbetinde, metin hazır yazılmış halde açar. Gönder'e kullanıcı basar. */
    fun open(context: Context, number: String, text: String, preferred: String?): Boolean {
        val pkg = WhatsApp.choosePackage(SetupChecks.installedWhatsApps(context), preferred)
        if (pkg == null) {
            Toast.makeText(context, "WhatsApp bulunamadı", Toast.LENGTH_LONG).show()
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WhatsApp.buildSendUrl(number, text)))
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(LOG_TAG, "WhatsApp açılamadı", e)
            Toast.makeText(context, "WhatsApp açılamadı", Toast.LENGTH_LONG).show()
            false
        }
    }
}
