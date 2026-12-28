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

import komple.platform.Platform
import komple.project.c.CCompileTask
import komple.project.c.CProject
import kotlin.reflect.KClass

/**
 * Gives a native project to a tool. Its type tells what the tool can bring. C and C++ projects
 * share [CProjectConfigurator].
 *
 * ```kotlin
 * when (val configurator = configurator) {
 *     is CProjectConfigurator -> configurator.registerCompileTask<GccCompileTask> { platform ->
 *         platform == Platform.linuxX64
 *     }
 * }
 * ```
 */
public sealed interface ProjectConfigurator {

    /**
     * The project, as the root project declared it.
     */
    public val project: KompleProject
}

///////////////////////////////////////////////////////////////////////////
// C
///////////////////////////////////////////////////////////////////////////

/**
 * Gives a [CProject] to a tool, and takes the compilers of the tool. The project can be a
 * [CppProject][komple.project.cpp.CppProject].
 */
public interface CProjectConfigurator : ProjectConfigurator {

    override val project: CProject

    /**
     * Offers a compiler for the platforms that [platformFilter] accepts.
     *
     * A task of type [klass] exists for each library that a module asks for. The first tool that
     * accepts a platform compiles for it, in the order of the plugins of the root project.
     *
     * A [CppProject][komple.project.cpp.CppProject] only takes a task that extends
     * [CppCompileTask][komple.project.cpp.CppCompileTask]. It ignores any other one, which would
     * leave the C++ sources out of the library.
     *
     * @param configure sets what the task needs from the tool. Komple has already set the project,
     * the library and the environment.
     */
    public fun <Task : CCompileTask<*, *>> registerCompileTask(
        klass: KClass<out Task>,
        configure: (Task.() -> Unit)? = null,
        platformFilter: (Platform) -> Boolean
    )
}

/**
 * Offers a compiler for the platforms that [platformFilter] accepts.
 *
 * ```kotlin
 * configurator.registerCompileTask<GccCompileTask> { platform ->
 *     platform == Platform.linuxX64
 * }
 * ```
 *
 * A task of type [Task] exists for each library that a module asks for. The first tool that accepts
 * a platform compiles for it, in the order of the plugins of the root project.
 *
 * A [CppProject][komple.project.cpp.CppProject] only takes a task that extends
 * [CppCompileTask][komple.project.cpp.CppCompileTask]. It ignores any other one, which would leave
 * the C++ sources out of the library.
 *
 * @param configure sets what the task needs from the tool. Komple has already set the project, the
 * library and the environment.
 */
public inline fun <reified Task : CCompileTask<*, *>> CProjectConfigurator.registerCompileTask(
    noinline configure: (Task.() -> Unit)? = null,
    noinline platformFilter: (Platform) -> Boolean
) {
    registerCompileTask(Task::class, configure, platformFilter)
}