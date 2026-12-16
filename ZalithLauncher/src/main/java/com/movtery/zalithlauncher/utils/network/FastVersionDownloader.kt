package com.movtery.zalithlauncher.utils.network

import android.content.Context
import com.movtery.zalithlauncher.setting.DownloadModeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object FastVersionDownloader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    data class DownloadTask(val url: String, val destination: File)

    suspend fun downloadBatchFast(
        context: Context,
        tasks: List<DownloadTask>,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ) = coroutineScope {
        val threads = DownloadModeManager.getMode(context).threads
        val semaphore = Semaphore(threads)
        var completedCount = 0
        val totalCount = tasks.size

        tasks.map { task ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    downloadSingleFileWithRetry(task.url, task.destination)
                    synchronized(this@FastVersionDownloader) {
                        completedCount++
                        onProgress(completedCount, totalCount)
                    }
                }
            }
        }.awaitAll()
    }

    private fun downloadSingleFileWithRetry(url: String, destFile: File, retries: Int = 3) {
        if (destFile.exists() && destFile.length() > 0) return
        destFile.parentFile?.mkdirs()

        var attempt = 0
        while (attempt < retries) {
            try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("HTTP ${response.code}")
                    val body = response.body ?: throw Exception("Empty response")

                    val tempFile = File(destFile.parentFile, "${destFile.name}.tmp")
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var bytesRead: Int
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                            }
                            output.flush()
                        }
                    }
                    tempFile.renameTo(destFile)
                    return
                }
            } catch (e: Exception) {
                attempt++
                if (attempt >= retries) throw e
            }
        }
    }
}
