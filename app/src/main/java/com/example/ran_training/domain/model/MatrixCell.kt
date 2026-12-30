package com.example.ran_training.domain.model

/**
 * Single positioned cell inside a generated [RanMatrix].
 */
data class MatrixCell(
    val index: Int,
    val row: Int,
    val col: Int,
    val stimulus: StimulusItem
)
