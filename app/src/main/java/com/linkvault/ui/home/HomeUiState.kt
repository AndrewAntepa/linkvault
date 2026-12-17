package com.linkvault.ui.home

import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.LinkFilter
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.Tag

data class HomeUiState(
    val links: List<LinkItem> = emptyList(),
    val collections: List<LinkCollection> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val filter: LinkFilter = LinkFilter(),
    val isLoading: Boolean = true,
)
