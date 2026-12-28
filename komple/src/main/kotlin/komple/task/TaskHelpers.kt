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
package komple.task

import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import java.io.File
import java.io.FileNotFoundException

/**
 * The only file of this folder. The folders inside do not count.
 *
 * @throws FileNotFoundException if there is no file, or several ones
 */
public val File.singleFile: File
    get() = listFiles()
        ?.singleOrNull(File::isFile)
        ?: throw FileNotFoundException("Expected a directory with a single file at $this")

/**
 * The only file of this folder. The folders inside do not count. The provider fails when there is
 * no file, or several ones.
 *
 * Read it in the action of a task. As an input, the configuration cache would look for the file
 * before the task that writes it.
 */
public val Provider<Directory>.singleFile: Provider<RegularFile>
    get() = map { it.file(it.asFile.singleFile.name) }

/**
 * Empties [directory], creates it when it is missing, and returns it. A task calls it before it
 * writes its files.
 */
public fun FileSystemOperations.clearAndGetAsFile(directory: Provider<Directory>): File {
    return directory.get().asFile.also { directory ->
        delete { delete(directory) }
        directory.mkdirs()
    }
}

/**
 * Keeps the outputs of a task out of the build cache of Gradle, and returns [provider]. It is for a
 * step whose files are too large to be copied there, like those of the Android NDK.
 */
public fun noCache(provider: TaskProvider<out Task>): TaskProvider<*> {
    provider.configure {
        outputs.cacheIf { false }
    }

    return provider
}

/**
 * Keeps the outputs of a task out of the build cache of Gradle, for a task that [provider]
 * registers with the members of this object.
 *
 * ```kotlin
 * extension.noCache {
 *     // `version` is a property of `extension`
 *     url(version.map { "https://example.com/demo-$it.zip" })
 * }
 * ```
 */
public inline fun <R> R.noCache(
    provider: R.() -> TaskProvider<*>
): TaskProvider<*> = noCache(provider())