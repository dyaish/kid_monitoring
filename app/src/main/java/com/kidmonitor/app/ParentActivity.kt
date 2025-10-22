package com.kidmonitor.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.kidmonitor.app.databinding.ActivityParentBinding
import com.kidmonitor.app.network.NetworkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ParentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityParentBinding
    private var networkManager: NetworkManager? = null
    private var audioTrack: AudioTrack? = null
    private var isListening = false
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityParentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViews()
        initializeAudioTrack()
    }

    private fun setupViews() {
        binding.btnStartListening.setOnClickListener {
            if (isListening) {
                stopListening()
            } else {
                showConnectionDialog()
            }
        }
    }

    private fun showConnectionDialog() {
        val editText = android.widget.EditText(this).apply {
            hint = "Enter 6-digit pairing code"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(android.text.InputFilter.LengthFilter(6))
        }

        AlertDialog.Builder(this)
            .setTitle("Connect to Child Device")
            .setMessage("Enter the 6-digit pairing code shown on the child device")
            .setView(editText)
            .setPositiveButton("Connect") { _, _ ->
                val pairingCode = editText.text.toString()
                if (pairingCode.length == 6) {
                    startListening(pairingCode)
                } else {
                    Toast.makeText(this, "Please enter a valid 6-digit code", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun initializeAudioTrack() {
        val bufferSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT
        )

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AUDIO_FORMAT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(CHANNEL_CONFIG)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun startListening(pairingCode: String) {
        scope.launch {
            try {
                binding.btnStartListening.isEnabled = false
                binding.tvStatus.text = "Connecting to relay server..."

                // Use the relay server URL - update this with your server
                networkManager = NetworkManager(
                    NetworkManager.DEFAULT_RELAY_SERVER,
                    isParent = true
                )

                networkManager?.setAudioDataCallback { audioData ->
                    playAudioData(audioData)
                }

                networkManager?.setConnectionStatusCallback { isConnected, message ->
                    scope.launch(Dispatchers.Main) {
                        binding.tvStatus.text = message
                        if (message.contains("child joined") || message.contains("Connected")) {
                            Toast.makeText(
                                this@ParentActivity,
                                "Connected! Listening to child device",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                networkManager?.connectAsParent(pairingCode)

                audioTrack?.play()
                isListening = true

                withContext(Dispatchers.Main) {
                    binding.btnStartListening.text = "Stop Listening"
                    binding.btnStartListening.isEnabled = true
                    binding.tvStatus.text = "Connected - Waiting for child device (Code: $pairingCode)"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.btnStartListening.isEnabled = true
                    binding.tvStatus.text = "Connection failed"
                    Toast.makeText(
                        this@ParentActivity,
                        "Connection failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun playAudioData(audioData: ByteArray) {
        audioTrack?.write(audioData, 0, audioData.size)
    }

    private fun stopListening() {
        scope.launch {
            binding.btnStartListening.isEnabled = false

            audioTrack?.stop()
            networkManager?.disconnect()
            networkManager = null

            isListening = false

            withContext(Dispatchers.Main) {
                binding.btnStartListening.text = "Start Listening"
                binding.btnStartListening.isEnabled = true
                binding.tvStatus.text = "Disconnected"
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopListening()
        audioTrack?.release()
        audioTrack = null
        scope.cancel()
    }
}
