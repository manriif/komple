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

import org.gradle.process.ExecOperations

/**
 * An environment that runs commands. Give it to a [KompleExecTask], or create a [CommandExecutor]
 * from it in any other task.
 *
 * A module finds those of the root project in its `komple { }` block, like
 * `komple.execEnvironments.wasm`.
 */
public interface ExecEnvironment : ShellEnvironment {

    /**
     * Returns a factory for a worker of Gradle.
     *
     * It holds what this environment has at that time. So call it while a task runs, once the build
     * scripts have said everything.
     */
    public fun createCommandExecutorFactory(): CommandExecutor.Factory
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Returns an executor that runs its commands in this environment, for a task that does not extend
 * [KompleExecTask]. Such a task depends on the installation of the tools itself.
 *
 * ```kotlin
 * val environment = komple.execEnvironments.wasm
 *
 * dependsOn(komple.tools.emscripten.installTaskProvider)
 *
 * doLast {
 *     environment.createCommandExecutor(execOperations).execute("emcc", "--version")
 * }
 * ```
 *
 * The executor holds what the environment has at that time. So call it while a task runs, once the
 * build scripts have said everything.
 *
 * @param execOperations the service that starts the processes, which Gradle injects into the task
 */
public fun ExecEnvironment.createCommandExecutor(execOperations: ExecOperations): CommandExecutor =
    createCommandExecutorFactory().create(execOperations)