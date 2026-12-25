package com.example.gamebooster

object FpsSource {
    /** Cached: does this device have a working `su`? */
    val hasSu: Boolean by lazy {
        try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", "id")).waitFor() == 0
        } catch (e: Exception) { false }
    }

    /** Returns FPS, or -1f when root is unavailable / no surface data. */
    fun read(): Float {
        if (!hasSu) return -1f
        return try {
            val p = Runtime.getRuntime().exec(
                arrayOf("su", "-c", "dumpsys SurfaceFlinger --latency")
            )
            val out = p.inputStream.bufferedReader().readText()
            RustCore.parseFps(out)
        } catch (e: Exception) { -1f }
    }
}
