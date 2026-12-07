package io.github.alikose35.cekiciasistan.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class ReleaseInfo(val tag: String, val apkUrl: String, val notes: String)

@Serializable
private data class GhAsset(
    val name: String = "",
    @SerialName("browser_download_url") val url: String = "",
)

@Serializable
private data class GhRelease(
    @SerialName("tag_name") val tag: String = "",
    val body: String? = null,
    val assets: List<GhAsset> = emptyList(),
)

private val releaseJson = Json { ignoreUnknownKeys = true }

/** GitHub "latest release" yanıtından sürüm ve APK bağlantısını çıkarır. APK yoksa veya yanıt bozuksa null. */
fun parseLatestRelease(json: String): ReleaseInfo? = try {
    val release = releaseJson.decodeFromString(GhRelease.serializer(), json)
    val apk = release.assets.firstOrNull { it.name.endsWith(".apk") }
    if (apk == null || release.tag.isBlank()) null else ReleaseInfo(release.tag, apk.url, release.body ?: "")
} catch (e: Exception) {
    null
}
