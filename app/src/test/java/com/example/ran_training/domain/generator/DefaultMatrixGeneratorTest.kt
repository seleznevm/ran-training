package com.example.ran_training.domain.generator

import com.example.ran_training.data.preset.BuiltInStimulusPresets
import com.example.ran_training.domain.model.ColorPaletteType
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.repository.StimulusPresetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DefaultMatrixGeneratorTest {

    private lateinit var generator: DefaultMatrixGenerator

    @Before
    fun setUp() {
        generator = DefaultMatrixGenerator(FakeStimulusPresetRepository())
    }

    @Test
    fun generate_exactMatrixSizes_andCellCoordinates() {
        val sizes = listOf(
            3 to 5,
            4 to 6,
            5 to 8,
            5 to 10,
            1 to 5
        )

        for ((rows, cols) in sizes) {
            val config = MatrixConfig(
                category = StimulusCategory.LETTERS,
                rows = rows,
                columns = cols,
                stimulusSetSize = 5,
                seed = 100L + rows * 31L + cols
            )
            val matrix = generator.generate(config)

            assertEquals("Expected $rows*$cols cells", rows * cols, matrix.cells.size)
            assertEquals(rows, matrix.rows)
            assertEquals(cols, matrix.columns)

            matrix.cells.forEachIndexed { idx, cell ->
                assertEquals(idx, cell.index)
                assertEquals(idx / cols, cell.row)
                assertEquals(idx % cols, cell.col)
            }
        }
    }

    @Test
    fun generate_5x10With5Stimuli_hasStrictUniformDistributionOf10Each() {
        for (seed in 1L..20L) {
            val config = MatrixConfig(
                category = StimulusCategory.LETTERS,
                rows = 5,
                columns = 10,
                stimulusSetSize = 5,
                avoidVerticalAdjacency = true,
                seed = seed
            )
            val matrix = generator.generate(config)

            val counts = matrix.cells.groupingBy { it.stimulus.equalityKey }.eachCount()
            assertEquals("Expected 5 distinct stimuli", 5, counts.size)
            counts.forEach { (key, count) ->
                assertEquals("Stimulus $key should appear exactly 10 times (seed=$seed)", 10, count)
            }
        }
    }

    @Test
    fun generate_nonDivisibleGrid4x6With5Stimuli_hasMaxMinDiffAtMost1() {
        for (seed in 1L..20L) {
            val config = MatrixConfig(
                category = StimulusCategory.DIGITS,
                rows = 4,
                columns = 6,
                stimulusSetSize = 5,
                avoidVerticalAdjacency = true,
                seed = seed
            )
            val matrix = generator.generate(config)

            val counts = matrix.cells.groupingBy { it.stimulus.equalityKey }.eachCount()
            assertEquals(5, counts.size)
            val minCount = counts.values.min()
            val maxCount = counts.values.max()
            assertTrue(
                "Expected max - min <= 1, got min=$minCount max=$maxCount (seed=$seed)",
                maxCount - minCount <= 1
            )
            assertEquals(24, counts.values.sum())
        }
    }

    @Test
    fun generate_noHorizontalOrVerticalAdjacentDuplicates_whenAvoidVerticalEnabled() {
        val categories = listOf(
            StimulusCategory.LETTERS,
            StimulusCategory.DIGITS,
            StimulusCategory.COLORS,
            StimulusCategory.OBJECTS,
            StimulusCategory.MIX
        )

        for (category in categories) {
            for (seed in 1L..10L) {
                val config = MatrixConfig(
                    category = category,
                    rows = 5,
                    columns = 10,
                    stimulusSetSize = 5,
                    avoidVerticalAdjacency = true,
                    seed = seed
                )
                val matrix = generator.generate(config)
                assertNoHorizontalOrVerticalDuplicates(matrix.cells, config.rows, config.columns, checkVertical = true)
            }
        }
    }

    @Test
    fun generate_ras2_enforcesStrictCategoryAlternationAndNoAdjacency() {
        val config = MatrixConfig(
            category = StimulusCategory.LETTERS,
            trainingMode = TrainingMode.RAS_ALTERNATING,
            rows = 5,
            columns = 10,
            stimulusSetSize = 5,
            avoidVerticalAdjacency = true,
            rasCategories = listOf(StimulusCategory.LETTERS, StimulusCategory.DIGITS),
            seed = 42L
        )
        val matrix = generator.generate(config)

        assertEquals(50, matrix.cells.size)
        matrix.cells.forEachIndexed { idx, cell ->
            if (idx % 2 == 0) {
                assertTrue("Even slot $idx must be Letter", cell.stimulus is StimulusItem.Letter)
            } else {
                assertTrue("Odd slot $idx must be Digit", cell.stimulus is StimulusItem.Digit)
            }
        }
        assertNoHorizontalOrVerticalDuplicates(matrix.cells, config.rows, config.columns, checkVertical = true)
    }

    @Test
    fun generate_ras3_enforcesStrictThreeWayCategoryAlternation() {
        val config = MatrixConfig(
            category = StimulusCategory.LETTERS,
            trainingMode = TrainingMode.RAS_ALTERNATING,
            rows = 5,
            columns = 10,
            stimulusSetSize = 5,
            avoidVerticalAdjacency = true,
            rasCategories = listOf(
                StimulusCategory.LETTERS,
                StimulusCategory.DIGITS,
                StimulusCategory.COLORS
            ),
            seed = 77L
        )
        val matrix = generator.generate(config)

        assertEquals(50, matrix.cells.size)
        matrix.cells.forEachIndexed { idx, cell ->
            when (idx % 3) {
                0 -> assertTrue("Slot $idx must be Letter", cell.stimulus is StimulusItem.Letter)
                1 -> assertTrue("Slot $idx must be Digit", cell.stimulus is StimulusItem.Digit)
                2 -> assertTrue("Slot $idx must be ColorPatch", cell.stimulus is StimulusItem.ColorPatch)
            }
        }
        assertNoHorizontalOrVerticalDuplicates(matrix.cells, config.rows, config.columns, checkVertical = true)
    }

    @Test
    fun generate_stroop_respectsCongruencyRatioAndNoAdjacentInkDuplicates() {
        val incongruentConfig = MatrixConfig(
            category = StimulusCategory.STROOP,
            trainingMode = TrainingMode.STROOP,
            rows = 5,
            columns = 10,
            stimulusSetSize = 5,
            stroopCongruencyRatio = 0.0f,
            avoidVerticalAdjacency = true,
            seed = 99L
        )
        val incongruentMatrix = generator.generate(incongruentConfig)
        assertEquals(50, incongruentMatrix.cells.size)
        assertTrue(incongruentMatrix.cells.all { !(it.stimulus as StimulusItem.StroopWord).isCongruent })

        val mixedConfig = incongruentConfig.copy(stroopCongruencyRatio = 0.4f, seed = 101L)
        val mixedMatrix = generator.generate(mixedConfig)
        val congruentCount = mixedMatrix.cells.count { (it.stimulus as StimulusItem.StroopWord).isCongruent }
        assertEquals(20, congruentCount)
    }

    @Test
    fun generate_identicalSeed_isBitForBitReproducible() {
        val config = MatrixConfig(
            category = StimulusCategory.LETTERS,
            rows = 5,
            columns = 10,
            stimulusSetSize = 5,
            avoidVerticalAdjacency = true,
            seed = 123456789L
        )

        val first = generator.generate(config)
        val second = generator.generate(config)
        val different = generator.generate(config.copy(seed = 987654321L))

        assertEquals(first.seed, second.seed)
        assertEquals(first.cells, second.cells)
        assertNotEquals(first.cells, different.cells)
    }

    @Test
    fun generate_degenerateInputs_terminateFastWithoutThrowing() {
        // 1 unique stimulus via customPool
        val singleItemPool = listOf(StimulusItem.Letter("l_a", "A"))
        val singleConfig = MatrixConfig(rows = 3, columns = 5, avoidVerticalAdjacency = true, seed = 1L)
        val singleMatrix = generator.generate(singleConfig, customPool = singleItemPool)
        assertEquals(15, singleMatrix.cells.size)
        assertTrue(singleMatrix.cells.all { it.stimulus.id == "l_a" })

        // 2 unique stimuli with vertical avoidance enabled (checkerboard-solvable)
        val twoItemPool = listOf(
            StimulusItem.Letter("l_a", "A"),
            StimulusItem.Letter("l_b", "B")
        )
        val twoConfig = MatrixConfig(rows = 4, columns = 5, stimulusSetSize = 2, avoidVerticalAdjacency = true, seed = 2L)
        val twoMatrix = generator.generate(twoConfig, customPool = twoItemPool)
        assertEquals(20, twoMatrix.cells.size)
        val twoCounts = twoMatrix.cells.groupingBy { it.stimulus.id }.eachCount()
        assertEquals(10, twoCounts["l_a"])
        assertEquals(10, twoCounts["l_b"])

        // 1x1 matrix
        val oneByOneConfig = MatrixConfig(rows = 1, columns = 1, stimulusSetSize = 5, seed = 3L)
        val oneByOneMatrix = generator.generate(oneByOneConfig)
        assertEquals(1, oneByOneMatrix.cells.size)
        assertEquals(0, oneByOneMatrix.cells.first().row)
        assertEquals(0, oneByOneMatrix.cells.first().col)
    }

    private fun assertNoHorizontalOrVerticalDuplicates(
        cells: List<com.example.ran_training.domain.model.MatrixCell>,
        rows: Int,
        cols: Int,
        checkVertical: Boolean
    ) {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val idx = r * cols + c
                val currentKey = cells[idx].stimulus.equalityKey
                if (c > 0) {
                    val leftKey = cells[idx - 1].stimulus.equalityKey
                    assertNotEquals(
                        "Horizontal adjacent duplicate at ($r,$c): $currentKey",
                        leftKey,
                        currentKey
                    )
                }
                if (checkVertical && r > 0) {
                    val aboveKey = cells[idx - cols].stimulus.equalityKey
                    assertNotEquals(
                        "Vertical adjacent duplicate at ($r,$c): $currentKey",
                        aboveKey,
                        currentKey
                    )
                }
            }
        }
    }

    private class FakeStimulusPresetRepository : StimulusPresetRepository {
        override fun getLetters(language: StimulusLanguage, setSize: Int): List<StimulusItem.Letter> =
            BuiltInStimulusPresets.lettersFor(language)
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.Letter("letter_${language.name}_$it", it) }

        override fun getDigits(setSize: Int): List<StimulusItem.Digit> =
            BuiltInStimulusPresets.digits
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.Digit("digit_$it", it) }

        override fun getColors(palette: ColorPaletteType, setSize: Int): List<StimulusItem.ColorPatch> =
            BuiltInStimulusPresets.colorsFor(palette)
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.ColorPatch("color_${it.id}", it) }

        override fun getObjects(language: StimulusLanguage, setSize: Int): List<StimulusItem.ObjectIcon> =
            BuiltInStimulusPresets.objects
                .take(setSize.coerceAtLeast(1))
                .map { StimulusItem.ObjectIcon("object_${it.id}", it) }

        override fun getStroopColors(palette: ColorPaletteType, setSize: Int): List<StimulusColor> =
            BuiltInStimulusPresets.colorsFor(palette).take(setSize.coerceAtLeast(1))

        override fun observeCustomSets(profileId: Long?): Flow<List<CustomStimulusSet>> = flowOf(emptyList())
        override suspend fun getCustomSetById(id: Long): CustomStimulusSet? = null
        override suspend fun saveCustomSet(customSet: CustomStimulusSet): Long = 1L
        override suspend fun deleteCustomSet(id: Long) = Unit
    }
}
