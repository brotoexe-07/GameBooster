package com.example.gamebooster

import android.app.ActivityManager
import android.content.Context
import android.widget.Toast

object BoostEngine {
    fun boost(ctx: Context) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val cfg = ConfigStore.read(ctx)

        val whitelist = cfg.optJSONArray("whitelist")?.let { arr ->
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } ?: emptySet()
        val self = ctx.packageName

        var killed = 0
        ctx.packageManager.getInstalledApplications(0).forEach { app ->
            val pkg = app.packageName
            if (pkg == self || pkg in whitelist || pkg.startsWith("android")) {
                return@forEach
            }
            try {
                am.killBackgroundProcesses(pkg)
                killed++
            } catch (_: Exception) {}
        }

        if (FpsSource.hasSu) {
            try {
                Runtime.getRuntime().exec(arrayOf(
                    "su", "-c",
                    "for c in /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor; do echo performance > \$c; done"
                ))
            } catch (_: Exception) {}
        }

        Toast.makeText(ctx, "Boosted — trimmed $killed background apps", Toast.LENGTH_SHORT).show()
    }
}
