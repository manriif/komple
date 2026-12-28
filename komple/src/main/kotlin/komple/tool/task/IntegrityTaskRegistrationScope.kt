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

import komple.task.integrity.ChecksumIntegrityTask
import komple.task.integrity.DigestAlgorithm
import komple.task.integrity.IntegrityTask
import komple.tool.extension.KompleToolExtension
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import kotlin.reflect.KClass

/**
 * The receiver of `registerIntegrityTask`, where a tool registers the check of its files. The
 * functions [checksum] and [integrity] are simpler than [register].
 */
public interface IntegrityTaskRegistrationScope<Extension : KompleToolExtension> :
    TaskRegistrationScope<Extension, IntegrityTaskContext> {

    /**
     * Registers the check as a task of type [klass], and returns it.
     *
     * @param cacheable has no effect here. The files belong to the download, so Gradle never caches
     * them for the check.
     * @param configure configures the task when the build needs it. With the
     * [inputDirectory][IntegrityTaskContext.inputDirectory] of the context as an input, the task
     * waits for the download. It cannot declare an output, since a check writes nothing.
     */
    public override fun <T : Task> register(
        klass: KClass<T>,
        cacheable: Boolean,
        configure: T.(context: IntegrityTaskContext) -> Unit
    ): TaskProvider<T>

    /**
     * Says that nothing checks the files. A download from the internet needs a check, here or in
     * its own task.
     */
    override fun skip(): TaskProvider<*>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Registers the check as a task of type [T], and returns it. [integrity] is simpler for a task that
 * extends [IntegrityTask].
 *
 * @param cacheable has no effect here. The files belong to the download, so Gradle never caches
 * them for the check.
 * @param configure configures the task when the build needs it. With the
 * [inputDirectory][IntegrityTaskContext.inputDirectory] of the context as an input, the task waits
 * for the download. It cannot declare an output, since a check writes nothing.
 */
public inline fun <reified T : Task> IntegrityTaskRegistrationScope<*>.register(
    cacheable: Boolean = false,
    noinline configure: T.(context: IntegrityTaskContext) -> Unit
): TaskProvider<T> = register(
    klass = T::class,
    cacheable = cacheable,
    configure = configure
)

/**
 * Registers the check as a task of type [T], and returns it. Its environment and its folder are set
 * before [configure] runs.
 *
 * @param cacheable has no effect here. The files belong to the download, so Gradle never caches
 * them for the check.
 */
public inline fun <reified T : IntegrityTask> IntegrityTaskRegistrationScope<*>.integrity(
    cacheable: Boolean = false,
    noinline configure: (T.(context: IntegrityTaskContext) -> Unit)? = null
): TaskProvider<T> = tool(cacheable) { context ->
    this.inputDirectory = context.inputDirectory
    configure?.invoke(this, context)
}

/**
 * Registers the check of the only downloaded file, which must have this [checksum] for this
 * [algorithm], and returns its task.
 *
 * ```kotlin
 * checksum(extension.checksum, DigestAlgorithm.SHA_256)
 * ```
 *
 * @param checksum the expected checksum, in hexadecimal
 * @param configure configures the task when the build needs it
 */
public fun IntegrityTaskRegistrationScope<*>.checksum(
    checksum: Provider<String>,
    algorithm: DigestAlgorithm,
    configure: (ChecksumIntegrityTask.(context: IntegrityTaskContext) -> Unit)? = null
): TaskProvider<ChecksumIntegrityTask> = integrity { context ->
    this.checksum = checksum
    this.algorithm = algorithm
    configure?.invoke(this, context)
}

/**
 * Registers the check of the only downloaded file, which must have this [checksum] for this
 * [algorithm], and returns its task. A checksum that a script can set needs a provider instead.
 *
 * @param checksum the expected checksum, in hexadecimal
 * @param configure configures the task when the build needs it
 */
public fun IntegrityTaskRegistrationScope<*>.checksum(
    checksum: String,
    algorithm: DigestAlgorithm,
    configure: (ChecksumIntegrityTask.(context: IntegrityTaskContext) -> Unit)? = null
): TaskProvider<ChecksumIntegrityTask> = checksum(
    checksum = providers.provider { checksum },
    algorithm = algorithm,
    configure = configure
)