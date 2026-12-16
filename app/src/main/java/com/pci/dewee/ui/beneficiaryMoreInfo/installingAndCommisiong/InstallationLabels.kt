package com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong

import android.content.Context
import android.util.Log
import com.pci.dewee.ui.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Installation form ke labels (questions), login wali language me.
 * Order: API (cache hoti hai) -> pichhli cache -> assets/installation_labels.json
 */
object InstallationLabels {

    /** Kisi key ka translation na mile to is language ka label. */
    const val DEFAULT_LANGUAGE = "English"

    /** User ki language khali ho to (baaki screens jaisa hi default). */
    private const val DEFAULT_USER_LANGUAGE = "Hindi"

    private const val FILE_NAME = "installation_labels.json"
    private const val TAG = "INSTALL_LABELS"

    /** API Odia ko "Odisha" aur Kannada ko "Karnatak" kehti hai, isliye naam/code dono map hote hain. */
    fun toApiLanguage(raw: String?): String = when (
        raw.orEmpty().ifBlank { DEFAULT_USER_LANGUAGE }.trim().lowercase()
    ) {
        "hindi", "hi", "हिंदी", "हिन्दी" -> "Hindi"
        "odisha", "odia", "oriya", "or", "ଓଡ଼ିଆ" -> "Odisha"
        "karnatak", "karnataka", "kannada", "kn", "ಕನ್ನಡ" -> "Karnatak"
        "marathi", "mr", "मराठी" -> "Marathi"
        else -> DEFAULT_LANGUAGE
    }

    /** Turant milne wale labels (offline bhi): pichhli API response, warna assets. */
    suspend fun loadLocal(context: Context, language: String): Map<String, String> =
        withContext(Dispatchers.IO) {
            try {
                val cache = File(context.filesDir, FILE_NAME)
                val cached = if (cache.exists()) parse(cache.readText(), language) else emptyMap()
                cached.ifEmpty {
                    parse(
                        context.assets.open(FILE_NAME).bufferedReader().use { it.readText() },
                        language
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "local labels load failed", e)
                emptyMap()
            }
        }

    /** API se naye labels. Fail ho to null (screen par purane labels hi rehte hain). */
    suspend fun fetch(context: Context, token: String, language: String): Map<String, String>? =
        withContext(Dispatchers.IO) {
            try {
                val response =
                    RetrofitClient.instance.getInstallationLabels(token, language).execute()
                val json = response.body()?.string()
                if (!response.isSuccessful || json.isNullOrBlank()) {
                    Log.e(TAG, "labels API failed: HTTP ${response.code()}")
                    return@withContext null
                }
                val labels = parse(json, language)
                if (labels.isEmpty()) return@withContext null
                File(context.filesDir, FILE_NAME).writeText(json)
                labels
            } catch (e: Exception) {
                Log.e(TAG, "labels API failed", e)
                null
            }
        }

    /**
     * key -> label. Pehle English, phir user ki language: "Yes / हाँ".
     * Language English ho ya translation khali ho to sirf English.
     */
    fun parse(json: String, language: String): Map<String, String> {
        val root = JSONObject(json)
        if (!root.optBoolean("Success")) return emptyMap()
        val data = root.optJSONArray("Data") ?: return emptyMap()

        val result = mutableMapOf<String, String>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            for (key in item.keys()) {
                val translations = item.optJSONObject(key) ?: continue
                val english = translations.text(DEFAULT_LANGUAGE)
                val local = translations.text(language)
                val label = when {
                    local.isEmpty() || local == english -> english
                    english.isEmpty() -> local
                    else -> "$english / $local"
                }
                if (label.isNotEmpty()) result[key] = label
            }
        }
        return result
    }

    /** Khali ya "null" text ko "" banata hai. */
    private fun JSONObject.text(language: String): String =
        optString(language).trim().takeIf { !it.equals("null", ignoreCase = true) }.orEmpty()
}