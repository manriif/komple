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

import komple.platform.Platform
import komple.project.c.CCompileTask
import komple.project.c.CProject
import org.gradle.api.Incubating
import org.gradle.kotlin.dsl.assign
import org.gradle.work.DisableCachingByDefault

/**
 * The base of a compiler of C and C++. A tool extends it, together with [CppCompileWorkAction], and
 * offers it with [registerCompileTask][komple.project.CProjectConfigurator.registerCompileTask]. It
 * compiles a [CppProject] as well as a [CProject].
 *
 * ```kotlin
 * @CacheableTask
 * abstract class GccCompileTask : CppCompileTask<GccCompileAction.Parameters, GccCompileAction>() {
 *
 *     override val workActionClass: KClass<GccCompileAction>
 *         get() = GccCompileAction::class
 *
 *     override fun GccCompileAction.Parameters.configure() {}
 * }
 * ```
 */
@Incubating
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class CppCompileTask<
    P : CppCompileWorkAction.Parameters,
    A : CppCompileWorkAction<P>
> : CCompileTask<P, A>() {

    override fun configureProject(
        parameters: P,
        project: CProject,
        platform: Platform
    ) {
        super.configureProject(parameters, project, platform)

        if (project is CppProject) {
            parameters.cppSourceFiles = project.cppSourceFiles

            parameters.cppCompilerOptions = project.cppStandard
                .map { listOf("-std=c++${it.value}") }
                .orElse(emptyList())
        }
    }
}
