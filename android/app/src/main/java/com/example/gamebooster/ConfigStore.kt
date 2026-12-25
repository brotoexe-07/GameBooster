package com.example.gamebooster

import android.content.Context
import org.json.JSONObject

object ConfigStore {
    fun file(ctx: Context) = "${ctx.filesDir}/config.json"

    fun read(ctx: Context): JSONObject {
        val s = RustCore.loadConfig(file(ctx))
        return try { JSONObject(s) } catch (e: Exception) { JSONObject() }
    }

    fun write(ctx: Context, obj: JSONObject) {
        RustCore.saveConfig(file(ctx), obj.toString())
    }
}
