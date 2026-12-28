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
package komple.project.c

import komple.exec.Argument
import komple.exec.CommandExecutor
import komple.exec.execute
import komple.platform.Platform
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.process.ExecOperations
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import java.io.File
import javax.inject.Inject

/**
 * Runs a compiler of C. A tool extends it, together with [CCompileTask], and chooses the compiler
 * and its flags.
 *
 * ```kotlin
 * abstract class TccCompileAction : CCompileWorkAction<TccCompileAction.Parameters>() {
 *
 *     override fun execute() {
 *         when (parameters.libraryType.get()) {
 *             CLibraryType.Shared -> compileShared(arrayOf("tcc", "-shared"))
 *
 *             CLibraryType.Static -> compileStatic(
 *                 compilerFlags = arrayOf("tcc"),
 *                 archiverFlags = arrayOf("ar")
 *             )
 *         }
 *     }
 *
 *     interface Parameters : CCompileWorkAction.Parameters
 * }
 * ```
 *
 * [compileShared] and [compileStatic] add the sources, the include folders and the options of the
 * project.
 */
public abstract class CCompileWorkAction<Params : CCompileWorkAction.Parameters> :
    WorkAction<Params> {

    @get:Inject
    internal abstract val execOperations: ExecOperations

    /**
     * Runs commands in the environment of the tool.
     */
    protected val commandExecutor: CommandExecutor by lazy {
        parameters.commandExecutorFactory.get().create(execOperations)
    }

    /**
     * Returns the options that select the include directories of the project.
     */
    private fun includeFlags(): Array<Any> = parameters.includeDirectories.get()
        .flatMap { listOf("-I", it) }
        .toTypedArray()

    /**
     * Returns the options and the definitions of the project.
     */
    private fun projectFlags(): Array<Any> {
        val definitions = parameters.definitions.get().map(Argument::Literal)
        return (parameters.compilerOptions.get() + definitions).toTypedArray()
    }

    /**
     * Returns the linker options of the project.
     */
    internal fun linkerFlags(): Array<String> = parameters.linkerOptions.get().toTypedArray()

    /**
     * Deletes the previous library and returns an empty directory for the object files.
     */
    internal fun createObjectDirectory(): File {
        val libraryDirectory = parameters.libraryFile.get().parentFile

        libraryDirectory.deleteRecursively()

        return libraryDirectory.resolve("build").apply(File::mkdirs)
    }

    /**
     * Compiles each of [sourceFiles] into [objectDirectory] and returns the object files.
     */
    internal fun compileObjects(
        compilerFlags: Array<out Any>,
        sourceFiles: List<File>,
        objectDirectory: File
    ): List<File> = sourceFiles.mapIndexed { index, sourceFile ->
        // An archive holds one object per name, and two folders can have a file of the same name
        val objectFile = objectDirectory.resolve("$index-${sourceFile.name}.o")

        commandExecutor.execute(
            *compilerFlags,
            *includeFlags(),
            "-c",
            sourceFile,
            "-o",
            objectFile,
            *projectFlags()
        )

        objectFile
    }

    /**
     * Archives [objectFiles] into the static library with [archiverFlags].
     */
    internal fun archive(
        archiverFlags: Array<out Any>,
        objectFiles: List<File>
    ) {
        commandExecutor.execute(
            *archiverFlags,
            "rcs",
            parameters.libraryFile.get(),
            *objectFiles.toTypedArray()
        )
    }

    /**
     * Compiles each source, then puts the objects into a static library. The folder of the library
     * is emptied first.
     *
     * @param compilerFlags the compiler and its flags, like `gcc -fPIC`
     * @param archiverFlags the archiver and its flags, like `ar`. What follows is `rcs`, then the
     * library and the objects.
     */
    protected fun compileStatic(
        compilerFlags: Array<out Any>,
        archiverFlags: Array<out Any>,
    ) {
        val objectFiles = compileObjects(
            compilerFlags = compilerFlags,
            sourceFiles = parameters.sourceFiles.get(),
            objectDirectory = createObjectDirectory()
        )

        archive(archiverFlags, objectFiles)
    }

    /**
     * Compiles the sources and links them into a shared library, in a single command.
     *
     * @param compilerFlags the compiler and its flags, with the one that asks for a shared library,
     * like `gcc -shared -fPIC`
     */
    protected fun compileShared(compilerFlags: Array<out Any>) {
        val libraryFile = parameters.libraryFile.get()

        libraryFile.delete()

        commandExecutor.execute(
            *compilerFlags,
            *includeFlags(),
            "-o",
            libraryFile,
            *parameters.sourceFiles.get().toTypedArray(),
            *projectFlags(),
            *linkerFlags()
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Parameters
    ///////////////////////////////////////////////////////////////////////////

    /**
     * What the work action knows of the library and of the project. A tool extends it to add its
     * own options.
     */
    public interface Parameters : WorkParameters {

        /**
         * Creates the executor that [commandExecutor] gives.
         */
        public val commandExecutorFactory: Property<CommandExecutor.Factory>

        /**
         * The platform to compile for.
         */
        public val platform: Property<Platform>

        /**
         * The file of the library.
         */
        public val libraryFile: Property<File>

        /**
         * Whether the library is a shared one or a static one.
         */
        public val libraryType: Property<CLibraryType>

        /**
         * The C sources to compile.
         */
        public val sourceFiles: ListProperty<File>

        /**
         * The folders where the compiler looks for headers.
         */
        public val includeDirectories: ListProperty<File>

        /**
         * The compiler options of the project for the platform, with the one of its optimization.
         * The macros are apart, in [definitions].
         */
        public val compilerOptions: ListProperty<String>

        /**
         * The macros of the project for the platform, as options of the form `-Dname=value`.
         */
        public val definitions: ListProperty<String>

        /**
         * The linker options of the project for the platform. Only a shared library is linked, so a
         * static one does not use them.
         */
        public val linkerOptions: ListProperty<String>
    }
}
