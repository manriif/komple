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
import org.gradle.process.ExecResult
import java.io.File
import java.io.Serializable

/**
 * Runs commands in an environment, so that they find its tools. A [KompleExecTask] creates one with
 * `newCommandExecutor()`.
 *
 * Each call starts a shell of its own. A variable that a command sets, or a folder that it moves
 * to, is gone for the next call.
 */
public interface CommandExecutor {

    /**
     * Runs [command] and waits for its end. What it prints goes to the output of the build.
     *
     * The commands that prepare the environment run first, in the same shell. When one of them
     * fails, [command] does not run, and the call fails. Only what follows a `;` in a text still
     * runs.
     *
     * @param workingDirectory the folder to run in. By default, it is the one of the Gradle
     * project.
     * @return the result of the process, which succeeded. The call fails otherwise.
     */
    @IgnorableReturnValue
    public fun execute(
        command: Command,
        workingDirectory: File? = null
    ): ExecResult

    /**
     * Runs [command] like [execute], and returns what it prints, without the spaces and the line
     * breaks of the end. What the commands of the environment print is there too. The errors still
     * go to the output of the build.
     *
     * @param workingDirectory the folder to run in. By default, it is the one of the Gradle
     * project.
     */
    @IgnorableReturnValue
    public fun executeWithOutput(
        command: Command,
        workingDirectory: File? = null
    ): String

    ///////////////////////////////////////////////////////////////////////////
    // Factory
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates executors in a place that cannot have the environment itself, like a worker of
     * Gradle.
     *
     * A task gets it from [ExecEnvironment.createCommandExecutorFactory], and hands it to the
     * worker with its parameters.
     */
    public interface Factory : Serializable {

        /**
         * Returns an executor that starts its processes with [execOperations], which Gradle injects
         * into a task or into a work action.
         */
        public fun create(execOperations: ExecOperations): CommandExecutor
    }
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Runs the command made of [args], as [CommandExecutor.execute] does. [Command] tells how the shell
 * reads them.
 *
 * ```kotlin
 * executor.execute("cmake", "--build", buildDirectory, "--parallel")
 * ```
 *
 * @param workingDirectory the folder to run in. By default, it is the one of the Gradle project.
 */
@IgnorableReturnValue
public fun CommandExecutor.execute(
    vararg args: Any,
    workingDirectory: File? = null
): ExecResult {
    return execute(Command(*args), workingDirectory)
}

/**
 * Runs the command made of [args], and returns what it prints, as
 * [CommandExecutor.executeWithOutput] does. [Command] tells how the shell reads them.
 *
 * ```kotlin
 * val version = executor.executeWithOutput("cmake", "--version")
 * ```
 *
 * @param workingDirectory the folder to run in. By default, it is the one of the Gradle project.
 */
@IgnorableReturnValue
public fun CommandExecutor.executeWithOutput(
    vararg args: Any,
    workingDirectory: File? = null
): String {
    return executeWithOutput(Command(*args), workingDirectory)
}