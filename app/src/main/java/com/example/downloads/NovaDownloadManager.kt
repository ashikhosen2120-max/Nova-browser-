package com.example.downloads

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import androidx.core.content.ContextCompat
import com.example.data.db.DownloadDao
import com.example.data.db.DownloadEntity
import com.example.data.db.ProxyProfileEntity
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class NovaDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val systemDm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
    private val pollJobs = ConcurrentHashMap<Long, Job>()
    private val systemToLocalId = ConcurrentHashMap<Long, Long>()

    private val completeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val sysId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            val localId = systemToLocalId[sysId] ?: return
            scope.launch {
                syncSystemDownloadStatus(localId, sysId)
            }
        }
    }

    init {
        try {
            ContextCompat.registerReceiver(
                context,
                completeReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Exception) {
        }
    }

    fun startDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        @Suppress("UNUSED_PARAMETER") activeProxy: ProxyProfileEntity? = null
    ) {
        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "download_${System.currentTimeMillis()}" }

        val cleanMime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"

        scope.launch {
            val dm = systemDm
            if (dm == null) {
                downloadDao.insert(
                    DownloadEntity(
                        systemDownloadId = -1L,
                        fileName = guessedName,
                        url = url,
                        mimeType = cleanMime,
                        localPath = "",
                        status = "FAILED",
                        errorMessage = "System DownloadManager is unavailable on this device."
                    )
                )
                return@launch
            }

            try {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setTitle(guessedName)
                    setDescription("Nova Browser download")
                    setMimeType(cleanMime)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(true)

                    if (!userAgent.isNullOrBlank()) {
                        addRequestHeader("User-Agent", userAgent)
                    }
                    try {
                        val cookies = CookieManager.getInstance().getCookie(url)
                        if (!cookies.isNullOrBlank()) {
                            addRequestHeader("Cookie", cookies)
                        }
                    } catch (_: Throwable) {
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, guessedName)
                    } else {
                        setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, guessedName)
                    }
                }

                val sysId = dm.enqueue(request)
                val localId = downloadDao.insert(
                    DownloadEntity(
                        systemDownloadId = sysId,
                        fileName = guessedName,
                        url = url,
                        mimeType = cleanMime,
                        localPath = "${Environment.DIRECTORY_DOWNLOADS}/$guessedName",
                        totalBytes = -1L,
                        downloadedBytes = 0L,
                        status = "QUEUED"
                    )
                )
                systemToLocalId[sysId] = localId
                startPolling(localId, sysId)
            } catch (e: Exception) {
                downloadDao.insert(
                    DownloadEntity(
                        systemDownloadId = -1L,
                        fileName = guessedName,
                        url = url,
                        mimeType = cleanMime,
                        localPath = "",
                        status = "FAILED",
                        errorMessage = e.message ?: "Failed to enqueue download"
                    )
                )
            }
        }
    }

    fun cancelDownload(downloadId: Long) {
        pollJobs.remove(downloadId)?.cancel()
        scope.launch {
            val match = systemToLocalId.entries.firstOrNull { it.value == downloadId }
            if (match != null) {
                try {
                    systemDm?.remove(match.key)
                } catch (_: Exception) {
                }
                systemToLocalId.remove(match.key)
            }
            downloadDao.updateProgress(downloadId, 0L, -1L, "CANCELLED", "Cancelled by user")
        }
    }

    fun retryDownload(download: DownloadEntity, activeProxy: ProxyProfileEntity? = null) {
        deleteDownload(download)
        startDownload(download.url, null, null, download.mimeType, activeProxy)
    }

    fun deleteDownload(download: DownloadEntity) {
        pollJobs.remove(download.id)?.cancel()
        scope.launch {
            if (download.systemDownloadId > 0L) {
                systemToLocalId.remove(download.systemDownloadId)
                try {
                    systemDm?.remove(download.systemDownloadId)
                } catch (_: Exception) {
                }
            }
            downloadDao.deleteById(download.id)
        }
    }

    fun openDownload(download: DownloadEntity): Result<Unit> {
        val dm = systemDm
        return try {
            val contentUri: Uri? = if (dm != null && download.systemDownloadId > 0L) {
                dm.getUriForDownloadedFile(download.systemDownloadId)
            } else if (download.localPath.startsWith("content://") || download.localPath.startsWith("file://")) {
                Uri.parse(download.localPath)
            } else null

            if (contentUri == null) {
                return Result.failure(IllegalStateException("Downloaded file URI is unavailable."))
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, download.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun startPolling(localId: Long, systemId: Long) {
        pollJobs[localId]?.cancel()
        pollJobs[localId] = scope.launch {
            while (isActive) {
                val finished = syncSystemDownloadStatus(localId, systemId)
                if (finished) break
                delay(450L)
            }
            pollJobs.remove(localId)
        }
    }

    private suspend fun syncSystemDownloadStatus(localId: Long, systemId: Long): Boolean {
        val dm = systemDm ?: return true
        val query = DownloadManager.Query().setFilterById(systemId)
        var cursor: Cursor? = null
        return try {
            cursor = dm.query(query)
            if (cursor == null || !cursor.moveToFirst()) {
                return true
            }
            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val bytesIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)

            val sysStatus = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_PENDING
            val downloaded = if (bytesIdx >= 0) cursor.getLong(bytesIdx).coerceAtLeast(0L) else 0L
            val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
            val reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else 0

            when (sysStatus) {
                DownloadManager.STATUS_PENDING -> {
                    downloadDao.updateProgress(localId, downloaded, total, "QUEUED", null)
                    false
                }
                DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> {
                    downloadDao.updateProgress(localId, downloaded, total, "DOWNLOADING", null)
                    false
                }
                DownloadManager.STATUS_SUCCESSFUL -> {
                    downloadDao.updateProgress(
                        localId,
                        if (total > 0) total else downloaded,
                        if (total > 0) total else downloaded,
                        "COMPLETED",
                        null
                    )
                    systemToLocalId.remove(systemId)
                    true
                }
                DownloadManager.STATUS_FAILED -> {
                    downloadDao.updateProgress(
                        localId,
                        downloaded,
                        total,
                        "FAILED",
                        "DownloadManager error code $reason"
                    )
                    systemToLocalId.remove(systemId)
                    true
                }
                else -> false
            }
        } catch (e: Exception) {
            downloadDao.updateProgress(localId, 0L, -1L, "FAILED", e.message ?: "Query failed")
            true
        } finally {
            try {
                cursor?.close()
            } catch (_: Exception) {
            }
        }
    }
}
