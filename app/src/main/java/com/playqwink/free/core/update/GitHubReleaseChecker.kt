package com.playqwink.free.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class ResolvedUpdateInfo(
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String,
    val forceUpdate: Boolean
)

@Singleton
class GitHubReleaseChecker @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    companion object {
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/mdshahiid09-bit/PlayQwink/releases/latest"
    }

    suspend fun fetchLatestRelease(currentVersionName: String): ResolvedUpdateInfo? =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(LATEST_RELEASE_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "PlayQwink-Android")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val raw = response.body?.string().orEmpty()
                    if (raw.isBlank()) return@withContext null

                    val json = JSONObject(raw)
                    val tag = json.optString("tag_name", "").trim()
                    val remoteVersion = tag.removePrefix("v").removePrefix("V")
                    if (remoteVersion.isBlank()) return@withContext null
                    if (!isNewerVersion(remoteVersion, currentVersionName)) return@withContext null

                    val assets = json.optJSONArray("assets") ?: return@withContext null
                    var apkUrl = ""
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            if (apkUrl.isNotBlank()) break
                        }
                    }
                    if (apkUrl.isBlank()) return@withContext null

                    val notes = json.optString("body", "")
                        .ifBlank { "New version v$remoteVersion is available with performance and UI improvements." }

                    ResolvedUpdateInfo(
                        versionName = remoteVersion,
                        apkUrl = apkUrl,
                        releaseNotes = notes,
                        forceUpdate = true
                    )
                }
            }.getOrNull()
        }

    fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.removePrefix("v").removePrefix("V").split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
