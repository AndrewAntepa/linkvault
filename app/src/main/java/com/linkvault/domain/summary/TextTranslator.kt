package com.linkvault.domain.summary

/** Translates short text to Russian. Returns `null` if translation is unavailable. */
interface TextTranslator {
    suspend fun translateToRussian(text: String): String?
}
