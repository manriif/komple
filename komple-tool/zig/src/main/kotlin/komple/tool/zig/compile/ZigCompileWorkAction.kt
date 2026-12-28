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
package komple.tool.zig.compile

import komple.project.cpp.CppCompileWorkAction
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider

/**
 * Zig [CppCompileWorkAction].
 */
internal abstract class ZigCompileWorkAction :
    CppCompileWorkAction<ZigCompileWorkAction.Parameters>() {

    /**
     * Returns `.[version]`, or an empty string if [version] is unset or blank.
     */
    private fun versionSuffix(version: Provider<String>): String =
        version.orNull
            ?.takeIf(String::isNotBlank)
            ?.let { ".$it" }
            .orEmpty()

    override fun execute() {
        val (operatingSystem, architecture) = parameters.platform.get()
        val params = parameters.params.get()

        val osAbi = when (operatingSystem) {
            Linux -> "linux-gnu${versionSuffix(params.linuxGlibcVersionMin)}"
            Windows -> "windows${versionSuffix(params.windowsVersionMin)}-gnu"
            else -> error("Only Linux and Windows are supported but found: $operatingSystem")
        }

        val arch = when (architecture) {
            Arm64 -> "aarch64"
            X64 -> "x86_64"
            else -> error("Only Arm64 and X64 are supported but found: $architecture")
        }

        // An object for Windows holds its own path and the command of its compiler, with a temporary
        // file in the home folder
        val objectFlags = if (operatingSystem == Windows) {
            arrayOf("-Xclang", "-object-file-name=library.obj", "-gno-codeview-command-line")
        } else {
            emptyArray()
        }

        // Zig adds a sanitizer when a project sets no optimization, and only its own linker brings the
        // functions that the sanitizer calls (Zig 0.17.1)
        val flags = arrayOf("-target", "$arch-$osAbi", "-fno-sanitize=undefined", *objectFlags)
        val compilerFlags = arrayOf("zig", "cc", *flags)
        val cppCompilerFlags = arrayOf("zig", "c++", *flags)

        when (parameters.libraryType.get()) {
            Shared -> compileShared(
                compilerFlags = compilerFlags,
                cppCompilerFlags = cppCompilerFlags,
                linkerFlags = arrayOf("-shared")
            )

            Static -> compileStatic(
                compilerFlags = compilerFlags,
                cppCompilerFlags = cppCompilerFlags,
                archiverFlags = arrayOf("zig", "ar")
            )
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Parameters
    ///////////////////////////////////////////////////////////////////////////

    interface Parameters : CppCompileWorkAction.Parameters {

        val params: Property<ZigCompilationParams>
    }
}
