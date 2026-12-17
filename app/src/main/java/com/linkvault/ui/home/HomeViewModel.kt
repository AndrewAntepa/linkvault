package com.linkvault.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.LinkFilter
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.model.Tag
import com.linkvault.domain.repository.CollectionRepository
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.repository.TagRepository
import com.linkvault.domain.tracker.LinkUpdateChecker
import com.linkvault.domain.tracker.UpdateCheckResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val linkRepository: LinkRepository,
    tagRepository: TagRepository,
    private val collectionRepository: CollectionRepository,
    private val updateChecker: LinkUpdateChecker,
) : ViewModel() {

    private val filter = MutableStateFlow(LinkFilter())
    private val checkingUpdates = MutableStateFlow(false)
    private val lastCheckResult = MutableStateFlow<UpdateCheckResult?>(null)

    private val baseData = combine(
        linkRepository.observeLinks(),
        collectionRepository.observeCollections(),
        tagRepository.observeTags(),
        filter,
    ) { links, collections, tags, activeFilter ->
        HomeData(links, collections, tags, activeFilter)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        baseData,
        checkingUpdates,
        lastCheckResult,
    ) { data, isChecking, result ->
        HomeUiState(
            links = data.links.filter { data.filter.matches(it) },
            collections = data.collections,
            tags = data.tags,
            filter = data.filter,
            isLoading = false,
            isCheckingUpdates = isChecking,
            lastCheckResult = result,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun onQueryChange(query: String) {
        filter.update { it.copy(query = query) }
    }

    fun onTypeToggle(type: ResourceType) {
        filter.update { it.copy(type = if (it.type == type) null else type) }
    }

    fun onStatusToggle(status: ReadingStatus) {
        filter.update { it.copy(status = if (it.status == status) null else status) }
    }

    fun onFavoriteFilterToggle() {
        filter.update { it.copy(favoriteOnly = !it.favoriteOnly) }
    }

    fun onTagToggle(tagId: Long) {
        filter.update { it.copy(tagId = if (it.tagId == tagId) null else tagId) }
    }

    fun onCollectionSelect(collectionId: Long?) {
        filter.update {
            it.copy(collectionId = if (collectionId == null || it.collectionId == collectionId) null else collectionId)
        }
    }

    fun clearFilters() {
        filter.value = LinkFilter()
    }

    fun toggleFavorite(link: LinkItem) {
        viewModelScope.launch {
            linkRepository.setFavorite(link.id, !link.isFavorite)
        }
    }

    fun createCollection(name: String) {
        viewModelScope.launch {
            collectionRepository.createCollection(name)
        }
    }

    fun deleteCollection(collectionId: Long) {
        viewModelScope.launch {
            collectionRepository.deleteCollection(collectionId)
            filter.update { if (it.collectionId == collectionId) it.copy(collectionId = null) else it }
        }
    }

    fun checkForUpdates() {
        if (checkingUpdates.value) return
        viewModelScope.launch {
            checkingUpdates.value = true
            lastCheckResult.value = null
            lastCheckResult.value = updateChecker.checkForUpdates()
            checkingUpdates.value = false
        }
    }

    private data class HomeData(
        val links: List<LinkItem>,
        val collections: List<LinkCollection>,
        val tags: List<Tag>,
        val filter: LinkFilter,
    )
}
