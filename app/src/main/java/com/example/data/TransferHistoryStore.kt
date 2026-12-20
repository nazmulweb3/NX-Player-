package com.example.data

import android.content.Context
import com.example.model.TransferHistoryEntry
import com.example.model.TransferPayloadType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent SharedPreferences store for P2P Sent & Received Transfer History.
 */
object TransferHistoryStore {
    private const val PREFS_NAME = "nx_transfer_history_prefs"
    private const val KEY_ENTRIES = "history_json_v1"
    private const val MAX_HISTORY = 250

    private val _history = MutableStateFlow<List<TransferHistoryEntry>>(emptyList())
    val history: StateFlow<List<TransferHistoryEntry>> = _history.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val raw = runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_ENTRIES, null)
            }.getOrNull()
            _history.value = parse(raw)
            loaded = true
        }
    }

    fun record(context: Context, entry: TransferHistoryEntry) {
        ensureLoaded(context)
        val updated = (listOf(entry) + _history.value.filterNot { it.id == entry.id && it.isSent == entry.isSent })
            .take(MAX_HISTORY)
        _history.value = updated
        persist(context, updated)
    }

    fun remove(context: Context, id: String, isSent: Boolean) {
        ensureLoaded(context)
        val updated = _history.value.filterNot { it.id == id && it.isSent == isSent }
        _history.value = updated
        persist(context, updated)
    }

    fun clearAll(context: Context) {
        ensureLoaded(context)
        _history.value = emptyList()
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ENTRIES)
                .apply()
        }
    }

    private fun persist(context: Context, list: List<TransferHistoryEntry>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("fileName", e.fileName)
                        put("sizeBytes", e.sizeBytes)
                        put("avgSpeedMbps", e.avgSpeedMbps)
                        put("payloadType", e.payloadType.id)
                        put("isSent", e.isSent)
                        put("timestampMs", e.timestampMs)
                        put("localUriString", e.localUriString ?: "")
                        put("localFilePath", e.localFilePath ?: "")
                        put("mimeType", e.mimeType)
                    }
                )
            }
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ENTRIES, arr.toString())
                .apply()
        }
    }

    private fun parse(raw: String?): List<TransferHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val fileName = obj.optString("fileName").ifBlank { continue }
                    add(
                        TransferHistoryEntry(
                            id = obj.optString("id", "$i-$fileName"),
                            fileName = fileName,
                            sizeBytes = obj.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                            avgSpeedMbps = obj.optDouble("avgSpeedMbps", 0.0).coerceAtLeast(0.0),
                            payloadType = TransferPayloadType.fromId(obj.optString("payloadType")),
                            isSent = obj.optBoolean("isSent", false),
                            timestampMs = obj.optLong("timestampMs", 0L),
                            localUriString = obj.optString("localUriString").takeIf { it.isNotBlank() },
                            localFilePath = obj.optString("localFilePath").takeIf { it.isNotBlank() },
                            mimeType = obj.optString("mimeType", "*/*")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
