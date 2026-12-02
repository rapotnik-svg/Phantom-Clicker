package com.phantom.clicker.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.phantom.clicker.databinding.ActivityMainBinding
import com.phantom.clicker.service.OverlayService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val SECRET_KEY = "FESERBOYBUST"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Долгое нажатие на название открывает ввод ключа
        binding.tvAppTitle.setOnLongClickListener {
            binding.layoutSecret.visibility = View.VISIBLE
            true
        }

        binding.btnUnlock.setOnClickListener {
            val entered = binding.etSecretKey.text.toString().trim()
            if (entered == SECRET_KEY) {
                openMacro()
            } else {
                Toast.makeText(this, "Неверный ключ", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCloseSecret.setOnClickListener {
            binding.layoutSecret.visibility = View.GONE
            binding.etSecretKey.setText("")
        }
    }

    private fun openMacro() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Сначала выдай разрешение на оверлей", Toast.LENGTH_LONG).show()
            return
        }

        val intent = Intent(this, OverlayService::class.java)
        startForegroundService(intent)
        Toast.makeText(this, "Макрос запущен", Toast.LENGTH_SHORT).show()
        finish()
    }
}
