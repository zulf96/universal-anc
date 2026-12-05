package com.universalanc.app

import android.content.Context
import android.content.SharedPreferences

class PresetManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("universal_anc_prefs", Context.MODE_PRIVATE)

    fun saveInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    fun getInt(key: String, default: Int = 0) = prefs.getInt(key, default)

    fun saveFloat(key: String, value: Float) = prefs.edit().putFloat(key, value).apply()
    fun getFloat(key: String, default: Float = 0f) = prefs.getFloat(key, default)

    fun saveBool(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    fun getBool(key: String, default: Boolean = false) = prefs.getBoolean(key, default)

    fun saveString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    fun getString(key: String, default: String = "") = prefs.getString(key, default) ?: default

    fun saveEqBands(levels: IntArray) {
        prefs.edit().putString("eq_bands", levels.joinToString(",")).apply()
    }

    fun getEqBands(): IntArray {
        val str = prefs.getString("eq_bands", null) ?: return IntArray(10) { 0 }
        return str.split(",").map { it.toIntOrNull() ?: 0 }.toIntArray()
    }

    fun savePresetName(name: String) = saveString("current_preset", name)
    fun getPresetName(): String = getString("current_preset", "FLAT")
}