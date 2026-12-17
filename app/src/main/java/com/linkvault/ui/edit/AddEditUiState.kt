package com.linkvault.ui.edit

import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.model.Tag

data class AddEditUiState(
    val linkId: Long = 0L,
    val url: String = "",
    val title: String = "",
    val type: ResourceType = ResourceType.ARTICLE,
    val status: ReadingStatus = ReadingStatus.UNREAD,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val selectedTags: List<String> = emptyList(),
    val tagInput: String = "",
    val allTags: List<Tag> = emptyList(),
    val collections: List<LinkCollection> = emptyList(),
    val selectedCollectionId: Long? = null,
    val urlError: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val isEditing: Boolean get() = linkId != 0L

    val tagSuggestions: List<Tag>
        get() = allTags.filter { tag ->
            selectedTags.none { it.equals(tag.name, ignoreCase = true) }
        }
}
