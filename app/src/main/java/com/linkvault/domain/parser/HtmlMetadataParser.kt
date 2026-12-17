package com.linkvault.domain.parser

import com.linkvault.domain.model.LinkMetadata

/**
 * Parses HTML pages (title, OpenGraph description, favicon, domain).
 * Implementations throw [java.io.IOException] on network or HTTP failures.
 */
interface HtmlMetadataParser {
    suspend fun parse(url: String): LinkMetadata
}
