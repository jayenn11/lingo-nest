package com.example.lingonest.utils.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationEvaluatorTest {

    @Test
    fun `evaluate returns 100 percent and excellent feedback on exact match`() {
        val result = PronunciationEvaluator.evaluate(
            targetSentence = "Good morning, nice to meet you",
            spokenText = "Good morning nice to meet you"
        )

        assertEquals(100, result.scorePercent)
        assertEquals("Pengucapan Sangat Baik!", result.feedbackMessage)
        assertEquals(6, result.wordResults.size)
        assertTrue(result.wordResults.all { it.isMatched })
    }

    @Test
    fun `evaluate ignores punctuation and capitalization differences`() {
        val result = PronunciationEvaluator.evaluate(
            targetSentence = "Excuse me, how are you doing today?",
            spokenText = "EXCUSE ME how are YOU doing TODAY!"
        )

        assertEquals(100, result.scorePercent)
        assertEquals("Pengucapan Sangat Baik!", result.feedbackMessage)
        assertTrue(result.wordResults.all { it.isMatched })
    }

    @Test
    fun `evaluate handles partial match with skipped word and gives medium feedback`() {
        // 4 out of 5 words matched = 80%
        val result = PronunciationEvaluator.evaluate(
            targetSentence = "Where is the nearest station",
            spokenText = "Where is nearest station"
        )

        assertEquals(80, result.scorePercent)
        assertEquals("Cukup Baik, Terus Latih!", result.feedbackMessage)
        assertEquals(
            listOf(
                WordEvaluation("Where", true),
                WordEvaluation("is", true),
                WordEvaluation("the", false),
                WordEvaluation("nearest", true),
                WordEvaluation("station", true)
            ),
            result.wordResults
        )
    }

    @Test
    fun `evaluate returns low score feedback when match is under 60 percent`() {
        // 2 out of 5 words matched = 40%
        val result = PronunciationEvaluator.evaluate(
            targetSentence = "Walk straight ahead and turn left",
            spokenText = "Walk left"
        )

        assertEquals(33, result.scorePercent)
        assertEquals("Coba Ulangi Lebih Perlahan", result.feedbackMessage)
        assertTrue(result.wordResults[0].isMatched)
        assertFalse(result.wordResults[1].isMatched)
        assertTrue(result.wordResults[5].isMatched)
    }

    @Test
    fun `evaluate returns zero percent and all unmatched on empty or whitespace spoken input`() {
        val result = PronunciationEvaluator.evaluate(
            targetSentence = "Could I see the menu please?",
            spokenText = "   "
        )

        assertEquals(0, result.scorePercent)
        assertEquals("Coba Ulangi Lebih Perlahan", result.feedbackMessage)
        assertEquals(6, result.wordResults.size)
        assertTrue(result.wordResults.none { it.isMatched })
    }

    @Test
    fun `evaluate handles extra filler words in spoken text`() {
        val result = PronunciationEvaluator.evaluate(
            targetSentence = "I study in the campus library",
            spokenText = "uh I really study in the big campus library"
        )

        assertEquals(100, result.scorePercent)
        assertEquals("Pengucapan Sangat Baik!", result.feedbackMessage)
        assertTrue(result.wordResults.all { it.isMatched })
    }
}
