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
package komple.tool.andk

import komple.exec.ShellEnvironmentBuilderScope
import komple.exec.variable
import komple.platform.Host
import komple.project.CProjectConfigurator
import komple.project.ProjectConfigurationScope
import komple.project.createExtension
import komple.project.registerCompileTask
import komple.task.noCache
import komple.task.integrity.DigestAlgorithm
import komple.tool.andk.compile.AndroidNdkCompilationParams
import komple.tool.andk.compile.AndroidNdkCompileTask
import komple.tool.andk.compile.configureConventions
import komple.tool.configurator.DefaultKompleToolConfigurator
import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.createExtension
import komple.tool.extension.kompleProperty
import komple.tool.task.DownloadTaskRegistrationScope
import komple.tool.task.ExtractTaskRegistrationScope
import komple.tool.task.IntegrityTaskRegistrationScope
import komple.tool.task.checksum
import komple.tool.task.unzip
import komple.tool.task.url
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import javax.inject.Inject

/**
 * Configurator for the Android NDK.
 *
 * The NDK holds several gigabytes, so its files stay out of the build cache of Gradle. The trackers
 * of Komple keep them from one build to the next.
 */
internal abstract class AndroidNdkConfigurator @Inject constructor(name: String) :
    DefaultKompleToolConfigurator<AndroidNdkExtension>(name) {

    override fun supportHost(host: Host): Boolean = when (host.operatingSystem) {
        MacOS -> true
        Linux, Windows -> when (host.architecture) {
            Arm64 -> false
            X64 -> true
        }
    }

    override fun ExtensionConfigurationScope<AndroidNdkExtension>.configureExtension(): AndroidNdkExtension {
        return createExtension {
            extension.run {
                version.convention(kompleProperty("androidNdk.version"))

                add(AndroidNdkExtension::checksums) {
                    extension.run {
                        linux = kompleProperty("androidNdk.checksum.linux")
                        macos = kompleProperty("androidNdk.checksum.macos")
                        windows = kompleProperty("androidNdk.checksum.windows")
                    }
                }

                add(AndroidNdkExtension::compilationParams) {
                    extension.configureConventions(project)
                }
            }
        }
    }

    override fun DownloadTaskRegistrationScope<AndroidNdkExtension>.registerDownloadTask(): TaskProvider<*> {
        val system = when (host.operatingSystem) {
            MacOS -> "darwin"
            Linux -> "linux"
            Windows -> "windows"
        }

        return noCache(
            url(extension.version.map { version ->
                val major = version.substringBefore('.')
                "https://dl.google.com/android/repository/android-ndk-$major-$system.zip"
            })
        )
    }

    override fun IntegrityTaskRegistrationScope<AndroidNdkExtension>.registerIntegrityTask(): TaskProvider<*> {
        return extension.checksums.noCache {
            checksum(
                checksum = when (host.operatingSystem) {
                    Linux -> linux
                    MacOS -> macos
                    Windows -> windows
                },
                algorithm = DigestAlgorithm.SHA1
            )
        }
    }

    override fun ExtractTaskRegistrationScope<AndroidNdkExtension>.registerExtractTask(): TaskProvider<*> {
        return noCache(unzip(true))
    }

    override fun ShellEnvironmentBuilderScope<AndroidNdkExtension>.configureEnvironment() {
        variable("ANDROID_NDK_HOME", installDirectory)
        variable("ANDROID_NDK_ROOT", installDirectory)
    }

    override fun ProjectConfigurationScope<AndroidNdkExtension>.configureProject() {
        val cParams = createExtension<AndroidNdkCompilationParams>("android").apply {
            configureConventions(extension.compilationParams)
        }

        if (!supportHost(host)) {
            return
        }

        val hostTag = when (host.operatingSystem) {
            Linux -> "linux-x86_64"
            MacOS -> "darwin-x86_64"
            Windows -> "windows-x86_64"
        }

        val toolchainDir = installDirectory.map { directory ->
            directory.dir("toolchains/llvm/prebuilt/$hostTag")
        }

        when (val configurator = configurator) {
            is CProjectConfigurator -> configurator.registerCompileTask<AndroidNdkCompileTask>(
                configure = {
                    this.toolchainDirectory = toolchainDir
                    this.params = cParams
                },
                platformFilter = { it.operatingSystem == Android }
            )
        }
    }
}
