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

import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.Optional

/**
 * The values of an [environment][ShellEnvironment], as the inputs of a single task.
 *
 * Gradle locks the properties of a task just before it runs. Tasks of two modules can do it at the
 * same time, and one of them fails when they share these properties (Gradle 9.9.4). It does not
 * lock what `map` returns.
 */
internal class ShellEnvironmentInputs(environment: ShellEnvironment) {

    @get:Input
    val commands: Provider<List<Command>> = environment.commands.map { it }

    @get:Input
    val paths: Provider<List<String>> = environment.paths.map { it }

    @get:Input
    val variables: Provider<Map<String, String>> = environment.variables.map { it }

    @get:Input
    val toolVersions: Provider<Map<String, String>> = environment.toolVersions.map { it }

    @get:Nested
    @get:Optional
    val shellEnvironments: Provider<List<ShellEnvironmentInputs>>? =
        (environment as? ExtendableExecEnvironment)
            ?.shellEnvironments
            ?.map { environments -> environments.map(::ShellEnvironmentInputs) }
}
