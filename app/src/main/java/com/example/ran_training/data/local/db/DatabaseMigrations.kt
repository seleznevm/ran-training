package com.example.ran_training.data.local.db

import androidx.room.migration.Migration

/**
 * Explicit Room database migrations for [RanDatabase].
 * Destructive fallback is intentionally never enabled in production to protect
 * longitudinal clinical/training history.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
