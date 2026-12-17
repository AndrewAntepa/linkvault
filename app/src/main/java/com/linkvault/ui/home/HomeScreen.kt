package com.linkvault.ui.home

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linkvault.R
import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.LinkFilter
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.ui.labelRes

@Composable
fun HomeRoute(
    onAddClick: () -> Unit,
    onLinkClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onTypeToggle = viewModel::onTypeToggle,
        onStatusToggle = viewModel::onStatusToggle,
        onFavoriteFilterToggle = viewModel::onFavoriteFilterToggle,
        onTagToggle = viewModel::onTagToggle,
        onCollectionSelect = viewModel::onCollectionSelect,
        onClearFilters = viewModel::clearFilters,
        onToggleFavorite = viewModel::toggleFavorite,
        onCreateCollection = viewModel::createCollection,
        onDeleteCollection = viewModel::deleteCollection,
        onAddClick = onAddClick,
        onLinkClick = onLinkClick,
        onSettingsClick = onSettingsClick,
        onCheckUpdates = viewModel::checkForUpdates,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onQueryChange: (String) -> Unit,
    onTypeToggle: (ResourceType) -> Unit,
    onStatusToggle: (ReadingStatus) -> Unit,
    onFavoriteFilterToggle: () -> Unit,
    onTagToggle: (Long) -> Unit,
    onCollectionSelect: (Long?) -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (LinkItem) -> Unit,
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onAddClick: () -> Unit,
    onLinkClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    var showCollectionsDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onCheckUpdates, enabled = !uiState.isCheckingUpdates) {
                        if (uiState.isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.home_check_updates),
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
                    }
                    IconButton(onClick = { showCollectionsDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = stringResource(R.string.home_collections_manage),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.home_add_link),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = uiState.filter.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.home_search_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.filter.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.home_clear_search),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
            )

            uiState.lastCheckResult?.let { result ->
                val message = when {
                    result.updatesFound > 0 -> stringResource(R.string.home_updates_found, result.updatesFound)
                    result.failed > 0 -> stringResource(R.string.home_updates_failed)
                    else -> stringResource(R.string.home_updates_none)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            FilterSection(
                uiState = uiState,
                onTypeToggle = onTypeToggle,
                onStatusToggle = onStatusToggle,
                onFavoriteFilterToggle = onFavoriteFilterToggle,
                onTagToggle = onTagToggle,
                onCollectionSelect = onCollectionSelect,
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }

                    uiState.links.isEmpty() -> {
                        EmptyState(
                            filterActive = uiState.filter.isActive,
                            onClearFilters = onClearFilters,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.links, key = { it.id }) { link ->
                                LinkCard(
                                    link = link,
                                    collectionName = uiState.collections
                                        .firstOrNull { it.id == link.collectionId }
                                        ?.name,
                                    onToggleFavorite = { onToggleFavorite(link) },
                                    onClick = { onLinkClick(link.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCollectionsDialog) {
        CollectionsDialog(
            collections = uiState.collections,
            onCreate = onCreateCollection,
            onDelete = onDeleteCollection,
            onDismiss = { showCollectionsDialog = false },
        )
    }
}

@Composable
private fun FilterSection(
    uiState: HomeUiState,
    onTypeToggle: (ResourceType) -> Unit,
    onStatusToggle: (ReadingStatus) -> Unit,
    onFavoriteFilterToggle: () -> Unit,
    onTagToggle: (Long) -> Unit,
    onCollectionSelect: (Long?) -> Unit,
) {
    val filter = uiState.filter

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = filter.favoriteOnly,
                    onClick = onFavoriteFilterToggle,
                    label = { Text(stringResource(R.string.home_filter_favorites)) },
                )
            }
            items(ReadingStatus.entries) { status ->
                FilterChip(
                    selected = filter.status == status,
                    onClick = { onStatusToggle(status) },
                    label = { Text(stringResource(status.labelRes())) },
                )
            }
            items(ResourceType.entries) { type ->
                FilterChip(
                    selected = filter.type == type,
                    onClick = { onTypeToggle(type) },
                    label = { Text(stringResource(type.labelRes())) },
                )
            }
        }

        if (uiState.collections.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = filter.collectionId == null,
                        onClick = { onCollectionSelect(null) },
                        label = { Text(stringResource(R.string.home_collections_all)) },
                    )
                }
                items(uiState.collections, key = { it.id }) { collection ->
                    FilterChip(
                        selected = filter.collectionId == collection.id,
                        onClick = { onCollectionSelect(collection.id) },
                        label = { Text(collection.name) },
                    )
                }
            }
        }

        if (uiState.tags.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.tags, key = { it.id }) { tag ->
                    FilterChip(
                        selected = filter.tagId == tag.id,
                        onClick = { onTagToggle(tag.id) },
                        label = { Text("#${tag.name}") },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    filterActive: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(
                if (filterActive) R.string.home_empty_filtered else R.string.home_empty,
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (filterActive) {
            TextButton(onClick = onClearFilters) {
                Text(stringResource(R.string.home_clear_filters))
            }
        }
    }
}

@Composable
private fun LinkCard(
    link: LinkItem,
    collectionName: String?,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = link.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val meta = buildString {
                        append(link.domain.ifEmpty { link.url })
                        if (!collectionName.isNullOrBlank()) {
                            append(" · ")
                            append(collectionName)
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = stringResource(R.string.home_toggle_favorite),
                        tint = if (link.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetaPill(text = stringResource(link.status.labelRes()))
                MetaPill(text = stringResource(link.type.labelRes()))
                if (link.hasUpdates) {
                    MetaPill(text = stringResource(R.string.home_updates_badge), highlighted = true)
                }
            }

            if (link.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = link.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (link.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = link.tags.joinToString("  ") { "#${it.name}" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MetaPill(text: String, highlighted: Boolean = false) {
    Surface(
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (highlighted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun CollectionsDialog(
    collections: List<LinkCollection>,
    onCreate: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.collections_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (collections.isEmpty()) {
                    Text(
                        text = stringResource(R.string.collections_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                collections.forEach { collection ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = collection.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        IconButton(onClick = { onDelete(collection.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.collections_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.collections_new_hint)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreate(newName)
                        newName = ""
                    }
                },
                enabled = newName.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}
