package com.example.ran_training.ui.navigation

/**
 * Navigation Compose routes for RAN Trainer.
 */
object RanDestinations {
    const val HOME = "home"
    const val SESSION = "session"
    const val SUMMARY_ARG_ID = "sessionId"
    const val SUMMARY_ROUTE = "summary/{$SUMMARY_ARG_ID}"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    fun summaryRoute(sessionId: Long): String = "summary/$sessionId"
}
