package com.linkvault.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.model.Tag
import com.linkvault.domain.enrichment.LinkEnrichmentScheduler
import com.linkvault.domain.repository.CollectionRepository
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.repository.TagRepository
import com.linkvault.domain.util.ResourceTypeDetector
import com.linkvault.domain.util.SharedTextParser
import com.linkvault.domain.util.UrlDisplay
import com.linkvault.domain.util.UrlNormalizer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AddEditLinkViewModel @Inject constructor(
    private val linkRepository: LinkRepository,
    private val collectionRepository: CollectionRepository,
    tagRepository: TagRepository,
    private val enrichmentScheduler: LinkEnrichmentScheduler,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val linkId: Long = savedStateHandle[ARG_LINK_ID] ?: 0L

    private val _uiState = MutableStateFlow(AddEditUiState(linkId = linkId))
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    private var typeManuallyChosen = false
    private var lastAutoTitle = ""

    init {
        if (linkId == 0L) {
            val sharedText = savedStateHandle.get<String>(ARG_SHARED_TEXT)
            if (!sharedText.isNullOrBlank()) {
                SharedTextParser.extractUrl(sharedText)?.let { prefilledUrl ->
                    onUrlChange(prefilledUrl)
                }
            }
        }
        if (linkId != 0L) {
            viewModelScope.launch {
                linkRepository.getLink(linkId)?.let { link ->
                    typeManuallyChosen = true
                    lastAutoTitle = link.title
                    _uiState.update { state ->
                        state.copy(
                            url = link.url,
                            title = link.title,
                            type = link.type,
                            status = link.status,
                            notes = link.notes,
                            isFavorite = link.isFavorite,
                            selectedTags = link.tags.map { it.name },
                            selectedCollectionId = link.collectionId,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            collectionRepository.observeCollections().collect { collections ->
                _uiState.update { it.copy(collections = collections) }
            }
        }
        viewModelScope.launch {
            tagRepository.observeTags().collect { tags ->
                _uiState.update { it.copy(allTags = tags) }
            }
        }
    }

    fun onUrlChange(value: String) {
        _uiState.update { state ->
            val normalized = UrlNormalizer.normalize(value)
            val autoTitle = normalized?.let { UrlDisplay.defaultTitle(it) }.orEmpty()
            val title = when {
                autoTitle.isEmpty() -> state.title
                state.title.isEmpty() || state.title == lastAutoTitle -> autoTitle
                else -> state.title
            }
            if (autoTitle.isNotEmpty()) lastAutoTitle = autoTitle
            val type = if (typeManuallyChosen) {
                state.type
            } else {
                normalized?.let { ResourceTypeDetector.detect(it) } ?: state.type
            }
            state.copy(url = value, title = title, type = type, urlError = false)
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value) }
    }

    fun onTypeSelect(type: ResourceType) {
        typeManuallyChosen = true
        _uiState.update { it.copy(type = type) }
    }

    fun onStatusSelect(status: ReadingStatus) {
        _uiState.update { it.copy(status = status) }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun onFavoriteChange(value: Boolean) {
        _uiState.update { it.copy(isFavorite = value) }
    }

    fun onTagInputChange(value: String) {
        _uiState.update { it.copy(tagInput = value) }
    }

    fun addTagFromInput() {
        val name = _uiState.value.tagInput
        addTag(name)
        _uiState.update { it.copy(tagInput = "") }
    }

    fun addTag(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            if (state.selectedTags.any { it.equals(trimmed, ignoreCase = true) }) {
                state
            } else {
                state.copy(selectedTags = state.selectedTags + trimmed)
            }
        }
    }

    fun removeTag(name: String) {
        _uiState.update { state ->
            state.copy(selectedTags = state.selectedTags.filterNot { it.equals(name, ignoreCase = true) })
        }
    }

    fun onCollectionSelect(collectionId: Long?) {
        _uiState.update { state ->
            val next = if (collectionId != null && state.selectedCollectionId == collectionId) {
                null
            } else {
                collectionId
            }
            state.copy(selectedCollectionId = next)
        }
    }

    fun createCollection(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val createdId = collectionRepository.createCollection(trimmed)
            val selectedId = if (createdId != -1L) {
                createdId
            } else {
                _uiState.value.collections.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }?.id
            }
            if (selectedId != null) {
                _uiState.update { it.copy(selectedCollectionId = selectedId) }
            }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val normalized = UrlNormalizer.normalize(state.url)
        if (normalized == null) {
            _uiState.update { it.copy(urlError = true) }
            return
        }
        val title = state.title.trim().ifEmpty { UrlDisplay.defaultTitle(normalized) }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val savedId = linkRepository.saveLink(
                LinkItem(
                    id = state.linkId,
                    url = normalized,
                    title = title,
                    type = state.type,
                    status = state.status,
                    isFavorite = state.isFavorite,
                    notes = state.notes.trim(),
                    domain = UrlDisplay.domainOf(normalized),
                    collectionId = state.selectedCollectionId,
                    tags = state.selectedTags.map { Tag(name = it) },
                ),
            )
            enrichmentScheduler.schedule(savedId)
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    fun delete() {
        val id = _uiState.value.linkId
        if (id == 0L) return
        viewModelScope.launch {
            linkRepository.deleteLink(id)
            _uiState.update { it.copy(saved = true) }
        }
    }

    companion object {
        const val ARG_LINK_ID = "linkId"
        const val ARG_SHARED_TEXT = "sharedText"
    }
}
