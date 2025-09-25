// MainActivity.kt
package com.example.quizzoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quizzoapp.components.FlashcardCard
import com.example.quizzoapp.model.Flashcard
import com.example.quizzoapp.ui.theme.QuizzoAppTheme
import com.example.quizzoapp.viewmodel.FlashcardViewModel
import com.google.accompanist.pager.ExperimentalPagerApi
import com.google.accompanist.pager.HorizontalPager
import com.google.accompanist.pager.rememberPagerState
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QuizzoAppTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FlashcardApp()
                }
            }
        }
    }
}

@Composable
private fun SetSystemBars() {
    val systemUiController = rememberSystemUiController()
    val colorScheme = MaterialTheme.colorScheme
    
    SideEffect {
        systemUiController.setSystemBarsColor(
            color = colorScheme.background
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPagerApi::class)
@Composable
fun FlashcardApp() {
    SetSystemBars()
    val viewModel: FlashcardViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val pagerState = rememberPagerState()
    var flippedCardIds by remember { mutableStateOf(emptySet<Int>()) }

    LaunchedEffect(pagerState.currentPage) {
        viewModel.updateCurrentCardIndex(pagerState.currentPage)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Flashcards",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.showAddDialog(true) },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Flashcard")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(colorScheme.background)
        ) {
            if (uiState.flashcards.isEmpty()) {
                EmptyState(onAddClick = { viewModel.showAddDialog(true) })
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    // Flashcard Pager
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalPager(
                            count = uiState.flashcards.size,
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val flashcard = uiState.flashcards[page]
                            val isFlipped = flippedCardIds.contains(flashcard.id)
                            var shouldAnimateToNextPage by remember { mutableStateOf(false) }
                            var lastAnsweredCardId by remember { mutableStateOf<Int?>(null) }

                            // Handle the animation when shouldAnimateToNextPage changes
                            LaunchedEffect(shouldAnimateToNextPage) {
                                if (shouldAnimateToNextPage && page < uiState.flashcards.size - 1) {
                                    delay(500) // Short delay for feedback
                                    pagerState.animateScrollToPage(page + 1)
                                    // Reset flip state for the current card
                                    flippedCardIds = flippedCardIds - flashcard.id
                                    shouldAnimateToNextPage = false
                                    lastAnsweredCardId = null
                                }
                            }

                            FlashcardCard(
                                flashcard = flashcard,
                                pagerState = pagerState,
                                page = page,
                                isFlipped = isFlipped,
                                onFlip = {
                                    flippedCardIds = if (isFlipped) {
                                        flippedCardIds - flashcard.id
                                    } else {
                                        flippedCardIds + flashcard.id
                                    }
                                },
                                onAnswer = { isCorrect ->
                                    viewModel.recordFlashcardAttempt(flashcard.id, isCorrect)
                                    if (page < uiState.flashcards.size - 1 && lastAnsweredCardId != flashcard.id) {
                                        shouldAnimateToNextPage = true
                                        lastAnsweredCardId = flashcard.id
                                    }
                                }
                            )
                        }
                    }

                    // Page Indicator
                    if (uiState.flashcards.size > 1) {
                        PageIndicator(
                            pageCount = uiState.flashcards.size,
                            currentPage = pagerState.currentPage,
                            modifier = Modifier
                                .padding(16.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                    }

                    // Action Buttons
                    if (uiState.flashcards.isNotEmpty()) {
                        // Add extra bottom padding to prevent FAB overlap
                        val bottomPadding = 72.dp // Enough space for the FAB
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPadding),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ActionButton(
                                icon = Icons.Default.Edit,
                                label = "Edit",
                                onClick = { viewModel.showEditDialog(true) }
                            )
                            ActionButton(
                                icon = Icons.Default.Delete,
                                label = "Delete",
                                onClick = { viewModel.showDeleteDialog(true) }
                            )
                        }
                    }
                }
            }

            // Dialogs
            if (uiState.showAddDialog) {
                FlashcardDialog(
                    title = "Add New Flashcard",
                    onDismiss = { viewModel.showAddDialog(false) },
                    onConfirm = { question, answer ->
                        viewModel.addFlashcard(question, answer)
                    }
                )
            }

            if (uiState.showEditDialog && uiState.flashcards.isNotEmpty()) {
                val currentFlashcard = uiState.flashcards[uiState.currentCardIndex]
                FlashcardDialog(
                    title = "Edit Flashcard",
                    initialQuestion = currentFlashcard.question,
                    initialAnswer = currentFlashcard.answer,
                    onDismiss = { viewModel.showEditDialog(false) },
                    onConfirm = { question, answer ->
                        viewModel.updateFlashcard(currentFlashcard.id, question, answer)
                    }
                )
            }

            if (uiState.showDeleteDialog && uiState.flashcards.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { viewModel.showDeleteDialog(false) },
                    icon = {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = colorScheme.error,
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    title = { 
                        Text(
                            "Delete Flashcard",
                            style = MaterialTheme.typography.titleLarge
                        ) 
                    },
                    text = { 
                        Text(
                            "Are you sure you want to delete this flashcard?",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteFlashcard(uiState.flashcards[uiState.currentCardIndex].id)
                            },
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("Delete", 
                                color = colorScheme.error,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = { viewModel.showDeleteDialog(false) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Cancel",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    },
                    containerColor = colorScheme.surface,
                    textContentColor = colorScheme.onSurface,
                    titleContentColor = colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun EmptyState(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "No Flashcards Yet",
            style = MaterialTheme.typography.headlineSmall,
            color = colorScheme.onBackground.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Text(
            text = "Tap the + button to create your first flashcard",
            style = MaterialTheme.typography.bodyLarge,
            color = colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary
            )
        ) {
            Text("Create Flashcard")
        }
    }
}

@Composable
fun PageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = colorScheme.primary,
    inactiveColor: Color = colorScheme.onBackground.copy(alpha = 0.2f)
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(pageCount) { page ->
            val color = if (page == currentPage) activeColor else inactiveColor
            val width = if (page == currentPage) 24.dp else 8.dp
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
                    .animateContentSize()
            )
        }
    }
}

@Composable
fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .padding(horizontal = 8.dp)
            .height(48.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colorScheme.surface,
            contentColor = colorScheme.onSurface
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
fun FlashcardDialog(
    title: String,
    initialQuestion: String = "",
    initialAnswer: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var question by remember { mutableStateOf(initialQuestion) }
    var answer by remember { mutableStateOf(initialAnswer) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Question") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    singleLine = false,
                    maxLines = 3
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("Answer") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (question.isNotBlank() && answer.isNotBlank()) {
                        onConfirm(question, answer)
                    }
                },
                enabled = question.isNotBlank() && answer.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}