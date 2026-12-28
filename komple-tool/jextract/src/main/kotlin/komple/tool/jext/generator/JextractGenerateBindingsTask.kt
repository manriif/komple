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
package komple.tool.jext.generator

import komple.exec.Command
import komple.exec.KompleExecTask
import komple.project.c.CProject
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File

private const val JEXTRACT_MAIN_CLASS =
    "org.openjdk.jextract/org.openjdk.jextract.JextractTool"

/**
 * Generates the Java classes of a [JextractBindingGenerator]. Its output is the folder of the
 * classes.
 */
@CacheableTask
public abstract class JextractGenerateBindingsTask internal constructor() : KompleExecTask() {

    /**
     * Java of the jextract installation. The scripts that come with jextract start it too, but they
     * fail when their path holds a space (jextract 22).
     */
    @get:Internal
    internal abstract val javaExecutable: RegularFileProperty

    @get:Nested
    internal abstract val cProject: Property<CProject>

    @get:Nested
    internal abstract val cliOptions: Property<JextractCommandLineOptions>

    /**
     * The folder where the task writes the arguments of jextract.
     */
    @get:Internal
    public abstract val buildDirectory: DirectoryProperty

    @get:OutputDirectory
    internal abstract val outputDirectory: DirectoryProperty

    @TaskAction
    internal fun generate() {
        val project = cProject.get()
        val options = cliOptions.get()
        val buildDirectory = buildDirectory.get().asFile
        val outputDirectory = outputDirectory.get().asFile

        outputDirectory.deleteRecursively()

        val arguments = buildList {
            addOption("--output", listOf(outputDirectory.absolutePath))
            addOption("--target-package", listOf(project.packageName.get()))
            addOption("--header-class-name", listOfNotNull(options.headerClassName.orNull))
            addOption("--include-dir", project.includeDirectories.map(File::getAbsolutePath))
            addOption("--include-function", options.includeFunctions.get())
            addOption("--include-constant", options.includeConstants.get())
            addOption("--include-struct", options.includeStructs.get())
            addOption("--include-union", options.includeUnions.get())
            addOption("--include-typedef", options.includeTypedefs.get())
            addOption("--include-var", options.includeVars.get())
            addOption("--define-macro", project.definitions.get().map { "${it.key}=${it.value}" })
            add(project.headerFile.get().asFile.absolutePath)
        }

        buildDirectory.mkdirs()
        buildDirectory.resolve("args.txt").writeText(arguments.joinToString("\n") { it.quoted() })

        newCommandExecutor().execute(
            command = Command(javaExecutable.get(), "-m", JEXTRACT_MAIN_CLASS, "\"@args.txt\""),
            workingDirectory = buildDirectory,
        )
    }

    /**
     * Adds each of [values] preceded by the [name] of the option.
     */
    private fun MutableList<String>.addOption(name: String, values: List<String>) {
        values.forEach { value ->
            add(name)
            add(value)
        }
    }

    /**
     * Returns `this` argument as jextract reads it from a file, whatever its characters.
     */
    private fun String.quoted(): String =
        "\"${replace("\\", "\\\\").replace("\"", "\\\"")}\""
}
