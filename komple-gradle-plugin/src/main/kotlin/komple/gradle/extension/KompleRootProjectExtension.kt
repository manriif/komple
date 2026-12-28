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

import komple.KompleRootExtension
import komple.exec.Bash
import komple.exec.Cmd
import komple.exec.CommandInterpreter
import komple.exec.ExtendableExecEnvironment
import komple.gradle.exec.DefaultExecEnvironment
import komple.gradle.platform.currentHost
import komple.gradle.tool.KompleToolsExtension
import komple.platform.Host
import komple.project.KompleProject
import komple.tool.configurator.KompleToolConfigurator
import org.gradle.api.ExtensiblePolymorphicDomainObjectContainer
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.NamedDomainObjectProvider
import org.gradle.api.PolymorphicDomainObjectContainer
import org.gradle.api.model.ObjectFactory
import org.gradle.api.problems.Problems
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.add
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.create
import javax.inject.Inject
import kotlin.reflect.KClass

/**
 * The `komple { }` block of the root project. It declares what the modules use: the tools, the
 * environments and the native projects.
 *
 * ```kotlin
 * komple {
 *     // The options of a tool, in the block that its plugin adds
 *     zig {
 *         compilationParams {
 *             linuxGlibcVersionMin = "2.28"
 *         }
 *     }
 *
 *     tools {
 *         // Installs CMake first, and the installation of WABT finds it
 *         wabt dependsOn cmake
 *     }
 *
 *     execEnvironments {
 *         register("wasm") {
 *             addEnvironments(tools.emscripten, tools.wabt)
 *         }
 *     }
 *
 *     projects {
 *         register<CProject>("sqlite") {
 *             headerFile = file("sqlite/sqlite3.h")
 *             sourceFiles.from(file("sqlite/sqlite3.c"))
 *         }
 *     }
 * }
 * ```
 */
public abstract class KompleRootProjectExtension @Inject @Suppress("UnstableApiUsage") internal constructor(
    private val objects: ObjectFactory,
    internal val problems: Problems
) : KompleExtension,
    KompleRootExtension {

    private val registeredToolClasses = mutableSetOf<KClass<*>>()
    override val host: Host = currentHost()

    /**
     * The shell that runs the commands of the whole build. By default, it is [Bash] on macOS and
     * Linux, and [Cmd] on Windows. A choice that depends on the system reads [host].
     */
    public abstract val commandInterpreter: Property<CommandInterpreter>

    /**
     * Exec environments exposed as [DefaultExecEnvironment].
     */
    internal abstract val defaultExecEnvironments: NamedDomainObjectContainer<DefaultExecEnvironment>

    /**
     * The environments that the build names. Each module finds them in its own
     * `komple.execEnvironments`.
     *
     * ```kotlin
     * execEnvironments {
     *     register("wasm") {
     *         addEnvironments(tools.emscripten, tools.wabt)
     *     }
     * }
     * ```
     */
    public val execEnvironments: NamedDomainObjectContainer<out ExtendableExecEnvironment>
        get() = defaultExecEnvironments

    /**
     * Projects exposed as polymorphic container.
     */
    internal abstract val extensibleProjects: ExtensiblePolymorphicDomainObjectContainer<KompleProject>

    /**
     * The native projects of the build, each registered as a [CProject][komple.project.c.CProject]
     * or as a [CppProject][komple.project.cpp.CppProject].
     *
     * Each module finds them in its own `komple.projects`, where it compiles their libraries. The
     * root project only declares them.
     */
    public val projects: PolymorphicDomainObjectContainer<KompleProject>
        get() = extensibleProjects

    /**
     * Registered tool configurators.
     */
    internal abstract val toolConfigurators: ExtensiblePolymorphicDomainObjectContainer<KompleToolConfigurator<*>>

    override val tools: KompleToolsExtension =
        extensions.create("tools", KompleToolsExtension::class)

    override fun <Configurator : KompleToolConfigurator<*>> registerTool(
        name: String,
        klass: KClass<Configurator>,
        vararg args: Any
    ): NamedDomainObjectProvider<Configurator> {
        check(registeredToolClasses.add(klass)) {
            "A tool was already registered for configurator class $klass"
        }

        val javaClass = klass.java

        toolConfigurators.registerFactory(javaClass) { name ->
            objects.newInstance(javaClass, name, *args)
        }

        return toolConfigurators.register(name, javaClass)
    }
}

///////////////////////////////////////////////////////////////////////////
// Conventions
///////////////////////////////////////////////////////////////////////////

/**
 * Configures conventions values for [KompleRootProjectExtension].
 */
internal fun KompleRootProjectExtension.configureConventions() {
    commandInterpreter.convention(
        when (host.operatingSystem) {
            Linux, MacOS -> Bash
            Windows -> Cmd
        }
    )

    extensions.run {
        add<NamedDomainObjectContainer<out ExtendableExecEnvironment>>(
            name = ::execEnvironments.name,
            extension = execEnvironments
        )

        add<PolymorphicDomainObjectContainer<KompleProject>>(
            name = ::projects.name,
            extension = projects
        )
    }

    defaultExecEnvironments.configureEach {
        commandInterpreter = this@configureConventions.commandInterpreter
    }
}