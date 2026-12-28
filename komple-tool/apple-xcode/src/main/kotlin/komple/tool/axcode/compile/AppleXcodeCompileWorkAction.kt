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
package komple.tool.axcode.compile

import komple.exec.executeWithOutput
import komple.platform.Architecture
import komple.platform.OperatingSystem
import komple.project.cpp.CppCompileWorkAction
import org.gradle.api.provider.Property
import java.io.File

/**
 * Apple Xcode [CppCompileWorkAction].
 */
internal abstract class AppleXcodeCompileWorkAction :
    CppCompileWorkAction<AppleXcodeCompileWorkAction.Parameters>() {

    /**
     * Returns the flags that select the platform, its minimum version and its SDK.
     */
    private fun targetFlags(
        operatingSystem: OperatingSystem.Darwin,
        architecture: Architecture
    ): Array<Any> {
        val params = parameters.params.get()

        val (platform, sdk, versionMin) = when (operatingSystem) {
            MacOS -> Triple("macos", "macosx", params.versionMinMacos)

            is IOS -> {
                val sdk = when (operatingSystem) {
                    Default -> "iphoneos"
                    Simulator -> "iphonesimulator"
                }

                Triple("ios", sdk, params.versionMinIos)
            }

            is TvOS -> {
                val sdk = when (operatingSystem) {
                    Default -> "appletvos"
                    Simulator -> "appletvsimulator"
                }

                Triple("tvos", sdk, params.versionMinTvos)
            }

            is WatchOS -> {
                val sdk = when (operatingSystem) {
                    Default, Device -> "watchos"
                    Simulator -> "watchsimulator"
                }

                Triple("watchos", sdk, params.versionMinWatchos)
            }
        }

        val arch = when (architecture) {
            Arm64 if operatingSystem == OperatingSystem.WatchOS.Default -> "arm64_32"
            Arm64 -> "arm64"
            Arm32 if operatingSystem is OperatingSystem.WatchOS -> "armv7k"
            X64 -> "x86_64"
            else -> error("Unsupported ${operatingSystem.name} architecture: $architecture")
        }

        val environment = if (sdk.endsWith("simulator")) "-simulator" else ""
        val sdkPath = commandExecutor.executeWithOutput("xcrun", "--sdk", sdk, "--show-sdk-path")

        return arrayOf(
            "-target",
            "$arch-apple-$platform${versionMin.get()}$environment",
            "-isysroot",
            File(sdkPath)
        )
    }

    override fun execute() {
        val (operatingSystem, architecture) = parameters.platform.get()

        check(operatingSystem is OperatingSystem.Darwin) {
            "Unexpected non Darwin operating system: $operatingSystem"
        }

        val targetFlags = targetFlags(operatingSystem, architecture)
        val compilerFlags = arrayOf("xcrun", "clang", *targetFlags)
        val cppCompilerFlags = arrayOf("xcrun", "clang++", *targetFlags)

        when (parameters.libraryType.get()) {
            Shared -> when (operatingSystem) {
                MacOS -> compileShared(
                    compilerFlags = compilerFlags,
                    cppCompilerFlags = cppCompilerFlags,
                    linkerFlags = arrayOf(
                        "-dynamiclib",
                        // Without a name, the library holds the path that it was built at
                        "-install_name",
                        "@rpath/${parameters.libraryFile.get().name}"
                    )
                )

                else -> throw UnsupportedOperationException(
                    "Shared compilation is only supported for macOS libraries"
                )
            }

            Static -> compileStatic(
                compilerFlags = compilerFlags,
                cppCompilerFlags = cppCompilerFlags,
                // Without the variable, the time of the build is in the library
                archiverFlags = arrayOf("env", "ZERO_AR_DATE=1", "ar")
            )
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Parameters
    ///////////////////////////////////////////////////////////////////////////

    interface Parameters : CppCompileWorkAction.Parameters {

        val params: Property<AppleXcodeCompilationParams>
    }
}
