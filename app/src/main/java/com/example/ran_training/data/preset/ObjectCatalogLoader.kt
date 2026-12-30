package com.example.ran_training.data.preset

import android.content.Context
import com.example.ran_training.domain.model.StimulusObject
import org.json.JSONArray

/**
 * Loads the curated offline catalog of 1,000+ distinct object stimuli (Emoji + OpenMoji 72x72 PNGs)
 * from `assets/objects_catalog.json`, caching the parsed list in memory.
 */
class ObjectCatalogLoader(
    private val context: Context?
) {
    @Volatile
    private var cachedObjects: List<StimulusObject>? = null

    fun loadAllObjects(): List<StimulusObject> {
        cachedObjects?.let { return it }
        synchronized(this) {
            cachedObjects?.let { return it }
            val loaded = parseFromAssets() ?: BuiltInStimulusPresets.objects
            cachedObjects = loaded
            return loaded
        }
    }

    private fun parseFromAssets(): List<StimulusObject>? {
        val ctx = context ?: return null
        return runCatching {
            val rawJson = ctx.assets.open(CATALOG_ASSET_PATH).bufferedReader().use { it.readText() }
            val array = JSONArray(rawJson)
            val result = ArrayList<StimulusObject>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.getString("id")
                val emoji = obj.getString("emoji")
                val hexcode = obj.getString("hexcode")
                val nameEn = obj.getString("nameEn")
                val nameRu = obj.optString("nameRu", nameEn).ifBlank { nameEn }
                val group = obj.optString("group", "objects")
                result.add(
                    StimulusObject(
                        id = id,
                        labelEn = nameEn,
                        labelRu = nameRu,
                        iconKey = hexcode,
                        emoji = emoji,
                        assetFileName = "objects/$hexcode.png",
                        group = group
                    )
                )
            }
            result.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    companion object {
        const val CATALOG_ASSET_PATH = "objects_catalog.json"
    }
}
