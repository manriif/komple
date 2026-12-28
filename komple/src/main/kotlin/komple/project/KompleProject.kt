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
package komple.project

import org.gradle.api.Named
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity

/**
 * A native project. The root project declares it once in `projects`, and each module finds it in
 * its `komple { }` block, like `komple.projects.sqlite`.
 *
 * A [CProject][komple.project.c.CProject] holds C sources, and a
 * [CppProject][komple.project.cpp.CppProject] holds C++ ones too.
 */
public interface KompleProject : Named {

    @Internal
    override fun getName(): String

    /**
     * The package of the bindings that a tool generates, for Kotlin and for Java. Their generation
     * fails without it, and a project without bindings needs none.
     */
    @get:Input
    @get:Optional
    public val packageName: Property<String>

    /**
     * The files to compile.
     *
     * One of them can come from a tool. The compilation then waits for the installation of the
     * tool.
     *
     * ```kotlin
     * sourceFiles.from(tools.sqlite.installDirectory.map { it.file("sqlite3.c") })
     * ```
     */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public val sourceFiles: ConfigurableFileCollection
}