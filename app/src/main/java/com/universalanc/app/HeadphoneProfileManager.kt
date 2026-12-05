package com.universalanc.app

import android.content.Context
import org.json.JSONObject
import java.io.IOException

data class HeadphoneProfile(
    val id: String,
    val name: String,
    val brand: String,
    val type: String,
    val target: String = "",
    val eqBands10: IntArray = IntArray(10) { 0 },
    val peqBands: List<PeqBand> = emptyList()
)

data class PeqBand(
    val type: String,
    val fc: Float,
    val q: Float,
    val gain: Float
)

class HeadphoneProfileManager(private val context: Context) {

    private val profiles = mutableListOf<HeadphoneProfile>()
    private var loaded = false

    fun loadProfiles() {
        if (loaded) return
        try {
            val indexJson = readAsset("headphone_profiles/profiles_index.json")
            val index = JSONObject(indexJson)
            val arr = index.getJSONArray("profiles")
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val profile = loadProfile(id)
                if (profile != null) profiles.add(profile)
            }
            loaded = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadProfile(id: String): HeadphoneProfile? {
        return try {
            val json = readAsset("headphone_profiles/$id.json")
            val obj = JSONObject(json)
            val bands = obj.optJSONArray("eq_bands_10")
            val eqBands = IntArray(10) { i ->
                bands?.optInt(i, 0) ?: 0
            }
            val peqArr = obj.optJSONArray("bands")
            val peqList = mutableListOf<PeqBand>()
            if (peqArr != null) {
                for (i in 0 until peqArr.length()) {
                    val b = peqArr.getJSONObject(i)
                    peqList.add(PeqBand(
                        type = b.optString("type", "peaking"),
                        fc = b.optDouble("fc", 1000.0).toFloat(),
                        q = b.optDouble("q", 1.0).toFloat(),
                        gain = b.optDouble("gain", 0.0).toFloat()
                    ))
                }
            }
            HeadphoneProfile(
                id = id,
                name = obj.optString("name", id),
                brand = obj.optString("brand", ""),
                type = obj.optString("type", "over-ear"),
                target = obj.optString("target", ""),
                eqBands10 = eqBands,
                peqBands = peqList
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getProfiles(): List<HeadphoneProfile> = profiles

    fun getProfile(id: String): HeadphoneProfile? = profiles.find { it.id == id }

    private fun readAsset(path: String): String {
        return context.assets.open(path).bufferedReader().use { it.readText() }
    }
}