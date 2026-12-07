package io.github.alikose35.cekiciasistan.core

object Versions {
    /** "v1.2.0" → [1, 2, 0]; sayı olmayan parça varsa null. */
    fun parse(tag: String): List<Int>? {
        val parts = tag.trim().removePrefix("v").split(".")
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return numbers.ifEmpty { null }
    }

    /** GitHub'daki etiket kurulu sürümden yeniyse true. Okunamayan sürümlerde false. */
    fun isNewer(remoteTag: String, currentVersionName: String): Boolean {
        val remote = parse(remoteTag) ?: return false
        val current = parse(currentVersionName) ?: return false
        for (i in 0 until maxOf(remote.size, current.size)) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}
