package com.example.ran_training.domain.analytics

import com.example.ran_training.domain.model.MatrixCell
import com.example.ran_training.domain.model.RanMatrix
import com.example.ran_training.domain.model.StimulusCategory
import com.example.ran_training.domain.model.StimulusItem
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.StroopInstruction

/**
 * Evaluates spoken ASR transcripts against a [RanMatrix] using prefix dynamic-programming
 * sequence alignment. Returns both:
 * - [matchedCellIndices]: cells correctly named (rendered grayed-out)
 * - [mismatchedCellIndices]: cells with substitution or skip errors (rendered red)
 */
class SpeechErrorEvaluator {

    data class EvaluationResult(
        val spokenTokenCount: Int,
        val matchedCellIndices: Set<Int>,
        val mismatchedCellIndices: Set<Int>,
        val reachedEndOfMatrix: Boolean = false
    )

    fun evaluateBestHypothesis(
        matrix: RanMatrix,
        hypotheses: List<String>,
        language: StimulusLanguage,
        cellInkColors: Map<Int, Long> = emptyMap()
    ): EvaluationResult {
        val nonBlank = hypotheses.filter { it.isNotBlank() }.distinct()
        if (nonBlank.isEmpty()) return EvaluationResult(0, emptySet(), emptySet())
        return nonBlank
            .map { evaluate(matrix, it, language, cellInkColors) }
            .maxWithOrNull(
                compareBy<EvaluationResult> { it.matchedCellIndices.size }
                    .thenByDescending { it.mismatchedCellIndices.size }
            ) ?: EvaluationResult(0, emptySet(), emptySet())
    }

    fun evaluate(
        matrix: RanMatrix,
        spokenTranscript: String,
        language: StimulusLanguage,
        cellInkColors: Map<Int, Long> = emptyMap()
    ): EvaluationResult {
        val rawTokens = tokenize(spokenTranscript, matrix)
        if (rawTokens.isEmpty() || matrix.cells.isEmpty()) {
            return EvaluationResult(0, emptySet(), emptySet())
        }

        // For Objects mode: gray out named objects progressively without flagging automatic red errors
        // (objects have many valid synonyms like "кот / кошка / котик").
        if (matrix.config.category == StimulusCategory.OBJECTS) {
            val count = minOf(rawTokens.size, matrix.cells.size)
            val matched = (0 until count).map { matrix.cells[it].index }.toSet()
            return EvaluationResult(
                spokenTokenCount = rawTokens.size,
                matchedCellIndices = matched,
                mismatchedCellIndices = emptySet(),
                reachedEndOfMatrix = count >= matrix.cells.size
            )
        }

        val cells = matrix.cells
        val n = rawTokens.size
        // Allow aligning up to n + 3 cells ahead (to accommodate skipped items without scanning the entire 50-cell grid)
        val maxCells = minOf(cells.size, n + 3)

        // Precompute match matrix: match[i][j] = does rawTokens[i] match cells[j]?
        val isMatch = Array(n) { i ->
            BooleanArray(maxCells) { j ->
                matchesCell(cells[j], rawTokens[i], matrix.config.stroopInstruction, language)
            }
        }

        // DP: dp[i][j] = min cost to align tokens[0 until i] with cells[0 until j]
        // Extra ASR artifacts/stutters (cost 1) are cheaper than falsely flagging a real cell (cost 2).
        val inf = 1_000_000
        val dp = Array(n + 1) { IntArray(maxCells + 1) { inf } }
        val op = Array(n + 1) { IntArray(maxCells + 1) } // 1=diag(match/sub), 2=up(extra token), 3=left(skip cell)

        dp[0][0] = 0
        for (i in 1..n) {
            dp[i][0] = i * 2
            op[i][0] = 2
        }
        for (j in 1..maxCells) {
            dp[0][j] = j * 2
            op[0][j] = 3
        }

        for (i in 1..n) {
            for (j in 1..maxCells) {
                val diagCost = dp[i - 1][j - 1] + if (isMatch[i - 1][j - 1]) 0 else 2
                val skipTokenCost = dp[i - 1][j] + 2
                val skipCellCost = dp[i][j - 1] + 2

                var best = diagCost
                var bestOp = 1
                if (skipTokenCost < best) {
                    best = skipTokenCost
                    bestOp = 2
                }
                if (skipCellCost < best) {
                    best = skipCellCost
                    bestOp = 3
                }
                dp[i][j] = best
                op[i][j] = bestOp
            }
        }

        // Choose best ending cell j in [1..maxCells] for all n tokens (preferring j closest to n on ties)
        var bestJ = minOf(n, maxCells)
        var bestScore = dp[n][bestJ]
        for (j in 1..maxCells) {
            val score = dp[n][j]
            if (score < bestScore || (score == bestScore && kotlin.math.abs(j - n) < kotlin.math.abs(bestJ - n))) {
                bestScore = score
                bestJ = j
            }
        }

        // Backtrack to classify each aligned cell in 0 until bestJ as matched (gray) or mismatched (red)
        val matched = mutableSetOf<Int>()
        val mismatched = mutableSetOf<Int>()
        var i = n
        var j = bestJ
        while (i > 0 || j > 0) {
            when (op[i][j]) {
                1 -> {
                    if (isMatch[i - 1][j - 1]) {
                        matched.add(cells[j - 1].index)
                    } else {
                        mismatched.add(cells[j - 1].index)
                    }
                    i--
                    j--
                }
                2 -> {
                    // Extra filler/stutter token: does not mark a cell
                    i--
                }
                3 -> {
                    // Skipped cell: mark as error
                    mismatched.add(cells[j - 1].index)
                    j--
                }
                else -> break
            }
        }

        val lastCellIndex = cells.last().index
        val reachedEnd = (lastCellIndex in matched || lastCellIndex in mismatched) &&
            n >= (cells.size - 2).coerceAtLeast(1)

        return EvaluationResult(
            spokenTokenCount = n,
            matchedCellIndices = matched,
            mismatchedCellIndices = mismatched,
            reachedEndOfMatrix = reachedEnd
        )
    }

    internal fun tokenize(transcript: String, matrix: RanMatrix): List<String> {
        val cleaned = transcript
            .lowercase()
            .replace('ё', 'е')
            .replace(Regex("[^a-zа-я0-9\\s]"), " ")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val isLetterGrid = matrix.config.category == StimulusCategory.LETTERS &&
            matrix.cells.all { it.stimulus is StimulusItem.Letter }
        val knownPhoneticWords = PHONETIC_LETTER_MAP.keys
        val poolLetters = if (isLetterGrid) {
            matrix.cells
                .mapNotNull { (it.stimulus as? StimulusItem.Letter)?.symbol?.lowercase()?.replace('ё', 'е') }
                .toSet()
        } else {
            emptySet()
        }

        val result = mutableListOf<String>()
        for (word in cleaned.split(Regex("\\s+"))) {
            if (word.isEmpty()) continue
            when {
                // Split glued digits like "246" -> "2", "4", "6"
                word.all { it.isDigit() } && word.length > 1 -> {
                    word.forEach { ch -> result.add(ch.toString()) }
                }
                // In pure Letters mode, split glued letter clusters (e.g. "ТТН", "тооо", "атсон")
                // and collapse consecutive duplicate chars (since RAN forbids adjacent identical letters)
                isLetterGrid && word.length in 2..12 && word !in knownPhoneticWords && word.all { it.isLetter() } -> {
                    var prevChar: Char? = null
                    for (ch in word) {
                        if (ch == prevChar) continue
                        prevChar = ch
                        val mapped = mapConfusableNonPoolLetter(ch.toString(), poolLetters)
                        result.add(mapped)
                    }
                }
                isLetterGrid -> {
                    val norm = normalizeLetter(word)
                    result.add(mapConfusableNonPoolLetter(norm, poolLetters))
                }
                else -> result.add(word)
            }
        }
        return result
    }

    /**
     * If Google ASR mishears a rapid letter as an acoustically near-identical consonant
     * that is NOT even in the matrix's stimulus pool (e.g. "м" instead of "н" in {А,О,С,Н,Т}),
     * snap it to the matching pool letter.
     */
    private fun mapConfusableNonPoolLetter(letter: String, poolLetters: Set<String>): String {
        if (poolLetters.isEmpty() || letter in poolLetters) return letter
        val candidates = ACOUSTIC_CONFUSABLES[letter].orEmpty()
        return candidates.firstOrNull { it in poolLetters } ?: letter
    }

    private fun matchesCell(
        cell: MatrixCell,
        spokenToken: String,
        stroopInstruction: StroopInstruction,
        language: StimulusLanguage
    ): Boolean {
        return when (val item = cell.stimulus) {
            is StimulusItem.Digit -> {
                val normalized = normalizeDigit(spokenToken)
                normalized == item.symbol
            }

            is StimulusItem.Letter -> {
                val expected = item.symbol.lowercase().replace('ё', 'е')
                val normalized = normalizeLetter(spokenToken)
                lettersEquivalent(normalized, expected) || lettersEquivalent(spokenToken, expected)
            }

            is StimulusItem.ColorPatch -> {
                matchesColorName(spokenToken, item.color.localizedName(language))
            }

            is StimulusItem.StroopWord -> {
                val targetName = if (stroopInstruction == StroopInstruction.NAME_INK_COLOR) {
                    item.inkColor.localizedName(language)
                } else {
                    item.wordText
                }
                matchesColorName(spokenToken, targetName)
            }

            is StimulusItem.ObjectIcon -> {
                val expectedWords = (
                    item.stimulusObject.labelRu + " " + item.stimulusObject.labelEn
                    )
                    .lowercase()
                    .replace('ё', 'е')
                    .split(Regex("[\\s,-]+"))
                    .filter { it.length >= 2 }
                val stem = spokenToken.take(4)
                expectedWords.any { exp ->
                    exp == spokenToken ||
                        (stem.length >= 3 && exp.startsWith(stem)) ||
                        (exp.length >= 3 && spokenToken.startsWith(exp.take(4)))
                }
            }
        }
    }

    private fun normalizeDigit(token: String): String = when (token) {
        "0", "ноль", "нуль", "zero", "oh" -> "0"
        "1", "один", "одна", "раз", "единица", "one", "won" -> "1"
        "2", "два", "две", "двойка", "two", "to", "too" -> "2"
        "3", "три", "тройка", "three", "tree" -> "3"
        "4", "четыре", "четверка", "four", "for" -> "4"
        "5", "пять", "пятерка", "five" -> "5"
        "6", "шесть", "шестерка", "six" -> "6"
        "7", "семь", "семерка", "seven" -> "7"
        "8", "восемь", "восьмерка", "eight", "ate" -> "8"
        "9", "девять", "девятка", "nine" -> "9"
        else -> token
    }

    private fun normalizeLetter(token: String): String =
        PHONETIC_LETTER_MAP[token] ?: token.take(1)

    /**
     * Treats Latin/Cyrillic visual homoglyphs and direct phonetic equivalents as matching
     * (e.g. Google ASR outputting Latin "choat ohc" when the user reads Cyrillic "С Н О А Т О Н С").
     */
    private fun lettersEquivalent(spoken: String, expected: String): Boolean {
        if (spoken == expected) return true
        val s = spoken.take(1)
        val e = expected.take(1)
        if (s == e) return true
        return LETTER_EQUIVALENCE_GROUPS.any { group -> s in group && e in group }
    }

    private fun matchesColorName(spoken: String, expectedColorName: String): Boolean {
        val exp = expectedColorName.lowercase().replace('ё', 'е').trim()
        if (spoken == exp) return true
        val expWords = exp.split(" ").filter { it.length >= 3 }
        if (expWords.any { w ->
                val root = w.take(minOf(4, w.length))
                spoken.startsWith(root) || w.startsWith(spoken.take(minOf(4, spoken.length)))
            }
        ) {
            return true
        }
        // Common Russian color synonyms
        return when {
            exp.contains("син") && spoken.startsWith("голуб") -> true
            exp.contains("голуб") && spoken.startsWith("син") -> true
            exp.contains("красн") && spoken.startsWith("ал") -> true
            exp.contains("фиолет") && spoken.startsWith("пурпур") -> true
            else -> false
        }
    }

    companion object {
        private val ACOUSTIC_CONFUSABLES = mapOf(
            "м" to listOf("н"),
            "m" to listOf("н", "n"),
            "д" to listOf("т"),
            "d" to listOf("т", "t"),
            "з" to listOf("с"),
            "z" to listOf("с", "s"),
            "ф" to listOf("в"),
            "п" to listOf("б", "т"),
            "э" to listOf("е", "а")
        )

        private val LETTER_EQUIVALENCE_GROUPS = listOf(
            setOf("а", "a"),
            setOf("о", "o"),
            setOf("с", "c", "s"),
            setOf("н", "h", "n"),
            setOf("т", "t"),
            setOf("р", "p", "r"),
            setOf("е", "e"),
            setOf("к", "k"),
            setOf("м", "m"),
            setOf("х", "x"),
            setOf("в", "b", "v"),
            setOf("у", "y", "u"),
            setOf("и", "i"),
            setOf("д", "d"),
            setOf("л", "l"),
            setOf("г", "g"),
            setOf("з", "z"),
            setOf("ф", "f")
        )

        private val PHONETIC_LETTER_MAP = mapOf(
            // Russian phonetic letter names
            "а" to "а",
            "б" to "б", "бэ" to "б", "бе" to "б",
            "в" to "в", "вэ" to "в", "ве" to "в",
            "г" to "г", "гэ" to "г", "ге" to "г",
            "д" to "д", "дэ" to "д", "де" to "д",
            "е" to "е",
            "ж" to "ж", "жэ" to "ж", "же" to "ж",
            "з" to "з", "зэ" to "з", "зе" to "з",
            "и" to "и",
            "к" to "к", "ка" to "к",
            "л" to "л", "эл" to "л", "эль" to "л",
            "м" to "м", "эм" to "м",
            "н" to "н", "эн" to "н", "ен" to "н",
            "о" to "о",
            "п" to "п", "пэ" to "п", "пе" to "п",
            "р" to "р", "эр" to "р", "ер" to "р",
            "с" to "с", "эс" to "с", "ес" to "с",
            "т" to "т", "тэ" to "т", "те" to "т",
            "у" to "у",
            "ф" to "ф", "эф" to "ф",
            "х" to "х", "ха" to "х",
            "ч" to "ч", "че" to "ч",
            "ш" to "ш", "ша" to "ш",
            "я" to "я",
            // English phonetic letter names
            "ay" to "a", "eh" to "a", "hey" to "a",
            "bee" to "b", "be" to "b",
            "see" to "c", "sea" to "c",
            "dee" to "d",
            "ee" to "e",
            "ef" to "f",
            "gee" to "g",
            "aitch" to "h",
            "eye" to "i", "aye" to "i",
            "jay" to "j",
            "kay" to "k", "ok" to "k",
            "el" to "l",
            "em" to "m",
            "en" to "n", "in" to "n",
            "oh" to "o", "owe" to "o",
            "pee" to "p", "pea" to "p",
            "cue" to "q", "queue" to "q",
            "are" to "r", "our" to "r",
            "es" to "s",
            "tea" to "t", "tee" to "t",
            "you" to "u", "ewe" to "u",
            "vee" to "v",
            "ex" to "x",
            "why" to "y",
            "zee" to "z", "zed" to "z"
        )
    }
}
