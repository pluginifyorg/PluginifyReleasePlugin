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
 */
abstract class Changelog {

    enum class Format {
        MARKDOWN,
        BBCODE
    }

    /**
     * The format of the file specified in [fromFile].
     * Defaults to [Format.MARKDOWN].
     */
    @get:Input
    @get:Optional
    abstract val format: Property<Format>

    /**
     * A raw string of Markdown to be converted to BBCode for the update description.
     */
    @get:Input
    @get:Optional
    abstract val markdown: Property<String>

    /**
     * A raw string of BBCode for the update description.
     * This will not be processed and will be used as-is.
     */
    @get:Input
    @get:Optional
    abstract val bbcode: Property<String>

    /**
     * A file containing the changelog.
     * The format is determined by the [format] property.
     */
    @get:InputFile
    @get:Optional
    abstract val fromFile: RegularFileProperty
}