package com.example.redditmediagrabber.worker

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.example.redditmediagrabber.parser.RedditParser
import com.example.redditmediagrabber.util.Network
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import okio.buffer
import okio.sink
import okio.source
import java.io.File

class DownloadWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val postUrl = inputData.getString(KEY_POST_URL) ?: return@withContext Result.failure()
        return@withContext try {
            val media = RedditParser.fetchMediaUrls(applicationContext, postUrl)
            var success = 0
            var fail = 0
            media.forEachIndexed { index, item ->
                val ok = downloadToDownloads(item.url, item.fileName(index))
                if (ok) success++ else fail++
            }
            val out = Data.Builder()
                .putInt(KEY_SUCCESS_COUNT, success)
                .putInt(KEY_FAIL_COUNT, fail)
                .build()
            Result.success(out)
        } catch (e: Exception) {
            val out = Data.Builder()
                .putString(KEY_ERROR, e.message ?: "Download failed")
                .build()
            Result.failure(out)
        }
    }

    private fun downloadToDownloads(url: String, fileName: String): Boolean {
        val req = Request.Builder().url(url).get().build()
        Network.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return false
            val body = resp.body ?: return false
            val mime = body.contentType()?.toString() ?: guessMime(url)
            val input = body.byteStream()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/RedditMedia")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = applicationContext.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                applicationContext.contentResolver.openOutputStream(uri)?.use { out ->
                    input.copyTo(out)
                } ?: return false
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                applicationContext.contentResolver.update(uri, values, null, null)
                true
            } else {
                // Legacy: write to app-specific external files (no permission needed)
                val base = applicationContext.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
                    ?: applicationContext.filesDir
                val folder = File(base, "RedditMedia").apply { if (!exists()) mkdirs() }
                val outFile = File(folder, fileName)
                outFile.sink().buffer().use { sink ->
                    sink.writeAll(input.source())
                }
                true
            }
        }
    }

    private fun guessMime(url: String): String {
        val ext = MimeTypeMap.getFileExtensionFromUrl(url)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    companion object {
        const val KEY_POST_URL = "post_url"
        const val KEY_SUCCESS_COUNT = "success_count"
        const val KEY_FAIL_COUNT = "fail_count"
    const val KEY_ERROR = "error"
    }
}
