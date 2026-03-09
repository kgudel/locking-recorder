package com.kgudel.locking_recorder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Binder
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.content.Context
import android.util.Log
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.video.Recording
import android.content.ContentValues
import android.provider.MediaStore
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class RecordingService : LifecycleService() {

    private lateinit var cameraExecutor: ExecutorService
    private var videoCapture: VideoCapture<Recorder>? = null
    private var preview: CameraPreview? = null
    private var recording: Recording? = null
    private var wakeLock: PowerManager.WakeLock? = null
    
    private var cachedSurfaceProvider: CameraPreview.SurfaceProvider? = null
    
    private var segmentVideo = true
    private var segmentDurationMs = 30000L
    private var isRecordingRequested = false

    inner class LocalBinder : Binder() {
        fun getService(): RecordingService = this@RecordingService
    }

    private val binder = LocalBinder()

    fun isRecordingActive(): Boolean = isRecordingRequested

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        cameraExecutor = Executors.newSingleThreadExecutor()
        
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ImBeingArrested:ServiceWakeLock")
        
        startCamera()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_START_RECORDING) {
            segmentVideo = intent.getBooleanExtra(EXTRA_SEGMENT_VIDEO, true)
            segmentDurationMs = intent.getLongExtra(EXTRA_SEGMENT_DURATION_MS, 30000L)
            
            val notification = createNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
                startForeground(NOTIFICATION_ID, notification, foregroundServiceType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            
            if (!isRecordingRequested) {
                isRecordingRequested = true
                wakeLock?.acquire(60 * 60 * 1000L /* 1 hour max */)
                startRecording()
            }
        } else if (intent?.action == ACTION_STOP_RECORDING) {
            stopServiceInternal()
        }
        return START_STICKY
    }

    private fun stopServiceInternal() {
        isRecordingRequested = false
        stopRecording()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            
            val recorder = Recorder.Builder().build()
            videoCapture = VideoCapture.withOutput(recorder)
            
            preview = CameraPreview.Builder().build().apply {
                cachedSurfaceProvider?.let { setSurfaceProvider(it) }
            }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    videoCapture
                )
            } catch (exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    fun setSurfaceProvider(surfaceProvider: CameraPreview.SurfaceProvider?) {
        cachedSurfaceProvider = surfaceProvider
        preview?.surfaceProvider = surfaceProvider
    }

    private fun startRecording() {
        if (!isRecordingRequested) return
        
        videoCapture?.let { vc ->
            val name = "ImBeingArrested-" + System.currentTimeMillis() + ".mp4"
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/ImBeingArrested")
                }
            }

            val mediaStoreOutputOptions = MediaStoreOutputOptions
                .Builder(contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                .setContentValues(contentValues)
                .build()

            var currentRecording: Recording? = null
            
            currentRecording = vc.output
                .prepareRecording(this, mediaStoreOutputOptions)
                .start(ContextCompat.getMainExecutor(this)) { recordEvent ->
                    when (recordEvent) {
                        is VideoRecordEvent.Start -> {
                            Log.d(TAG, "Recording started")
                            if (segmentVideo) {
                                Handler(Looper.getMainLooper()).postDelayed({
                                    if (isRecordingRequested && recording == currentRecording) {
                                        recording?.stop()
                                    }
                                }, segmentDurationMs)
                            }
                        }
                        is VideoRecordEvent.Finalize -> {
                            if (!recordEvent.hasError()) {
                                val msg = "Video capture succeeded: ${recordEvent.outputResults.outputUri}"
                                Log.d(TAG, msg)
                            } else {
                                Log.e(TAG, "Video capture ends with error: ${recordEvent.error}")
                            }
                            
                            if (isRecordingRequested && segmentVideo) {
                                startRecording()
                            }
                        }
                    }
                }
            recording = currentRecording
        }
    }

    private fun stopRecording() {
        recording?.stop()
        recording = null
    }

    override fun onDestroy() {
        super.onDestroy()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        cameraExecutor.shutdown()
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return binder
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Emergency Recording Active")
            .setContentText("Recording is running in the background.")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Emergency Recording Service Channel",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    companion object {
        private const val TAG = "RecordingService"
        private const val CHANNEL_ID = "RecordingServiceChannel"
        private const val NOTIFICATION_ID = 1
        const val ACTION_START_RECORDING = "ACTION_START_RECORDING"
        const val ACTION_STOP_RECORDING = "ACTION_STOP_RECORDING"
        const val EXTRA_SEGMENT_VIDEO = "EXTRA_SEGMENT_VIDEO"
        const val EXTRA_SEGMENT_DURATION_MS = "EXTRA_SEGMENT_DURATION_MS"
    }
}
