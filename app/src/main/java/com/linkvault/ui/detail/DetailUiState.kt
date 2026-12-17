package com.linkvault.ui.detail

import com.linkvault.domain.model.LinkItem

data class DetailUiState(
    val link: LinkItem? = null,
    val collectionName: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
)
