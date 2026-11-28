package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AvatarOption
import com.example.model.CommunityPost
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptySanctuaryState
import com.example.ui.components.PostCard
import com.example.ui.components.SymbolicAvatar

@Composable
fun ProfileScreen(
    currentUserId: String,
    userProfileState: UiState<UserProfile?>,
    myPostsState: UiState<List<CommunityPost>>,
    ameenedPostIds: Set<String>,
    bookmarkedPostIds: Set<String>,
    joinedCircleCount: Int,
    isMutating: Boolean,
    onUpdateProfile: (
        displayName: String,
        handle: String,
        bio: String,
        city: String,
        avatarKey: String,
        dailyGoal: Long,
        onDone: () -> Unit
    ) -> Unit,
    onSignOutClick: () -> Unit,
    onComposePost: () -> Unit,
    onPostClick: (CommunityPost) -> Unit,
    onAmeenClick: (CommunityPost) -> Unit,
    onBookmarkClick: (CommunityPost, Boolean) -> Unit,
    onEditPost: (CommunityPost) -> Unit,
    onDeletePost: (CommunityPost) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val profile = (userProfileState as? UiState.Success)?.data
    val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "profile_header") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SymbolicAvatar(
                                avatarKey = profile?.avatarKey ?: AvatarOption.CRESCENT.key,
                                contentDescription = profile?.displayName ?: "Profile avatar",
                                size = 64.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.displayName ?: "Community Member",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "@${profile?.handle ?: "member"}" +
                                        (profile?.city?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!profile?.bio.isNullOrBlank()) {
                            Text(
                                text = profile?.bio.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPill(
                                value = "${myPosts.size}",
                                label = "Reflections",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                value = "$joinedCircleCount",
                                label = "Circles",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                value = "${profile?.dhikrCount ?: 0L}",
                                label = "Dhikr",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                enabled = profile != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile")
                            }

                            OutlinedButton(
                                onClick = onSignOutClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.sign_out))
                            }
                        }
                    }
                }
            }

            item(key = "my_posts_title") {
                Text(
                    text = "My Reflections & Duas",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            when (myPostsState) {
                is UiState.Loading -> {
                    item(key = "my_posts_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "my_posts_error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = myPostsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (myPostsState.data.isEmpty()) {
                        item(key = "my_posts_empty") {
                            EmptySanctuaryState(
                                imageRes = R.drawable.img_reflection_journal,
                                title = "Your personal journal is quiet",
                                subtitle = "Reflections you share publicly or keep private appear right here.",
                                actionLabel = stringResource(R.string.compose_reflection),
                                onActionClick = onComposePost
                            )
                        }
                    } else {
                        items(myPostsState.data, key = { it.id }) { post ->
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

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            isMutating = isMutating,
            onDismiss = { showEditDialog = false },
            onSave = { name, handle, bio, city, avatarKey, goal ->
                onUpdateProfile(name, handle, bio, city, avatarKey, goal) {
                    showEditDialog = false
                }
            }
        )
    }
}

@Composable
private fun StatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, handle: String, bio: String, city: String, avatarKey: String, dailyGoal: Long) -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }
    var city by remember { mutableStateOf(profile.city) }
    var avatarKey by remember { mutableStateOf(profile.avatarKey) }
    var dailyGoalText by remember { mutableStateOf(profile.dailyGoal.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose Emblem", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AvatarOption.entries.forEach { option ->
                        val selected = avatarKey == option.key
                        Surface(
                            shape = CircleShape,
                            border = if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.secondary) else null,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { avatarKey = option.key }
                        ) {
                            SymbolicAvatar(
                                avatarKey = option.key,
                                contentDescription = option.label,
                                size = 44.dp,
                                modifier = Modifier.padding(3.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 50) displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 30) handle = it },
                    label = { Text("Handle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= 60) city = it },
                    label = { Text("City / Community (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 220) bio = it },
                    label = { Text("Bio") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dailyGoalText,
                    onValueChange = { raw ->
                        dailyGoalText = raw.filter { it.isDigit() }.take(5)
                    },
                    label = { Text("Daily Dhikr Goal (1–10000)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedGoal = dailyGoalText.toLongOrNull() ?: 100L
            Button(
                onClick = {
                    onSave(
                        displayName,
                        handle,
                        bio,
                        city,
                        avatarKey,
                        parsedGoal.coerceIn(1L, 10000L)
                    )
                },
                enabled = !isMutating && displayName.trim().isNotEmpty() && handle.trim().length >= 2,
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(if (isMutating) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
