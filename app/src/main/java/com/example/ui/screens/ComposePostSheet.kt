package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CommunityPost
import com.example.model.DailyInspiration
import com.example.model.FaithCircle
import com.example.model.PostCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposePostSheet(
    editingPost: CommunityPost?,
    prefilledInspiration: DailyInspiration?,
    circles: List<FaithCircle>,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onPublish: (
        circle: FaithCircle?,
        category: PostCategory,
        body: String,
        arabicSnippet: String?,
        sourceRef: String?,
        visibility: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember(editingPost, prefilledInspiration) {
        mutableStateOf(
            when {
                editingPost != null -> PostCategory.fromRaw(editingPost.category)
                prefilledInspiration != null -> PostCategory.AYAH_NOTE
                else -> PostCategory.REFLECTION
            }
        )
    }
    var selectedCircleId by remember(editingPost) {
        mutableStateOf(editingPost?.circleId ?: "general")
    }
    var body by remember(editingPost) {
        mutableStateOf(editingPost?.body.orEmpty())
    }
    var arabicSnippet by remember(editingPost, prefilledInspiration) {
        mutableStateOf(editingPost?.arabicSnippet ?: prefilledInspiration?.arabic.orEmpty())
    }
    var sourceRef by remember(editingPost, prefilledInspiration) {
        mutableStateOf(editingPost?.sourceRef ?: prefilledInspiration?.reference.orEmpty())
    }
    var isCommunityVisible by remember(editingPost) {
        mutableStateOf((editingPost?.visibility ?: "community") == "community")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingPost != null) "Edit Reflection" else "Share with the Ummah",
                style = MaterialTheme.typography.headlineSmall
            )

            Text("Category", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PostCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            if (editingPost == null && circles.isNotEmpty()) {
                Text("Circle", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCircleId == "general",
                        onClick = { selectedCircleId = "general" },
                        label = { Text("Ummah Commons") }
                    )
                    circles.forEach { circle ->
                        FilterChip(
                            selected = selectedCircleId == circle.id,
                            onClick = { selectedCircleId = circle.id },
                            label = { Text(circle.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = body,
                onValueChange = { if (it.length <= 1000) body = it },
                label = { Text("Your reflection or dua") },
                placeholder = { Text("Share an insight, prayer request, or daily gratitude...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compose_post_body_input")
            )

            OutlinedTextField(
                value = arabicSnippet,
                onValueChange = { if (it.length <= 300) arabicSnippet = it },
                label = { Text("Arabic Ayah or Dua (optional)") },
                placeholder = { Text("e.g., رَبَّنَا تَقَبَّلْ مِنَّا") },
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = sourceRef,
                onValueChange = { if (it.length <= 120) sourceRef = it },
                label = { Text("Surah / Hadith Reference (optional)") },
                placeholder = { Text("e.g., Surah Al-Baqarah 2:152") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Visible to community", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (isCommunityVisible) "Shared in the Ummah feed" else "Private journal entry",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isCommunityVisible,
                    onCheckedChange = { isCommunityVisible = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val circle = circles.firstOrNull { it.id == selectedCircleId }
                        onPublish(
                            circle,
                            selectedCategory,
                            body,
                            arabicSnippet.ifBlank { null },
                            sourceRef.ifBlank { null },
                            if (isCommunityVisible) "community" else "private"
                        )
                    },
                    enabled = !isMutating && body.trim().isNotEmpty(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("publish_post_button")
                ) {
                    Text(
                        if (isMutating) "Saving..."
                        else if (editingPost != null) "Save Changes"
                        else "Publish"
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
