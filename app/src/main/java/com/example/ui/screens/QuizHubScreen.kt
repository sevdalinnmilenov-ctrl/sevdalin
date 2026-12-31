package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.KnowledgeCatalog
import com.example.model.Difficulty
import com.example.model.QuizMode
import com.example.model.UserStats
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.MidnightTeal
import com.example.ui.theme.Terracotta

@Composable
fun QuizHubScreen(
    stats: UserStats,
    onStartQuiz: (categoryId: String, difficulty: Difficulty, mode: QuizMode, count: Int) -> Unit,
    onStartReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDifficulty by remember { mutableStateOf(Difficulty.ALL) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Testler",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Zorluk seç, kategori veya süreli maraton başlat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Difficulty filter row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Difficulty.entries) { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = diff },
                            label = { Text(diff.label) },
                            modifier = Modifier.testTag("difficulty_chip_${diff.wireValue}"),
                        )
                    }
                }
            }

            // Special game modes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ModeBannerCard(
                        icon = Icons.Outlined.Timer,
                        title = "Süreli Maraton",
                        subtitle = "8 soruyu zamana karşı çöz ve +20 bonus XP kazan.",
                        accent = Terracotta,
                        onClick = { onStartQuiz("mixed", selectedDifficulty, QuizMode.TIMED, 8) },
                        testTag = "mode_timed_card",
                    )
                    ModeBannerCard(
                        icon = Icons.Outlined.Shuffle,
                        title = "10 Soruluk Karma Test",
                        subtitle = "Altı farklı alandan dengeli genel kültür turu.",
                        accent = MidnightTeal,
                        onClick = { onStartQuiz("mixed", selectedDifficulty, QuizMode.STANDARD, 10) },
                        testTag = "mode_mixed_card",
                    )
                    if (stats.wrongQuestionIds.isNotEmpty()) {
                        ModeBannerCard(
                            icon = Icons.Outlined.Replay,
                            title = "Yanlışlarını Tekrarla",
                            subtitle = "Tekrar çözmeyi bekleyen ${stats.wrongQuestionIds.size} sorun var.",
                            accent = AntiqueGold,
                            onClick = onStartReview,
                            testTag = "mode_review_card",
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Kategori Testleri",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(KnowledgeCatalog.categories, key = { it.id }) { category ->
                val answered = stats.categoryAnswered[category.id] ?: 0L
                val correct = stats.categoryCorrect[category.id] ?: 0L
                val ratio = if (answered > 0L) (correct.toFloat() / answered.toFloat()).coerceIn(0f, 1f) else 0f
                val questionCount = KnowledgeCatalog.questionsFor(category.id, selectedDifficulty, 10).size

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onStartQuiz(category.id, selectedDifficulty, QuizMode.STANDARD, 5)
                        }
                        .testTag("quiz_hub_category_${category.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(category.accentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = categoryIcon(category.id),
                                contentDescription = null,
                                tint = category.accentColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (answered > 0L) {
                                    "$answered soru çözüldü • %${(ratio * 100).toInt()} başarı"
                                } else {
                                    "${category.subtitle} • $questionCount soru hazır"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (answered > 0L) {
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = category.accentColor,
                                    trackColor = category.accentColor.copy(alpha = 0.15f),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "${category.title} testini başlat",
                            tint = category.accentColor,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ModeBannerCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = accent,
        contentColor = Color(0xFFFAF6EE),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFFAF6EE),
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFAF6EE),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFF0EBE1),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color(0xFFFAF6EE),
            )
        }
    }
}
