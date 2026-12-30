package com.example.ran_training.domain.generator

import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StimulusObject
import com.example.ran_training.domain.repository.StimulusPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HighVarietyObjectsGeneratorTest {

    private val largeCatalog: List<StimulusItem.ObjectIcon> = (1..1200).map { i ->
        StimulusItem.ObjectIcon(
            id = "object_obj_$i",
            stimulusObject = StimulusObject(
                id = "obj_$i",
                labelEn = "Object $i",
                labelRu = "Предмет $i",
                iconKey = "hex_$i",
                emoji = "🔹",
                assetFileName = "objects/hex_$i.png"
            )
        )
    }

    private val largePresetRepo = object : StimulusPresetRepository {
        override fun getLetters(language: StimulusLanguage, setSize: Int) = emptyList<StimulusItem.Letter>()
        override fun getDigits(setSize: Int) = emptyList<StimulusItem.Digit>()
        override fun getColors(palette: ColorPaletteType, setSize: Int) = emptyList<StimulusItem.ColorPatch>()
        override fun getObjects(language: StimulusLanguage, setSize: Int) = largeCatalog.take(setSize)
        override fun getAllObjects(language: StimulusLanguage) = largeCatalog
        override fun getStroopColors(palette: ColorPaletteType, setSize: Int) = emptyList<StimulusColor>()
        override fun observeCustomSets(profileId: Long?): Flow<List<CustomStimulusSet>> = flowOf(emptyList())
        override suspend fun getCustomSetById(id: Long): CustomStimulusSet? = null
        override suspend fun saveCustomSet(customSet: CustomStimulusSet): Long = 0L
        override suspend fun deleteCustomSet(id: Long) = Unit
    }

    private val generator = DefaultMatrixGenerator(largePresetRepo)

    @Test
    fun objectsMode_withLargeCatalog_hasMostlyUniqueItemsAndAtMost7Repeats() {
        for (seed in 1L..30L) {
            val config = MatrixConfig(
                category = StimulusCategory.OBJECTS,
                rows = 5,
                columns = 10,
                stimulusSetSize = 5,
                avoidVerticalAdjacency = true,
                seed = seed
            )
            val matrix = generator.generate(config)

            assertEquals(50, matrix.cells.size)

            val frequencies = matrix.cells.groupingBy { it.stimulus.equalityKey }.eachCount()
            val repeatedItems = frequencies.filterValues { it > 1 }
            val duplicateOccurrences = matrix.cells.size - frequencies.size

            assertTrue(
                "Expected at most 7 repeated items (seed=$seed), got ${repeatedItems.size}",
                repeatedItems.size <= DefaultMatrixGenerator.MAX_OBJECT_REPEATS_PER_GRID
            )
            assertTrue(
                "Expected at most 7 duplicate occurrences (seed=$seed), got $duplicateOccurrences",
                duplicateOccurrences <= DefaultMatrixGenerator.MAX_OBJECT_REPEATS_PER_GRID
            )
            assertTrue(
                "Expected majority unique (>= 43 of 50), got ${frequencies.size}",
                frequencies.size >= 43
            )
            assertTrue(
                "No object should repeat more than twice",
                frequencies.values.all { it <= 2 }
            )

            // Verify no adjacent duplicates horizontally or vertically
            for (r in 0 until config.rows) {
                for (c in 0 until config.columns) {
                    val cur = matrix.cellAt(r, c).stimulus.equalityKey
                    if (c + 1 < config.columns) {
                        assertNotEquals(cur, matrix.cellAt(r, c + 1).stimulus.equalityKey)
                    }
                    if (r + 1 < config.rows) {
                        assertNotEquals(cur, matrix.cellAt(r + 1, c).stimulus.equalityKey)
                    }
                }
            }
        }
    }

    @Test
    fun objectsMode_consecutiveSeeds_drawWidelyVariedObjectsFromLargeCatalog() {
        val m1 = generator.generate(MatrixConfig(category = StimulusCategory.OBJECTS, rows = 5, columns = 10, seed = 100L))
        val m2 = generator.generate(MatrixConfig(category = StimulusCategory.OBJECTS, rows = 5, columns = 10, seed = 200L))

        val set1 = m1.cells.map { it.stimulus.id }.toSet()
        val set2 = m2.cells.map { it.stimulus.id }.toSet()
        val overlap = set1.intersect(set2)

        assertTrue("Expected low overlap between random draws from 1200 objects, got ${overlap.size}", overlap.size < 15)
    }
}
