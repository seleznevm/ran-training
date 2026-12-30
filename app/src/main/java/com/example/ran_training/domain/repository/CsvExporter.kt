package com.example.ran_training.domain.repository

import com.example.ran_training.domain.model.SessionRecord

/**
 * Port for serializing session history to RFC 4180 CSV and writing shareable export files.
 */
interface CsvExporter {
    suspend fun exportSessionsToCsv(
        sessions: List<SessionRecord>,
        profileNames: Map<Long, String> = emptyMap()
    ): String

    /**
     * Writes [csvContent] to an app-private cache file suitable for FileProvider sharing
     * and returns the absolute file path.
     */
    suspend fun writeCsvToCacheFile(fileName: String, csvContent: String): String
}
