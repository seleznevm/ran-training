package com.example.ran_training.data.export

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.TimerMode
import com.example.ran_training.domain.model.TrainingMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CsvExporterImplTest {

    @Test
    fun formatSessionsCsv_includesUtf8BomAndRfc4180Headers() {
        val csv = CsvExporterImpl.formatSessionsCsv(
            sessions = emptyList(),
            zoneId = ZoneOffset.UTC
        )

        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        val withoutBom = csv.removePrefix("\uFEFF")
        val expectedHeader =
            "Date/Time,Profile,Mode,Category,Grid,Total Items,Completed Items,Language," +
                "Duration (sec),Items/sec,Avg Time/Item (ms),Accuracy (%),Errors,Self-Corrections,Timer Mode,Note\r\n"
        assertEquals(expectedHeader, withoutBom)
    }

    @Test
    fun formatSessionsCsv_escapesCommasQuotesNewlinesAndPreservesCyrillic() {
        val session = SessionRecord(
            id = 1L,
            profileId = 7L,
            timestampEpochMs = 1_700_000_000_000L, // 2023-11-14 22:13:20 UTC
            category = StimulusCategory.LETTERS,
            trainingMode = TrainingMode.STANDARD_RAN,
            language = StimulusLanguage.RU,
            rows = 5,
            columns = 10,
            totalItems = 50,
            completedItems = 50,
            durationMs = 24_850L,
            errorCount = 2,
            selfCorrectionCount = 1,
            itemsPerSecond = 2.012,
            avgTimePerItemMs = 497.0,
            accuracyPercent = 96.0,
            matrixSeed = 99L,
            timerMode = TimerMode.STOPWATCH,
            notes = "Пауза на строке 3, ошибка \"Б/П\"\nВторая строка"
        )

        val csv = CsvExporterImpl.formatSessionsCsv(
            sessions = listOf(session),
            profileNames = mapOf(7L to "Иван, 8 лет"),
            zoneId = ZoneOffset.UTC
        )

        assertTrue(csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").split("\r\n")
        assertTrue(lines.size >= 2)
        val dataRow = lines[1]

        // Profile with comma must be quoted and Cyrillic preserved
        assertTrue(dataRow.contains("\"Иван, 8 лет\""))
        // Note with comma, internal quotes, and newline must be RFC-4180 escaped
        assertTrue(dataRow.contains("\"Пауза на строке 3, ошибка \"\"Б/П\"\"\nВторая строка\""))
        // Verify formatted numeric columns
        assertTrue(dataRow.contains(",5x10,50,50,RU,24.85,2.01,497.0,96.0,2,1,STOPWATCH,"))
    }

    @Test
    fun escapeCsvField_handlesSpecialCharacters() {
        assertEquals("plain", CsvExporterImpl.escapeCsvField("plain"))
        assertEquals("\"a,b\"", CsvExporterImpl.escapeCsvField("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExporterImpl.escapeCsvField("say \"hi\""))
        assertEquals("\"line1\nline2\"", CsvExporterImpl.escapeCsvField("line1\nline2"))
        assertEquals("\"line1\r\nline2\"", CsvExporterImpl.escapeCsvField("line1\r\nline2"))
    }

    @Test
    fun writeCsvToCacheFile_persistsUtf8BomAndCyrillicBytes() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exporter = CsvExporterImpl(context = context, zoneId = ZoneOffset.UTC)

        val session = SessionRecord(
            id = 1L,
            profileId = 1L,
            timestampEpochMs = 1_700_000_000_000L,
            category = StimulusCategory.COLORS,
            trainingMode = TrainingMode.STROOP,
            language = StimulusLanguage.RU,
            rows = 4,
            columns = 6,
            totalItems = 24,
            completedItems = 24,
            durationMs = 18_000L,
            errorCount = 1,
            selfCorrectionCount = 2,
            itemsPerSecond = 1.33,
            avgTimePerItemMs = 750.0,
            accuracyPercent = 95.8,
            matrixSeed = 12L,
            timerMode = TimerMode.STOPWATCH,
            notes = "Хороший темп, уверенное чтение"
        )

        val csv = exporter.exportSessionsToCsv(listOf(session), mapOf(1L to "Мария"))
        val path = exporter.writeCsvToCacheFile("test_export_cyrillic", csv)

        val file = File(path)
        assertTrue(file.exists())
        assertTrue(file.name.endsWith(".csv"))

        val rawBytes = file.readBytes()
        // UTF-8 BOM bytes: EF BB BF
        assertEquals(0xEF.toByte(), rawBytes[0])
        assertEquals(0xBB.toByte(), rawBytes[1])
        assertEquals(0xBF.toByte(), rawBytes[2])

        val readBack = String(rawBytes, StandardCharsets.UTF_8)
        assertTrue(readBack.contains("Мария"))
        assertTrue(readBack.contains("\"Хороший темп, уверенное чтение\""))
    }
}
