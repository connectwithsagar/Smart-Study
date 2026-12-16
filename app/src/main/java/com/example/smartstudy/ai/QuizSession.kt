package com.example.smartstudy.ai

/** Progress is owned by the activity ViewModel rather than the Fragment view. */
class QuizSession(val questions: List<Question>) {
    init {
        require(questions.all { it.type != QuestionType.SHORT_ANSWER })
    }
    var answered: Int = 0
        private set
    var correct: Int = 0
        private set
    val complete get() = answered == questions.size
    val current get() = questions.getOrNull(answered)
    val percentage get() = if (questions.isEmpty()) 0 else correct * 100 / questions.size

    fun submit(answer: String): Boolean? {
        if (answer.isBlank()) return null
        val question = current ?: return null
        if (question.type == QuestionType.MCQ && answer !in question.options) return null
        val result = AIBrain.isCorrect(question, answer)
        if (result) correct++
        answered++
        return result
    }
}
