package org.pluginify.publish

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional

/**
 * Configures the changelog for the resource update.
 *
 * You must configure exactly one of [markdown], [bbcode], or [fromFile].
 * The changelog will be converted from Markdown to BBCode automatically
 * and displayed in your resource update post.
 * 
 * ## Examples
 * 
 * ### Inline Markdown
 * ```kotlin
 * changelog {
 *     markdown = """
 *         ## What's New in v1.2.0
 *         
 *         ### Added
 *         * New `/reload` command for administrators
 *         * Config validation with helpful error messages
 *         
 *         ### Fixed
 *         * Player data corruption bug
 *         * Memory leak in event handlers
 *         
 *         ### Breaking Changes
 *         * Config format changed - see migration guide
 *     """.trimIndent()
 * }
 * ```
 * 
 * ### From File
 * ```kotlin
 * changelog {
 *     fromFile = layout.projectDirectory.file("CHANGELOG.md")
 *     format = Changelog.Format.MARKDOWN // default
 * }
 * ```
 * 
 * ### Raw BBCode
 * ```kotlin
 * changelog {
 *     bbcode = "[B]New Release![/B]\n[LIST][*]Cool feature[*]Bug fix[/LIST]"
 * }
 * ```
 */
abstract class Changelog {

    /**
     * The format of changelog content in files.
     */
    enum class Format {
        /** 
         * Markdown format (default) - will be converted to BBCode automatically.
         * Supports headers, lists, links, code blocks, emphasis, etc.
         */
        MARKDOWN,
        
        /**
         * Raw BBCode format - used as-is without conversion.
         * Use this if you already have BBCode-formatted content.
         */
        BBCODE
    }

    /**
     * The format of the file specified in [fromFile].
     * 
     * Defaults to [Format.MARKDOWN]. Only used when [fromFile] is specified.
     * When set to [Format.MARKDOWN], the file content will be converted to BBCode.
     * When set to [Format.BBCODE], the file content will be used as-is.
     */
    @get:Input
    @get:Optional
    abstract val format: Property<Format>

    /**
     * A raw string of Markdown to be converted to BBCode for the update description.
     * 
     * This is the most convenient way to specify changelog content directly in your
     * build script. The Markdown will be automatically converted to BBCode format
     * that displays nicely on Pluginify.org.
     * 
     * **Supported Markdown features:**
     * - Headers (`# ## ###`)
     * - **Bold** and *italic* text
     * - `Inline code` and ```code blocks```
     * - [Links](https://example.com)
     * - ![Images](https://example.com/image.png)
     * - > Blockquotes
     * - * Bullet lists
     * - 1. Numbered lists
     * - ~~Strikethrough~~
     * 
     * Cannot be used with [bbcode] or [fromFile].
     */
    @get:Input
    @get:Optional
    abstract val markdown: Property<String>

    /**
     * A raw string of BBCode for the update description.
     * 
     * This will not be processed and will be used as-is. Use this if you
     * already have content formatted in BBCode, or if you need BBCode features
     * not supported by the Markdown converter.
     * 
     * **Common BBCode tags:**
     * - `[B]bold[/B]` - **bold text**
     * - `[I]italic[/I]` - *italic text*
     * - `[URL='https://example.com']link text[/URL]` - links
     * - `[IMG]https://example.com/image.png[/IMG]` - images
     * - `[CODE]code here[/CODE]` - code blocks
     * - `[LIST][*]item 1[*]item 2[/LIST]` - lists
     * 
     * Cannot be used with [markdown] or [fromFile].
     */
    @get:Input
    @get:Optional
    abstract val bbcode: Property<String>

    /**
     * A file containing the changelog content.
     * 
     * The file format is determined by the [format] property (defaults to Markdown).
     * This is useful when you maintain a separate changelog file or want to
     * integrate with tools that generate changelogs.
     * 
     * **Examples:**
     * ```kotlin
     * // Use project's CHANGELOG.md
     * fromFile = layout.projectDirectory.file("CHANGELOG.md")
     * 
     * // Use generated changelog from build/changelog.txt
     * fromFile = layout.buildDirectory.file("changelog.txt")
     * format = Changelog.Format.BBCODE
     * ```
     * 
     * Cannot be used with [markdown] or [bbcode].
     */
    @get:InputFile
    @get:Optional
    abstract val fromFile: RegularFileProperty
}