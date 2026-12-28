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
package komple.exec

import komple.platform.HasHost
import komple.tool.extension.HasExtension
import komple.tool.extension.KompleToolExtension
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory

/**
 * The receiver of `configureEnvironment`, where a tool says what the commands that use it get.
 *
 * ```kotlin
 * override fun ShellEnvironmentBuilderScope<DemoExtension>.configureEnvironment() {
 *     path(installDirectory.map { it.dir("bin") })
 *     variable("DEMO_CACHE", cacheDirectory)
 * }
 * ```
 */
public interface ShellEnvironmentBuilderScope<Extension : KompleToolExtension> :
    ShellEnvironmentBuilder,
    HasExtension<Extension>,
    HasHost {

    /**
     * Creates providers, for a value that does not come from the options of the tool.
     */
    public val providers: ProviderFactory

    /**
     * The folder for what the tool writes while it runs, `.komple/caches/<tool>`. Komple does not
     * create it. The clean task of the tool deletes it.
     */
    public val cacheDirectory: Provider<Directory>

    /**
     * The folder of the installed tool.
     *
     * Its content must stay the same after the installation, or Komple installs the tool again.
     * What the tool writes while it runs belongs in [cacheDirectory].
     */
    public val installDirectory: Provider<Directory>
}