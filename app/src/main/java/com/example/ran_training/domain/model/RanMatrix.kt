package com.example.ran_training.domain.model

/**
 * Immutable generated matrix ready for rendering and timed naming execution.
 */
data class RanMatrix(
    val config: MatrixConfig,
    val cells: List<MatrixCell>,
    val seed: Long,
    val pool: List<StimulusItem>
) {
    val rows: Int get() = config.rows
    val columns: Int get() = config.columns
    val totalItems: Int get() = cells.size

    fun cellAt(row: Int, col: Int): MatrixCell = cells[row * columns + col]

    fun rowCells(row: Int): List<MatrixCell> =
        cells.subList(row * columns, (row + 1) * columns)
}
