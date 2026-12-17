package com.linkvault.ui

import androidx.annotation.StringRes
import com.linkvault.R
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType

@StringRes
fun ResourceType.labelRes(): Int = when (this) {
    ResourceType.GITHUB_REPO -> R.string.type_github_repo
    ResourceType.ARTICLE -> R.string.type_article
    ResourceType.DOCS -> R.string.type_docs
    ResourceType.TOOL -> R.string.type_tool
    ResourceType.VIDEO -> R.string.type_video
    ResourceType.OTHER -> R.string.type_other
}

@StringRes
fun ReadingStatus.labelRes(): Int = when (this) {
    ReadingStatus.UNREAD -> R.string.status_unread
    ReadingStatus.READING -> R.string.status_reading
    ReadingStatus.ARCHIVED -> R.string.status_archived
}
