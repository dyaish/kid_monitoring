package com.kidmonitor.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.kidmonitor.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViews()
    }

    private fun setupViews() {
        binding.btnParentMode.setOnClickListener {
            startActivity(Intent(this, ParentActivity::class.java))
        }

        binding.btnChildMode.setOnClickListener {
            startActivity(Intent(this, ChildActivity::class.java))
        }
    }
}
