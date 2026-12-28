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
package komple.gradle.kmp

import komple.platform.Platform
import komple.project.c.CLibraryType
import komple.project.c.CProject
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File

/**
 * Implementation of [GenerateCInteropDefTask].
 */
@DisableCachingByDefault(because = "The generated file holds the path of the library")
internal abstract class GenerateCInteropDefTaskInternal : GenerateCInteropDefTask() {

    @get:Nested
    abstract val cProject: Property<CProject>

    @get:Input
    abstract val platform: Property<Platform>

    @get:Input
    abstract val libraryType: Property<CLibraryType>

    @get:Input
    abstract val excludedFunctions: ListProperty<String>

    @get:Input
    abstract val noStringConversion: ListProperty<String>

    @get:OutputFile
    abstract val definitionFile: RegularFileProperty

    /**
     * Header that takes the place of the one of the project when a definition holds a double quote,
     * since a `.def` file cannot write one. It defines the macro, then includes the other header.
     */
    @get:OutputFile
    abstract val macroHeaderFile: RegularFileProperty

    /**
     * Returns the definitions that the `.def` file can hold, then those of [macroHeaderFile].
     */
    private fun splitDefinitions(): Pair<List<String>, List<String>> = cProject.get()
        .definitions(platform.get()).get()
        .partition { '"' !in it }

    /**
     * Returns the paths that a source can include `this` header with, like `demo/types.h`.
     */
    private fun File.includePaths(): List<String> = cProject.get().includeDirectories
        .filter { startsWith(it) }
        .map { relativeTo(it).invariantSeparatorsPath }
        .ifEmpty { listOf(name) }

    /**
     * Returns the path that a source can include the header of the project with.
     */
    private fun headerPath(): String =
        cProject.get().headerFile.get().asFile.includePaths().first()

    /**
     * Returns the values of the generated file, by name of the property.
     */
    private fun definitions(): Map<String, List<String>> {
        val cProject = cProject.get()
        val platform = platform.get()
        val headerFile = cProject.headerFile.get().asFile
        val libraryFile = libraryFile.orNull?.asFile?.absoluteFile
        val (definitions, macros) = splitDefinitions()

        // A static library goes into the klib. The linker of the program looks for a shared one.
        val staticLibrary = libraryFile.takeIf { libraryType.get() == Static }
        val sharedLibrary = libraryFile.takeIf { libraryType.get() == Shared }

        val sharedLibraryOptions = listOfNotNull(
            sharedLibrary?.let { "-L${it.parentFile.invariantSeparatorsPath}".quoted() },
            sharedLibrary?.let { "-l${cProject.libraryName.get()}".quoted() }
        )

        val compilerOptions = buildList {
            if (cProject.includeDirectories.none { headerFile.startsWith(it) }) {
                add("-I${headerFile.parentFile.invariantSeparatorsPath}".quoted())
            }

            addAll(cProject.compilerOptions(platform).get())
            cProject.optimization(platform).orNull?.let(::add)
            definitions.mapTo(this) { it.replace("\\", "\\\\").quoted() }
        }

        val header = if (macros.isEmpty()) {
            headerPath().quoted()
        } else {
            macroHeaderFile.get().asFile.invariantSeparatorsPath.quoted()
        }

        return mapOf(
            "language" to listOf("C"),
            "package" to listOf(cProject.packageName.get()),
            "headers" to listOf(header),
            "staticLibraries" to listOfNotNull(staticLibrary?.name?.quoted()),
            "libraryPaths" to listOfNotNull(
                staticLibrary?.parentFile?.invariantSeparatorsPath?.quoted()
            ),
            "headerFilter" to cProject.headerFilters
                .flatMap { it.includePaths() }
                .map { it.quoted() },
            "compilerOpts" to compilerOptions,
            "linkerOpts" to sharedLibraryOptions + cProject.linkerOptions(platform).get(),
            "excludedFunctions" to excludedFunctions.get(),
            "noStringConversion" to noStringConversion.get()
        )
    }

    /**
     * Returns `this` text as a single value, since spaces separate the values of a property.
     */
    private fun String.quoted(): String = if (any(Char::isWhitespace)) "\"$this\"" else this

    @TaskAction
    fun generate() {
        val content = definitions()
            .filterValues { it.isNotEmpty() }
            .map { (name, values) -> "$name = ${values.joinToString(" ")}" }
            .joinToString("\n")

        // `-Dname=value` is `#define name value`
        val macros = splitDefinitions().second
            .map { "#define ${it.removePrefix("-D").replaceFirst('=', ' ')}" }

        val macroHeaderFile = macroHeaderFile.get().asFile

        definitionFile.get().asFile.writeText(content)
        macroHeaderFile.delete()

        if (macros.isNotEmpty()) {
            macroHeaderFile.writeText((macros + "#include <${headerPath()}>").joinToString("\n"))
        }
    }
}
