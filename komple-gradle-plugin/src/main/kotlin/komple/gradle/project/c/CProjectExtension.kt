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

import komple.gradle.kmp.CInteropSettings
import komple.gradle.kmp.DefaultCInteropSettings
import komple.gradle.kmp.GenerateCInteropDefTaskInternal
import komple.gradle.kmp.toPlatform
import komple.gradle.project.CompilerNotFoundException
import komple.gradle.project.KompleProjectExtension
import komple.gradle.project.projectDerivedName
import komple.gradle.project.projectGeneratedOutputDir
import komple.gradle.project.registerProjectTask
import komple.gradle.util.camelCased
import komple.gradle.util.dashCased
import komple.gradle.util.pascalCased
import komple.platform.Platform
import komple.project.c.CCompilation
import komple.project.c.CCompileTask
import komple.project.c.CLibraryType
import komple.project.c.CProject
import komple.task.enableTracking
import org.gradle.api.file.Directory
import org.gradle.api.file.ProjectLayout
import org.gradle.api.model.ObjectFactory
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskContainer
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.newInstance
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

/**
 * A C or C++ project, as a module sees it, like `komple.projects.sqlite`. It compiles the libraries
 * of the project, and binds them to Kotlin/Native.
 *
 * ```kotlin
 * val libraries = listOf(Platform.linuxX64, Platform.macosArm64)
 *     // Only a Mac compiles for macOS
 *     .filter { komple.projects.sqlite.hasCompiler(it) }
 *     .map { komple.projects.sqlite.createLibrary(CLibraryType.Shared, it) }
 * ```
 */
public abstract class CProjectExtension internal constructor(
    internal val cProject: DefaultCProject,
    internal val tasks: TaskContainer,
    internal val layout: ProjectLayout,
    internal val objects: ObjectFactory
) : KompleProjectExtension {

    internal val compileTaskFactories = mutableListOf<CCompileTaskFactory<*>>()

    override val kProject: CProject
        get() = cProject

    /**
     * Registers a [Task] obtained from [factory] for [compilation] and returns a [TaskProvider] to
     * it.
     */
    private fun <Task : CCompileTask<*, *>> createCompileTaskProvider(
        factory: CCompileTaskFactory<Task>,
        compilation: CCompilation,
        libraryType: CLibraryType,
        platform: Platform
    ): TaskProvider<out Task> {
        val taskName = projectDerivedName(
            projectName = cProject.name,
            postfix = "generate${libraryType.name}Library${platform.altName.pascalCased()}"
        )

        return tasks.registerProjectTask(taskName, factory.klass, true) { tracker ->
            description = "Generate a ${libraryType.name.lowercase()} library for " +
                    "platform ${platform.name}"

            this.tracker = tracker
            this.cProject = kProject
            this.compilation = compilation
            this.execEnvironment = factory.execEnvironmentProvider.get()

            factory.configure?.invoke(this)
            tracker.enableTracking()
        }
    }

    /**
     * Returns whether a tool of the build compiles for [platform] on this machine.
     *
     * It does not look at the type of the library. The task of a shared one fails for Android, iOS,
     * tvOS and watchOS.
     */
    public fun hasCompiler(platform: Platform): Boolean =
        compileTaskFactories.any { it.platformFilter(platform) }

    /**
     * Returns whether a tool of the build compiles for the platform of [target] on this machine.
     *
     * It does not look at the type of the library. The task of a shared one fails for Android, iOS,
     * tvOS and watchOS.
     */
    public fun hasCompiler(target: KotlinNativeTarget): Boolean =
        target.konanTarget.toPlatform()?.let(::hasCompiler) ?: false

    /**
     * Registers the task that compiles the library of type [type] for [platform], and returns the
     * library. It returns `null` when no tool of the build compiles for [platform] on this machine.
     *
     * The first tool that accepts the platform compiles it, in the order of the plugins of the root
     * project. A module asks once for each type and each platform. The next time, the call fails,
     * since the task is already there.
     */
    public fun createLibraryOrNull(
        type: CLibraryType,
        platform: Platform
    ): CLibrary? {
        val factory = compileTaskFactories.firstOrNull { it.platformFilter(platform) }
            ?: return null

        val (libraryPrefix, librarySuffix) = platform.operatingSystem.library.run {
            when (type) {
                Shared -> sharedPrefix to sharedSuffix
                Static -> staticPrefix to staticSuffix
            }
        }

        val libraryFileName = cProject.libraryName.map { name ->
            "${libraryPrefix}${name}.${librarySuffix}"
        }

        val libraryDirectory = layout.projectGeneratedOutputDir(
            projectName = cProject.name,
            subdirectory = "libraries/${type.name.lowercase()}/${platform.name}"
        )

        val compilation = objects.newInstance<CCompilationImpl>().apply {
            this.libraryFile = libraryDirectory.zip(libraryFileName, Directory::file)
            this.libraryType = type
            this.platform = platform
        }

        val compileTaskProvider = createCompileTaskProvider(factory, compilation, type, platform)

        val implicitLibraryFile = layout
            .file(compileTaskProvider.map { it.outputs.files.singleFile })

        return CLibraryImpl(compileTaskProvider, implicitLibraryFile, compilation)
    }

    /**
     * Registers the task that compiles the library of type [type] for [platform], and returns the
     * library.
     *
     * ```kotlin
     * val library = komple.projects.sqlite.createLibrary(CLibraryType.Shared, Platform.linuxX64)
     * ```
     *
     * The first tool that accepts the platform compiles it, in the order of the plugins of the root
     * project. A module asks once for each type and each platform. The next time, the call fails,
     * since the task is already there.
     *
     * The call also fails when no tool of the build compiles for [platform] on this machine.
     * [hasCompiler] tells it beforehand, and [createLibraryOrNull] returns `null` instead.
     */
    public fun createLibrary(
        type: CLibraryType,
        platform: Platform
    ): CLibrary = createLibraryOrNull(type, platform) ?: throw CompilerNotFoundException(
        "No task could be created for compiling for platform $platform, registering a " +
                "tool able to compile for $platform can solve the problem"
    )

    /**
     * Registers the task that compiles the library of type [type] for [target], binds the library
     * to this target, and returns it. It returns `null` when no tool of the build compiles for
     * [target] on this machine, or when Komple does not have its platform, like the one of
     * `linuxArm32Hfp`.
     *
     * [createLibrary] tells more about the bindings, and about a second call.
     *
     * @param configureInterop sets the options of the bindings
     */
    public fun createLibraryOrNull(
        type: CLibraryType,
        target: KotlinNativeTarget,
        configureInterop: (CInteropSettings.() -> Unit)? = null
    ): CLibrary? {
        val platform = target.konanTarget.toPlatform() ?: return null
        val library = createLibraryOrNull(type, platform) ?: return null

        target.compilations.getByName(KotlinCompilation.MAIN_COMPILATION_NAME) {
            compileTaskProvider.configure {
                dependsOn(library.compileTaskProvider)
            }

            cinterops.register(cProject.name.camelCased()) {
                val generateDef = tasks.registerProjectTask<GenerateCInteropDefTaskInternal>(
                    name = projectDerivedName(
                        projectName = cProject.name,
                        postfix = "generateCInteropDef${platform.altName.pascalCased()}"
                    )
                ) {
                    this.cProject = kProject
                    this.platform = platform
                    this.libraryType = type
                    this.libraryFile = library.libraryFile
                }

                val settings = project.objects
                    .newInstance<DefaultCInteropSettings>(this, generateDef)

                configureInterop?.invoke(settings)

                val cInteropDir = layout.projectGeneratedOutputDir(cProject.name, "cinterops")
                val fileName = "${cProject.name.dashCased()}-${platform.altName}"
                val defFileProvider = cInteropDir.map { it.file("$fileName.def") }

                generateDef.configure {
                    this.excludedFunctions = settings.excludedFunctions
                    this.noStringConversion = settings.noStringConversion
                    this.definitionFile = defFileProvider
                    this.macroHeaderFile = cInteropDir.map { it.file("$fileName.h") }
                }

                project.tasks.named(interopProcessingTaskName).configure {
                    dependsOn(generateDef)

                    // The interop reads the files that the `.def` file names, but Kotlin only tracks
                    // the `.def` file (Kotlin 2.5.0)
                    inputs.file(generateDef.flatMap { it.libraryFile })
                        .withPropertyName("kompleLibraryFile")
                        .withPathSensitivity(PathSensitivity.NONE)
                        .optional()

                    // Most projects do not have this one
                    inputs.files(generateDef.flatMap { it.macroHeaderFile })
                        .withPropertyName("kompleMacroHeaderFile")
                        .withPathSensitivity(PathSensitivity.NONE)
                }

                definitionFile = defFileProvider
                includeDirs(cProject.includeDirectories)
            }
        }

        return library
    }

    /**
     * Registers the task that compiles the library of type [type] for [target], binds the library
     * to this target, and returns it.
     *
     * ```kotlin
     * kotlin {
     *     komple.projects.sqlite.createLibrary(CLibraryType.Static, linuxX64()) {
     *         excludedFunctions.add("sqlite3_win32_set_directory8")
     *     }
     * }
     * ```
     *
     * The main compilation of the target gets the bindings, in the package of the project. They
     * hold a static library. A program looks for a shared one when it starts.
     *
     * A target takes a single library of a project, shared or static. A second call for it fails.
     *
     * The call fails when no tool of the build compiles for [target] on this machine. [hasCompiler]
     * tells it beforehand, and [createLibraryOrNull] returns `null` instead.
     *
     * @param configureInterop sets the options of the bindings
     */
    public fun createLibrary(
        type: CLibraryType,
        target: KotlinNativeTarget,
        configureInterop: (CInteropSettings.() -> Unit)? = null
    ): CLibrary = createLibraryOrNull(type, target, configureInterop)
        ?: throw CompilerNotFoundException(
            "No task could be created for compiling for target ${target.konanTarget}, " +
                    "registering a tool able to compile for ${target.konanTarget} can solve " +
                    "the problem"
        )
}