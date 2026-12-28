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
package komple.tool.configurator

import komple.exec.ShellEnvironmentBuilderScope
import komple.project.ProjectConfigurationScope
import komple.tool.extension.KompleToolExtension
import komple.tool.task.DownloadTaskRegistrationScope
import komple.tool.task.ExtractTaskRegistrationScope
import komple.tool.task.InstallTaskRegistrationScope
import komple.tool.task.IntegrityTaskRegistrationScope
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskProvider

/**
 * A [KompleToolConfigurator] that skips each step and brings nothing, so that a tool only writes
 * what it has.
 *
 * ```kotlin
 * abstract class NinjaConfigurator @Inject constructor(name: String) :
 *     DefaultKompleToolConfigurator<NinjaExtension>(name) {
 *
 *     override fun supportHost(host: Host): Boolean = host.architecture == Architecture.X64
 *
 *     override fun ExtensionConfigurationScope<NinjaExtension>.configureExtension(): NinjaExtension =
 *         createExtension {
 *             extension.version.convention("1.12.1")
 *         }
 *
 *     override fun DownloadTaskRegistrationScope<NinjaExtension>.registerDownloadTask(): TaskProvider<*> =
 *         url(extension.version.map { "https://example.com/ninja-$it.zip" })
 *
 *     override fun ExtractTaskRegistrationScope<NinjaExtension>.registerExtractTask(): TaskProvider<*> =
 *         unzip()
 *
 *     override fun ShellEnvironmentBuilderScope<NinjaExtension>.configureEnvironment() {
 *         path(installDirectory)
 *     }
 * }
 * ```
 *
 * @property toolName the name that the plugin of the tool registered
 */
public abstract class DefaultKompleToolConfigurator<Extension : KompleToolExtension>(
    @Internal protected val toolName: String
) : KompleToolConfigurator<Extension> {

    override fun getName(): String {
        return toolName
    }

    override fun DownloadTaskRegistrationScope<Extension>.registerDownloadTask(): TaskProvider<*> {
        return skip()
    }

    override fun IntegrityTaskRegistrationScope<Extension>.registerIntegrityTask(): TaskProvider<*> {
        return skip()
    }

    override fun ExtractTaskRegistrationScope<Extension>.registerExtractTask(): TaskProvider<*> {
        return skip()
    }

    override fun InstallTaskRegistrationScope<Extension>.registerInstallTask(): TaskProvider<*> {
        return skip()
    }

    override fun ShellEnvironmentBuilderScope<Extension>.configureEnvironment() {}

    override fun ProjectConfigurationScope<Extension>.configureProject() {}
}