package com.linkvault.domain.model

/**
 * Local search + filter rules for the link list. Pure Kotlin so it is unit-testable.
 * All active criteria are combined with AND; [query] matches title, url, domain, notes,
 * description, cached README and tags.
 */
data class LinkFilter(
    val query: String = "",
    val type: ResourceType? = null,
    val status: ReadingStatus? = null,
    val favoriteOnly: Boolean = false,
    val tagId: Long? = null,
    val collectionId: Long? = null,
) {
    val isActive: Boolean
        get() = query.isNotBlank() || type != null || status != null ||
            favoriteOnly || tagId != null || collectionId != null

    fun matches(link: LinkItem): Boolean {
        if (favoriteOnly && !link.isFavorite) return false
        if (type != null && link.type != type) return false
        if (status != null && link.status != status) return false
        if (tagId != null && link.tags.none { it.id == tagId }) return false
        if (collectionId != null && link.collectionId != collectionId) return false

        val needle = query.trim()
        if (needle.isEmpty()) return true
        val haystacks = sequenceOf(
            link.title,
            link.url,
            link.domain,
            link.notes,
            link.description.orEmpty(),
            link.summary.orEmpty(),
            link.language.orEmpty(),
            link.readmeMarkdown.orEmpty(),
        ) + link.tags.asSequence().map { it.name }
        return haystacks.any { it.contains(needle, ignoreCase = true) }
    }
}
