package com.example.gamebooster

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fullscreen transparent recorder for one macro.
 * Tap anywhere to record a tap point (x, y, delay from the previous tap).
 * Press Back (or the DONE button) to bind it to a key and save.
 */
class MacroRecorderActivity : Activity() {

    private val taps = JSONArray()
    private var lastTime = 0L
    private var hint: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.parseColor("#33000000"))
        setContentView(root)

        val hintView = TextView(this).apply {
            text = "Tap anywhere to add a tap point.\nPress Back when done."
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.parseColor("#AA000000"))
            gravity = Gravity.CENTER
        }
        hint = hintView
        root.addView(hintView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = 60 })

        val done = Button(this).apply {
            text = "DONE"
            setOnClickListener { if (taps.length() > 0) askForKey() }
        }
        root.addView(done, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply { bottomMargin = 80 })

        root.setOnTouchListener { _, ev ->
            if (ev.action == MotionEvent.ACTION_UP) {
                val now = System.currentTimeMillis()
                val delay = if (lastTime == 0L) 0 else (now - lastTime).toInt()
                lastTime = now
                taps.put(JSONObject().apply {
                    put("x", ev.x.toInt())
                    put("y", ev.y.toInt())
                    put("delay_ms", delay)
                })
                hint?.text = "${taps.length()} tap(s) recorded.\nPress BACK when done."
            }
            true
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && taps.length() > 0) {
            askForKey()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun askForKey() {
        val input = EditText(this).apply {
            hint = "e.g. 32 (SPACE), 62 (MENU), 66 (ENTER)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        AlertDialog.Builder(this)
            .setTitle("Bind to keycode")
            .setMessage("Enter an Android keycode (KeyEvent.KEYCODE_*)")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val code = input.text.toString().toIntOrNull()
                if (code == null || code <= 0) {
                    Toast.makeText(this, "Need a number", Toast.LENGTH_SHORT).show()
                } else {
                    saveMacro(code)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveMacro(keycode: Int) {
        val ctx = applicationContext
        val cfg = ConfigStore.read(ctx)
        val macros = cfg.optJSONArray("macros") ?: JSONArray()

        val entry = JSONObject().apply {
            put("name", "macro_${keycode}")
            put("keycode", keycode)
            put("repeat", false)
            put("repeat_ms", 100)
            put("taps", taps)
        }
        macros.put(entry)
        cfg.put("macros", macros)
        ConfigStore.write(ctx, cfg)

        Toast.makeText(this, "Saved ${taps.length()} tap(s) on key $keycode", Toast.LENGTH_LONG).show()
        finish()
    }
}
