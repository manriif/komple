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
package komple.gradle.kmp

import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.TaskProvider

/**
 * The options of the bindings that Kotlin/Native makes with its
 * [cinterop tool](https://kotlinlang.org/docs/native-c-interop.html).
 *
 * ```kotlin
 * kotlin {
 *     komple.projects.sqlite.createLibrary(CLibraryType.Static, linuxX64()) {
 *         excludedFunctions.add("sqlite3_win32_set_directory8")
 *         noStringConversion.add("sqlite3_prepare_v2")
 *         extraOpts("-Xccall-mode", "direct")
 *     }
 * }
 * ```
 */
public interface CInteropSettings {

    /**
     * The task that writes the `.def` file, which tells the cinterop tool what to read. A build
     * configures it to add a dependency, for example.
     */
    public val generateDefFileTaskProvider: TaskProvider<GenerateCInteropDefTask>

    /**
     * The names of the functions to leave out of the bindings.
     */
    public val excludedFunctions: ListProperty<String>

    /**
     * The names of the functions whose `const char*` parameters stay pointers. Kotlin turns those
     * of the other functions into a `String`.
     */
    public val noStringConversion: ListProperty<String>

    /**
     * Adds options of the cinterop tool, like `-Xccall-mode`, which Kotlin has from 2.3.20 on.
     */
    public fun extraOpts(vararg values: Any)

    /**
     * Adds options of the cinterop tool, like `-Xccall-mode`, which Kotlin has from 2.3.20 on.
     */
    public fun extraOpts(values: List<Any>)
}

