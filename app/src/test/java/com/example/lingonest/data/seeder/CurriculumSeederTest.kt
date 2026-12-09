package com.example.lingonest.data.seeder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumSeederTest {

    @Test
    fun `initial languages contain 3 languages with only English active`() {
        val languages = CurriculumSeeder.getInitialLanguages()

        assertEquals(3, languages.size)
        assertEquals(listOf("lang_en", "lang_ja", "lang_ko"), languages.map { it.language_id })

        val english = languages.first { it.language_id == "lang_en" }
        assertTrue(english.is_active)
        assertEquals("en-US", english.locale_code)
        assertEquals(4, english.level_count)

        val japanese = languages.first { it.language_id == "lang_ja" }
        assertFalse(japanese.is_active)
        assertEquals("ja-JP", japanese.locale_code)

        val korean = languages.first { it.language_id == "lang_ko" }
        assertFalse(korean.is_active)
        assertEquals("ko-KR", korean.locale_code)
    }

    @Test
    fun `initial modules contain 4 ordered English modules`() {
        val modules = CurriculumSeeder.getInitialModules()

        assertEquals(4, modules.size)
        assertEquals(modules.size, modules.map { it.module_id }.distinct().size)
        assertTrue(modules.all { it.language_id == "lang_en" })
        assertEquals(
            listOf("Daily Greetings", "Campus & Study", "Food & Ordering", "Travel & Directions"),
            modules.sortedBy { it.urutan }.map { it.judul }
        )
    }

    @Test
    fun `initial vocabularies contain 32 items with 8 per module and complete fields`() {
        val modules = CurriculumSeeder.getInitialModules()
        val vocabularies = CurriculumSeeder.getInitialVocabularies()

        assertEquals(32, vocabularies.size)
        assertEquals(vocabularies.size, vocabularies.map { it.vocab_id }.distinct().size)

        modules.forEach { module ->
            val moduleVocabs = vocabularies.filter { it.module_id == module.module_id }
            assertEquals("Expected 8 vocabularies for ${module.judul}", 8, moduleVocabs.size)
        }

        vocabularies.forEach { vocab ->
            assertTrue(vocab.vocab_id.isNotBlank())
            assertTrue(vocab.target_text.isNotBlank())
            assertTrue(vocab.phonetic_or_romanization.isNotBlank())
            assertTrue(vocab.translation.isNotBlank())
            assertTrue(vocab.example_sentence.isNotBlank())
            assertTrue(vocab.example_translation.isNotBlank())
            assertEquals("en-US", vocab.locale_code)
        }
    }

    @Test
    fun `initial quizzes contain 20 items with 5 per module and valid options`() {
        val modules = CurriculumSeeder.getInitialModules()
        val quizzes = CurriculumSeeder.getInitialQuizzes()

        assertEquals(20, quizzes.size)
        assertEquals(quizzes.size, quizzes.map { it.quiz_id }.distinct().size)

        modules.forEach { module ->
            val moduleQuizzes = quizzes.filter { it.module_id == module.module_id }
            assertEquals("Expected 5 quizzes for ${module.judul}", 5, moduleQuizzes.size)
        }

        quizzes.forEach { quiz ->
            assertTrue(quiz.quiz_id.isNotBlank())
            assertTrue(quiz.pertanyaan.isNotBlank())
            assertEquals(4, quiz.options.size)
            assertTrue(quiz.options.all { it.isNotBlank() })
            assertTrue(quiz.correct_index in 0..3)
            assertTrue(quiz.explanation.isNotBlank())
            assertEquals(15, quiz.xp_reward)
        }
    }

    @Test
    fun `initial speaking prompts contain 16 items with 4 per module and complete fields`() {
        val modules = CurriculumSeeder.getInitialModules()
        val prompts = CurriculumSeeder.getInitialSpeakingPrompts()

        assertEquals(16, prompts.size)
        assertEquals(prompts.size, prompts.map { it.prompt_id }.distinct().size)

        modules.forEach { module ->
            val modulePrompts = prompts.filter { it.module_id == module.module_id }
            assertEquals("Expected 4 speaking prompts for ${module.judul}", 4, modulePrompts.size)
        }

        prompts.forEach { prompt ->
            assertTrue(prompt.prompt_id.isNotBlank())
            assertTrue(prompt.target_sentence.isNotBlank())
            assertTrue(prompt.phonetic_or_romanization.isNotBlank())
            assertTrue(prompt.translation.isNotBlank())
            assertEquals("en-US", prompt.locale_code)
        }
    }

    @Test
    fun `initial study groups contain 2 groups with 1 welcome message each`() {
        val groups = CurriculumSeeder.getInitialStudyGroups()
        val welcomeMessages = CurriculumSeeder.getInitialWelcomeMessages()

        assertEquals(2, groups.size)
        assertEquals(
            listOf("English Speaking Club", "Daily Vocabulary Buddies"),
            groups.map { it.nama_grup }
        )

        groups.forEach { group ->
            val message = welcomeMessages[group.group_id]
            assertNotNull("Expected welcome message for ${group.group_id}", message)
            assertTrue(message!!.text.isNotBlank())
            assertTrue(message.sender_name.isNotBlank())
        }
    }
}
