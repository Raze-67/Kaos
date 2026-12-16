package com.example.data

import com.example.model.AcademicSubject
import com.example.model.AcademicTerm
import com.example.model.QuizDifficulty
import com.example.model.QuizQuestion

object CurriculumBank {
    private val allQuestions: List<QuizQuestion> = NafsScienceQuestions.questions

    val totalCount: Int
        get() = allQuestions.size

    fun pickQuestion(
        allowedSubjects: List<AcademicSubject>,
        term: AcademicTerm,
        preferredDifficulty: QuizDifficulty? = null,
        recentlyAskedIds: Set<String> = emptySet(),
        preferEasy: Boolean = false
    ): QuizQuestion {
        val subjects = allowedSubjects
            .filter { it == AcademicSubject.SCIENCE }
            .ifEmpty { listOf(AcademicSubject.SCIENCE) }
        val targetDiff = if (preferEasy && preferredDifficulty == QuizDifficulty.HARD) {
            QuizDifficulty.MEDIUM
        } else {
            preferredDifficulty
        }
        val pool = allQuestions.filter { q ->
            q.subject in subjects && q.term == term &&
                (targetDiff == null || q.difficulty == targetDiff)
        }.ifEmpty {
            allQuestions.filter { q -> q.subject in subjects && q.term == term }
        }.ifEmpty {
            allQuestions.filter { q -> q.subject in subjects }
        }.ifEmpty {
            allQuestions
        }
        val fresh = pool.filterNot { it.id in recentlyAskedIds }
        val chosen = (if (fresh.isNotEmpty()) fresh else pool).random()
        return if (chosen.nearCorrectIndex != null) {
            chosen
        } else {
            val fallbackNear = (chosen.correctIndex + 1) % chosen.options.size.coerceAtLeast(2)
            chosen.copy(nearCorrectIndex = fallbackNear)
        }
    }
}
