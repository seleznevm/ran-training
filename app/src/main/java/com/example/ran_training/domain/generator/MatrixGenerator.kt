package com.example.ran_training.domain.generator

import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusItem

/**
 * Contract for generating balanced, constraint-satisfying RAN, RAS, Stroop, and Mix matrices.
 */
interface MatrixGenerator {
    /**
     * Generates a [RanMatrix] according to [config].
     *
     * @param config Matrix dimensions, category, training mode, adjacency constraints, and optional seed.
     * @param customPool Optional explicit stimulus pool overriding preset lookup (e.g. custom sets).
     */
    fun generate(
        config: MatrixConfig,
        customPool: List<StimulusItem>? = null
    ): RanMatrix
}
