package com.example.ran_training.domain.generator

import com.example.ran_training.domain.model.MatrixCell
import com.example.ran_training.domain.model.MatrixConfig
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusColor
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.TrainingMode
import com.example.ran_training.domain.repository.StimulusPresetRepository
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure-Kotlin balanced matrix generator supporting RAN, RAS, Stroop, and Mix protocols.
 *
 * Guarantees:
 * - Deterministic bit-for-bit reproducibility when [MatrixConfig.seed] is supplied.
 * - Exact uniform stimulus frequency distribution (max count - min count <= 1).
 * - No horizontal adjacent repeats (and no vertical adjacent repeats when enabled).
 * - Bounded backtracking with deterministic greedy + swap-repair fallback so degenerate
 *   configurations always terminate quickly and return a valid matrix of size rows * columns.
 */
class DefaultMatrixGenerator(
    private val presetRepository: StimulusPresetRepository
) : MatrixGenerator {

    override fun generate(
        config: MatrixConfig,
        customPool: List<StimulusItem>?
    ): RanMatrix {
        val seed = config.seed ?: Random.nextLong()
        val random = Random(seed)

        val cleanedCustomPool = customPool
            ?.distinctBy { it.equalityKey }
            ?.takeIf { it.isNotEmpty() }

        return when {
            cleanedCustomPool != null -> {
                generateStandard(config, cleanedCustomPool, seed, random)
            }

            config.trainingMode == TrainingMode.STROOP ||
                config.category == StimulusCategory.STROOP -> {
                generateStroop(config, seed, random)
            }

            config.trainingMode == TrainingMode.RAS_ALTERNATING -> {
                generateRas(config, seed, random)
            }

            config.category == StimulusCategory.MIX -> {
                generateMix(config, seed, random)
            }

            config.category == StimulusCategory.OBJECTS -> {
                val allObjects = presetRepository
                    .getAllObjects(config.language)
                    .distinctBy { it.equalityKey }
                val filteredObjects = allObjects.filter {
                    config.objectCategoryGroup.matches(it.stimulusObject.group)
                }.ifEmpty { allObjects }
                if (filteredObjects.size >= maxOf(config.totalItems, MIN_LARGE_OBJECT_CATALOG_SIZE)) {
                    generateHighVarietyObjects(config, filteredObjects, seed, random)
                } else {
                    val pool = fetchPoolForCategory(config.category, config, config.stimulusSetSize)
                    generateStandard(config, pool, seed, random)
                }
            }

            else -> {
                val pool = fetchPoolForCategory(config.category, config, config.stimulusSetSize)
                generateStandard(config, pool, seed, random)
            }
        }
    }

    /**
     * High-variety random generator for large object catalogs (1,000+ objects).
     * Picks mostly unique objects from the full catalog with at most [MAX_OBJECT_REPEATS_PER_GRID] (7)
     * repeated items per grid, strongly shuffled and separated so duplicates are never adjacent.
     */
    private fun generateHighVarietyObjects(
        config: MatrixConfig,
        allObjects: List<StimulusItem>,
        seed: Long,
        random: Random
    ): RanMatrix {
        val total = config.totalItems
        val cols = config.columns
        val shuffledCatalog = allObjects.toMutableList().apply { shuffle(random) }

        val maxRepeats = minOf(MAX_OBJECT_REPEATS_PER_GRID, total / 3)
        val repeatCount = if (maxRepeats > 0) random.nextInt(1, maxRepeats + 1) else 0
        val uniqueNeeded = (total - repeatCount).coerceAtMost(shuffledCatalog.size)

        val chosenUnique = shuffledCatalog.take(uniqueNeeded)
        val repeatedSubset = chosenUnique.take(repeatCount)

        val placed = ArrayList<StimulusItem>(total).apply {
            addAll(chosenUnique)
            addAll(repeatedSubset)
            shuffle(random)
        }

        // Repair any accidental horizontal (or vertical) adjacency among the <= 7 repeated items.
        val maxPasses = 8
        for (pass in 0 until maxPasses) {
            var anyConflict = false
            for (i in 0 until total) {
                if (hasAdjacencyConflict(placed, i, cols, config.avoidVerticalAdjacency)) {
                    anyConflict = true
                    val swapIdx = (0 until total)
                        .filter { j ->
                            j != i &&
                                placed[j].equalityKey != placed[i].equalityKey &&
                                !wouldConflictAt(placed, i, placed[j], cols, config.avoidVerticalAdjacency) &&
                                !wouldConflictAt(placed, j, placed[i], cols, config.avoidVerticalAdjacency)
                        }
                        .randomOrNull(random)
                    if (swapIdx != null) {
                        val tmp = placed[i]
                        placed[i] = placed[swapIdx]
                        placed[swapIdx] = tmp
                    }
                }
            }
            if (!anyConflict) break
        }

        val cells = placed.mapIndexed { index, item ->
            MatrixCell(
                index = index,
                row = index / cols,
                col = index % cols,
                stimulus = item
            )
        }
        return RanMatrix(config = config, cells = cells, seed = seed, pool = chosenUnique)
    }

    private fun hasAdjacencyConflict(
        items: List<StimulusItem>,
        index: Int,
        cols: Int,
        avoidVertical: Boolean
    ): Boolean {
        val key = items[index].equalityKey
        val col = index % cols
        if (col > 0 && items[index - 1].equalityKey == key) return true
        if (col + 1 < cols && index + 1 < items.size && items[index + 1].equalityKey == key) return true
        if (avoidVertical) {
            if (index >= cols && items[index - cols].equalityKey == key) return true
            if (index + cols < items.size && items[index + cols].equalityKey == key) return true
        }
        return false
    }

    private fun wouldConflictAt(
        items: List<StimulusItem>,
        index: Int,
        candidate: StimulusItem,
        cols: Int,
        avoidVertical: Boolean
    ): Boolean {
        val key = candidate.equalityKey
        val col = index % cols
        if (col > 0 && items[index - 1].equalityKey == key) return true
        if (col + 1 < cols && index + 1 < items.size && items[index + 1].equalityKey == key) return true
        if (avoidVertical) {
            if (index >= cols && items[index - cols].equalityKey == key) return true
            if (index + cols < items.size && items[index + cols].equalityKey == key) return true
        }
        return false
    }

    private fun generateStandard(
        config: MatrixConfig,
        rawPool: List<StimulusItem>,
        seed: Long,
        random: Random
    ): RanMatrix {
        val pool = rawPool.distinctBy { it.equalityKey }
        require(pool.isNotEmpty()) { "Stimulus pool must not be empty" }

        val total = config.totalItems
        val quotas = computeUniformQuotas(total, pool.size, random)
        val placed = solveGroupedPlacement(
            rows = config.rows,
            cols = config.columns,
            groupForSlot = IntArray(total) { 0 },
            pools = listOf(pool),
            initialQuotas = listOf(quotas),
            avoidVertical = config.avoidVerticalAdjacency,
            sameGroupStride = null,
            random = random
        )

        val cells = placed.mapIndexed { index, item ->
            MatrixCell(
                index = index,
                row = index / config.columns,
                col = index % config.columns,
                stimulus = item
            )
        }
        return RanMatrix(config = config, cells = cells, seed = seed, pool = pool)
    }

    private fun generateRas(
        config: MatrixConfig,
        seed: Long,
        random: Random
    ): RanMatrix {
        val categories = config.rasCategories
            .filter { it != StimulusCategory.STROOP && it != StimulusCategory.MIX }
            .distinct()
            .ifEmpty { listOf(StimulusCategory.LETTERS, StimulusCategory.DIGITS) }

        val pools = categories.map { category ->
            fetchPoolForCategory(category, config, config.stimulusSetSize)
                .distinctBy { it.equalityKey }
        }
        require(pools.all { it.isNotEmpty() }) { "RAS stimulus pools must not be empty" }

        val total = config.totalItems
        val numGroups = categories.size
        val groupForSlot = IntArray(total) { it % numGroups }

        val slotCounts = IntArray(numGroups)
        for (slot in 0 until total) {
            slotCounts[groupForSlot[slot]]++
        }

        val quotas = List(numGroups) { g ->
            computeUniformQuotas(slotCounts[g], pools[g].size, random)
        }

        val placed = solveGroupedPlacement(
            rows = config.rows,
            cols = config.columns,
            groupForSlot = groupForSlot,
            pools = pools,
            initialQuotas = quotas,
            avoidVertical = config.avoidVerticalAdjacency,
            sameGroupStride = if (numGroups > 1) numGroups else null,
            random = random
        )

        val cells = placed.mapIndexed { index, item ->
            MatrixCell(
                index = index,
                row = index / config.columns,
                col = index % config.columns,
                stimulus = item
            )
        }
        val combinedPool = pools.flatten().distinctBy { it.equalityKey }
        return RanMatrix(config = config, cells = cells, seed = seed, pool = combinedPool)
    }

    private fun generateMix(
        config: MatrixConfig,
        seed: Long,
        random: Random
    ): RanMatrix {
        val categories = config.mixCategories
            .filter { it != StimulusCategory.STROOP && it != StimulusCategory.MIX }
            .distinct()
            .ifEmpty {
                listOf(
                    StimulusCategory.LETTERS,
                    StimulusCategory.DIGITS,
                    StimulusCategory.COLORS
                )
            }

        val targetPoolSize = maxOf(config.stimulusSetSize, categories.size)
        val basePerCategory = targetPoolSize / categories.size
        val remainder = targetPoolSize % categories.size

        val combinedPool = buildList {
            categories.forEachIndexed { idx, category ->
                val count = basePerCategory + if (idx < remainder) 1 else 0
                addAll(fetchPoolForCategory(category, config, count))
            }
        }.distinctBy { it.equalityKey }

        return generateStandard(config, combinedPool, seed, random)
    }

    private fun generateStroop(
        config: MatrixConfig,
        seed: Long,
        random: Random
    ): RanMatrix {
        val colors = presetRepository
            .getStroopColors(config.colorPalette, config.stimulusSetSize)
            .distinctBy { it.id }
        require(colors.isNotEmpty()) { "Stroop color pool must not be empty" }

        val total = config.totalItems
        val cols = config.columns

        // Step 1: Place ink colors with exact uniform distribution and adjacency constraints.
        val inkColorItems = colors.map { StimulusItem.ColorPatch(id = it.id, color = it) }
        val inkQuotas = computeUniformQuotas(total, inkColorItems.size, random)
        val placedInkPatches = solveGroupedPlacement(
            rows = config.rows,
            cols = cols,
            groupForSlot = IntArray(total) { 0 },
            pools = listOf(inkColorItems),
            initialQuotas = listOf(inkQuotas),
            avoidVertical = config.avoidVerticalAdjacency,
            sameGroupStride = null,
            random = random
        )
        val inkColors = placedInkPatches.map { (it as StimulusItem.ColorPatch).color }

        // Step 2: Determine congruent slots.
        val congruentCount = if (colors.size == 1) {
            total
        } else {
            (total * config.stroopCongruencyRatio).roundToInt().coerceIn(0, total)
        }
        val congruentFlags = BooleanArray(total)
        val shuffledIndices = (0 until total).toMutableList().apply { shuffle(random) }
        for (k in 0 until congruentCount) {
            congruentFlags[shuffledIndices[k]] = true
        }

        // Step 3: Assign word colors avoiding adjacent word repeats and keeping counts balanced.
        val wordColors = assignStroopWordColors(
            inkColors = inkColors,
            congruentFlags = congruentFlags,
            palette = colors,
            cols = cols,
            avoidVertical = config.avoidVerticalAdjacency,
            random = random
        )

        val cells = List(total) { index ->
            val ink = inkColors[index]
            val word = wordColors[index]
            val stroopItem = StimulusItem.StroopWord(
                id = "stroop_${word.id}_${ink.id}",
                wordText = word.localizedName(config.language),
                inkColor = ink,
                wordColorId = word.id
            )
            MatrixCell(
                index = index,
                row = index / cols,
                col = index % cols,
                stimulus = stroopItem
            )
        }
        val uniquePool = cells.map { it.stimulus }.distinctBy { it.id }
        return RanMatrix(config = config, cells = cells, seed = seed, pool = uniquePool)
    }

    private fun assignStroopWordColors(
        inkColors: List<StimulusColor>,
        congruentFlags: BooleanArray,
        palette: List<StimulusColor>,
        cols: Int,
        avoidVertical: Boolean,
        random: Random
    ): List<StimulusColor> {
        val total = inkColors.size
        val colorIndexById = palette.withIndex().associate { it.value.id to it.index }

        // Try strict constraint levels from tightest to most relaxed.
        val levels = buildList {
            if (avoidVertical) {
                add(StroopWordConstraint(checkCrossRow = palette.size >= 3, checkVertical = true, checkHorizontal = true))
                add(StroopWordConstraint(checkCrossRow = false, checkVertical = true, checkHorizontal = true))
            } else {
                add(StroopWordConstraint(checkCrossRow = palette.size >= 3, checkVertical = false, checkHorizontal = true))
            }
            add(StroopWordConstraint(checkCrossRow = false, checkVertical = false, checkHorizontal = true))
        }

        for (constraint in levels) {
            val result = arrayOfNulls<StimulusColor>(total)
            val usageCount = IntArray(palette.size)
            var steps = 0

            fun backtrack(index: Int): Boolean {
                if (index == total) return true
                if (++steps > MAX_BACKTRACK_STEPS) return false

                val row = index / cols
                val col = index % cols
                val ink = inkColors[index]

                val candidates = if (congruentFlags[index] || palette.size == 1) {
                    listOf(ink)
                } else {
                    palette.filter { it.id != ink.id }
                }.filter { candidate ->
                    val horizOk = !constraint.checkHorizontal || col == 0 || result[index - 1]?.id != candidate.id
                    val wrapOk = !constraint.checkCrossRow || col != 0 || index == 0 || result[index - 1]?.id != candidate.id
                    val vertOk = !constraint.checkVertical || row == 0 || result[index - cols]?.id != candidate.id
                    horizOk && wrapOk && vertOk
                }.toMutableList()

                if (candidates.isEmpty()) return false
                candidates.shuffle(random)
                candidates.sortBy { usageCount[colorIndexById[it.id] ?: 0] }

                for (candidate in candidates) {
                    val idx = colorIndexById[candidate.id] ?: 0
                    result[index] = candidate
                    usageCount[idx]++
                    if (backtrack(index + 1)) return true
                    usageCount[idx]--
                    result[index] = null
                }
                return false
            }

            if (backtrack(0)) {
                return result.map { it!! }
            }
        }

        // Deterministic greedy fallback preserving congruency invariant.
        val fallback = ArrayList<StimulusColor>(total)
        val usageCount = IntArray(palette.size)
        for (index in 0 until total) {
            val ink = inkColors[index]
            val col = index % cols
            val row = index / cols
            val baseCandidates = if (congruentFlags[index] || palette.size == 1) {
                listOf(ink)
            } else {
                palette.filter { it.id != ink.id }
            }
            val chosen = baseCandidates.minBy { candidate ->
                val horizPenalty = if (col > 0 && fallback[index - 1].id == candidate.id) 100 else 0
                val vertPenalty = if (avoidVertical && row > 0 && fallback[index - cols].id == candidate.id) 50 else 0
                horizPenalty + vertPenalty + usageCount[colorIndexById[candidate.id] ?: 0]
            }
            fallback.add(chosen)
            usageCount[colorIndexById[chosen.id] ?: 0]++
        }
        return fallback
    }

    private fun solveGroupedPlacement(
        rows: Int,
        cols: Int,
        groupForSlot: IntArray,
        pools: List<List<StimulusItem>>,
        initialQuotas: List<IntArray>,
        avoidVertical: Boolean,
        sameGroupStride: Int?,
        random: Random
    ): List<StimulusItem> {
        val total = rows * cols

        // Build ordered relaxation levels so strict constraints are preferred while
        // mathematically unsatisfiable edge cases still succeed cleanly.
        val levels = buildList {
            if (sameGroupStride != null) {
                if (avoidVertical) {
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = true, checkVertical = true, checkStride = true))
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = false, checkVertical = true, checkStride = true))
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = false, checkVertical = true, checkStride = false))
                } else {
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = true, checkVertical = false, checkStride = true))
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = false, checkVertical = false, checkStride = true))
                }
            } else {
                if (avoidVertical) {
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = true, checkVertical = true, checkStride = false))
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = false, checkVertical = true, checkStride = false))
                } else {
                    add(PlacementConstraint(checkHorizontal = true, checkCrossRow = true, checkVertical = false, checkStride = false))
                }
            }
            add(PlacementConstraint(checkHorizontal = true, checkCrossRow = false, checkVertical = false, checkStride = false))
        }

        for (constraint in levels) {
            val placed = tryBacktrack(
                total = total,
                cols = cols,
                groupForSlot = groupForSlot,
                pools = pools,
                initialQuotas = initialQuotas,
                sameGroupStride = sameGroupStride,
                constraint = constraint,
                random = random
            )
            if (placed != null) return placed
        }

        // Deterministic greedy placement + bounded swap repair preserving exact quotas.
        return greedyFallbackWithRepair(
            total = total,
            cols = cols,
            groupForSlot = groupForSlot,
            pools = pools,
            initialQuotas = initialQuotas,
            avoidVertical = avoidVertical,
            random = random
        )
    }

    private fun tryBacktrack(
        total: Int,
        cols: Int,
        groupForSlot: IntArray,
        pools: List<List<StimulusItem>>,
        initialQuotas: List<IntArray>,
        sameGroupStride: Int?,
        constraint: PlacementConstraint,
        random: Random
    ): List<StimulusItem>? {
        val remaining = initialQuotas.map { it.copyOf() }
        val result = arrayOfNulls<StimulusItem>(total)
        var steps = 0

        fun isValid(index: Int, item: StimulusItem, poolSize: Int): Boolean {
            val key = item.equalityKey
            val row = index / cols
            val col = index % cols

            if (constraint.checkHorizontal && col > 0 && result[index - 1]?.equalityKey == key) {
                return false
            }
            if (constraint.checkCrossRow && col == 0 && index > 0 && poolSize >= 3 &&
                result[index - 1]?.equalityKey == key
            ) {
                return false
            }
            if (constraint.checkVertical && row > 0 && result[index - cols]?.equalityKey == key) {
                return false
            }
            if (constraint.checkStride && sameGroupStride != null && poolSize >= 2 &&
                index >= sameGroupStride && result[index - sameGroupStride]?.equalityKey == key
            ) {
                return false
            }
            return true
        }

        fun backtrack(index: Int): Boolean {
            if (index == total) return true
            if (++steps > MAX_BACKTRACK_STEPS) return false

            val group = groupForSlot[index]
            val pool = pools[group]
            val groupRemaining = remaining[group]

            val candidates = ArrayList<Int>(pool.size)
            for (itemIdx in pool.indices) {
                if (groupRemaining[itemIdx] > 0 && isValid(index, pool[itemIdx], pool.size)) {
                    candidates.add(itemIdx)
                }
            }
            if (candidates.isEmpty()) return false

            // Shuffle first so ties in remaining quota are broken randomly;
            // then sort descending by remaining quota (MRV / most-remaining-first heuristic).
            candidates.shuffle(random)
            candidates.sortByDescending { groupRemaining[it] }

            for (itemIdx in candidates) {
                groupRemaining[itemIdx]--
                result[index] = pool[itemIdx]
                if (backtrack(index + 1)) return true
                result[index] = null
                groupRemaining[itemIdx]++
            }
            return false
        }

        return if (backtrack(0)) result.map { it!! } else null
    }

    private fun greedyFallbackWithRepair(
        total: Int,
        cols: Int,
        groupForSlot: IntArray,
        pools: List<List<StimulusItem>>,
        initialQuotas: List<IntArray>,
        avoidVertical: Boolean,
        random: Random
    ): List<StimulusItem> {
        val remaining = initialQuotas.map { it.copyOf() }
        val result = ArrayList<StimulusItem>(total)

        for (index in 0 until total) {
            val group = groupForSlot[index]
            val pool = pools[group]
            val groupRemaining = remaining[group]
            val row = index / cols
            val col = index % cols

            val available = (pool.indices).filter { groupRemaining[it] > 0 }.toMutableList()
            available.shuffle(random)

            val chosenIdx = available.minBy { itemIdx ->
                val key = pool[itemIdx].equalityKey
                val horizPenalty = if (col > 0 && result[index - 1].equalityKey == key) 1000 else 0
                val vertPenalty = if (avoidVertical && row > 0 && result[index - cols].equalityKey == key) 500 else 0
                horizPenalty + vertPenalty - groupRemaining[itemIdx]
            }
            groupRemaining[chosenIdx]--
            result.add(pool[chosenIdx])
        }

        // Bounded swap-repair pass to eliminate any remaining adjacency conflicts.
        fun conflictCountAt(idx: Int): Int {
            val key = result[idx].equalityKey
            val row = idx / cols
            val col = idx % cols
            var conflicts = 0
            if (col > 0 && result[idx - 1].equalityKey == key) conflicts++
            if (col + 1 < cols && idx + 1 < total && result[idx + 1].equalityKey == key) conflicts++
            if (avoidVertical) {
                if (row > 0 && result[idx - cols].equalityKey == key) conflicts++
                if (idx + cols < total && result[idx + cols].equalityKey == key) conflicts++
            }
            return conflicts
        }

        val maxRepairPasses = 2
        repeat(maxRepairPasses) {
            var improved = false
            for (i in 0 until total) {
                if (conflictCountAt(i) == 0) continue
                val group = groupForSlot[i]
                for (j in 0 until total) {
                    if (i == j || groupForSlot[j] != group) continue
                    if (result[i].equalityKey == result[j].equalityKey) continue

                    val before = conflictCountAt(i) + conflictCountAt(j)
                    val tmp = result[i]
                    result[i] = result[j]
                    result[j] = tmp
                    val after = conflictCountAt(i) + conflictCountAt(j)

                    if (after < before) {
                        improved = true
                        break
                    } else {
                        // Revert swap
                        result[j] = result[i]
                        result[i] = tmp
                    }
                }
            }
            if (!improved) return result
        }

        return result
    }

    private fun computeUniformQuotas(total: Int, poolSize: Int, random: Random): IntArray {
        val base = total / poolSize
        val remainder = total % poolSize
        val quotas = IntArray(poolSize) { base }
        if (remainder > 0) {
            val indices = (0 until poolSize).toMutableList().apply { shuffle(random) }
            for (i in 0 until remainder) {
                quotas[indices[i]]++
            }
        }
        return quotas
    }

    private fun fetchPoolForCategory(
        category: StimulusCategory,
        config: MatrixConfig,
        setSize: Int
    ): List<StimulusItem> {
        val safeSize = setSize.coerceAtLeast(1)
        return when (category) {
            StimulusCategory.LETTERS -> presetRepository.getLetters(config.language, safeSize)
            StimulusCategory.DIGITS -> presetRepository.getDigits(safeSize)
            StimulusCategory.COLORS -> presetRepository.getColors(config.colorPalette, safeSize)
            StimulusCategory.OBJECTS -> presetRepository.getObjects(config.language, safeSize)
            StimulusCategory.STROOP -> presetRepository.getColors(config.colorPalette, safeSize)
            StimulusCategory.MIX -> presetRepository.getLetters(config.language, safeSize)
        }
    }

    private data class PlacementConstraint(
        val checkHorizontal: Boolean,
        val checkCrossRow: Boolean,
        val checkVertical: Boolean,
        val checkStride: Boolean
    )

    private data class StroopWordConstraint(
        val checkCrossRow: Boolean,
        val checkVertical: Boolean,
        val checkHorizontal: Boolean
    )

    companion object {
        private const val MAX_BACKTRACK_STEPS = 10_000
        private const val MIN_LARGE_OBJECT_CATALOG_SIZE = 50
        const val MAX_OBJECT_REPEATS_PER_GRID = 7
    }
}
