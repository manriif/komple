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
package komple.tool.task

import komple.platform.HasHost
import komple.task.OutputToolTask
import komple.task.ToolTask
import komple.tool.extension.HasExtension
import komple.tool.extension.KompleToolExtension
import org.gradle.api.Task
import org.gradle.api.provider.ProviderFactory
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * What the scopes of the four steps of a tool share.
 */
public interface TaskRegistrationScope<Extension : KompleToolExtension, Context : ToolTaskContext> :
    HasExtension<Extension>,
    HasHost {

    /**
     * The name that the plugin of the tool registered, like `Android NDK`.
     */
    public val toolName: String

    /**
     * The name of the tool in the paths, like `android-ndk`.
     */
    public val toolNameCompat: String

    /**
     * Creates providers, for a value that does not come from the options of the tool. Like [host],
     * read it before a lambda that runs later.
     */
    public val providers: ProviderFactory

    /**
     * Registers the task of the step, of type [klass], and returns it.
     *
     * @param cacheable `true` to put its files into the build cache of Gradle. Otherwise, the
     * `@CacheableTask` of [klass] decides.
     * @param configure configures the task when the build needs it. The context gives the folders
     * and the environment of the step.
     */
    public fun <T : Task> register(
        klass: KClass<T>,
        cacheable: Boolean = false,
        configure: T.(context: Context) -> Unit
    ): TaskProvider<T>

    /**
     * Says that the tool does not have this step. The next one works on the files of the step
     * before.
     */
    public fun skip(): TaskProvider<*>

    /**
     * Registers a task that fails and says that the machine is not supported. It is for a case that
     * `supportHost` does not see, in the middle of a `when`.
     */
    public fun unsupported(): TaskProvider<*>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Registers the task of the step, of type [T], and returns it.
 *
 * @param cacheable `true` to put its files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 * @param configure configures the task when the build needs it. The context gives the folders and
 * the environment of the step.
 */
public inline fun <reified T: Task, C : ToolTaskContext> TaskRegistrationScope<*, C>.register(
    cacheable: Boolean = false,
    noinline configure: T.(context: C) -> Unit
): TaskProvider<T> = register(
    klass = T::class,
    cacheable = cacheable,
    configure = configure
)

/**
 * Registers the task of the step, of type [T], and returns it. Its environment is set before
 * [configure] runs.
 *
 * Each step has a function that sets more, like [install].
 *
 * @param cacheable `true` to put its files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : ToolTask, C : ToolTaskContext> TaskRegistrationScope<*, C>.tool(
    cacheable: Boolean = false,
    noinline configure: (T.(context: C) -> Unit)? = null
): TaskProvider<T> = register<T, C>(cacheable) { context ->
    this.execEnvironment = context.execEnvironment
    configure?.invoke(this, context)
}

/**
 * Registers the task of the step, of type [T], and returns it. Its environment, its tracker and its
 * [outputDirectory][OutputToolTask.outputDirectory] are set before [configure] runs. The tracker is
 * off.
 *
 * Each step has a function that sets more, like [install].
 *
 * @param cacheable `true` to put its files into the build cache of Gradle. Otherwise, the
 * `@CacheableTask` of [T] decides.
 */
public inline fun <reified T : OutputToolTask, C : OutputToolTaskContext> TaskRegistrationScope<*, C>.outputTool(
    cacheable: Boolean = false,
    noinline configure: (T.(context: C) -> Unit)? = null
): TaskProvider<T> = tool(cacheable) { context ->
    this.tracker = context.tracker
    this.outputDirectory = context.outputDirectory
    configure?.invoke(this, context)
}