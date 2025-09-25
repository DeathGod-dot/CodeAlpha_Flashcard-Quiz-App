// Flashcard.kt
package com.example.quizzoapp.model

import androidx.compose.ui.graphics.Color
import com.example.quizzoapp.model.CardColor.Companion.random
import kotlin.random.Random

data class Flashcard(
    val id: Int = 0,
    val question: String,
    val answer: String,
    val cardColor: Color = random().color,
    val correctAttempts: Int = 0,
    val totalAttempts: Int = 0,
    val lastReviewed: Long = System.currentTimeMillis(),
    val difficulty: Float = 0.5f // 0.0 (easiest) to 1.0 (hardest)
) {
    val successRate: Float
        get() = if (totalAttempts > 0) correctAttempts.toFloat() / totalAttempts else 0f

    val needsReview: Boolean
        get() = totalAttempts < 3 || successRate < 0.7f

    fun updatePerformance(isCorrect: Boolean): Flashcard {
        return this.copy(
            correctAttempts = if (isCorrect) correctAttempts + 1 else correctAttempts,
            totalAttempts = totalAttempts + 1,
            lastReviewed = System.currentTimeMillis(),
            difficulty = if (isCorrect) {
                (difficulty * 0.9f).coerceAtLeast(0.1f)
            } else {
                (difficulty + 0.1f).coerceAtMost(1.0f)
            }
        )
    }
}

enum class CardColor(val color: Color) {
    BLUE(Color(0xFF4A90E2)),
    GREEN(Color(0xFF50E3C2)),
    PURPLE(Color(0xFF9013FE)),
    ORANGE(Color(0xFFF5A623)),
    PINK(Color(0xFFFF6B81));

    companion object {
        fun random(): CardColor {
            return values().random()
        }
    }
}