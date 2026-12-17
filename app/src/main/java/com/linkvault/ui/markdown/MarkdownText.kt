package com.linkvault.ui.markdown

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.linkvault.domain.markdown.InlineMarkdownParser
import com.linkvault.domain.markdown.MarkdownBlock
import com.linkvault.domain.markdown.MarkdownInline
import com.linkvault.domain.markdown.MarkdownParser

/**
 * Renders a subset of Markdown locally (no WebView, no network).
 * Images are skipped: README badges are not useful in the offline text view.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { MarkdownParser.parse(markdown) }
    val linkColor = MaterialTheme.colorScheme.primary

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val text = inlineAnnotatedString(block.text, linkColor)
                    if (text.text.isNotBlank()) {
                        Text(
                            text = text,
                            style = headingStyle(block.level),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }

                is MarkdownBlock.Paragraph -> {
                    val text = inlineAnnotatedString(block.text, linkColor)
                    if (text.text.isNotBlank()) {
                        Text(text = text, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is MarkdownBlock.BulletList -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    block.items.forEach { item ->
                        val text = inlineAnnotatedString(item, linkColor)
                        if (text.text.isNotBlank()) {
                            Row {
                                Text("•  ", style = MaterialTheme.typography.bodyMedium)
                                Text(text = text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                is MarkdownBlock.OrderedList -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    block.items.forEachIndexed { index, item ->
                        val text = inlineAnnotatedString(item, linkColor)
                        if (text.text.isNotBlank()) {
                            Row {
                                Text("${index + 1}.  ", style = MaterialTheme.typography.bodyMedium)
                                Text(text = text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                is MarkdownBlock.CodeBlock -> Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = block.code,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }

                is MarkdownBlock.Quote -> Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    val text = inlineAnnotatedString(block.text, linkColor)
                    if (text.text.isNotBlank()) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun headingStyle(level: Int) = when (level) {
    1 -> MaterialTheme.typography.headlineSmall
    2 -> MaterialTheme.typography.titleLarge
    3 -> MaterialTheme.typography.titleMedium
    else -> MaterialTheme.typography.titleSmall
}

@Composable
private fun inlineAnnotatedString(text: String, linkColor: Color): AnnotatedString {
    val spans = remember(text) { InlineMarkdownParser.parse(text) }
    return remember(text, linkColor) {
        buildAnnotatedString {
            spans.forEach { span ->
                when (span) {
                    is MarkdownInline.Text -> append(span.text)
                    is MarkdownInline.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(span.text)
                    }
                    is MarkdownInline.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(span.text)
                    }
                    is MarkdownInline.Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append(span.text)
                    }
                    is MarkdownInline.Link -> withLink(
                        LinkAnnotation.Url(
                            url = span.url,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                ),
                            ),
                        ),
                    ) {
                        append(span.text.ifEmpty { span.url })
                    }
                    is MarkdownInline.Image -> Unit
                }
            }
        }
    }
}
