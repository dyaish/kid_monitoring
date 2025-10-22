package com.kidmonitor.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.kidmonitor.app.databinding.ActivityChildBinding
import com.kidmonitor.app.services.AudioStreamService
import kotlin.random.Random

class ChildActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChildBinding
    private var isServiceRunning = false
    private var pairingCode: String = ""

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show()
            updatePermissionStatus()
        } else {
            Toast.makeText(
                this,
                "Some permissions were denied. App may not work correctly.",
                Toast.LENGTH_LONG
            ).show()
            updatePermissionStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChildBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViews()
        checkAndRequestPermissions()
        generatePairingCode()
    }

    private fun setupViews() {
        binding.btnRequestPermissions.setOnClickListener {
            checkAndRequestPermissions()
        }

        binding.btnToggleService.setOnClickListener {
            if (isServiceRunning) {
                stopAudioService()
            } else {
                if (checkPermissions()) {
                    startAudioService()
                } else {
                    Toast.makeText(
                        this,
                        "Please grant all permissions first",
                        Toast.LENGTH_SHORT
                    ).show()
                    checkAndRequestPermissions()
                }
            }
        }

        binding.btnGenerateNewCode.setOnClickListener {
            if (!isServiceRunning) {
                generatePairingCode()
            } else {
                Toast.makeText(
                    this,
                    "Stop the service first to generate a new code",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun generatePairingCode() {
        // Generate a random 6-digit code
        pairingCode = Random.nextInt(100000, 999999).toString()
        binding.tvPairingCode.text = pairingCode
        binding.tvInstructions.text = "Share this code with the parent device to connect"
    }

    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.INTERNET,
            Manifest.permission.ACCESS_NETWORK_STATE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            permissions.add(Manifest.permission.FOREGROUND_SERVICE)
        }

        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isEmpty()) {
            Toast.makeText(this, "All permissions already granted", Toast.LENGTH_SHORT).show()
            updatePermissionStatus()
        } else {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    private fun checkPermissions(): Boolean {
        val recordAudio = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val internet = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.INTERNET
        ) == PackageManager.PERMISSION_GRANTED

        return recordAudio && internet
    }

    private fun updatePermissionStatus() {
        val hasAllPermissions = checkPermissions()
        binding.tvPermissionStatus.text = if (hasAllPermissions) {
            "All permissions granted ✓"
        } else {
            "Permissions needed - Click 'Request Permissions'"
        }
        binding.btnToggleService.isEnabled = hasAllPermissions
    }

    private fun startAudioService() {
        val serviceIntent = Intent(this, AudioStreamService::class.java).apply {
            putExtra("PAIRING_CODE", pairingCode)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        isServiceRunning = true
        binding.btnToggleService.text = "Stop Service"
        binding.tvServiceStatus.text = "Service Running - Parent can now connect using code: $pairingCode"
        binding.btnGenerateNewCode.isEnabled = false
    }

    private fun stopAudioService() {
        val serviceIntent = Intent(this, AudioStreamService::class.java)
        stopService(serviceIntent)

        isServiceRunning = false
        binding.btnToggleService.text = "Start Service"
        binding.tvServiceStatus.text = "Service Stopped"
        binding.btnGenerateNewCode.isEnabled = true
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isServiceRunning) {
            stopAudioService()
        }
    }
}
