package com.phantom.clicker.service

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import androidx.core.app.NotificationCompat
import com.phantom.clicker.R
import com.phantom.clicker.ui.MainActivity
import kotlin.math.max

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var panelView: View? = null
    private var triggerView: View? = null

    private var isClicking = false
    private var cps = 15
    private var clickThread: Thread? = null

    private var panelParams: WindowManager.LayoutParams? = null
    private var triggerParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(1, createNotification())
        showPanel()
        showTriggerZone()
    }

    private fun createNotification(): Notification {
        val channelId = "overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Melody Player", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Melody Player")
            .setContentText("Работает в фоне")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(
                PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            )
            .build()
    }

    private fun showPanel() {
        val inflater = LayoutInflater.from(this)
        panelView = inflater.inflate(R.layout.overlay_panel, null)

        panelParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 180
        }

        val btnStart = panelView!!.findViewById<Button>(R.id.btnStartStop)
        val btnClose = panelView!!.findViewById<Button>(R.id.btnClosePanel)
        val btnHide = panelView!!.findViewById<Button>(R.id.btnHidePanel)
        val seekCps = panelView!!.findViewById<SeekBar>(R.id.seekCps)
        val tvCps = panelView!!.findViewById<TextView>(R.id.tvCps)
        val seekAlpha = panelView!!.findViewById<SeekBar>(R.id.seekAlpha)
        val seekSize = panelView!!.findViewById<SeekBar>(R.id.seekSize)

        seekCps.max = 120
        seekCps.progress = cps
        tvCps.text = "CPS: $cps"

        seekCps.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                cps = max(1, progress)
                tvCps.text = "CPS: $cps"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekAlpha.max = 100
        seekAlpha.progress = 75
        seekAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                triggerView?.alpha = progress / 100f
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekSize.max = 300
        seekSize.progress = 150
        seekSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val size = max(80, progress)
                triggerParams?.width = size
                triggerParams?.height = size
                triggerView?.let { windowManager.updateViewLayout(it, triggerParams) }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnStart.setOnClickListener {
            if (isClicking) {
                stopClicking()
                btnStart.text = "Старт"
            } else {
                startClicking()
                btnStart.text = "Стоп"
            }
        }

        btnHide.setOnClickListener {
            panelView?.visibility = View.GONE
        }

        btnClose.setOnClickListener {
            stopSelf()
        }

        panelView!!.setOnTouchListener(DragTouchListener(panelParams!!))
        windowManager.addView(panelView, panelParams)
    }

    private fun showTriggerZone() {
        val inflater = LayoutInflater.from(this)
        triggerView = inflater.inflate(R.layout.trigger_zone, null)

        triggerParams = WindowManager.LayoutParams(
            150, 150,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 280
            y = 550
        }

        triggerView!!.setOnTouchListener(DragTouchListener(triggerParams!!))
        windowManager.addView(triggerView, triggerParams)
    }

    private inner class DragTouchListener(private val params: WindowManager.LayoutParams) : View.OnTouchListener {
        private var initialX = 0
        private var initialY = 0
        private var initialTouchX =
