package com.example.ran_training.ui.settings

import android.content.Context

/**
 * Lightweight local store persisting cell-level error indices per sessionId
 * for post-session interactive matrix review and row-level fatigue heatmaps
 * without altering the Room v1 schema.
 */
class SessionDetailStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveErrorCellIndices(sessionId: Long, indices: Set<Int>) {
        val encoded = indices.sorted().joinToString(",")
        prefs.edit().putString(keyFor(sessionId), encoded).apply()
    }

    fun getErrorCellIndices(sessionId: Long): Set<Int> {
        val raw = prefs.getString(keyFor(sessionId), null).orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    fun getAllErrorCellIndices(): Map<Long, Set<Int>> {
        val result = mutableMapOf<Long, Set<Int>>()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(PREFIX) && value is String && value.isNotBlank()) {
                val id = key.removePrefix(PREFIX).toLongOrNull() ?: return@forEach
                val indices = value.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                if (indices.isNotEmpty()) {
                    result[id] = indices
                }
            }
        }
        return result
    }

    companion object {
        private const val PREFS_NAME = "ran_session_details"
        private const val PREFIX = "err_cells_"
        private fun keyFor(sessionId: Long) = "$PREFIX$sessionId"
    }
}
