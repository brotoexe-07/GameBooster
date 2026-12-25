package com.example.gamebooster

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setContentView(root)

        fun add(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label
                setOnClickListener { action() }
            })
        }

        add("1. Allow overlay") {
            startActivity(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ))
        }

        add("2. Enable accessibility (for macros)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        add("3. Start booster overlay") {
            startService(Intent(this, OverlayService::class.java))
        }

        add("4. Record a macro") {
            startActivity(Intent(this, MacroRecorderActivity::class.java))
        }

        add("Notify permission (Android 13+)") {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
            }
        }

        root.addView(TextView(this).apply {
            text = "Rust core v${RustCore.version()}"
            setPadding(24, 24, 24, 24)
        })
    }
}
