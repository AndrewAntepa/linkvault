package com.linkvault.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.repository.CollectionRepository
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.usecase.EnrichLinkUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val linkRepository: LinkRepository,
    collectionRepository: CollectionRepository,
    private val enrichLinkUseCase: EnrichLinkUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val linkId: Long = savedStateHandle[ARG_LINK_ID] ?: 0L
    private val isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<DetailUiState> = combine(
        linkRepository.observeLink(linkId),
        collectionRepository.observeCollections(),
        isRefreshing,
    ) { link, collections, refreshing ->
        DetailUiState(
            link = link,
            collectionName = collections.firstOrNull { it.id == link?.collectionId }?.name,
            isLoading = false,
            isRefreshing = refreshing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DetailUiState(),
    )

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            enrichLinkUseCase(linkId)
            isRefreshing.value = false
        }
    }

    fun toggleFavorite() {
        val link = uiState.value.link ?: return
        viewModelScope.launch {
            linkRepository.setFavorite(link.id, !link.isFavorite)
        }
    }

    fun setStatus(status: ReadingStatus) {
        val link = uiState.value.link ?: return
        viewModelScope.launch {
            linkRepository.setStatus(link.id, status)
        }
    }

    fun markUpdatesSeen() {
        val link = uiState.value.link ?: return
        if (!link.hasUpdates) return
        viewModelScope.launch {
            linkRepository.setHasUpdates(link.id, false)
        }
    }

    companion object {
        const val ARG_LINK_ID = "linkId"
    }
}
