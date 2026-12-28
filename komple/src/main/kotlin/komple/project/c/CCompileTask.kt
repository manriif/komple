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

import komple.exec.KompleExecTask
import komple.platform.Platform
import komple.task.TaskStateTracker
import komple.task.hasChanged
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.submit
import org.gradle.work.DisableCachingByDefault
import org.gradle.workers.WorkerExecutor
import javax.inject.Inject
import kotlin.reflect.KClass

/**
 * The base of a compiler of C. A tool extends it, together with [CCompileWorkAction], and offers it
 * with [registerCompileTask][komple.project.CProjectConfigurator.registerCompileTask].
 *
 * ```kotlin
 * @CacheableTask
 * abstract class TccCompileTask : CCompileTask<TccCompileAction.Parameters, TccCompileAction>() {
 *
 *     override val workActionClass: KClass<TccCompileAction>
 *         get() = TccCompileAction::class
 *
 *     override fun TccCompileAction.Parameters.configure() {}
 * }
 * ```
 *
 * The task gives the work action what the project holds for the platform, and Komple sets the
 * properties of the task.
 *
 * Extend [CppCompileTask][komple.project.cpp.CppCompileTask] for a compiler that takes C++ sources
 * too.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class CCompileTask<P : CCompileWorkAction.Parameters, A : CCompileWorkAction<P>> :
    KompleExecTask() {

    /**
     * Runs the work action.
     */
    @get:Inject
    protected abstract val workerExecutor: WorkerExecutor

    /**
     * Tells whether the library is still the right one, so that a change of the build scripts does
     * not compile it again.
     */
    @get:Internal
    public abstract val tracker: Property<TaskStateTracker>

    /**
     * The project to compile.
     */
    @get:Nested
    public abstract val cProject: Property<CProject>

    /**
     * The library to write.
     */
    @get:Nested
    public abstract val compilation: Property<CCompilation>

    /**
     * The class of the work action, which runs the compiler.
     */
    @get:Internal
    protected abstract val workActionClass: KClass<A>

    /**
     * Gives the work action what the tool adds to the project, like its own options. The parameters
     * already hold what comes from the project.
     */
    protected abstract fun P.configure()

    /**
     * Returns the compiler options of [project] for [platform], with the one of its optimization.
     */
    private fun compilerOptions(
        project: CProject,
        platform: Platform
    ): Provider<List<String>> {
        val optimizationOptions = project.optimization(platform)
            .map { listOf(it) }
            .orElse(emptyList())

        return project.compilerOptions(platform).zip(optimizationOptions, List<String>::plus)
    }

    /**
     * Copies what [project] holds for [platform] into [parameters].
     */
    internal open fun configureProject(
        parameters: P,
        project: CProject,
        platform: Platform
    ) {
        parameters.sourceFiles = project.sourceFiles
        parameters.includeDirectories = project.includeDirectories
        parameters.compilerOptions = compilerOptions(project, platform)
        parameters.definitions = project.definitions(platform)
        parameters.linkerOptions = project.linkerOptions(platform)
    }

    @TaskAction
    internal fun compile() {
        val tracker = tracker.get()

        if (!tracker.hasChanged()) {
            didWork = false
            return logger.lifecycle("Reusing previously compiled libraries")
        }

        val compilation = compilation.get()
        val factory = execEnvironment.get().createCommandExecutorFactory()
        val workQueue = workerExecutor.noIsolation()

        workQueue.submit(workActionClass) {
            this.commandExecutorFactory = factory
            this.platform = compilation.platform
            this.libraryType = compilation.libraryType
            this.libraryFile = compilation.libraryFile.get().asFile

            configureProject(this, cProject.get(), compilation.platform.get())
            configure()
        }
    }
}
