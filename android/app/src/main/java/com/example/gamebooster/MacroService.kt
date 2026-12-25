package com.example.gamebooster

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import org.json.JSONObject

class MacroService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    companion object {
        @Volatile var instance: MacroService? = null
        @Volatile var currentPackage: String = ""
        @Volatile var macroEnabled: Boolean = true

        fun requestOpenEditor(ctx: android.content.Context) {
            ctx.startActivity(
                Intent(ctx, MacroRecorderActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    override fun onServiceConnected() {
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.toString()?.let { pkg ->
                if (pkg != currentPackage) {
                    currentPackage = pkg
                    applyProfile(pkg)
                }
            }
        }
    }

    private fun applyProfile(pkg: String) {
        val cfg = ConfigStore.read(this)
        val profiles = cfg.optJSONArray("profiles") ?: return
        for (i in 0 until profiles.length()) {
            val p = profiles.getJSONObject(i)
            if (p.optString("package") == pkg) {
                macroEnabled = p.optBoolean("macros_enabled", true)
            }
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!macroEnabled || event.action != KeyEvent.ACTION_DOWN) return false

        val cfg = ConfigStore.read(this)
        val macros = cfg.optJSONArray("macros") ?: return false
        for (i in 0 until macros.length()) {
            val m = macros.getJSONObject(i)
            if (m.optInt("keycode") == event.keyCode) {
                fireMacro(m)
                return true // consume the key, the game never sees it
            }
        }
        return false
    }

    private fun fireMacro(m: JSONObject) {
        val taps = m.optJSONArray("taps") ?: return
        var delay = 0L
        for (i in 0 until taps.length()) {
            val t = taps.getJSONObject(i)
            val x = t.optInt("x").toFloat()
            val y = t.optInt("y").toFloat()
            delay += t.optLong("delay_ms", 0)
            handler.postDelayed({ tap(x, y) }, delay)
        }
        if (m.optBoolean("repeat", false)) {
            val interval = m.optLong("repeat_ms", 100)
            handler.postDelayed({ fireMacro(m) }, delay + interval)
        }
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 40))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() {}
}
