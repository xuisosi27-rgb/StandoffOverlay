package com.example.standoffoverlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import rikka.shizuku.Shizuku

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var overlayView: View

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundNotification()
        createOverlay()
    }

    private fun startForegroundNotification() {
        val channelId = "overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            Notification.Builder(this)
        }
            .setContentTitle("Standoff Overlay")
            .setContentText("Оверлей активен")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()

        startForeground(1, notification)
    }

    private fun createOverlay() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(140, 20, 28, 38))
            setPadding(12, 8, 12, 8)
        }

        val btnStop = Button(this).apply {
            text = "STOP"
            setOnClickListener { stopSelf() }
        }

        val btnTest = Button(this).apply {
            text = "TEST SWIPE"
            setOnClickListener {
                try {
                    if (Shizuku.pingBinder()) {
                        Shizuku.newProcess(
                            arrayOf("sh", "-c", "input swipe 500 500 500 500 10"),
                            null,
                            null
                        ).waitFor()
                        Toast.makeText(this@OverlayService, "Swipe OK", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@OverlayService, "Shizuku не запущен", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@OverlayService, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        panel.addView(btnStop)
        panel.addView(btnTest)

        val fovView = object : View(this) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 80, 200, 255)
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val cx = width / 2f
                val cy = height / 2f
                val r = 140f
                canvas.drawCircle(cx, cy, r, paint)
                canvas.drawLine(cx - 18f, cy, cx + 18f, cy, paint)
                canvas.drawLine(cx, cy - 18f, cx, cy + 18f, paint)
            }
        }

        root.addView(panel)
        root.addView(
            fovView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        overlayView = root
        wm.addView(overlayView, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::overlayView.isInitialized) {
            wm.removeView(overlayView)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
