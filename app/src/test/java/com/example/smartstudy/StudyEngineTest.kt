package com.example.smartstudy

import com.example.smartstudy.ai.*
import org.junit.Assert.*
import org.junit.Test

class StudyEngineTest {
    private val notes = "Kotlin provides null safety for Android applications. " +
        "Room stores structured notes in a local database. " +
        "Camera captures images for text recognition. " +
        "Practice questions help learners review important concepts."

    @Test fun summaryUsesOriginalSentences() {
        val result = AIBrain.summarize(notes, 2)
        assertEquals(2, result.count { it == '.' })
        assertTrue(result.split(". ").all { notes.contains(it.trimEnd('.')) })
    }

    @Test fun generatedQuestionsAreAnswerable() {
        val result = AIBrain.process(notes)
        assertTrue(result.questions.isNotEmpty())
        assertTrue(result.questions.all { it.type != QuestionType.SHORT_ANSWER && it.questionText.contains("_____") })
        for (q in result.questions.filter { it.type == QuestionType.MCQ }) {
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue(q.correctAnswer in q.options)
        }
    }

    @Test fun keywordsAreStableAndUnique() {
        val words = AIBrain.extractKeywords(notes)
        assertEquals(words, AIBrain.extractKeywords(notes))
        assertEquals(words.size, words.toSet().size)
    }

    @Test fun blankInputRejected() {
        assertThrows(IllegalArgumentException::class.java) { AIBrain.process(" ") }
    }

    @Test fun oversizedInputRejected() {
        assertThrows(IllegalArgumentException::class.java) { AIBrain.process("a".repeat(20001)) }
    }

    @Test fun noInventedQuizForStopWords() {
        assertTrue(AIBrain.process("The and is of to in that.").questions.isEmpty())
    }

    @Test fun exactAnswerIgnoresCaseAndWhitespace() {
        val q = Question(type=QuestionType.FILL_BLANK, questionText="_____", correctAnswer="Kotlin", difficulty=Difficulty.EASY, weight=1)
        assertTrue(AIBrain.isCorrect(q, " Kotlin "))
        assertFalse(AIBrain.isCorrect(q, "long unrelated answer"))
    }

    @Test fun quizProgressAndZeroScoresAreAccurate() {
        val q = Question(type=QuestionType.FILL_BLANK, questionText="_____", correctAnswer="Room", difficulty=Difficulty.EASY, weight=1)
        val session = QuizSession(listOf(q,q))
        assertNull(session.submit(" "))
        assertEquals(0, session.answered)
        assertEquals(false, session.submit("Wrong"))
        assertEquals(0, session.percentage)
        assertEquals(true, session.submit("room"))
        assertEquals(50, session.percentage)
        assertTrue(session.complete)
        assertNull(session.submit("Room"))
    }
}
