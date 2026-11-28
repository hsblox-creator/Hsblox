package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CommunityPost
import com.example.model.DailyInspiration
import com.example.model.FaithCircle
import com.example.model.IslamicGuidanceCatalog
import com.example.model.PostCategory
import com.example.model.UiState
import com.example.ui.components.DailyAyahBanner
import com.example.ui.components.EmptySanctuaryState
import com.example.ui.components.PostCard
import java.util.Calendar

@Composable
fun FeedScreen(
    currentUserId: String,
    postsState: UiState<List<CommunityPost>>,
    circles: List<FaithCircle>,
    ameenedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    selectedCategory: PostCategory?,
    selectedCircleId: String?,
    searchQuery: String,
    onSelectCategory: (PostCategory?) -> Unit,
    onClearCircleFilter: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onReflectDailyAyah: (DailyInspiration) -> Unit,
    onComposeNewPost: () -> Unit,
    onPostClick: (CommunityPost) -> Unit,
    onAmeenClick: (CommunityPost) -> Unit,
    onBookmarkClick: (CommunityPost, Boolean) -> Unit,
    onEditPost: (CommunityPost) -> Unit,
    onDeletePost: (CommunityPost) -> Unit,
    modifier: Modifier = Modifier
) {
    val dailyInspiration = remember {
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        IslamicGuidanceCatalog.dailyInspirations[dayIndex % IslamicGuidanceCatalog.dailyInspirations.size]
    }
    val activeCircle = remember(circles, selectedCircleId) {
        circles.firstOrNull { it.id == selectedCircleId }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "daily_ayah") {
                DailyAyahBanner(
                    inspiration = dailyInspiration,
                    onReflectClick = onReflectDailyAyah
                )
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search reflections, duas, or surah references") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feed_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("filter_chip_all")
                        )
                        PostCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    onSelectCategory(if (selectedCategory == cat) null else cat)
                                },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("filter_chip_${cat.name.lowercase()}")
                            )
                        }
                    }

                    if (activeCircle != null) {
                        InputChip(
                            selected = true,
                            onClick = onClearCircleFilter,
                            label = { Text("Circle: ${activeCircle.name}") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear circle filter"
                                )
                            }
                        )
                    }
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = postsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val filteredPosts = postsState.data.filter { post ->
                        val catMatches = selectedCategory == null ||
                            PostCategory.fromRaw(post.category) == selectedCategory
                        val circleMatches = selectedCircleId == null || post.circleId == selectedCircleId
                        val queryMatches = searchQuery.isBlank() ||
                            post.body.contains(searchQuery, ignoreCase = true) ||
                            post.authorName.contains(searchQuery, ignoreCase = true) ||
                            (post.sourceRef?.contains(searchQuery, ignoreCase = true) == true)
                        catMatches && circleMatches && queryMatches
                    }

                    if (filteredPosts.isEmpty()) {
                        item(key = "empty_feed") {
                            EmptySanctuaryState(
                                imageRes = R.drawable.img_reflection_journal,
                                title = if (searchQuery.isNotBlank() || selectedCategory != null || selectedCircleId != null) {
                                    "No matching reflections found"
                                } else {
                                    stringResource(R.string.empty_feed_title)
                                },
                                subtitle = if (searchQuery.isNotBlank() || selectedCategory != null || selectedCircleId != null) {
                                    "Try clearing your active filters or share the first reflection here."
                                } else {
                                    stringResource(R.string.empty_feed_subtitle)
                                },
                                actionLabel = stringResource(R.string.compose_reflection),
                                onActionClick = onComposeNewPost
                            )
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            val isBookmarked = post.id in bookmarkedPostIds
                            PostCard(
                                post = post,
                                isOwnPost = post.authorId == currentUserId,
                                isAmeened = post.id in ameenedPostIds,
                                isBookmarked = isBookmarked,
                                onPostClick = { onPostClick(post) },
                                onAmeenClick = { onAmeenClick(post) },
                                onBookmarkClick = { onBookmarkClick(post, isBookmarked) },
                                onEditClick = { onEditPost(post) },
                                onDeleteClick = { onDeletePost(post) }
                            )
                        }
                    }
                }
            }
        }
    }
}
