package com.example.gamebooster

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var ball: FrameLayout
    private lateinit var panel: LinearLayout
    private var fpsView: TextView? = null

    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForegroundNotification()
        buildBall()
        buildPanel()
    }

    private fun startForegroundNotification() {
        val ch = NotificationChannel("gb", "Game Booster", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        val n = Notification.Builder(this, "gb")
            .setContentTitle("Game Booster running")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .build()
        startForeground(1, n)
    }

    private fun baseParams(flags: Int) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        flags,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 80; y = 300
    }

    // ---- floating launcher ball ----
    private fun buildBall() {
        ball = FrameLayout(this)
        val tv = TextView(this).apply {
            text = "⚡"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.parseColor("#CC1E90FF"))
        }
        ball.addView(tv)

        val p = baseParams(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        )
        var dx = 0f; var dy = 0f
        ball.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    dx = ev.rawX - p.x; dy = ev.rawY - p.y; false
                }
                MotionEvent.ACTION_MOVE -> {
                    p.x = (ev.rawX - dx).toInt()
                    p.y = (ev.rawY - dy).toInt()
                    wm.updateViewLayout(ball, p)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    panel.visibility =
                        if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    true
                }
                else -> false
            }
        }
        wm.addView(ball, p)
    }

    // ---- boost panel ----
    private fun buildPanel() {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E6000000"))
            setPadding(20, 20, 20, 20)
            visibility = View.GONE
        }
        val p = baseParams(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        )
        p.x = 80; p.y = 440

        fun btn(label: String, onClick: (View) -> Unit) {
            val b = Button(this)
            b.text = label
            b.setOnClickListener(onClick)
            panel.addView(b)
        }

        btn("🚀 BOOST NOW") { BoostEngine.boost(this) }
        btn("🎯 Macro key setup") { MacroService.requestOpenEditor(this) }
        btn("📈 FPS on/off") { toggleFps() }
        btn("✖ Close") { panel.visibility = View.GONE }

        wm.addView(panel, p)
    }

    private fun toggleFps() {
        fpsView?.let { wm.removeView(it); fpsView = null; return }

        val tv = TextView(this).apply {
            setTextColor(Color.parseColor("#00FF88"))
            setBackgroundColor(Color.parseColor("#AA000000"))
            setPadding(12, 6, 12, 6)
            text = "FPS --"
            textSize = 13f
        }
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20; y = 40
        }
        wm.addView(tv, p)
        fpsView = tv

        val tick = object : Runnable {
            override fun run() {
                val view = fpsView
                if (view == null) return
                Thread {
                    val fps = FpsSource.read()
                    handler.post {
                        view.text = if (fps < 0) "FPS -- (root needed)" else "FPS %.0f".format(fps)
                    }
                }.start()
                handler.postDelayed(this, 500)
            }
        }
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try { wm.removeView(ball) } catch (_: Exception) {}
        try { wm.removeView(panel) } catch (_: Exception) {}
        fpsView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        super.onDestroy()
    }
}
