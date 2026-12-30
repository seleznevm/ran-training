package com.example.ran_training.ui.components

import androidx.annotation.DrawableRes
import com.example.ran_training.R

/**
 * Single centralized registry mapping domain [com.example.ran_training.domain.model.StimulusObject.iconKey]
 * values to clean VectorDrawable resources.
 */
object ObjectIconRegistry {

    private val iconMap: Map<String, Int> = mapOf(
        "house" to R.drawable.ic_obj_house,
        "cat" to R.drawable.ic_obj_cat,
        "sun" to R.drawable.ic_obj_sun,
        "apple" to R.drawable.ic_obj_apple,
        "car" to R.drawable.ic_obj_car,
        "ball" to R.drawable.ic_obj_ball,
        "fish" to R.drawable.ic_obj_fish,
        "key" to R.drawable.ic_obj_key,
        "book" to R.drawable.ic_obj_book,
        "cup" to R.drawable.ic_obj_cup
    )

    @DrawableRes
    fun drawableFor(iconKey: String): Int =
        iconMap[iconKey.lowercase()] ?: R.drawable.ic_obj_ball

    val supportedKeys: Set<String>
        get() = iconMap.keys
}
