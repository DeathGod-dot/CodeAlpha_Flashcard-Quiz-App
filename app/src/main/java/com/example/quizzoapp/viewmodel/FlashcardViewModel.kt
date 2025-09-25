// FlashcardViewModel.kt
package com.example.quizzoapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quizzoapp.model.Flashcard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FlashcardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(FlashcardUiState())
    val uiState: StateFlow<FlashcardUiState> = _uiState.asStateFlow()

    init {
        loadSampleFlashcards()
    }

    private fun loadSampleFlashcards() {
        viewModelScope.launch {
            _uiState.update { currentState ->
                currentState.copy(
                    flashcards = listOf(
                        Flashcard(1, "What is the capital of France?", "Paris"),
                        Flashcard(2, "What is the chemical symbol for gold?", "Au"),
                        Flashcard(3, "Which planet is known as the Red Planet?", "Mars"),
                        Flashcard(4, "What is the largest mammal in the world?", "Blue Whale"),
                        Flashcard(5, "Who wrote 'Romeo and Juliet'?", "William Shakespeare"),
                        Flashcard(6, "What is the square root of 144?", "12"),
                        Flashcard(7, "Which element has the atomic number 1?", "Hydrogen"),
                        Flashcard(8, "What is the main component of the Sun?", "Hydrogen"),
                        Flashcard(9, "In which year did World War II end?", "1945"),
                        Flashcard(10, "What is the hardest natural substance on Earth?", "Diamond"),
                        Flashcard(11, "What is 2 + 2?", "4"),
                        Flashcard(12, "What is the largest planet in our solar system?", "Jupiter"),
                        Flashcard(13, "Who painted the Mona Lisa?", "Leonardo da Vinci")
                    ),
                    currentCardIndex = 0
                )
            }
        }
    }

    fun addFlashcard(question: String, answer: String) {
        viewModelScope.launch {
            val newId = (_uiState.value.flashcards.maxOfOrNull { it.id } ?: 0) + 1
            val newFlashcard = Flashcard(newId, question, answer)
            _uiState.update { currentState ->
                currentState.copy(
                    flashcards = currentState.flashcards + newFlashcard,
                    currentCardIndex = currentState.flashcards.size,
                    showAddDialog = false
                )
            }
        }
    }

    fun updateFlashcard(id: Int, question: String, answer: String) {
        viewModelScope.launch {
            _uiState.update { currentState ->
                currentState.copy(
                    flashcards = currentState.flashcards.map { flashcard ->
                        if (flashcard.id == id) {
                            flashcard.copy(question = question, answer = answer)
                        } else {
                            flashcard
                        }
                    },
                    showEditDialog = false
                )
            }
        }
    }

    fun deleteFlashcard(id: Int) {
        viewModelScope.launch {
            _uiState.update { currentState ->
                val updatedFlashcards = currentState.flashcards.filter { it.id != id }
                val newIndex = if (updatedFlashcards.isEmpty()) {
                    0
                } else {
                    currentState.currentCardIndex.coerceAtMost(updatedFlashcards.size - 1)
                }
                currentState.copy(
                    flashcards = updatedFlashcards,
                    currentCardIndex = newIndex,
                    showDeleteDialog = false
                )
            }
        }
    }

    fun updateCurrentCardIndex(index: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(currentCardIndex = index) }
        }
    }

    fun showAddDialog(show: Boolean) {
        _uiState.update { it.copy(showAddDialog = show) }
    }

    fun showEditDialog(show: Boolean) {
        _uiState.update { it.copy(showEditDialog = show) }
    }

    fun showDeleteDialog(show: Boolean) {
        _uiState.update { it.copy(showDeleteDialog = show) }
    }

    fun showStatsDialog(show: Boolean) {
        _uiState.update { it.copy(showStatsDialog = show) }
    }

    fun recordFlashcardAttempt(cardId: Int, isCorrect: Boolean) {
        _uiState.update { currentState ->
            val updatedFlashcards = currentState.flashcards.map { flashcard ->
                if (flashcard.id == cardId) {
                    flashcard.updatePerformance(isCorrect)
                } else {
                    flashcard
                }
            }
            currentState.copy(flashcards = updatedFlashcards)
        }
        updatePerformanceStats()
    }

    private fun updatePerformanceStats() {
        _uiState.update { currentState ->
            val flashcards = currentState.flashcards
            val totalCards = flashcards.size
            val cardsReviewed = flashcards.count { it.totalAttempts > 0 }
            val averageSuccessRate = if (cardsReviewed > 0) {
                flashcards.sumOf { it.correctAttempts } / 
                flashcards.sumOf { it.totalAttempts }.toFloat()
            } else 0f
            val cardsNeedingReview = flashcards.count { it.needsReview }
            val mostDifficultCards = flashcards
                .filter { it.totalAttempts > 0 }
                .sortedByDescending { it.difficulty }
                .take(3)

            currentState.copy(
                performanceStats = PerformanceStats(
                    totalCards = totalCards,
                    cardsReviewed = cardsReviewed,
                    averageSuccessRate = averageSuccessRate,
                    cardsNeedingReview = cardsNeedingReview,
                    mostDifficultCards = mostDifficultCards
                )
            )
        }
    }

    fun getCardsNeedingReview(): List<Flashcard> {
        return _uiState.value.flashcards.filter { it.needsReview }
    }

    fun getMostDifficultCards(limit: Int = 5): List<Flashcard> {
        return _uiState.value.flashcards
            .filter { it.totalAttempts > 0 }
            .sortedByDescending { it.difficulty }
            .take(limit)
    }
}

data class PerformanceStats(
    val totalCards: Int = 0,
    val cardsReviewed: Int = 0,
    val averageSuccessRate: Float = 0f,
    val cardsNeedingReview: Int = 0,
    val mostDifficultCards: List<Flashcard> = emptyList()
)

data class FlashcardUiState(
    val flashcards: List<Flashcard> = emptyList(),
    val currentCardIndex: Int = 0,
    val showAddDialog: Boolean = false,
    val showEditDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showStatsDialog: Boolean = false,
    val performanceStats: PerformanceStats = PerformanceStats()
)