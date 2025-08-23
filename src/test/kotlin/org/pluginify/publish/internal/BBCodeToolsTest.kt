package org.pluginify.publish.internal

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class BBCodeToolsTest {

    @Test
    fun test_inlineCode() {
        val input = "This is `inline code` in a sentence."
        val expected = "This is [ICODE]inline code[/ICODE] in a sentence."
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_fencedCodeBlock() {
        val input = "```kotlin\nfun main() {\n    println(\"Hello, World!\")\n}\n```"
        val expected = "[CODE=kotlin]fun main() {\n    println(\"Hello, World!\")\n}[/CODE]"
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_fencedCodeBlock_noLanguage() {
        val input = "```\nJust some text\n```"
        val expected = "[CODE=]Just some text[/CODE]"
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_image() {
        val input = "Look at this: ![alt text for my image](https://example.com/image.png)"
        val expected = "Look at this: [IMG]https://example.com/image.png[/IMG]"
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_link() {
        val input = "Check out my [awesome project](https://example.com)."
        val expected = "Check out my [URL='https://example.com']awesome project[/URL]."
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_headers() {
        val input = """
            # Header 1
            ## Header 2
            ### Header 3
            #### Header 4
            ##### Header 5
            ###### Header 6
        """.trimIndent()
        val expected = """
            [SIZE=7][B]Header 1[/B][/SIZE]
            [SIZE=6][B]Header 2[/B][/SIZE]
            [SIZE=5][B]Header 3[/B][/SIZE]
            [SIZE=4]Header 4[/SIZE]
            [SIZE=3]Header 5[/SIZE]
            [SIZE=2]Header 6[/SIZE]
        """.trimIndent()
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_blockquote_singleLine() {
        val input = "> This is a quote."
        val expected = "[QUOTE]This is a quote.[/QUOTE]"
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_blockquote_multiLine() {
        val input = """
            > First line of quote.
            > Second line of quote.
        """.trimIndent()
        val expected = """
            [QUOTE]First line of quote.
            Second line of quote.[/QUOTE]
        """.trimIndent()
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_strikethrough() {
        val input = "This is ~~wrong~~ corrected."
        val expected = "This is [S]wrong[/S] corrected."
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_bold() {
        val input = "This text is **very important**."
        val expected = "This text is [B]very important[/B]."
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_italic() {
        val input = "This text is *emphasized*."
        val expected = "This text is [I]emphasized[/I]."
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_unorderedList() {
        val input = """
            * Item 1
            * Item 2
            - Item 3
        """.trimIndent()
        val expected = """
            [LIST]
            [*]Item 1
            [*]Item 2
            [*]Item 3
            [/LIST]
        """.trimIndent()
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_combinedFormatting() {
        val input = """
            # My Document
            Here is some *italic* and **bold** text.
            > You can even `inline code` in a quote.
            ## List of Links
            * [Google](https://google.com)
            * [Bing](https://bing.com)
        """.trimIndent()

        val expected = """
            [SIZE=7][B]My Document[/B][/SIZE]
            Here is some [I]italic[/I] and [B]bold[/B] text.
            [QUOTE]You can even [ICODE]inline code[/ICODE] in a quote.[/QUOTE]
            [SIZE=6][B]List of Links[/B][/SIZE]
            [LIST]
            [*][URL='https://google.com']Google[/URL]
            [*][URL='https://bing.com']Bing[/URL]
            [/LIST]
        """.trimIndent()
        assertEquals(expected, BBCodeTools.convert(input))
    }

    @Test
    fun test_inputValidation_tooLarge() {
        val largeInput = "x".repeat(1_000_001)
        val exception = assertThrows(IllegalArgumentException::class.java) {
            BBCodeTools.convert(largeInput)
        }
        assertTrue(exception.message?.contains("too large") == true)
    }

    @Test
    fun test_inputValidation_nullInput() {
        assertEquals("", BBCodeTools.convert(null))
    }

    @Test
    fun test_inputValidation_blankInput() {
        assertEquals("", BBCodeTools.convert("   \n  \t  "))
    }

    @Test
    fun test_urlValidation_validUrls() {
        val input = "Check [this](https://example.com) and [that](http://test.org)"
        val result = BBCodeTools.convert(input)
        assertTrue(result.contains("[URL='https://example.com']this[/URL]"))
        assertTrue(result.contains("[URL='http://test.org']that[/URL]"))
    }

    @Test
    fun test_urlValidation_invalidUrls() {
        val input = "Dangerous [link](javascript:alert('xss')) stays unchanged"
        val result = BBCodeTools.convert(input)
        assertFalse(result.contains("[URL="))
        assertTrue(result.contains("javascript:alert"))
    }

    @Test
    fun test_noSpecialProcessingForPlainText() {
        val input = "Text with [brackets] and more"
        val result = BBCodeTools.convert(input)
        // Plain text with brackets should pass through unchanged (not harmful)
        assertEquals("Text with [brackets] and more", result)
    }
}