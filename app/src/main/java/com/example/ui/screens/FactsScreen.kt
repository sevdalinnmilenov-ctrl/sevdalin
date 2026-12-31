package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KnowledgeCatalog
import com.example.data.KnowledgeFacts
import com.example.model.BookmarkKind
import com.example.model.BookmarkRecord
import com.example.model.FactCard
import com.example.ui.components.AtlasDrawableImage
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CustomNoteBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FactsScreen(
    bookmarks: List<BookmarkRecord>,
    onToggleFactBookmark: (FactCard, Boolean) -> Unit,
    onSaveCustomNote: (existingId: String?, title: String, summary: String, categoryId: String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0: Kütüphane, 1: Kaydedilenler
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var readingFact by remember { mutableStateOf<FactCard?>(null) }
    var showNoteSheet by remember { mutableStateOf(false) }
    var editingBookmark by remember { mutableStateOf<BookmarkRecord?>(null) }

    val savedSourceIds by remember(bookmarks) {
        derivedStateOf { bookmarks.map { it.sourceId }.filter { it.isNotBlank() }.toSet() }
    }

    val filteredFacts by remember(searchQuery, selectedCategory) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            KnowledgeFacts.allFacts.filter { fact ->
                (selectedCategory == "all" || fact.categoryId == selectedCategory) &&
                    (q.isEmpty() || fact.title.lowercase().contains(q) || fact.shortSummary.lowercase().contains(q))
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 92.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Bilgiler",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedSegment == 0,
                            onClick = { selectedSegment = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("segment_library"),
                        ) {
                            Text("Kütüphane")
                        }
                        SegmentedButton(
                            selected = selectedSegment == 1,
                            onClick = { selectedSegment = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("segment_saved"),
                        ) {
                            Text("Kaydedilenler (${bookmarks.size})")
                        }
                    }
                }
            }

            if (selectedSegment == 0) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Bilgi veya konu ara…") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_facts_input"),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == "all",
                                onClick = { selectedCategory = "all" },
                                label = { Text("Tümü") },
                            )
                        }
                        items(KnowledgeCatalog.categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.id,
                                onClick = { selectedCategory = cat.id },
                                label = { Text(cat.title) },
                            )
                        }
                    }
                }

                if (filteredFacts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Aramana uygun bir bilgi kartı bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                } else {
                    items(filteredFacts, key = { it.id }) { fact ->
                        val isSaved = fact.id in savedSourceIds
                        FactListCard(
                            fact = fact,
                            isSaved = isSaved,
                            onToggleSave = { onToggleFactBookmark(fact, isSaved) },
                            onClick = { readingFact = fact },
                        )
                    }
                }
            } else {
                if (bookmarks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AtlasDrawableImage(
                                resId = R.drawable.img_empty_bookmarks,
                                contentDescription = "Henüz kayıtlı bilgi yok",
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(24.dp)),
                            )
                            Text(
                                text = "Henüz kayıtlı bilgin yok",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Beğendiğin bilgileri kaydet veya kendi özel bilgi kartlarını oluştur.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    editingBookmark = null
                                    showNoteSheet = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("empty_add_note_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" İlk Notunu Ekle")
                            }
                        }
                    }
                } else {
                    items(bookmarks, key = { it.id.ifBlank { it.sourceId + it.title } }) { record ->
                        BookmarkCard(
                            bookmark = record,
                            onEdit = {
                                editingBookmark = record
                                showNoteSheet = true
                            },
                            onDelete = {
                                if (record.id.isNotBlank()) onDeleteBookmark(record.id)
                            },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingBookmark = null
                showNoteSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_custom_note_fab"),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Yeni bilgi notu ekle",
            )
        }
    }

    readingFact?.let { fact ->
        val isSaved = fact.id in savedSourceIds
        FactReadingBottomSheet(
            fact = fact,
            isSaved = isSaved,
            onToggleSave = { onToggleFactBookmark(fact, isSaved) },
            onDismiss = { readingFact = null },
        )
    }

    if (showNoteSheet) {
        CustomNoteBottomSheet(
            editingBookmark = editingBookmark,
            onDismiss = { showNoteSheet = false },
            onSave = { existingId, title, summary, categoryId ->
                onSaveCustomNote(existingId, title, summary, categoryId)
                showNoteSheet = false
            },
        )
    }
}

@Composable
private fun FactListCard(
    fact: FactCard,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("fact_card_${fact.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    CategoryBadge(categoryId = fact.categoryId)
                    Text(
                        text = fact.readTimeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Kaydedildi" else "Bilgiyi kaydet",
                        tint = if (isSaved) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(
                text = fact.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = fact.shortSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BookmarkCard(
    bookmark: BookmarkRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val kind = BookmarkKind.fromWire(bookmark.kind)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    CategoryBadge(categoryId = bookmark.categoryId)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = kind.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Düzenle",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Sil",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = bookmark.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FactReadingBottomSheet(
    fact: FactCard,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryBadge(categoryId = fact.categoryId)
                Text(
                    text = fact.readTimeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = fact.title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = fact.shortSummary,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = fact.fullStory,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Kapat")
                }
                Button(
                    onClick = onToggleSave,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(if (isSaved) " Kayıtlı" else " Kaydet")
                }
            }
        }
    }
}
