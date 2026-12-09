package com.pci.dewee.ui.login

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import java.io.File

class ScreenRecordService : Service() {

    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var outFile: File? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startAsForeground()
                val code = intent.getIntExtra(EXTRA_CODE, 0)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_DATA, Intent::class.java)
                val uuid = intent.getStringExtra(EXTRA_UUID).orEmpty()
                if (data == null || !startRecording(code, data, uuid)) {
                    finishRecording(deleteFile = true)
                }
            }
            ACTION_STOP -> finishRecording(deleteFile = false)
        }
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Consent Recording", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)   // apna icon laga sakte ho
            .setContentTitle("सहमति रिकॉर्डिंग चालू है")
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun startRecording(resultCode: Int, data: Intent, uuid: String): Boolean {
        return try {
            val m = resources.displayMetrics
            // Half resolution + low bitrate => file chhoti rehti hai (upload ke liye zaroori)
            val w = (m.widthPixels / 2) and 1.inv()
            val h = (m.heightPixels / 2) and 1.inv()

            val dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: filesDir
            val file = File(dir, "consent_$uuid.mp4").also { if (it.exists()) it.delete() }
            outFile = file

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this)
            else @Suppress("DEPRECATION") MediaRecorder()
            mr.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            mr.setVideoSize(w, h)
            mr.setVideoFrameRate(15)
            mr.setVideoEncodingBitRate(600_000)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            recorder = mr

            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val proj = mgr.getMediaProjection(resultCode, data)
            // Android 14+: createVirtualDisplay se pehle callback register karna zaroori hai
            proj?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { finishRecording(deleteFile = false) }
            }, Handler(Looper.getMainLooper()))
            projection = proj

            display = proj?.createVirtualDisplay(
                "consent_record", w, h, m.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mr.surface, null, null
            )
            mr.start()

            instance = this
            filePath = file.absolutePath
            active = true
            true
        } catch (e: Exception) {
            Log.e("ScreenRecord", "start failed", e)
            false
        }
    }

    @Synchronized
    fun finishRecording(deleteFile: Boolean) {
        try { recorder?.stop() } catch (e: Exception) { Log.e("ScreenRecord", "stop", e) }
        try { recorder?.release() } catch (_: Exception) {}
        try { display?.release() } catch (_: Exception) {}
        try { projection?.stop() } catch (_: Exception) {}
        recorder = null; display = null; projection = null

        if (deleteFile) { outFile?.delete(); filePath = null }
        active = false
        instance = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (active) finishRecording(deleteFile = false)
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START = "consent.START"
        private const val ACTION_STOP = "consent.STOP"
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val EXTRA_UUID = "uuid"
        private const val CHANNEL_ID = "consent_recording"
        private const val NOTIF_ID = 4101

        @Volatile var active = false
            private set
        @Volatile var filePath: String? = null
            private set
        @Volatile private var instance: ScreenRecordService? = null

        fun start(context: Context, resultCode: Int, data: Intent, uuid: String) {
            val i = Intent(context, ScreenRecordService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CODE, resultCode)
                putExtra(EXTRA_DATA, data)
                putExtra(EXTRA_UUID, uuid)
            }
            ContextCompat.startForegroundService(context, i)
        }

        /** Recording band karke file ka path deta hai (null agar recording nahi chali). */
        fun stopAndGetPath(): String? {
            val path = filePath
            instance?.finishRecording(deleteFile = false)
            return path
        }

        /** Recording band + file delete. */
        fun discard() {
            val path = filePath
            instance?.finishRecording(deleteFile = true)
            path?.let { File(it).delete() }
            filePath = null
        }
    }
}