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
package komple.gradle.extension

import komple.exec.ExecEnvironment
import komple.gradle.KompleRegistry
import komple.gradle.SharedElements
import komple.gradle.exec.KompleExecEnvironmentsExtension
import komple.gradle.project.KompleProjectExtension
import komple.gradle.project.KompleProjectsExtension
import komple.gradle.project.ProjectConfiguratorFactory
import komple.gradle.tool.DefaultKompleTool
import komple.gradle.tool.KompleToolsExtension
import komple.gradle.tool.configureProject
import komple.gradle.util.camelCased
import komple.tool.KompleTool
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionContainer
import org.gradle.kotlin.dsl.add
import org.gradle.kotlin.dsl.create

/**
 * The `komple { }` block of a module, which is any project but the root one. It gives what the root
 * project declares.
 *
 * ```kotlin
 * // Zig compiles the library once a task needs it
 * val library = komple.projects.sqlite.createLibrary(CLibraryType.Shared, Platform.linuxX64)
 * ```
 */
public abstract class KompleSubProjectExtension : KompleExtension {

    /**
     * The environments of the root project. Each one is a property with its name, like
     * `execEnvironments.wasm`.
     */
    public val execEnvironments: KompleExecEnvironmentsExtension =
        extensions.create("execEnvironments", KompleExecEnvironmentsExtension::class)

    /**
     * The native projects of the root project. Each one is a property with its name in camel case,
     * like `projects.sqlite`. A name of one word becomes lower case, so `myLib` gives
     * `projects.mylib`.
     */
    public val projects: KompleProjectsExtension =
        extensions.create("projects", KompleProjectsExtension::class)

    /**
     * Registered tools.
     */
    override val tools: KompleToolsExtension =
        extensions.create("tools", KompleToolsExtension::class)
}

///////////////////////////////////////////////////////////////////////////
// Configuration
///////////////////////////////////////////////////////////////////////////

/**
 * Fills [extension] with what [registry] holds.
 */
internal fun Project.configureSubProjectExtension(
    extension: KompleSubProjectExtension,
    registry: KompleRegistry
) {
    registry.execEnvironments.all { environment ->
        extension.execEnvironments.extensions
            .add(ExecEnvironment::class, environment.name, environment)
    }

    registry.projectFactories.all { factory ->
        configureProjectFromTools(factory, registry.tools, extension.projects.extensions)
    }

    registry.tools.all { tool ->
        extension.tools.extensions.add(KompleTool::class, tool.name.camelCased(), tool)
    }
}

private fun <Extension : KompleProjectExtension> Project.configureProjectFromTools(
    factory: ProjectConfiguratorFactory<Extension>,
    tools: SharedElements<DefaultKompleTool<*>>,
    container: ExtensionContainer
) {
    val extension = factory.createExtension(this)
    container.add(factory.extensionType, factory.kProject.name.camelCased(), extension)

    tools.all { tool ->
        tool.configureProject(
            project = this,
            projectExtension = extension,
            projectConfigurator = factory.createConfigurator(extension, tool)
        )
    }
}
