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
package komple.exec

import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

/**
 * A task that runs commands with the tools of an environment. Extend it to write one.
 *
 * ```kotlin
 * @CacheableTask
 * abstract class CompileWasmTask : KompleExecTask() {
 *
 *     @get:InputFile
 *     @get:PathSensitive(PathSensitivity.RELATIVE)
 *     abstract val source: RegularFileProperty
 *
 *     @get:OutputFile
 *     abstract val output: RegularFileProperty
 *
 *     @TaskAction
 *     fun compile() {
 *         // Fails the task when the command fails
 *         newCommandExecutor().execute("emcc", source.get(), "-o", output.get())
 *     }
 * }
 *
 * tasks.register<CompileWasmTask>("compileWasm") {
 *     execEnvironment = komple.execEnvironments.wasm
 *     source = layout.projectDirectory.file("src/demo.c")
 *     output = layout.buildDirectory.file("wasm/demo.wasm")
 * }
 * ```
 *
 * Gradle installs the tools of the environment before the task. It runs the task again when one of
 * them changes its version. On a machine that a tool does not support, the task runs without this
 * tool.
 */
@DisableCachingByDefault(because = "Abstract super-class, not to be instantiated directly")
public abstract class KompleExecTask : DefaultTask() {

    @get:Inject
    internal abstract val execOperations: ExecOperations

    /**
     * The environment of the commands. A task that a script registers must set it, since it has no
     * default.
     *
     * In a tool, `registerExecTask` and the functions of a step, like `install`, set it themselves.
     * The functions `registerTask` and `register` do not.
     */
    @get:Internal
    public abstract val execEnvironment: Property<ExecEnvironment>

    /**
     * The values of [execEnvironment], which make the task run again when they change.
     */
    @Suppress("unused")
    @get:Nested
    @get:JvmName("getExecEnvironmentInputs")
    internal val execEnvironmentInputs: Provider<ShellEnvironmentInputs> =
        execEnvironment.map(::ShellEnvironmentInputs)

    /**
     * Returns an executor that runs its commands in [execEnvironment]. Call it from the action of
     * the task.
     */
    protected fun newCommandExecutor(): CommandExecutor {
        return execEnvironment.get().createCommandExecutor(execOperations)
    }
}