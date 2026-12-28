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

import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.HasChecksumSupport
import komple.tool.extension.HasVersionSupport
import komple.tool.extension.KompleToolExtension
import komple.tool.extension.createExtension
import org.gradle.api.Project

/**
 * A [DefaultKompleToolConfigurator] for a tool whose only options are its version and its checksum.
 *
 * ```kotlin
 * abstract class NinjaConfigurator @Inject constructor(name: String) :
 *     VersionedKompleToolConfigurator(name) {
 *
 *     override fun supportHost(host: Host): Boolean = host.architecture == Architecture.X64
 *
 *     override fun Extension.configure(project: Project) {
 *         version.convention("1.12.1")
 *     }
 *
 *     override fun DownloadTaskRegistrationScope<Extension>.registerDownloadTask(): TaskProvider<*> =
 *         url(extension.version.map { "https://example.com/ninja-$it.zip" })
 *
 *     override fun IntegrityTaskRegistrationScope<Extension>.registerIntegrityTask(): TaskProvider<*> =
 *         checksum(extension.checksum, DigestAlgorithm.SHA_256)
 * }
 * ```
 */
public abstract class VersionedKompleToolConfigurator(toolName: String) :
    DefaultKompleToolConfigurator<VersionedKompleToolConfigurator.Extension>(toolName) {

    override fun getName(): String {
        return toolName
    }

    /**
     * Sets the default values of the version and of the checksum. The [project] is the root one.
     */
    protected abstract fun Extension.configure(project: Project)

    final override fun ExtensionConfigurationScope<Extension>.configureExtension(): Extension {
        return createExtension {
            extension.configure(project)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Extension
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The options of such a tool: its version and its checksum.
     */
    public interface Extension :
        KompleToolExtension,
        HasVersionSupport,
        HasChecksumSupport
}