package com.example.ran_training.data.repository

import com.example.ran_training.data.local.db.dao.CustomStimulusSetDao
import com.example.ran_training.data.local.db.mapper.toDomain
import com.example.ran_training.data.local.db.mapper.toEntity
import com.example.ran_training.data.preset.BuiltInStimulusPresets
import com.example.ran_training.data.preset.ObjectCatalogLoader
import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.repository.StimulusPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StimulusPresetRepositoryImpl(
    private val customStimulusSetDao: CustomStimulusSetDao,
    private val objectCatalogLoader: ObjectCatalogLoader = ObjectCatalogLoader(null)
) : StimulusPresetRepository {

    override fun getLetters(
        language: StimulusLanguage,
        setSize: Int
    ): List<StimulusItem.Letter> {
        val pool = BuiltInStimulusPresets.lettersFor(language)
        val count = setSize.coerceIn(1, pool.size)
        return pool.take(count).map { symbol ->
            StimulusItem.Letter(
                id = "letter_${language.name.lowercase()}_$symbol",
                symbol = symbol
            )
        }
    }

    override fun getDigits(setSize: Int): List<StimulusItem.Digit> {
        val pool = BuiltInStimulusPresets.digits
        val count = setSize.coerceIn(1, pool.size)
        return pool.take(count).map { symbol ->
            StimulusItem.Digit(
                id = "digit_$symbol",
                symbol = symbol
            )
        }
    }

    override fun getColors(
        palette: ColorPaletteType,
        setSize: Int
    ): List<StimulusItem.ColorPatch> {
        val pool = BuiltInStimulusPresets.colorsFor(palette)
        val count = setSize.coerceIn(1, pool.size)
        return pool.take(count).map { color ->
            StimulusItem.ColorPatch(
                id = "color_${color.id}",
                color = color
            )
        }
    }

    override fun getObjects(
        language: StimulusLanguage,
        setSize: Int
    ): List<StimulusItem.ObjectIcon> {
        val pool = objectCatalogLoader.loadAllObjects()
        val count = setSize.coerceIn(1, pool.size)
        return pool.take(count).map { obj ->
            StimulusItem.ObjectIcon(
                id = "object_${obj.id}",
                stimulusObject = obj
            )
        }
    }

    override fun getAllObjects(language: StimulusLanguage): List<StimulusItem.ObjectIcon> =
        objectCatalogLoader.loadAllObjects().map { obj ->
            StimulusItem.ObjectIcon(
                id = "object_${obj.id}",
                stimulusObject = obj
            )
        }

    override fun getStroopColors(
        palette: ColorPaletteType,
        setSize: Int
    ): List<StimulusColor> {
        val pool = BuiltInStimulusPresets.colorsFor(palette)
        val count = setSize.coerceIn(1, pool.size)
        return pool.take(count)
    }

    override fun observeCustomSets(profileId: Long?): Flow<List<CustomStimulusSet>> =
        customStimulusSetDao.observeForProfile(profileId)
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun getCustomSetById(id: Long): CustomStimulusSet? =
        customStimulusSetDao.getById(id)?.toDomain()

    override suspend fun saveCustomSet(customSet: CustomStimulusSet): Long =
        customStimulusSetDao.insert(customSet.toEntity())

    override suspend fun deleteCustomSet(id: Long) {
        customStimulusSetDao.deleteById(id)
    }
}
