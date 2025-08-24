package com.example.redditmediagrabber.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.work.Data
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.redditmediagrabber.databinding.ActivityMainBinding
import com.example.redditmediagrabber.worker.DownloadWorker
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sharedUrl = extractSharedUrl(intent)
        binding.tvUrl.text = sharedUrl ?: binding.tvUrl.text

        binding.btnDownload.setOnClickListener {
            if (sharedUrl != null) {
                enqueueDownload(sharedUrl)
            } else {
                Toast.makeText(this, "No URL found. Share a Reddit post.", Toast.LENGTH_SHORT).show()
            }
        }

        // If opened from a Share intent, start immediately
        if (sharedUrl != null && intent?.action == Intent.ACTION_SEND) {
            Toast.makeText(this, "Starting download…", Toast.LENGTH_SHORT).show()
            enqueueDownload(sharedUrl)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val sharedUrl = extractSharedUrl(intent)
        binding.tvUrl.text = sharedUrl ?: getString(com.example.redditmediagrabber.R.string.share_hint)
    }

    private fun extractSharedUrl(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            return text?.let { findFirstUrl(it) }
        }
        val data = intent.data
        return data?.toString()
    }

    private fun findFirstUrl(text: String): String? {
        val regex = Regex("https?://\\S+")
        return regex.find(text)?.value
    }

    private fun enqueueDownload(url: String) {
        binding.progressBar.isVisible = true
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val work = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(
                Data.Builder()
                    .putString(DownloadWorker.KEY_POST_URL, url)
                    .build()
            )
            .setConstraints(constraints)
            .build()

        val wm = WorkManager.getInstance(this)
        wm.enqueue(work)

        lifecycleScope.launch {
            wm.getWorkInfoByIdLiveData(work.id).observe(this@MainActivity) { info ->
                if (info != null) updateUiForWork(info)
            }
        }
    }

    private fun updateUiForWork(info: WorkInfo) {
        when (info.state) {
            WorkInfo.State.SUCCEEDED -> {
                binding.progressBar.isVisible = false
                val success = info.outputData.getInt(DownloadWorker.KEY_SUCCESS_COUNT, 0)
                val fail = info.outputData.getInt(DownloadWorker.KEY_FAIL_COUNT, 0)
                val err = info.outputData.getString(DownloadWorker.KEY_ERROR)
                if (!err.isNullOrBlank()) {
                    binding.tvSummary.text = err
                    Toast.makeText(this, err, Toast.LENGTH_LONG).show()
                } else {
                    binding.tvSummary.text = getString(com.example.redditmediagrabber.R.string.summary_template, success, fail)
                    Toast.makeText(this, "Download complete! $success files saved.", Toast.LENGTH_LONG).show()
                }
            }
            WorkInfo.State.FAILED -> {
                binding.progressBar.isVisible = false
                binding.tvSummary.text = "Failed to download."
            }
            WorkInfo.State.RUNNING -> {
                binding.progressBar.isVisible = true
            }
            else -> Unit
        }
    }
}
