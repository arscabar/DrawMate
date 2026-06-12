package com.drawingmate.util

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class AppVersionInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val downloadUrl: String = "",
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false
)

sealed class UpdateState {
    object Idle : UpdateState()
    object Checking : UpdateState()
    data class Available(val info: AppVersionInfo) : UpdateState()
    object Downloading : UpdateState()
    data class ReadyToInstall(val fileUri: Uri) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firestore: FirebaseFirestore
) {
    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState

    private var downloadId: Long = -1L

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (id == downloadId) {
                val downloadManager = context?.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val query = DownloadManager.Query().setFilterById(downloadId)
                val cursor = downloadManager.query(query)
                if (cursor.moveToFirst()) {
                    val statusColumnIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    if (statusColumnIndex != -1) {
                        val status = cursor.getInt(statusColumnIndex)
                        if (status == DownloadManager.STATUS_SUCCESSFUL) {
                            // Find the downloaded file
                            val fileName = "DrawingMate_Update.apk"
                            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
                            
                            if (file.exists()) {
                                val providerUri = FileProvider.getUriForFile(
                                    context!!,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                _updateState.value = UpdateState.ReadyToInstall(providerUri)
                                installApk(providerUri)
                            } else {
                                _updateState.value = UpdateState.Error("파일을 찾을 수 없습니다.")
                            }
                        } else if (status == DownloadManager.STATUS_FAILED) {
                            _updateState.value = UpdateState.Error("다운로드에 실패했습니다.")
                        }
                    }
                }
                cursor.close()
            }
        }
    }

    fun checkForUpdate(currentVersionCode: Int) {
        _updateState.value = UpdateState.Checking
        firestore.collection("app_config").document("version_info")
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val info = document.toObject(AppVersionInfo::class.java)
                    if (info != null && info.versionCode > currentVersionCode) {
                        _updateState.value = UpdateState.Available(info)
                    } else {
                        _updateState.value = UpdateState.Idle
                    }
                } else {
                    _updateState.value = UpdateState.Idle
                }
            }
            .addOnFailureListener {
                // 백그라운드 체크이므로 실패 시 조용히 넘어갑니다.
                _updateState.value = UpdateState.Idle
            }
    }

    fun startDownload(url: String) {
        _updateState.value = UpdateState.Downloading
        
        try {
            val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(downloadReceiver, filter)
            }
        } catch (e: Exception) {
            // Already registered
        }

        // Delete old file if exists
        val fileName = "DrawingMate_Update.apk"
        val oldFile = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
        if (oldFile.exists()) {
            oldFile.delete()
        }

        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("드로잉 메이트 업데이트")
            .setDescription("최신 버전을 다운로드하고 있습니다.")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloadId = downloadManager.enqueue(request)
    }

    fun installApk(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
    
    fun resetState() {
        _updateState.value = UpdateState.Idle
    }
    
    fun unregisterReceiver() {
        try {
            context.unregisterReceiver(downloadReceiver)
        } catch (e: Exception) {
            // Already unregistered or not registered
        }
    }
}
