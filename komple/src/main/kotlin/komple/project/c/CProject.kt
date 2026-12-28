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
package komple.project.c

import komple.platform.Platform
import komple.project.KompleProject
import org.gradle.api.Action
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity

/**
 * A C project: its sources, its header and the options to compile them. The root project declares
 * it, and a module asks for its libraries.
 *
 * ```kotlin
 * // build.gradle.kts of the root project
 * komple {
 *     projects {
 *         register<CProject>("sqlite") {
 *             packageName = "sqlite"
 *             headerFile = file("sqlite/sqlite3.h")
 *             sourceFiles.from(file("sqlite/sqlite3.c"))
 *             includeDirectories.from(file("sqlite"))
 *
 *             definitions.put("SQLITE_OMIT_AUTOINIT", "1")
 *             optimization = COptimization.Level2
 *
 *             linkerOptions(Platform.linuxX64) {
 *                 add("-lm")
 *             }
 *         }
 *     }
 * }
 * ```
 *
 * The options of a platform come after those of every platform.
 */
public interface CProject : KompleProject {

    /**
     * The name of the library files, without the prefix and the extension of the system. By
     * default, it is the name of the project.
     */
    @get:Input
    public val libraryName: Property<String>

    /**
     * The header that the bindings read. It is required, even without bindings.
     */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public val headerFile: RegularFileProperty

    /**
     * The headers whose declarations go into the bindings of Kotlin. By default, it is [headerFile]
     * alone. What it includes stays out, except the types that its own declarations use.
     */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public val headerFilters: ConfigurableFileCollection

    /**
     * The folders where the compiler and the generators of bindings look for headers.
     */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public val includeDirectories: ConfigurableFileCollection

    /**
     * The macros to define for every platform, by name. The compiler gets each value as it is, with
     * its quotes and its spaces.
     *
     * ```kotlin
     * definitions.put("DEMO_NAME", "\"my demo\"")
     * ```
     */
    @get:Input
    public val definitions: MapProperty<String, String>

    /**
     * The compiler options for every platform. The shell reads them, so an element can hold several
     * options, and what holds a space or a `$` needs quotes. Kotlin/Native reads them without a
     * shell, and only knows double quotes.
     */
    @get:Input
    public val compilerOptions: ListProperty<String>

    /**
     * The linker options for every platform. The shell reads them, like the [compilerOptions].
     *
     * They serve to link a shared library. Kotlin/Native also gets them, for a shared library and
     * for a static one, when it links a program.
     */
    @get:Input
    public val linkerOptions: ListProperty<String>

    /**
     * The optimization for every platform. Without one, the default of the compiler applies.
     */
    @get:Input
    @get:Optional
    public val optimization: Property<COptimization>

    /**
     * Adds macros for [platform], after the [definitions] of every platform. One of the same name
     * replaces the other.
     *
     * ```kotlin
     * definition(Platform.linuxX64) {
     *     put("HAVE_FDATASYNC", "1")
     * }
     * ```
     *
     * The macros of a platform do not reach the bindings of Java, which are the same for every
     * platform.
     *
     * @param configure receives the macros that the earlier calls gave to [platform], and changes
     * them
     */
    public fun definition(
        platform: Platform,
        configure: Action<MutableMap<String, String>>
    )

    /**
     * Returns the macros for [platform], those of every platform included, as options of the form
     * `-Dname=value`.
     */
    public fun definitions(platform: Platform): Provider<List<String>>

    /**
     * Adds compiler options for [platform], after the [compilerOptions] of every platform.
     *
     * ```kotlin
     * compilerOptions(Platform.androidArm64) {
     *     add("-Wall")
     * }
     * ```
     *
     * @param configure receives the options that the earlier calls gave to [platform], and changes
     * them
     */
    public fun compilerOptions(
        platform: Platform,
        configure: Action<MutableList<String>>
    )

    /**
     * Returns the compiler options for [platform], after those of every platform. The macros and
     * the optimization are apart, in [definitions] and in [optimization].
     */
    public fun compilerOptions(platform: Platform): Provider<List<String>>

    /**
     * Adds linker options for [platform], after the [linkerOptions] of every platform.
     *
     * ```kotlin
     * linkerOptions(Platform.linuxX64) {
     *     add("-lm")
     * }
     * ```
     *
     * @param configure receives the options that the earlier calls gave to [platform], and changes
     * them
     */
    public fun linkerOptions(
        platform: Platform,
        configure: Action<MutableList<String>>
    )

    /**
     * Returns the linker options for [platform], after those of every platform.
     */
    public fun linkerOptions(platform: Platform): Provider<List<String>>

    /**
     * Sets the optimization for [platform], in place of the [optimization] of every platform. The
     * last call counts.
     */
    public fun optimization(
        platform: Platform,
        optimization: COptimization
    )

    /**
     * Returns the option of the optimization for [platform], like `-O2`. It has no value when
     * neither the platform nor the project has an optimization.
     */
    public fun optimization(platform: Platform): Provider<String>
}
