package com.example.lingonest.utils.speech

import java.util.Locale
import kotlin.math.roundToInt

data class WordEvaluation(
    val word: String,
    val isMatched: Boolean
)

data class PronunciationResult(
    val scorePercent: Int,
    val wordResults: List<WordEvaluation>,
    val feedbackMessage: String
)

object PronunciationEvaluator {

    private data class TargetToken(
        val displayWord: String,
        val normalized: String
    )

    private val nonWordCharsRegex = Regex("[^\\p{L}\\p{N}]")
    private val whitespaceRegex = Regex("\\s+")
    private val outerPunctuationChars = charArrayOf(
        '!', '?', ',', '.', ';', ':', '"', '\'', '(', ')', '[', ']', '{', '}',
        '«', '»', '„', '“', '”', '‘', '’', '—', '–', '-'
    )

    fun evaluate(targetSentence: String, spokenText: String): PronunciationResult {
        val targetTokens = tokenizeTarget(targetSentence)
        if (targetTokens.isEmpty()) {
            return PronunciationResult(
                scorePercent = 0,
                wordResults = emptyList(),
                feedbackMessage = feedbackForScore(0)
            )
        }

        val spokenTokens = tokenizeSpoken(spokenText)
        if (spokenTokens.isEmpty()) {
            return PronunciationResult(
                scorePercent = 0,
                wordResults = targetTokens.map { WordEvaluation(word = it.displayWord, isMatched = false) },
                feedbackMessage = feedbackForScore(0)
            )
        }

        val matchedIndices = findMatchedTargetIndices(
            target = targetTokens.map { it.normalized },
            spoken = spokenTokens
        )

        val wordResults = targetTokens.mapIndexed { index, token ->
            WordEvaluation(
                word = token.displayWord,
                isMatched = index in matchedIndices
            )
        }

        val matchedCount = matchedIndices.size
        val scorePercent = ((matchedCount * 100.0) / targetTokens.size)
            .roundToInt()
            .coerceIn(0, 100)

        return PronunciationResult(
            scorePercent = scorePercent,
            wordResults = wordResults,
            feedbackMessage = feedbackForScore(scorePercent)
        )
    }

    private fun tokenizeTarget(sentence: String): List<TargetToken> {
        return sentence.trim()
            .split(whitespaceRegex)
            .mapNotNull { raw ->
                val normalized = normalizeToken(raw)
                if (normalized.isEmpty()) {
                    null
                } else {
                    val trimmedDisplay = raw.trim(*outerPunctuationChars).ifEmpty { raw }
                    TargetToken(displayWord = trimmedDisplay, normalized = normalized)
                }
            }
    }

    private fun tokenizeSpoken(text: String): List<String> {
        return text.trim()
            .split(whitespaceRegex)
            .map(::normalizeToken)
            .filter { it.isNotEmpty() }
    }

    private fun normalizeToken(token: String): String {
        return token.lowercase(Locale.ROOT).replace(nonWordCharsRegex, "")
    }

    /**
     * Order-preserving Longest Common Subsequence (LCS) matching so skipped or extra
     * words do not penalize subsequent aligned words.
     */
    private fun findMatchedTargetIndices(target: List<String>, spoken: List<String>): Set<Int> {
        val m = target.size
        val n = spoken.size
        val dp = Array(m + 1) { IntArray(n + 1) }

        for (i in 1..m) {
            for (j in 1..n) {
                dp[i][j] = if (target[i - 1] == spoken[j - 1]) {
                    dp[i - 1][j - 1] + 1
                } else {
                    maxOf(dp[i - 1][j], dp[i][j - 1])
                }
            }
        }

        val matched = HashSet<Int>()
        var i = m
        var j = n
        while (i > 0 && j > 0) {
            when {
                target[i - 1] == spoken[j - 1] -> {
                    matched.add(i - 1)
                    i--
                    j--
                }
                dp[i - 1][j] >= dp[i][j - 1] -> i--
                else -> j--
            }
        }
        return matched
    }

    private fun feedbackForScore(scorePercent: Int): String = when {
        scorePercent >= 85 -> "Pengucapan Sangat Baik!"
        scorePercent >= 60 -> "Cukup Baik, Terus Latih!"
        else -> "Coba Ulangi Lebih Perlahan"
    }
}
