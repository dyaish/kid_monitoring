package com.kidmonitor.app.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.kidmonitor.app.R
import com.kidmonitor.app.network.NetworkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AudioStreamService : Service() {

    private var audioRecord: AudioRecord? = null
    private var networkManager: NetworkManager? = null
    private var isRecording = false
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var pairingCode: String = ""

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "AudioStreamChannel"
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        pairingCode = intent?.getStringExtra("PAIRING_CODE") ?: ""

        if (pairingCode.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, createNotification())
        startAudioStreaming()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Audio Stream Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Streaming audio to parent device"
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Kid Monitor Active")
            .setContentText("Audio streaming with code: $pairingCode")
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun startAudioStreaming() {
        scope.launch {
            try {
                // Connect to relay server
                networkManager = NetworkManager(
                    NetworkManager.DEFAULT_RELAY_SERVER,
                    isParent = false
                )

                networkManager?.setConnectionStatusCallback { isConnected, message ->
                    println("Connection status: $message")
                    if (!isConnected) {
                        // If disconnected, try to reconnect or stop service
                        stopSelf()
                    }
                }

                networkManager?.connectAsChild(pairingCode)

                // Initialize audio recording
                val bufferSize = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT
                ) * 2

                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT,
                    bufferSize
                )

                audioRecord?.startRecording()
                isRecording = true

                val audioBuffer = ByteArray(bufferSize)

                // Continuous audio capture and streaming
                while (isRecording && networkManager?.isConnected() == true) {
                    val readResult = audioRecord?.read(audioBuffer, 0, audioBuffer.size) ?: 0

                    if (readResult > 0) {
                        // Send audio data to relay server
                        networkManager?.sendAudioData(audioBuffer.copyOf(readResult))
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                stopSelf()
            }
        }
    }

    private fun stopAudioStreaming() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        networkManager?.disconnect()
        networkManager = null
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAudioStreaming()
        scope.cancel()
    }
}
