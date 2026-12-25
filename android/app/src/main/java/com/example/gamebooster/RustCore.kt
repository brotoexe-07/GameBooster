package com.example.gamebooster

object RustCore {
    init { System.loadLibrary("gamebooster_core") }

    external fun loadConfig(path: String): String
    external fun saveConfig(path: String, json: String): Boolean
    external fun parseFps(sample: String): Float
    external fun version(): String
}
