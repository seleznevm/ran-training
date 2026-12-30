package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.model.SessionFilter
import com.example.ran_training.domain.repository.CsvExporter
import com.example.ran_training.domain.repository.ProfileRepository
import com.example.ran_training.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first

/**
 * Result of exporting session history to an RFC 4180 CSV file.
 */
data class CsvExportResult(
    val filePath: String,
    val csvContent: String,
    val sessionCount: Int
)

/**
 * Queries filtered sessions, resolves learner profile names, serializes RFC 4180 CSV,
 * and writes the shareable file into app cache via [CsvExporter].
 */
class ExportSessionsCsvUseCase(
    private val sessionRepository: SessionRepository,
    private val profileRepository: ProfileRepository,
    private val csvExporter: CsvExporter
) {
    suspend operator fun invoke(
        filter: SessionFilter = SessionFilter(),
        fileName: String = DEFAULT_EXPORT_FILE_NAME
    ): CsvExportResult {
        val sessions = sessionRepository.getSessionsForExport(filter)
        val profileNames = profileRepository
            .observeProfiles()
            .first()
            .associate { it.id to it.name }

        val csvContent = csvExporter.exportSessionsToCsv(sessions, profileNames)
        val filePath = csvExporter.writeCsvToCacheFile(fileName, csvContent)

        return CsvExportResult(
            filePath = filePath,
            csvContent = csvContent,
            sessionCount = sessions.size
        )
    }

    companion object {
        const val DEFAULT_EXPORT_FILE_NAME = "ran_trainer_sessions.csv"
    }
}
