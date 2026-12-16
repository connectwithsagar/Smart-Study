package com.example.smartstudy.ai

import java.util.Locale

/** Deterministic, extractive English-oriented study tools; no network requests. */
object AIBrain {
    const val MAX_TEXT_LENGTH = 20_000
    private val stopWords = """
        the and is of to in that it with as for was on are by at be this from or
        had an they which you were has have can will would should could their
        about into there these those than then when where what who how also such
        some many more most each only very your because but not been being
    """.trimIndent().split(Regex("\\s+")).toSet()
    private val word = Regex("[\\p{L}][\\p{L}\\p{N}'’\\-]*")

    private fun normalized(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun tokens(text: String): List<String> =
        word.findAll(text).map { normalized(it.value) }.filter {
            it.length >= 3 && it !in stopWords
        }.toList()

    private fun sentences(text: String): List<String> =
        text.trim().split(Regex("(?<=[.!?])\\s+|[\\r\\n]+"))
            .map { it.trim() }.filter { it.isNotBlank() }.distinct()

    private fun frequencies(text: String): Map<String, Int> =
        tokens(text).groupingBy { it }.eachCount()

    private fun validate(text: String) {
        require(text.isNotBlank()) { "Enter some notes first." }
        require(text.length <= MAX_TEXT_LENGTH) { "Keep notes below 20,000 characters." }
    }

    fun summarize(text: String, targetSentences: Int = 3): String {
        validate(text)
        require(targetSentences in 1..10)
        val parts = sentences(text)
        val freq = frequencies(text)
        return parts.withIndex().sortedWith(
            compareByDescending<IndexedValue<String>> {
                val terms = tokens(it.value)
                if (terms.isEmpty()) 0.0 else terms.sumOf { t -> freq[t] ?: 0 }.toDouble() / terms.size
            }.thenBy { it.index }
        ).take(targetSentences).sortedBy { it.index }.joinToString(" ") { it.value }
    }

    fun extractKeywords(text: String): List<String> {
        validate(text)
        return frequencies(text).entries.sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }
        ).take(10).map { it.key }
    }

    fun generateQuiz(text: String, keywords: List<String>): List<Question> {
        validate(text)
        val terms = keywords.map(::normalized).distinct().filter { it.length >= 3 }
        val used = mutableSetOf<String>()
        return sentences(text).mapNotNull { sentence ->
            // Require a complete token and exclude very long snippets on a phone screen.
            if (sentence.length !in 15..350) return@mapNotNull null
            val matches = word.findAll(sentence).toList()
            val answer = terms.firstOrNull { term ->
                term !in used && matches.any { normalized(it.value) == term }
            } ?: return@mapNotNull null
            val occurrence = matches.first { normalized(it.value) == answer }
            val prompt = sentence.replaceRange(occurrence.range, "_____")
            if (word.findAll(prompt).any { normalized(it.value) == answer }) return@mapNotNull null
            used.add(answer)
            val distractors = terms.filter { it != answer }.take(3)
            val isMcq = distractors.size == 3 && used.size % 2 == 1
            val choices = if (isMcq) (distractors + answer).sorted() else emptyList()
            Question(
                type = if (isMcq) QuestionType.MCQ else QuestionType.FILL_BLANK,
                questionText = prompt, correctAnswer = answer, options = choices,
                difficulty = if (isMcq) Difficulty.MEDIUM else Difficulty.EASY,
                weight = 1
            )
        }.take(10)
    }

    fun process(text: String): StudySummary {
        validate(text)
        val clean = text.trim()
        val keywords = extractKeywords(clean)
        return StudySummary(clean, summarize(clean), keywords, generateQuiz(clean, keywords))
    }

    fun isCorrect(question: Question, answer: String): Boolean =
        question.type != QuestionType.SHORT_ANSWER && answer.isNotBlank() &&
            normalized(answer) == normalized(question.correctAnswer)
}
