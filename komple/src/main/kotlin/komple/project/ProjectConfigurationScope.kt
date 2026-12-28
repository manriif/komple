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

import komple.exec.ExecEnvironment
import komple.exec.HasExecEnvironment
import komple.exec.KompleExecTask
import komple.platform.HasHost
import komple.task.TaskStateTracker
import komple.tool.extension.ExtensionScope
import komple.tool.extension.HasExtension
import komple.tool.extension.KompleToolExtension
import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * The receiver of `configureProject`, where a tool adds what it brings to a native project:
 * options, tasks or a compiler. Komple calls this function for each project of each module.
 *
 * ```kotlin
 * override fun ProjectConfigurationScope<DemoExtension>.configureProject() {
 *     val kProject = configurator.project
 *
 *     // The task `sqliteDemoFormat` for a project named `sqlite`
 *     registerExecTask<FormatTask>("format") {
 *         sources.from(kProject.sourceFiles)
 *     }
 * }
 * ```
 */
public interface ProjectConfigurationScope<Extension : KompleToolExtension> :
    HasExtension<Extension>,
    HasExecEnvironment,
    HasHost {

    /**
     * Gives the project, and takes the compilers of the tool.
     */
    public val configurator: ProjectConfigurator

    /**
     * The folder of the installed tool. A task that takes it as an input waits for the
     * installation.
     */
    public val installDirectory: Provider<Directory>

    /**
     * The environment of the tool, with those of the tools that it depends on.
     */
    override val execEnvironment: ExecEnvironment

    /**
     * Returns the folder of the module for what the tool generates from this project, like
     * `build/generated/komple/projects/sqlite/jextract`.
     */
    public fun generatedDirectory(): Provider<Directory>

    /**
     * Adds an extension of type [type] to the project, and returns it. Called `demo`, a module
     * finds it as `komple.projects.sqlite.demo`.
     *
     * @param args the arguments of the constructor of [type], which Gradle calls
     * @param configure sets the first values of the extension
     */
    @IgnorableReturnValue
    public fun <E : Any> createExtension(
        name: String,
        type: KClass<E>,
        vararg args: Any,
        configure: (ExtensionScope<E>.() -> Unit)? = null
    ): E

    /**
     * Registers a task of type [type] in the module, and returns it. Its name is made of those of
     * the project and of the tool, then of [postfix], like `sqliteDemoFormat`.
     *
     * @param cacheable `true` to put the outputs into the build cache of Gradle. Otherwise, the
     * `@CacheableTask` of [type] decides.
     * @param configure configures the task when the build needs it. It gets a tracker, which is off
     * until [enableTracking][komple.task.enableTracking] turns it on.
     */
    @IgnorableReturnValue
    public fun <T : Task> registerTask(
        postfix: String,
        type: KClass<T>,
        cacheable: Boolean = false,
        configure: (T.(tracker: TaskStateTracker) -> Unit)? = null
    ): TaskProvider<T>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Adds an extension of type [E] to the project, and returns it. Called `demo`, a module finds it as
 * `komple.projects.sqlite.demo`.
 *
 * ```kotlin
 * val options = createExtension<DemoOptions>("demo") {
 *     extension.level.convention(1)
 * }
 * ```
 *
 * @param args the arguments of the constructor of [E], which Gradle calls
 * @param configure sets the first values of the extension
 */
@IgnorableReturnValue
public inline fun <reified E : Any> ProjectConfigurationScope<*>.createExtension(
    name: String,
    vararg args: Any,
    noinline configure: (ExtensionScope<E>.() -> Unit)? = null
): E = createExtension(
    name = name,
    type = E::class,
    args = args,
    configure = configure
)

/**
 * Registers a task of type [T] in the module, and returns it. Its name is made of those of the
 * project and of the tool, then of [postfix], like `sqliteDemoFormat`.
 *
 * @param cacheable `true` to put the outputs into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 * @param configure configures the task when the build needs it. It gets a tracker, which is off
 * until [enableTracking][komple.task.enableTracking] turns it on.
 */
@IgnorableReturnValue
public inline fun <reified T : Task> ProjectConfigurationScope<*>.registerTask(
    postfix: String,
    cacheable: Boolean = false,
    noinline configure: (T.(tracker: TaskStateTracker) -> Unit)? = null
): TaskProvider<T> = registerTask(
    postfix = postfix,
    type = T::class,
    cacheable = cacheable,
    configure = configure
)

/**
 * Registers a task that runs commands, like [registerTask] does for the others. Its environment is
 * the one of the tool, set before [configure] runs.
 */
@IgnorableReturnValue
public inline fun <reified T : KompleExecTask> ProjectConfigurationScope<*>.registerExecTask(
    postfix: String,
    cacheable: Boolean = false,
    noinline configure: (T.(tracker: TaskStateTracker) -> Unit)? = null
): TaskProvider<T> = registerTask<T>(postfix, cacheable) { context ->
    this.execEnvironment = this@registerExecTask.execEnvironment
    configure?.invoke(this, context)
}