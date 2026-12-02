package com.playqwink.free.core.update

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Progress(val percent: Int, val downloadedBytes: Long, val totalBytes: Long) : DownloadState
    data class Completed(val file: File) : DownloadState
    data class Failed(val message: String) : DownloadState
}

@Singleton
class ApkDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    fun download(url: String, versionName: String): Flow<DownloadState> = flow {
        if (url.isBlank() || !url.startsWith("https://")) {
            emit(DownloadState.Failed("Invalid HTTPS APK download URL"))
            return@flow
        }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(updatesDir, "PlayQwink-$versionName.apk")
        if (outFile.exists()) outFile.delete()

        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                emit(DownloadState.Failed("Download failed (HTTP ${response.code})"))
                return@flow
            }
            val body = response.body ?: run {
                emit(DownloadState.Failed("Empty response from server"))
                return@flow
            }
            val total = body.contentLength()
            var downloaded = 0L
            val buffer = ByteArray(8192)
            body.byteStream().use { input ->
                FileOutputStream(outFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                        emit(DownloadState.Progress(pct, downloaded, total))
                    }
                }
            }
            if (outFile.length() < 100_000L) {
                outFile.delete()
                emit(DownloadState.Failed("Downloaded APK appears corrupted"))
                return@flow
            }
            emit(DownloadState.Completed(outFile))
        }
    }.flowOn(Dispatchers.IO)
}
