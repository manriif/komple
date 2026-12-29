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
package komple.gradle

import org.gradle.api.Project
import org.gradle.api.file.Directory

/**
 * Name of the directory that holds everything that Komple keeps from one build to the next.
 */
private const val KOMPLE_CACHE_DIRECTORY: String = ".komple"

///////////////////////////////////////////////////////////////////////////
// Directories
///////////////////////////////////////////////////////////////////////////

/**
 * Returns the directory where everything that Komple keeps from one build to the next resides.
 */
@Suppress("UnstableApiUsage")
internal val Project.kompleDirectory: Directory
    get() = isolated.rootProject.projectDirectory.dir(KOMPLE_CACHE_DIRECTORY)

/**
 * Returns the directory [subdirectory] of the cache of Komple.
 */
private fun Project.kompleCacheDirectory(subdirectory: String): Directory =
    kompleDirectory.dir(subdirectory)

/**
 * Returns the directory where the checksums are written.
 */
internal val Project.kompleChecksumsDirectory: Directory
    get() = kompleCacheDirectory("checksums")

/**
 * Returns the directory where the tools can cache content.
 */
internal val Project.kompleToolsCachesDirectory: Directory
    get() = kompleCacheDirectory("caches")

/**
 * Returns the directory where the tools are downloaded.
 */
internal val Project.kompleToolsDownloadsDirectory: Directory
    get() = kompleCacheDirectory("downloads")

/**
 * Returns the directory where the tools are extracted.
 */
internal val Project.kompleToolsExtractsDirectory: Directory
    get() = kompleCacheDirectory("extracts")

/**
 * Returns the directory where the tools are installed.
 */
internal val Project.kompleToolsInstallsDirectory: Directory
    get() = kompleCacheDirectory("installs")

/**
 * Returns the directories where each tool has a directory of its own.
 */
internal val Project.kompleToolsDirectories: List<Directory>
    get() = listOf(
        kompleToolsCachesDirectory,
        kompleToolsDownloadsDirectory,
        kompleToolsExtractsDirectory,
        kompleToolsInstallsDirectory
    )

///////////////////////////////////////////////////////////////////////////
// Git
///////////////////////////////////////////////////////////////////////////

/**
 * Makes Git ignore everything in `this` directory, with a `.gitignore` in it. A file that is
 * already there stays as it is.
 */
internal fun Directory.ignoreInGit() {
    val gitignore = file(".gitignore").asFile

    if (!gitignore.exists()) {
        gitignore.parentFile.mkdirs()
        gitignore.writeText("*\n")
    }
}
