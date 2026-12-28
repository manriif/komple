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
package komple.gradle.project.c

import komple.project.c.CCompilation
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider

/**
 * A library that a module asked for, with [createLibrary][CProjectExtension.createLibrary]. Komple
 * compiles it once a task needs its file.
 *
 * ```kotlin
 * tasks.register<Copy>("collectLibrary") {
 *     // Compiles the library before the copy
 *     from(library.libraryFile)
 *     into(layout.buildDirectory.dir("collected"))
 * }
 * ```
 */
public interface CLibrary {

    /**
     * The platform, the type and the file of the library.
     */
    public val compilation: CCompilation

    /**
     * The task that compiles the library, for a task that depends on it.
     */
    public val compileTaskProvider: TaskProvider<*>

    /**
     * The file of the library. A task that takes it as an input compiles the library first.
     */
    public val libraryFile: Provider<RegularFile>
}