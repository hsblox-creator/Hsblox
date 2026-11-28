package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CircleTopic
import com.example.model.FaithCircle
import com.example.model.PublicProfile
import com.example.model.UiState
import com.example.ui.components.CircleCard
import com.example.ui.components.EmptySanctuaryState
import com.example.ui.components.SymbolicAvatar

@Composable
fun CirclesScreen(
    circlesState: UiState<List<FaithCircle>>,
    publicProfilesState: UiState<List<PublicProfile>>,
    joinedCircleIds: Set<String>,
    isMutating: Boolean,
    onToggleMembership: (FaithCircle) -> Unit,
    onOpenCircleFeed: (FaithCircle) -> Unit,
    onCreateCircle: (name: String, arabicSubtitle: String?, description: String, topic: CircleTopic, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "circles_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lantern_glow),
                        contentDescription = "Faith circles lantern banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF06231C).copy(alpha = 0.90f),
                                        Color(0xFF06231C).copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Faith Circles",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Gather around Quran tadabbur, Fajr consistency, and community service.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.fillMaxWidth(0.78f)
                        )
                        FilledTonalButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("create_circle_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Start a Circle")
                        }
                    }
                }
            }

            if (publicProfilesState is UiState.Success && publicProfilesState.data.isNotEmpty()) {
                item(key = "community_members") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Ummah Members",
                            style = MaterialTheme.typography.titleMedium
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(publicProfilesState.data, key = { it.userId }) { member ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.width(140.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SymbolicAvatar(
                                            avatarKey = member.avatarKey,
                                            contentDescription = member.displayName,
                                            size = 44.dp
                                        )
                                        Text(
                                            text = member.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${member.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (circlesState) {
                is UiState.Loading -> {
                    item(key = "circles_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "circles_error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = circlesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (circlesState.data.isEmpty()) {
                        item(key = "empty_circles") {
                            EmptySanctuaryState(
                                imageRes = R.drawable.img_reflection_journal,
                                title = stringResource(R.string.empty_circles_title),
                                subtitle = stringResource(R.string.empty_circles_subtitle),
                                actionLabel = "Start First Circle",
                                onActionClick = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(circlesState.data, key = { it.id }) { circle ->
                            CircleCard(
                                circle = circle,
                                isJoined = circle.id in joinedCircleIds,
                                onOpenCircleFeed = { onOpenCircleFeed(circle) },
                                onToggleMembership = { onToggleMembership(circle) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCircleDialog(
            isMutating = isMutating,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, arabic, desc, topic ->
                onCreateCircle(name, arabic, desc, topic) {
                    showCreateDialog = false
                }
            }
        )
    }
}

@Composable
private fun CreateCircleDialog(
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, arabicSubtitle: String?, description: String, topic: CircleTopic) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var arabicSubtitle by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf(CircleTopic.QURAN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start a Faith Circle", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("Circle Name") },
                    placeholder = { Text("e.g., Fajr & Morning Adhkar") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("circle_name_input")
                )
                OutlinedTextField(
                    value = arabicSubtitle,
                    onValueChange = { if (it.length <= 60) arabicSubtitle = it },
                    label = { Text("Arabic Subtitle (optional)") },
                    placeholder = { Text("e.g., صلاة الفجر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text("Purpose & Guidelines") },
                    placeholder = { Text("What brings members together here?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("circle_description_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircleTopic.entries.forEach { topic ->
                        FilterChip(
                            selected = selectedTopic == topic,
                            onClick = { selectedTopic = topic },
                            label = { Text(topic.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name,
                        arabicSubtitle.ifBlank { null },
                        description,
                        selectedTopic
                    )
                },
                enabled = !isMutating && name.trim().length >= 2 && description.trim().isNotEmpty(),
                modifier = Modifier.testTag("submit_create_circle_button")
            ) {
                Text(if (isMutating) "Creating..." else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
