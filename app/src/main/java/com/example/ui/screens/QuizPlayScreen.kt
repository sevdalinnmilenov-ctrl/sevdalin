package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Filter2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.QuizMode
import com.example.model.QuizSession
import com.example.model.TriviaQuestion
import com.example.monetization.MonetizationConfig
import com.example.ui.components.AtlasDrawableImage
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DifficultyBadge
import com.example.ui.theme.QuizCorrect
import com.example.ui.theme.QuizCorrectContainer
import com.example.ui.theme.QuizCorrectDarkContainer
import com.example.ui.theme.QuizWrong
import com.example.ui.theme.QuizWrongContainer
import com.example.ui.theme.QuizWrongDarkContainer

@Composable
fun QuizPlayScreen(
    session: QuizSession,
    coins: Long,
    isPro: Boolean,
    insufficientCoinsCost: Long?,
    rewardedAdReady: Boolean,
    savedBookmarkIds: Set<String>,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onUseFiftyFifty: () -> Unit,
    onUseHint: () -> Unit,
    onUseExtraTime: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    onOpenStore: () -> Unit,
    onDismissInsufficientCoins: () -> Unit,
    onToggleQuestionBookmark: (TriviaQuestion, Boolean) -> Unit,
    onReplay: () -> Unit,
    onExit: () -> Unit,
) {
    var showExitConfirm by remember { mutableStateOf(false) }

    BackHandler {
        if (session.finished) onExit() else showExitConfirm = true
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (session.finished) {
                QuizResultContent(
                    session = session,
                    onReplay = onReplay,
                    onExit = onExit,
                )
            } else {
                val question = session.currentQuestion
                if (question != null) {
                    val isQuestionSaved = question.id in savedBookmarkIds
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        // Top bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(
                                onClick = { showExitConfirm = true },
                                modifier = Modifier.testTag("quiz_exit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Testten çık",
                                )
                            }
                            Text(
                                text = "${session.currentIndex + 1} / ${session.questions.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (session.mode == QuizMode.TIMED) {
                                val urgent = session.remainingSeconds <= 15
                                Surface(
                                    shape = CircleShape,
                                    color = if (urgent) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (urgent) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                        )
                                        Text(
                                            text = "${session.remainingSeconds} sn",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (urgent) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = { onToggleQuestionBookmark(question, isQuestionSaved) },
                                    modifier = Modifier.testTag("quiz_bookmark_question_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isQuestionSaved) {
                                            Icons.Filled.Bookmark
                                        } else {
                                            Icons.Outlined.BookmarkBorder
                                        },
                                        contentDescription = "Soruyu kaydet",
                                        tint = if (isQuestionSaved) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (session.currentIndex + 1).toFloat() / session.questions.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CategoryBadge(categoryId = question.categoryId)
                                    DifficultyBadge(difficulty = question.difficulty)
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MonetizationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        Text(
                                            text = "$coins",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = question.prompt,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )

                            // Lifeline / Joker Bar
                            if (!session.isAnswered) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AssistChip(
                                        onClick = onUseFiftyFifty,
                                        enabled = !session.fiftyFiftyUsed,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Filter2,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = if (isPro) "50/50 • Ücretsiz" else "50/50 • ${MonetizationConfig.COST_FIFTY_FIFTY}",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        modifier = Modifier.testTag("joker_fifty_fifty_chip"),
                                    )
                                    AssistChip(
                                        onClick = onUseHint,
                                        enabled = !session.hintRevealed,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Lightbulb,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = "İpucu • ${MonetizationConfig.COST_HINT}",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        modifier = Modifier.testTag("joker_hint_chip"),
                                    )
                                    if (session.mode == QuizMode.TIMED) {
                                        AssistChip(
                                            onClick = onUseExtraTime,
                                            enabled = !session.extraTimeUsed,
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.MoreTime,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = "+15sn • ${MonetizationConfig.COST_EXTRA_TIME}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            },
                                            modifier = Modifier.testTag("joker_extra_time_chip"),
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = session.hintRevealed && !session.isAnswered) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lightbulb,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "İpucu: ${question.explanation.take(120)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            val letters = listOf("A", "B", "C", "D")
                            question.options.forEachIndexed { idx, option ->
                                val isEliminated = idx in session.eliminatedOptionIndices && !session.isAnswered
                                QuizOptionCard(
                                    letter = letters.getOrElse(idx) { "${idx + 1}" },
                                    text = option,
                                    isAnswered = session.isAnswered,
                                    isSelected = session.selectedOptionIndex == idx,
                                    isCorrect = idx == question.correctIndex,
                                    isEliminated = isEliminated,
                                    onClick = { onSelectOption(idx) },
                                    modifier = Modifier.testTag("quiz_option_$idx"),
                                )
                            }

                            AnimatedVisibility(
                                visible = session.isAnswered,
                                enter = fadeIn() + expandVertically(),
                            ) {
                                val correct = session.selectedOptionIndex == question.correctIndex
                                ExplanationCard(
                                    isCorrect = correct,
                                    correctOptionText = question.options.getOrElse(question.correctIndex) { "" },
                                    explanation = question.explanation,
                                )
                            }
                        }

                        if (session.isAnswered) {
                            Button(
                                onClick = onNextQuestion,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("quiz_next_button"),
                            ) {
                                Text(
                                    text = if (session.isLastQuestion) "Sonuçları Gör" else "Sonraki Soru",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (insufficientCoinsCost != null) {
        AlertDialog(
            onDismissRequest = onDismissInsufficientCoins,
            title = { Text("Yetersiz Altın") },
            text = {
                Text(
                    "Bu joker için $insufficientCoinsCost Altın gerekiyor. Kısa bir ödüllü reklam izleyerek hemen +${MonetizationConfig.REWARDED_AD_COINS} Altın kazanabilir veya Mağaza'dan paket seçebilirsin."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissInsufficientCoins()
                        if (rewardedAdReady) onWatchRewardedAd() else onOpenStore()
                    },
                ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (rewardedAdReady) " Video İzle (+50)" else " Mağazaya Git")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissInsufficientCoins) {
                    Text("Kapat")
                }
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Testten çıkılsın mı?") },
            text = { Text("Mevcut turdaki ilerlemen kaydedilmeden kapanacak.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onExit()
                    }
                ) {
                    Text("Çık", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Devam Et")
                }
            },
        )
    }
}

@Composable
private fun QuizOptionCard(
    letter: String,
    text: String,
    isAnswered: Boolean,
    isSelected: Boolean,
    isCorrect: Boolean,
    isEliminated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val targetBg by animateColorAsState(
        targetValue = when {
            !isAnswered -> MaterialTheme.colorScheme.surface
            isCorrect -> if (dark) QuizCorrectDarkContainer else QuizCorrectContainer
            isSelected -> if (dark) QuizWrongDarkContainer else QuizWrongContainer
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        },
        label = "optionBg",
    )
    val borderColor = when {
        !isAnswered -> MaterialTheme.colorScheme.outlineVariant
        isCorrect -> QuizCorrect
        isSelected -> QuizWrong
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = targetBg,
        border = BorderStroke(if (isAnswered && (isCorrect || isSelected)) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isEliminated) 0.35f else 1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isAnswered && !isEliminated, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isAnswered && isCorrect -> QuizCorrect
                            isAnswered && isSelected -> QuizWrong
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isAnswered && (isCorrect || isSelected)) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (isAnswered && isCorrect) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Doğru",
                    tint = QuizCorrect,
                )
            } else if (isAnswered && isSelected) {
                Icon(
                    imageVector = Icons.Outlined.Cancel,
                    contentDescription = "Yanlış",
                    tint = QuizWrong,
                )
            }
        }
    }
}

@Composable
private fun ExplanationCard(
    isCorrect: Boolean,
    correctOptionText: String,
    explanation: String,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = if (isCorrect) QuizCorrect else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (isCorrect) "Harika! Biliyor muydun?" else "Doğru cevap: $correctOptionText",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCorrect) QuizCorrect else MaterialTheme.colorScheme.tertiary,
                )
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuizResultContent(
    session: QuizSession,
    onReplay: () -> Unit,
    onExit: () -> Unit,
) {
    val message = when {
        session.scorePercent == 100 -> "Kusursuz bir performans!"
        session.scorePercent >= 80 -> "Gerçek bir bilgi kâşifisin!"
        session.scorePercent >= 50 -> "Güzel ilerliyorsun, devam et."
        else -> "Her hata yeni bir öğrenme fırsatı."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        AtlasDrawableImage(
            resId = R.drawable.img_quiz_trophy,
            contentDescription = "Test tamamlandı ödül görseli",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(24.dp)),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "${session.title} • ${session.difficulty.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "%${session.scorePercent}",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ResultStatCard(
                label = "Doğru",
                value = "${session.correctCount}/${session.questions.size}",
                modifier = Modifier.weight(1f),
            )
            ResultStatCard(
                label = "XP",
                value = "+${session.xpEarned}",
                modifier = Modifier.weight(1f),
            )
            ResultStatCard(
                label = "Altın",
                value = "+${session.coinsEarned}",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = onReplay,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("quiz_replay_button"),
        ) {
            Text("Tekrar Oyna")
        }
        OutlinedButton(
            onClick = onExit,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("quiz_done_button"),
        ) {
            Text("Ana Ekrana Dön")
        }
    }
}

@Composable
private fun ResultStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
