package io.github.alikose35.cekiciasistan.core

import java.net.URLEncoder

object WhatsApp {
    const val PKG_PERSONAL = "com.whatsapp"
    const val PKG_BUSINESS = "com.whatsapp.w4b"

    /** Sohbeti, metni hazır yazılmış halde açan bağlantı. Gönder tuşuna kullanıcı basar. */
    fun buildSendUrl(normalized: String, text: String): String {
        val encoded = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        return "https://api.whatsapp.com/send?phone=$normalized&text=$encoded"
    }

    /** Tercih kuruluysa o; değilse Business, değilse kişisel WhatsApp; hiçbiri yoksa null. */
    fun choosePackage(installed: Set<String>, preferred: String?): String? = when {
        preferred != null && preferred in installed -> preferred
        PKG_BUSINESS in installed -> PKG_BUSINESS
        PKG_PERSONAL in installed -> PKG_PERSONAL
        else -> null
    }
}
