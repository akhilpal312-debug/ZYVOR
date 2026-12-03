package com.akhilpal.zyvor.tv

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Result of a single provider health check. */
data class ProviderHealth(
    val ok: Boolean,
    val message: String,
    val error: String,
    val at: Long,
    val features: String,
)

/**
 * Stores the last health-check outcome per provider so diagnostics survive a
 * restart. Nothing is ever optimistically stored as healthy: a record only
 * exists after a real check ran.
 */
class ProviderHealthStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("provider-health", Context.MODE_PRIVATE)

    fun all(): Map<String, ProviderHealth> = runCatching {
        val raw = prefs.getString(KEY, "{}") ?: "{}"
        val json = JSONObject(raw)
        buildMap {
            json.keys().forEach { key ->
                json.optJSONObject(key)?.let { entry ->
                    put(
                        key,
                        ProviderHealth(
                            ok = entry.optBoolean("ok"),
                            message = entry.optString("message"),
                            error = entry.optString("error"),
                            at = entry.optLong("at"),
                            features = entry.optString("features"),
                        ),
                    )
                }
            }
        }
    }.getOrDefault(emptyMap())

    fun put(key: String, health: ProviderHealth): Map<String, ProviderHealth> {
        val current = all().toMutableMap()
        current[key] = health
        prefs.edit().putString(KEY, JSONObject().apply {
            current.forEach { (providerKey, value) ->
                put(providerKey, JSONObject()
                    .put("ok", value.ok)
                    .put("message", value.message)
                    .put("error", value.error)
                    .put("at", value.at)
                    .put("features", value.features))
            }
        }.toString()).apply()
        return current
    }

    fun clear(): Map<String, ProviderHealth> {
        prefs.edit().remove(KEY).apply()
        return emptyMap()
    }

    fun exportJson(): String = JSONArray().apply {
        all().forEach { (key, value) ->
            put(JSONObject()
                .put("provider", key)
                .put("ok", value.ok)
                .put("message", value.message)
                .put("error", value.error)
                .put("checkedAt", value.at)
                .put("features", value.features))
        }
    }.toString()

    companion object {
        private const val KEY = "results"
    }
}
