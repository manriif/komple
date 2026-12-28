/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package komple.task.extract

import komple.task.clearAndGetAsFile
import komple.task.hasChanged
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.FileTree
import org.gradle.api.file.RelativePath
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import javax.inject.Inject

/**
 * The base of a task that extracts an archive.
 *
 * Extend it for a format that Gradle can read, and register it with
 * [unarchive][komple.tool.task.unarchive]. Gradle does not keep the symbolic links of an archive.
 * [UnzipExtractTask], [UntarGzipExtractTask] and [UntarXzExtractTask] do, except on Windows.
 *
 * The build cache of Gradle holds a copy of the file in place of a link, and refuses a link that
 * leads nowhere. [noCache][komple.task.noCache] keeps the files of the archive out of it.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class UnarchiveExtractTask : ExtractTask() {

    /**
     * Opens the archives.
     */
    @get:Inject
    protected abstract val archiveOperations: ArchiveOperations

    /**
     * Whether the content of the archive is in a single folder, which must go. The file
     * `demo-1.0/bin/demo` then becomes `bin/demo`. The first folder of every path goes, and a file
     * without a folder is left out.
     */
    @get:Input
    public abstract val enclosedContent: Property<Boolean>

    /**
     * Returns the files of the archive that [inputDirectory] holds.
     */
    protected abstract fun ArchiveOperations.createTree(inputDirectory: File): FileTree

    /**
     * Returns the uncompressed content of the archive if it is a tar, or `null` otherwise.
     */
    internal open fun openTar(inputDirectory: File): InputStream? = null

    /**
     * Returns the paths of the symbolic links of the archive, which [createTree] gives as files
     * that hold the target of the link.
     */
    internal open fun symbolicLinks(inputDirectory: File): List<String> = emptyList()

    /**
     * Extracts [tar] into [outputDirectory] with the command of the system. The one of Gradle turns
     * the links of the archive into empty files (Gradle 9.9.4).
     */
    private fun extractTar(
        tar: InputStream,
        inputDirectory: File,
        outputDirectory: File
    ) {
        execOperations.exec {
            standardInput = tar
            commandLine("tar", "-xf", "-", "-C", outputDirectory, "--no-same-owner")

            if (enclosedContent.get()) {
                val startsWithDot = openTar(inputDirectory)?.use { it.isTarOfRelativePaths() }

                // The command counts the dot of `./root/file` as a directory
                args("--strip-components=${if (startsWithDot == true) 2 else 1}")
            }
        }
    }

    /**
     * Extracts the tree of the archive into [outputDirectory].
     */
    private fun extractTree(
        inputDirectory: File,
        outputDirectory: File
    ) {
        fileOperations.copy {
            from(archiveOperations.createTree(inputDirectory)) {
                if (enclosedContent.get()) {
                    eachFile {
                        val segments = relativePath.segments

                        if (segments.size > 1) {
                            relativePath = RelativePath(true, *segments.drop(1).toTypedArray())
                        } else {
                            exclude()
                        }
                    }

                    includeEmptyDirs = false
                }
            }

            into(outputDirectory)
        }
    }

    /**
     * Turns the files of [outputDirectory] at the [paths] of the archive into symbolic links.
     */
    private fun restoreSymbolicLinks(
        paths: List<String>,
        outputDirectory: File
    ) {
        val rootSize = if (enclosedContent.get()) 1 else 0

        val links = paths
            .map { Path.of(it).normalize() }
            .filter { it.nameCount > rootSize }
            .map { outputDirectory.toPath().resolve(it.subpath(rootSize, it.nameCount)) }

        links.forEach { link ->
            val target = Path.of(Files.readString(link))

            Files.delete(link)
            Files.createSymbolicLink(link, target)
        }
    }

    @TaskAction
    internal fun extract() {
        val tracker = tracker.get()

        if (!tracker.hasChanged()) {
            didWork = false
            return logger.lifecycle("Skipping archive extraction")
        }

        val inputDirectory = inputDirectory.get().asFile
        val outputDirectory = fileOperations.clearAndGetAsFile(outputDirectory)

        // Windows only lets an administrator create a link
        if (File.separatorChar == '\\') {
            return extractTree(inputDirectory, outputDirectory)
        }

        val tar = openTar(inputDirectory)

        if (tar != null) {
            tar.use { extractTar(it, inputDirectory, outputDirectory) }
        } else {
            extractTree(inputDirectory, outputDirectory)
            restoreSymbolicLinks(symbolicLinks(inputDirectory), outputDirectory)
        }
    }
}
