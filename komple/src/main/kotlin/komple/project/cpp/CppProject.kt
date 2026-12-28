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
package komple.project.cpp

import komple.project.c.CProject
import org.gradle.api.Incubating
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity

/**
 * A C++ project, which can hold C sources too. It adds the C++ ones to a [CProject].
 *
 * ```kotlin
 * // build.gradle.kts of the root project
 * komple {
 *     projects {
 *         register<CppProject>("engine") {
 *             packageName = "engine"
 *             headerFile = file("engine/include/engine.h")
 *             cppSourceFiles.from(file("engine/src/engine.cpp"))
 *             includeDirectories.from(file("engine/include"))
 *             cppStandard = CppStandard.Cpp20
 *         }
 *     }
 * }
 * ```
 *
 * Its [headerFile] must be a C header, since the generators of bindings only read C. Declare there,
 * in `extern "C"`, the functions that the bindings need.
 */
@Incubating
public interface CppProject : CProject {

    /**
     * The C++ files to compile, with the C++ compiler. The C ones go into [sourceFiles].
     */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public val cppSourceFiles: ConfigurableFileCollection

    /**
     * The version of C++ that the [cppSourceFiles] are written in. Without one, the default of the
     * compiler applies.
     */
    @get:Input
    @get:Optional
    public val cppStandard: Property<CppStandard>
}