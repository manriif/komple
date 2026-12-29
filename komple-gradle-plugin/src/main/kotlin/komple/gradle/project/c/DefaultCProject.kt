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
package komple.gradle.project.c

import komple.gradle.project.DefaultKompleProject
import komple.gradle.project.cpp.DefaultCppProject
import komple.platform.Platform
import komple.project.c.COptimization
import komple.project.c.CProject
import org.gradle.api.Action
import org.gradle.api.Project
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.newInstance
import javax.inject.Inject

/**
 * Implementation of [CProject].
 */
internal abstract class DefaultCProject @Inject constructor(projectName: String) :
    DefaultKompleProject(projectName),
    CProject {

    @get:Input
    internal abstract val platformDefinitions: MapProperty<Platform, Map<String, String>>

    @get:Input
    internal abstract val platformCompilerOptions: MapProperty<Platform, List<String>>

    @get:Input
    internal abstract val platformLinkerOptions: MapProperty<Platform, List<String>>

    @get:Input
    internal abstract val platformOptimizations: MapProperty<Platform, COptimization>

    override fun definition(
        platform: Platform,
        configure: Action<MutableMap<String, String>>
    ) {
        val map = platformDefinitions.getting(platform).getOrElse(emptyMap()).toMutableMap()

        configure.execute(map)
        platformDefinitions.put(platform, map.toMap())
    }

    override fun definitions(platform: Platform): Provider<List<String>> {
        val platformDefinitions = platformDefinitions.map { it[platform].orEmpty() }

        return definitions
            .zip(platformDefinitions, Map<String, String>::plus)
            .map { entries -> entries.map { "-D${it.key}=${it.value}" } }
    }

    /**
     * Runs [configure] on the options that `this` property already holds for [platform].
     */
    private fun MapProperty<Platform, List<String>>.addOptions(
        platform: Platform,
        configure: Action<MutableList<String>>
    ) {
        val options = getting(platform).getOrElse(emptyList()).toMutableList()

        configure.execute(options)
        put(platform, options.toList())
    }

    override fun compilerOptions(
        platform: Platform,
        configure: Action<MutableList<String>>
    ) {
        platformCompilerOptions.addOptions(platform, configure)
    }

    /**
     * Returns all the compiler options for the specified [platform].
     */
    override fun compilerOptions(platform: Platform): Provider<List<String>> {
        val platformOptions = platformCompilerOptions.map { it[platform].orEmpty() }
        return compilerOptions.zip(platformOptions, List<String>::plus)
    }

    override fun linkerOptions(
        platform: Platform,
        configure: Action<MutableList<String>>
    ) {
        platformLinkerOptions.addOptions(platform, configure)
    }

    /**
     * Returns all the linker options for the specified [platform].
     */
    override fun linkerOptions(platform: Platform): Provider<List<String>> {
        val platformOptions = platformLinkerOptions.map { it[platform].orEmpty() }
        return linkerOptions.zip(platformOptions, List<String>::plus)
    }

    override fun optimization(
        platform: Platform,
        optimization: COptimization
    ) {
        platformOptimizations.put(platform, optimization)
    }

    override fun optimization(platform: Platform): Provider<String> {
        return platformOptimizations
            .getting(platform)
            .orElse(optimization)
            .map { "-O${it.value}" }
    }
}

///////////////////////////////////////////////////////////////////////////
// Conventions
///////////////////////////////////////////////////////////////////////////

/**
 * Configures the convention values.
 */
@Suppress("UnstableApiUsage")
internal fun DefaultCProject.configureConventions(project: Project) {
    libraryName.convention(name)
    headerFile.convention(project.provider { error("Main header file was not set") })
    headerFilters.convention(headerFile)
}

///////////////////////////////////////////////////////////////////////////
// Copy
///////////////////////////////////////////////////////////////////////////

/**
 * Returns a project that has the values of `this` one, for the tasks of a single module.
 *
 * Gradle locks the inputs of a task just before it runs. Tasks of two modules can do it at the same
 * time, and one of them fails when they share these inputs (Gradle 9.9.4).
 */
internal fun DefaultCProject.copy(objects: ObjectFactory): DefaultCProject {
    val project = this

    val copy = when (project) {
        is DefaultCppProject -> objects.newInstance<DefaultCppProject>(name).apply {
            cppSourceFiles.from(project.cppSourceFiles)
            cppStandard = project.cppStandard
        }

        else -> objects.newInstance<DefaultCProject>(name)
    }

    return copy.apply {
        packageName = project.packageName
        libraryName = project.libraryName
        headerFile = project.headerFile
        headerFilters.from(project.headerFilters)
        sourceFiles.from(project.sourceFiles)
        includeDirectories.from(project.includeDirectories)
        definitions = project.definitions
        compilerOptions = project.compilerOptions
        linkerOptions = project.linkerOptions
        optimization = project.optimization
        platformDefinitions = project.platformDefinitions
        platformCompilerOptions = project.platformCompilerOptions
        platformLinkerOptions = project.platformLinkerOptions
        platformOptimizations = project.platformOptimizations
    }
}
