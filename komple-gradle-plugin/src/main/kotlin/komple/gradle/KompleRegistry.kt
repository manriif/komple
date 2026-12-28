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
package komple.gradle

import komple.gradle.exec.DefaultExecEnvironment
import komple.gradle.project.ProjectConfiguratorFactory
import komple.gradle.tool.DefaultKompleTool
import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.kotlin.dsl.registerIfAbsent

/**
 * What the root project declares for the other projects of the build.
 *
 * With Isolated Projects, a project cannot read the extension of the root project. Gradle still
 * configures the root project before the others, so they find everything here.
 */
internal abstract class KompleRegistry : BuildService<BuildServiceParameters.None> {

    val execEnvironments = SharedElements<DefaultExecEnvironment>()
    val projectFactories = SharedElements<ProjectConfiguratorFactory<*>>()
    val tools = SharedElements<DefaultKompleTool<*>>()
}

/**
 * Registry of the build that `this` project belongs to.
 */
internal val Project.kompleRegistry: KompleRegistry
    get() = gradle.sharedServices.registerIfAbsent("komple", KompleRegistry::class).get()

/**
 * Elements that the root project adds, for projects that Gradle can configure in parallel.
 */
internal class SharedElements<E : Any> {

    private val elements = mutableListOf<E>()
    private val actions = mutableListOf<(E) -> Unit>()

    /**
     * Adds [element] and hands it to the actions of [all].
     */
    fun add(element: E) {
        val currentActions = synchronized(this) {
            elements.add(element)
            actions.toList()
        }

        currentActions.forEach { it(element) }
    }

    /**
     * Runs [action] on each element, the ones to come included.
     */
    fun all(action: (E) -> Unit) {
        val currentElements = synchronized(this) {
            actions.add(action)
            elements.toList()
        }

        currentElements.forEach(action)
    }
}
