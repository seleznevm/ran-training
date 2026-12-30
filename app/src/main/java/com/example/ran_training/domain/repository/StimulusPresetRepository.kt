package com.example.ran_training.domain.repository

import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import kotlinx.coroutines.flow.Flow

/**
 * Provides standardized built-in RAN/RAS/Stroop stimulus presets and user-defined custom sets.
 */
interface StimulusPresetRepository {
    fun getLetters(language: StimulusLanguage, setSize: Int): List<StimulusItem.Letter>

    fun getDigits(setSize: Int): List<StimulusItem.Digit>

    fun getColors(palette: ColorPaletteType, setSize: Int): List<StimulusItem.ColorPatch>

    fun getObjects(language: StimulusLanguage, setSize: Int): List<StimulusItem.ObjectIcon>

    /**
     * Returns the full offline catalog of distinct objects (1,000+ OpenMoji/Emoji items when available).
     */
    fun getAllObjects(language: StimulusLanguage): List<StimulusItem.ObjectIcon> =
        getObjects(language, 10)

    fun getStroopColors(palette: ColorPaletteType, setSize: Int): List<StimulusColor>

    fun observeCustomSets(profileId: Long? = null): Flow<List<CustomStimulusSet>>

    suspend fun getCustomSetById(id: Long): CustomStimulusSet?

    suspend fun saveCustomSet(customSet: CustomStimulusSet): Long

    suspend fun deleteCustomSet(id: Long)
}
