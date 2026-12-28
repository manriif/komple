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
package komple.project.cpp

import komple.exec.execute
import komple.project.c.CCompileWorkAction
import org.gradle.api.Incubating
import org.gradle.api.provider.ListProperty
import java.io.File

/**
 * Runs a compiler of C and C++. A tool extends it, together with [CppCompileTask], and chooses the
 * compilers and their flags. The C sources go through the C compiler, and the C++ sources through
 * the C++ compiler.
 *
 * ```kotlin
 * abstract class GccCompileAction : CppCompileWorkAction<GccCompileAction.Parameters>() {
 *
 *     override fun execute() {
 *         when (parameters.libraryType.get()) {
 *             CLibraryType.Shared -> compileShared(
 *                 compilerFlags = arrayOf("gcc", "-fPIC"),
 *                 cppCompilerFlags = arrayOf("g++", "-fPIC"),
 *                 linkerFlags = arrayOf("-shared")
 *             )
 *
 *             CLibraryType.Static -> compileStatic(
 *                 compilerFlags = arrayOf("gcc"),
 *                 cppCompilerFlags = arrayOf("g++"),
 *                 archiverFlags = arrayOf("ar")
 *             )
 *         }
 *     }
 *
 *     interface Parameters : CppCompileWorkAction.Parameters
 * }
 * ```
 */
@Incubating
public abstract class CppCompileWorkAction<Params : CppCompileWorkAction.Parameters> :
    CCompileWorkAction<Params>() {

    /**
     * Compiles the C sources with [compilerFlags] and the C++ sources with [cppCompilerFlags], and
     * returns the object files.
     */
    private fun compileAllObjects(
        compilerFlags: Array<out Any>,
        cppCompilerFlags: Array<out Any>
    ): List<File> {
        val objectDirectory = createObjectDirectory()

        val objectFiles = compileObjects(
            compilerFlags = compilerFlags,
            sourceFiles = parameters.sourceFiles.get(),
            objectDirectory = objectDirectory
        )

        // These options stay out of the C sources, since clang refuses a C++ standard for them
        val cppOptions = parameters.cppCompilerOptions.get().toTypedArray()

        val cppObjectFiles = compileObjects(
            compilerFlags = arrayOf(*cppCompilerFlags, *cppOptions),
            sourceFiles = parameters.cppSourceFiles.get(),
            objectDirectory = objectDirectory
        )

        return objectFiles + cppObjectFiles
    }

    /**
     * Compiles each source, then puts the objects into a static library. The folder of the library
     * is emptied first.
     *
     * @param compilerFlags the C compiler and its flags, like `gcc -fPIC`
     * @param cppCompilerFlags the C++ compiler and its flags, like `g++ -fPIC`
     * @param archiverFlags the archiver and its flags, like `ar`. What follows is `rcs`, then the
     * library and the objects.
     */
    protected fun compileStatic(
        compilerFlags: Array<out Any>,
        cppCompilerFlags: Array<out Any>,
        archiverFlags: Array<out Any>
    ) {
        archive(archiverFlags, compileAllObjects(compilerFlags, cppCompilerFlags))
    }

    /**
     * Compiles each source, then links the objects into a shared library with the C++ compiler,
     * which adds the C++ standard library. Without C++ sources, the C compiler does everything in a
     * single command.
     *
     * @param compilerFlags the C compiler and its flags. They include `-fPIC` when the compiler
     * does not give position independent code by itself.
     * @param cppCompilerFlags the C++ compiler and its flags, with `-fPIC` in the same case
     * @param linkerFlags what asks for a shared library, like `-shared`
     */
    protected fun compileShared(
        compilerFlags: Array<out Any>,
        cppCompilerFlags: Array<out Any>,
        linkerFlags: Array<out Any>
    ) {
        if (parameters.cppSourceFiles.get().isEmpty()) {
            return compileShared(arrayOf(*compilerFlags, *linkerFlags))
        }

        val objectFiles = compileAllObjects(compilerFlags, cppCompilerFlags)

        // The C++ compiler adds the C++ standard library
        commandExecutor.execute(
            *cppCompilerFlags,
            *linkerFlags,
            "-o",
            parameters.libraryFile.get(),
            *objectFiles.toTypedArray(),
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
    public interface Parameters : CCompileWorkAction.Parameters {

        /**
         * The C++ sources to compile. There is none for a project of C alone.
         */
        public val cppSourceFiles: ListProperty<File>

        /**
         * The options for the [cppSourceFiles] only, like the one of the C++ standard.
         */
        public val cppCompilerOptions: ListProperty<String>
    }
}
