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

import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Nested

/**
 * An environment that brings several other ones together, like those of several tools. The root
 * project registers it, and each module finds it in `komple.execEnvironments`.
 *
 * ```kotlin
 * // build.gradle.kts of the root project
 * komple {
 *     execEnvironments {
 *         register("wasm") {
 *             addEnvironments(tools.emscripten, tools.gnuSed, tools.wabt)
 *         }
 *     }
 * }
 * ```
 *
 * The order matters. When two of them have an executable or a variable of the same name, the last
 * one wins. What the environment holds itself, like its own [variables], comes after them all.
 *
 * The [commands] run once the `PATH` and the variables are set, so what they change wins over both,
 * like the `EM_CACHE` of Emscripten.
 */
public interface ExtendableExecEnvironment : ExecEnvironment {

    /**
     * The environments that this one brings together. [addEnvironment] and [addEnvironments] fill
     * it.
     */
    @get:Nested
    public val shellEnvironments: ListProperty<ShellEnvironment>
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Adds [other] after the environments that are already there.
 */
@IgnorableReturnValue
public fun ExtendableExecEnvironment.addEnvironment(other: ShellEnvironment) {
    shellEnvironments.add(other)
}

/**
 * Adds [others], in this order, after the environments that are already there.
 */
@IgnorableReturnValue
public fun ExtendableExecEnvironment.addEnvironments(vararg others: ShellEnvironment) {
    shellEnvironments.addAll(*others)
}

/**
 * Adds the environment of [other], like a tool, after those that are already there. The tools that
 * it depends on do not come with it.
 */
@IgnorableReturnValue
public fun ExtendableExecEnvironment.addEnvironment(other: HasShellEnvironment) {
    shellEnvironments.add(other.shellEnvironment)
}

/**
 * Adds the environments of [others], like several tools, in this order, after those that are
 * already there. The tools that they depend on do not come with them.
 */
@IgnorableReturnValue
public fun ExtendableExecEnvironment.addEnvironments(vararg others: HasShellEnvironment) {
    shellEnvironments.addAll(others.map { it.shellEnvironment })
}

/**
 * Adds [other] after the environments that are already there, like [addEnvironment].
 */
public operator fun ExtendableExecEnvironment.plusAssign(other: ShellEnvironment) {
    addEnvironment(other)
}

/**
 * Adds the environment of [other], like a tool, after those that are already there, like
 * [addEnvironment].
 *
 * ```kotlin
 * register("wasm") {
 *     this += tools.emscripten
 * }
 * ```
 */
public operator fun ExtendableExecEnvironment.plusAssign(other: HasShellEnvironment) {
    addEnvironment(other)
}