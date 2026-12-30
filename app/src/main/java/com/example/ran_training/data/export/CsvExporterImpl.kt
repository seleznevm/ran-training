package com.example.ran_training.data.export

import android.content.Context
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.repository.CsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * RFC-4180 compliant CSV exporter with UTF-8 BOM for clean Excel opening (including Cyrillic).
 */
class CsvExporterImpl(
    private val context: Context,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : CsvExporter {

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

    override suspend fun exportSessionsToCsv(
        sessions: List<SessionRecord>,
        profileNames: Map<Long, String>
    ): String = withContext(Dispatchers.Default) {
        formatCsv(sessions = sessions, profileNames = profileNames, zoneId = zoneId)
    }

    override suspend fun writeCsvToCacheFile(fileName: String, csvContent: String): String =
        withContext(Dispatchers.IO) {
            val exportsDir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
            val sanitizedName = sanitizeFileName(fileName)
            val finalName = if (sanitizedName.endsWith(".csv", ignoreCase = true)) {
                sanitizedName
            } else {
                "$sanitizedName.csv"
            }
            val outputFile = File(exportsDir, finalName)
            outputFile.writeText(csvContent, StandardCharsets.UTF_8)
            outputFile.absolutePath
        }

    /**
     * Pure formatting method exposed for unit testing without Android framework dependencies.
     */
    fun formatCsv(
        sessions: List<SessionRecord>,
        profileNames: Map<Long, String> = emptyMap(),
        zoneId: ZoneId = this.zoneId
    ): String = formatSessionsCsv(sessions, profileNames, zoneId, dateTimeFormatter)

    companion object {
        private const val UTF8_BOM = "\uFEFF"
        private const val CRLF = "\r\n"
        private const val EXPORTS_DIR_NAME = "exports"

        private val DEFAULT_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

        private val HEADERS = listOf(
            "Date/Time",
            "Profile",
            "Mode",
            "Category",
            "Grid",
            "Total Items",
            "Completed Items",
            "Language",
            "Duration (sec)",
            "Items/sec",
            "Avg Time/Item (ms)",
            "Accuracy (%)",
            "Errors",
            "Self-Corrections",
            "Timer Mode",
            "Note"
        )

        /**
         * Stateless helper for formatting sessions into RFC-4180 CSV with UTF-8 BOM.
         */
        fun formatSessionsCsv(
            sessions: List<SessionRecord>,
            profileNames: Map<Long, String> = emptyMap(),
            zoneId: ZoneId = ZoneId.systemDefault(),
            formatter: DateTimeFormatter = DEFAULT_FORMATTER
        ): String {
            val sb = StringBuilder()
            sb.append(UTF8_BOM)
            sb.append(HEADERS.joinToString(",") { escapeCsvField(it) })
            sb.append(CRLF)

            for (session in sessions) {
                val dateTimeStr = Instant.ofEpochMilli(session.timestampEpochMs)
                    .atZone(zoneId)
                    .format(formatter)
                val profileName = profileNames[session.profileId] ?: "Profile #${session.profileId}"
                val gridStr = "${session.rows}x${session.columns}"
                val durationSec = String.format(Locale.US, "%.2f", session.durationMs / 1000.0)
                val itemsPerSec = String.format(Locale.US, "%.2f", session.itemsPerSecond)
                val avgTimeMs = String.format(Locale.US, "%.1f", session.avgTimePerItemMs)
                val accuracy = String.format(Locale.US, "%.1f", session.accuracyPercent)

                val row = listOf(
                    dateTimeStr,
                    profileName,
                    session.trainingMode.name,
                    session.category.name,
                    gridStr,
                    session.totalItems.toString(),
                    session.completedItems.toString(),
                    session.language.name,
                    durationSec,
                    itemsPerSec,
                    avgTimeMs,
                    accuracy,
                    session.errorCount.toString(),
                    session.selfCorrectionCount.toString(),
                    session.timerMode.name,
                    session.notes
                )
                sb.append(row.joinToString(",") { escapeCsvField(it) })
                sb.append(CRLF)
            }
            return sb.toString()
        }

        /**
         * Escapes a single CSV field per RFC-4180: wraps in double quotes if the field contains
         * commas, quotes, carriage returns, or line feeds, and doubles internal quotes.
         */
        fun escapeCsvField(field: String): String {
            val needsQuoting = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
            return if (needsQuoting) {
                "\"${field.replace("\"", "\"\"")}\""
            } else {
                field
            }
        }

        fun defaultExportFileName(timestampEpochMs: Long = System.currentTimeMillis()): String =
            "ran_sessions_$timestampEpochMs.csv"

        private fun sanitizeFileName(raw: String): String {
            val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_')
            return cleaned.ifEmpty { defaultExportFileName() }
        }
    }
}
