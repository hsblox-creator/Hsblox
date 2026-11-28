package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.IslamicGuidanceCatalog
import com.example.model.UiState
import com.example.model.UserBookmark
import com.example.model.UserProfile
import com.example.ui.components.EmptySanctuaryState
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AmiriArabicFamily

@Composable
fun DhikrBookmarksScreen(
    userProfileState: UiState<UserProfile?>,
    bookmarksState: UiState<List<UserBookmark>>,
    selectedDhikrIndex: Int,
    sessionBeadCount: Int,
    onSelectDhikrPhrase: (Int) -> Unit,
    onTapTasbih: () -> Unit,
    onResetSession: () -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onOpenBookmarkedPost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val phrase = IslamicGuidanceCatalog.dhikrPhrases[selectedDhikrIndex]
    val profile = (userProfileState as? UiState.Success)?.data
    val totalDhikr = profile?.dhikrCount ?: 0L
    val dailyGoal = (profile?.dailyGoal ?: 100L).coerceAtLeast(1L)

    val beadSweep by animateFloatAsState(
        targetValue = (sessionBeadCount.toFloat() / phrase.targetRound.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "tasbihSweep"
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "tasbih_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Digital Tasbih",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "Lifetime dhikr: $totalDhikr · Goal: $dailyGoal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onResetSession) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(" Reset")
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (totalDhikr.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp)),
                            color = secondary,
                            trackColor = trackColor
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicGuidanceCatalog.dhikrPhrases.forEachIndexed { idx, item ->
                                FilterChip(
                                    selected = idx == selectedDhikrIndex,
                                    onClick = { onSelectDhikrPhrase(idx) },
                                    label = { Text(item.transliteration) }
                                )
                            }
                        }

                        Text(
                            text = phrase.arabic,
                            fontFamily = AmiriArabicFamily,
                            fontSize = 30.sp,
                            color = primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = phrase.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTapTasbih()
                                }
                                .testTag("tasbih_tap_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                val strokeWidth = 12.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = primary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * beadSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier.size(128.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$sessionBeadCount",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "of ${phrase.targetRound} · Tap",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bookmarks_header") {
                Text(
                    text = "Saved Reflections & Duas",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            when (bookmarksState) {
                is UiState.Loading -> {
                    item(key = "bookmarks_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "bookmarks_error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = bookmarksState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (bookmarksState.data.isEmpty()) {
                        item(key = "empty_bookmarks") {
                            EmptySanctuaryState(
                                imageRes = R.drawable.img_reflection_journal,
                                title = stringResource(R.string.empty_bookmarks_title),
                                subtitle = stringResource(R.string.empty_bookmarks_subtitle)
                            )
                        }
                    } else {
                        items(bookmarksState.data, key = { it.postId }) { bookmark ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenBookmarkedPost(bookmark.postId) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${bookmark.postAuthorName} · ${formatRelativeTime(bookmark.createdAt)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = bookmark.postBodyPreview,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (!bookmark.sourceRef.isNullOrBlank()) {
                                            Text(
                                                text = "— ${bookmark.sourceRef}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onRemoveBookmark(bookmark.postId) }) {
                                        Icon(
                                            imageVector = Icons.Filled.BookmarkRemove,
                                            contentDescription = "Remove saved reflection"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
