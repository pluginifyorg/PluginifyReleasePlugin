package org.pluginify.publish.internal

import kotlin.text.RegexOption.DOT_MATCHES_ALL

object BBCodeTools {

    // Regex constants for Markdown syntax
    private val BOLD_REGEX = "(\\*\\*|__)(?=\\S)(.+?[*_]*)(?<=\\S)\\1".toRegex()
    private val ITALIC_REGEX = "(\\*|_)(?=\\S)(.+?)(?<=\\S)\\1".toRegex()
    private val STRIKETHROUGH_REGEX = "~~(?=\\S)(.+?)(?<=\\S)~~".toRegex()
    private val CENTER_REGEX = "<center>(.*?)</center>".toRegex(DOT_MATCHES_ALL)
    private val SPOILER_REGEX = "<details>\\s*<summary>(.*?)</summary>\\s*(.*?)\\s*</details>".toRegex(DOT_MATCHES_ALL)
    private val IMAGE_REGEX = "!\\[.*?]\\((.*?)\\)".toRegex()
    private val YOUTUBE_REGEX = "!\\[YouTube]\\(https?://youtu\\.be/([a-zA-Z0-9_-]+)\\)".toRegex()
    private val URL_REGEX = "\\[(.*?)]\\((.*?)\\)".toRegex()
    private val HEADING_REGEX = "^(#{1,6})\\s+(.*)".toRegex() // Not MULTILINE, we process line by line
    private val FENCED_CODE_BLOCK_REGEX = "```(\\w*)\\n(.*?)\\n```".toRegex(DOT_MATCHES_ALL)
    private val INLINE_CODE_REGEX = "`(.+?)`".toRegex()
    private val BLOCKQUOTE_LINE_REGEX = "^>\\s?(.*)".toRegex()
    private val UNORDERED_LIST_ITEM_REGEX = "^\\s*[*+-]\\s+(.*)".toRegex()
    private val ORDERED_LIST_ITEM_REGEX = "^\\s*\\d+\\.\\s+(.*)".toRegex()

    /**
     * Converts the given Markdown input to BBCode.
     *
     * @param markdown The Markdown string to convert.
     * @return The converted string in BBCode format.
     * @throws IllegalArgumentException if input is too large
     */
    fun convert(markdown: String?): String {
        if (markdown.isNullOrBlank()) {
            return ""
        }

        if (markdown.length > 1_000_000) {
            throw IllegalArgumentException(
                "Changelog is too large (${markdown.length} characters, maximum 1,000,000).\\n" +
                "Consider shortening your changelog or splitting it across multiple releases.\\n" +
                "Tip: Focus on the most important changes for users."
            )
        }
        
        // Sanitize input to prevent malicious content
        val sanitized = sanitizeInput(markdown)

        // First, handle fenced code blocks as a special case, since their contents are inert.
        val codeProcessedMarkdown = FENCED_CODE_BLOCK_REGEX.replace(sanitized) { matchResult ->
            var (lang, content) = matchResult.destructured
            content = content.trimEnd()
            val openingTag = when {
                lang.isNotEmpty() -> {
                    if (lang.equals("kt", ignoreCase = true)) lang = "kotlin"
                    "[CODE=$lang]"
                }
                else -> "[CODE=]"
            }
            "$openingTag$content[/CODE]"
        }

        val lines = codeProcessedMarkdown.lines()
        val resultLines = mutableListOf<String>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]

            // Headers are single-line blocks
            val headerMatch = HEADING_REGEX.matchEntire(line)
            if (headerMatch != null) {
                val (hashes, content) = headerMatch.destructured
                val formattedContent = applyInlineFormatting(content)
                val size = 8 - hashes.length
                val headerBody = if (hashes.length <= 3) "[B]$formattedContent[/B]" else formattedContent
                resultLines.add("[SIZE=$size]$headerBody[/SIZE]")
                i++
                continue
            }

            // Blockquotes can be multi-line
            val blockquoteMatch = BLOCKQUOTE_LINE_REGEX.matchEntire(line)
            if (blockquoteMatch != null) {
                val quoteContent = mutableListOf<String>()
                // Consume all consecutive blockquote lines
                while (i < lines.size) {
                    val quoteLineMatch = BLOCKQUOTE_LINE_REGEX.matchEntire(lines[i])
                    if (quoteLineMatch != null) {
                        quoteContent.add(quoteLineMatch.groupValues[1])
                        i++
                    } else {
                        break
                    }
                }
                val formattedContent = applyInlineFormatting(quoteContent.joinToString("\n"))
                resultLines.add("[QUOTE]$formattedContent[/QUOTE]")
                continue // i is already advanced
            }

            // Lists can be multi-line
            val isListItem = UNORDERED_LIST_ITEM_REGEX.matches(line) || ORDERED_LIST_ITEM_REGEX.matches(line)
            if (isListItem) {
                resultLines.add("[LIST]")
                // Consume all consecutive list lines
                while (i < lines.size) {
                    val currentLine = lines[i]
                    val unorderedMatch = UNORDERED_LIST_ITEM_REGEX.matchEntire(currentLine)
                    val orderedMatch = ORDERED_LIST_ITEM_REGEX.matchEntire(currentLine)
                    val content = when {
                        unorderedMatch != null -> unorderedMatch.groupValues[1]
                        orderedMatch != null -> orderedMatch.groupValues[1]
                        else -> null
                    }

                    if (content != null) {
                        resultLines.add("[*]${applyInlineFormatting(content)}")
                        i++
                    } else {
                        break
                    }
                }
                resultLines.add("[/LIST]")
                continue // i is already advanced
            }

            // Handle regular lines of text (paragraphs)
            if (line.isNotBlank()) {
                resultLines.add(applyInlineFormatting(line))
            } else {
                resultLines.add(line) // Preserve empty lines between paragraphs
            }
            i++
        }

        return resultLines.joinToString("\n")
    }

    private fun applyInlineFormatting(input: String): String {
        var result = input
        result = INLINE_CODE_REGEX.replace(result, "[ICODE]$1[/ICODE]")
        result = YOUTUBE_REGEX.replace(result, "[MEDIA=youtube]$1[/MEDIA]")
        result = IMAGE_REGEX.replace(result) { matchResult ->
            val url = matchResult.groupValues[1]
            if (isValidUrl(url)) "[IMG]$url[/IMG]" else matchResult.value
        }
        result = URL_REGEX.replace(result) { matchResult ->
            val (text, url) = matchResult.destructured
            if (isValidUrl(url)) {
                val escapedUrl = escapeUrlForBBCode(url)
                val escapedText = escapeBBCodeSpecialChars(text)
                if (text == url) "[URL]$escapedUrl[/URL]" else "[URL='$escapedUrl']$escapedText[/URL]"
            } else {
                matchResult.value // Keep original if URL is invalid
            }
        }
        result = CENTER_REGEX.replace(result, "[CENTER]$1[/CENTER]")
        result = SPOILER_REGEX.replace(result) { matchResult ->
            val (title, content) = matchResult.destructured
            "[SPOILER=${escapeBBCodeSpecialChars(title)}]${content}[/SPOILER]"
        }
        result = BOLD_REGEX.replace(result, "[B]$2[/B]")
        result = STRIKETHROUGH_REGEX.replace(result, "[S]$1[/S]")
        result = ITALIC_REGEX.replace(result, "[I]$2[/I]")
        return result
    }
    
    /**
     * Sanitizes input to remove potentially malicious content
     */
    private fun sanitizeInput(input: String): String {
        return input
            .replace("\u0000", "") // Remove null bytes
            .replace("\r\n", "\n") // Normalize line endings
            .replace("\r", "\n")
    }
    
    /**
     * Validates if a URL is safe to include
     */
    private fun isValidUrl(url: String): Boolean {
        if (url.isBlank() || url.length > 2000) return false
        
        // Basic URL validation - must start with http/https or be relative
        val trimmed = url.trim()
        return trimmed.startsWith("http://") || 
               trimmed.startsWith("https://") || 
               trimmed.startsWith("/") ||
               (!trimmed.contains(":") && !trimmed.startsWith("//"))
    }
    
    /**
     * Escapes special characters in URLs for BBCode
     */
    private fun escapeUrlForBBCode(url: String): String {
        return url.replace("'", "%27")
    }
    
    /**
     * Escapes special BBCode characters
     */
    private fun escapeBBCodeSpecialChars(text: String): String {
        return text
            .replace("[", "\\[")
            .replace("]", "\\]")
    }
}