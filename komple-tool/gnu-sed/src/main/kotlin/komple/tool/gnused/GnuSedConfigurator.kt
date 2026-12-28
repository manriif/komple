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
package komple.tool.gnused

import komple.exec.ShellEnvironmentBuilderScope
import komple.exec.path
import komple.platform.Host
import komple.task.integrity.DigestAlgorithm
import komple.tool.configurator.DefaultKompleToolConfigurator
import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.createExtension
import komple.tool.extension.kompleProperty
import komple.tool.task.DownloadTaskRegistrationScope
import komple.tool.task.ExtractTaskRegistrationScope
import komple.tool.task.IntegrityTaskRegistrationScope
import komple.tool.task.checksum
import komple.tool.task.untarGzip
import komple.tool.task.url
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.assign
import javax.inject.Inject

/**
 * Configurator for GNU sed.
 *
 * GNU publishes sources only. The binaries come from the xPack project.
 */
internal abstract class GnuSedConfigurator @Inject constructor(name: String) :
    DefaultKompleToolConfigurator<GnuSedExtension>(name) {

    override fun supportHost(host: Host): Boolean = when (host.operatingSystem) {
        MacOS, Linux -> true
        Windows -> false
    }

    override fun ExtensionConfigurationScope<GnuSedExtension>.configureExtension(): GnuSedExtension {
        return createExtension {
            extension.run {
                version.convention(kompleProperty("gnu.sed.version"))

                add(GnuSedExtension::checksums) {
                    extension.run {
                        linuxAarch64 = kompleProperty("gnu.sed.checksum.linux.aarch64")
                        linuxX64 = kompleProperty("gnu.sed.checksum.linux.x64")
                        macosAarch64 = kompleProperty("gnu.sed.checksum.macos.aarch64")
                        macosX64 = kompleProperty("gnu.sed.checksum.macos.x64")
                    }
                }
            }
        }
    }

    override fun DownloadTaskRegistrationScope<GnuSedExtension>.registerDownloadTask(): TaskProvider<*> {
        val system = if (host.operatingSystem == MacOS) "darwin" else "linux"

        val architecture = when (host.architecture) {
            Arm64 -> "arm64"
            X64 -> "x64"
        }

        return url(extension.version.map { version ->
            val file = "xpack-sed-$version-$system-$architecture.tar.gz"
            "https://github.com/xpack-dev-tools/sed-xpack/releases/download/v$version/$file"
        })
    }

    override fun IntegrityTaskRegistrationScope<GnuSedExtension>.registerIntegrityTask(): TaskProvider<*> {
        val isMacos = host.operatingSystem == MacOS

        return extension.checksums.run {
            checksum(
                checksum = when (host.architecture) {
                    Arm64 -> if (isMacos) macosAarch64 else linuxAarch64
                    X64 -> if (isMacos) macosX64 else linuxX64
                },
                algorithm = DigestAlgorithm.SHA_256
            )
        }
    }

    override fun ExtractTaskRegistrationScope<GnuSedExtension>.registerExtractTask(): TaskProvider<*> {
        return untarGzip(true)
    }

    override fun ShellEnvironmentBuilderScope<GnuSedExtension>.configureEnvironment() {
        path(installDirectory.map { it.dir("bin") })
    }
}
