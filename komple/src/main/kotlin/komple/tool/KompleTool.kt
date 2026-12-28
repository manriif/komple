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
package komple.tool

import org.gradle.api.Named
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider

/**
 * A tool of the build. A module finds it in its `komple { }` block, like `komple.tools.androidNdk`.
 *
 * ```kotlin
 * tasks.register<Copy>("copyNdkNotice") {
 *     // Installs the NDK before the copy
 *     from(komple.tools.androidNdk.installDirectory.map { it.file("NOTICE") })
 *     into(layout.buildDirectory)
 * }
 * ```
 */
public interface KompleTool : Named {

    /**
     * The task that ends the installation of the tool, for a task that depends on it. It is the
     * last step that the tool has.
     */
    public val installTaskProvider: TaskProvider<*>

    /**
     * The folder of the installed tool. A task that takes it as an input waits for the
     * installation.
     *
     * Its content must stay the same, or Komple installs the tool again. Read a file of it in the
     * action of a task. In a `map`, the configuration cache would read it before the installation.
     */
    public val installDirectory: Provider<Directory>
}