package com.example.ran_training.domain.repository

/**
 * Optional local audio recording port for clinicians/parents reviewing naming fluency.
 */
interface AudioRecorder {
    fun isRecording(): Boolean

    /**
     * Starts recording to an app-private audio file named [outputFileName] and returns its path.
     */
    fun startRecording(outputFileName: String): Result<String>

    /**
     * Stops an active recording and returns the finalized file path, or null if not recording.
     */
    fun stopRecording(): Result<String?>

    /**
     * Stops and deletes the in-progress recording.
     */
    fun cancelRecording()

    fun release()
}
