package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.MatrixCell
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechErrorEvaluatorTest {

    private val evaluator = SpeechErrorEvaluator()

    @Test
    fun digits_detectsIntentionalErrorsInRussianAndEnglish() {
        val cells = listOf("2", "4", "6", "7", "9").mapIndexed { idx, sym ->
            MatrixCell(
                index = idx,
                row = 0,
                col = idx,
                stimulus = StimulusItem.Digit(id = "d_$sym", symbol = sym)
            )
        }
        val matrix = RanMatrix(
            config = MatrixConfig(category = StimulusCategory.DIGITS, rows = 1, columns = 5),
            cells = cells,
            seed = 1L,
            pool = cells.map { it.stimulus }
        )

        // User intentionally says "3" instead of "4" (index 1) and "1" instead of "9" (index 4)
        val resultRu = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "два три шесть семь один",
            language = StimulusLanguage.RU
        )
        assertEquals(5, resultRu.spokenTokenCount)
        assertEquals(setOf(1, 4), resultRu.mismatchedCellIndices)

        // All correct in English
        val resultEn = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "two four six seven nine",
            language = StimulusLanguage.EN
        )
        assertTrue(resultEn.mismatchedCellIndices.isEmpty())
    }

    @Test
    fun letters_detectsMismatchesWithPhoneticNames() {
        val cells = listOf("А", "О", "С", "Н", "Т").mapIndexed { idx, sym ->
            MatrixCell(
                index = idx,
                row = 0,
                col = idx,
                stimulus = StimulusItem.Letter(id = "l_$sym", symbol = sym)
            )
        }
        val matrix = RanMatrix(
            config = MatrixConfig(category = StimulusCategory.LETTERS, rows = 1, columns = 5, language = StimulusLanguage.RU),
            cells = cells,
            seed = 2L,
            pool = cells.map { it.stimulus }
        )

        // "эс" -> С (correct), "ка" -> К instead of Н (error at index 3)
        val result = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "а о эс ка тэ",
            language = StimulusLanguage.RU
        )
        assertEquals(setOf(3), result.mismatchedCellIndices)
    }

    @Test
    fun skippedElement_marksOnlySkippedCellAndResyncsFollowingCells() {
        val cells = listOf("2", "4", "6", "7", "9").mapIndexed { idx, sym ->
            MatrixCell(
                index = idx,
                row = 0,
                col = idx,
                stimulus = StimulusItem.Digit(id = "d_$sym", symbol = sym)
            )
        }
        val matrix = RanMatrix(
            config = MatrixConfig(category = StimulusCategory.DIGITS, rows = 1, columns = 5),
            cells = cells,
            seed = 3L,
            pool = cells.map { it.stimulus }
        )

        // User skips "4" (index 1), says "2 6 7 9" -> only index 1 should be highlighted red, others gray!
        val result = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "два шесть семь девять",
            language = StimulusLanguage.RU
        )
        assertEquals(setOf(1), result.mismatchedCellIndices)
        assertEquals(setOf(0, 2, 3, 4), result.matchedCellIndices)
    }

    @Test
    fun gluedLetters_areSplitAndMatchedCleanly() {
        val cells = listOf("А", "О", "С", "Н", "Т").mapIndexed { idx, sym ->
            MatrixCell(
                index = idx,
                row = 0,
                col = idx,
                stimulus = StimulusItem.Letter(id = "l_$sym", symbol = sym)
            )
        }
        val matrix = RanMatrix(
            config = MatrixConfig(category = StimulusCategory.LETTERS, rows = 1, columns = 5, language = StimulusLanguage.RU),
            cells = cells,
            seed = 4L,
            pool = cells.map { it.stimulus }
        )

        val result = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "аос кт",
            language = StimulusLanguage.RU
        )
        assertEquals(setOf(0, 1, 2, 4), result.matchedCellIndices)
        assertEquals(setOf(3), result.mismatchedCellIndices)
    }

    @Test
    fun latinHomoglyphsFromGoogleAsr_matchCyrillicRanLetters() {
        // Real logcat transcript from Redmi Note 8 Pro: "choat ohc" for Cyrillic "С Н О А Т О Н С"
        val cells = listOf("С", "Н", "О", "А", "Т", "О", "Н", "С").mapIndexed { idx, sym ->
            MatrixCell(
                index = idx,
                row = 0,
                col = idx,
                stimulus = StimulusItem.Letter(id = "l_${sym}_$idx", symbol = sym)
            )
        }
        val matrix = RanMatrix(
            config = MatrixConfig(category = StimulusCategory.LETTERS, rows = 1, columns = 8, language = StimulusLanguage.RU),
            cells = cells,
            seed = 5L,
            pool = cells.map { it.stimulus }.distinctBy { it.id }
        )

        val result = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "choat ohc",
            language = StimulusLanguage.RU
        )
        assertEquals((0..7).toSet(), result.matchedCellIndices)
        assertTrue(result.mismatchedCellIndices.isEmpty())
    }

    @Test
    fun elongatedAndConfusableRussianAsrWords_collapseAndMatchCleanly() {
        // Real logcat transcript: "тооо с АТТ он" for "Т О С А Т О Н"
        val cells = listOf("Т", "О", "С", "А", "Т", "О", "Н").mapIndexed { idx, sym ->
            MatrixCell(
                index = idx,
                row = 0,
                col = idx,
                stimulus = StimulusItem.Letter(id = "l_${sym}_$idx", symbol = sym)
            )
        }
        val matrix = RanMatrix(
            config = MatrixConfig(category = StimulusCategory.LETTERS, rows = 1, columns = 7, language = StimulusLanguage.RU),
            cells = cells,
            seed = 6L,
            pool = cells.map { it.stimulus }.distinctBy { it.id }
        )

        val result = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "тооо с АТТ ом",
            language = StimulusLanguage.RU
        )
        assertEquals((0..6).toSet(), result.matchedCellIndices)
        assertTrue(result.mismatchedCellIndices.isEmpty())
        assertTrue(result.reachedEndOfMatrix)

        val partial = evaluator.evaluate(
            matrix = matrix,
            spokenTranscript = "то с",
            language = StimulusLanguage.RU
        )
        assertEquals(false, partial.reachedEndOfMatrix)
    }
}
