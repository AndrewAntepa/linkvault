package com.linkvault.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linkvault.R
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.ui.labelRes

@Composable
fun AddEditLinkRoute(
    onBackClick: () -> Unit,
    viewModel: AddEditLinkViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onBackClick()
    }

    AddEditLinkScreen(
        state = uiState,
        onUrlChange = viewModel::onUrlChange,
        onTitleChange = viewModel::onTitleChange,
        onTypeSelect = viewModel::onTypeSelect,
        onStatusSelect = viewModel::onStatusSelect,
        onNotesChange = viewModel::onNotesChange,
        onFavoriteChange = viewModel::onFavoriteChange,
        onTagInputChange = viewModel::onTagInputChange,
        onAddTagFromInput = viewModel::addTagFromInput,
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        onCollectionSelect = viewModel::onCollectionSelect,
        onCreateCollection = viewModel::createCollection,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onBackClick = onBackClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditLinkScreen(
    state: AddEditUiState,
    onUrlChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onTypeSelect: (ResourceType) -> Unit,
    onStatusSelect: (ReadingStatus) -> Unit,
    onNotesChange: (String) -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    onTagInputChange: (String) -> Unit,
    onAddTagFromInput: () -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onCollectionSelect: (Long?) -> Unit,
    onCreateCollection: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBackClick: () -> Unit,
) {
    var showNewCollectionDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isEditing) R.string.edit_title_edit else R.string.edit_title_new,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (state.isEditing) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.edit_delete),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.url,
                onValueChange = onUrlChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.edit_url_label)) },
                placeholder = { Text(stringResource(R.string.edit_url_placeholder)) },
                isError = state.urlError,
                supportingText = if (state.urlError) {
                    { Text(stringResource(R.string.edit_url_error)) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
            )

            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.edit_title_label)) },
                placeholder = { Text(stringResource(R.string.edit_title_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            SectionLabel(stringResource(R.string.edit_section_type))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ResourceType.entries) { type ->
                    FilterChip(
                        selected = state.type == type,
                        onClick = { onTypeSelect(type) },
                        label = { Text(stringResource(type.labelRes())) },
                    )
                }
            }

            SectionLabel(stringResource(R.string.edit_section_status))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadingStatus.entries.forEach { status ->
                    FilterChip(
                        selected = state.status == status,
                        onClick = { onStatusSelect(status) },
                        label = { Text(stringResource(status.labelRes())) },
                    )
                }
            }

            SectionLabel(stringResource(R.string.edit_section_collection))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedCollectionId == null,
                        onClick = { onCollectionSelect(null) },
                        label = { Text(stringResource(R.string.edit_collection_none)) },
                    )
                }
                items(state.collections, key = { it.id }) { collection ->
                    FilterChip(
                        selected = state.selectedCollectionId == collection.id,
                        onClick = { onCollectionSelect(collection.id) },
                        label = { Text(collection.name) },
                    )
                }
                item {
                    AssistChip(
                        onClick = { showNewCollectionDialog = true },
                        label = { Text(stringResource(R.string.edit_collection_new)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }

            SectionLabel(stringResource(R.string.edit_section_tags))
            if (state.selectedTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.selectedTags.forEach { tag ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveTag(tag) },
                            label = { Text(tag) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.edit_remove_tag),
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.tagInput,
                    onValueChange = onTagInputChange,
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.edit_tag_input_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onAddTagFromInput() }),
                )
                FilledTonalButton(
                    onClick = onAddTagFromInput,
                    enabled = state.tagInput.isNotBlank(),
                ) {
                    Text(stringResource(R.string.edit_add_tag))
                }
            }
            if (state.tagSuggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.tagSuggestions.forEach { tag ->
                        AssistChip(
                            onClick = { onAddTag(tag.name) },
                            label = { Text(tag.name) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.edit_notes_label)) },
                placeholder = { Text(stringResource(R.string.edit_notes_placeholder)) },
                minLines = 3,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.edit_favorite_label),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = state.isFavorite,
                    onCheckedChange = onFavoriteChange,
                )
            }

            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        if (state.isEditing) R.string.edit_save_changes else R.string.edit_save,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNewCollectionDialog) {
        NewCollectionDialog(
            onCreate = { name ->
                onCreateCollection(name)
                showNewCollectionDialog = false
            },
            onDismiss = { showNewCollectionDialog = false },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun NewCollectionDialog(
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_new_collection_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.edit_collection_name_hint)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name) },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
