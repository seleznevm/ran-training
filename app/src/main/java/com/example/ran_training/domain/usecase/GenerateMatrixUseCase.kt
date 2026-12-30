package com.example.ran_training.domain.usecase

import com.example.ran_training.domain.generator.MatrixGenerator
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.repository.StimulusPresetRepository

/**
 * Resolves any optional custom stimulus set and delegates balanced matrix generation to [MatrixGenerator].
 */
class GenerateMatrixUseCase(
    private val matrixGenerator: MatrixGenerator,
    private val presetRepository: StimulusPresetRepository
) {
    suspend operator fun invoke(
        config: MatrixConfig,
        explicitPool: List<StimulusItem>? = null
    ): RanMatrix {
        if (!explicitPool.isNullOrEmpty()) {
            return matrixGenerator.generate(config, explicitPool)
        }

        val customSetId = config.customStimulusSetId
        if (customSetId != null) {
            val customSet = presetRepository.getCustomSetById(customSetId)
            if (customSet != null && customSet.items.isNotEmpty()) {
                val customPool = customSet.toStimulusItems()
                if (customPool.isNotEmpty()) {
                    return matrixGenerator.generate(config, customPool)
                }
            }
        }

        return matrixGenerator.generate(config)
    }

    private fun CustomStimulusSet.toStimulusItems(): List<StimulusItem> {
        return items
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .mapIndexed { index, symbol ->
                when (category) {
                    StimulusCategory.DIGITS -> StimulusItem.Digit(
                        id = "custom_digit_${id}_$index",
                        symbol = symbol
                    )
                    else -> StimulusItem.Letter(
                        id = "custom_letter_${id}_$index",
                        symbol = symbol
                    )
                }
            }
    }
}
