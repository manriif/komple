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
import komple.platform.Host
import komple.project.ProjectConfigurationScope
import komple.tool.extension.ExtensionConfigurationScope
import komple.tool.extension.KompleToolExtension
import komple.tool.task.DownloadTaskRegistrationScope
import komple.tool.task.ExtractTaskRegistrationScope
import komple.tool.task.InstallTaskRegistrationScope
import komple.tool.task.IntegrityTaskRegistrationScope
import komple.tool.task.TaskRegistrationScope
import org.gradle.api.Named
import org.gradle.api.tasks.TaskProvider

/**
 * Says how to install a tool, and what the tool brings to the commands and to the projects. A
 * [KompleToolPlugin][komple.tool.KompleToolPlugin] registers it.
 *
 * The installation has four steps, and each one works on the files of the step before:
 * [registerDownloadTask], [registerIntegrityTask], [registerExtractTask] and [registerInstallTask].
 *
 * Extend [DefaultKompleToolConfigurator] rather than this interface. It skips each step that the
 * tool does not write.
 *
 * On a machine that [supportHost] refuses, Komple only calls [configureExtension] and
 * [configureProject], so that the scripts still compile there. The installation fails with a
 * message that says why. A step returns [unsupported][TaskRegistrationScope.unsupported] to do the
 * same for a case that [supportHost] does not see.
 */
public interface KompleToolConfigurator<Ext : KompleToolExtension> : Named {

    /**
     * Returns whether the tool runs on [host].
     */
    public fun supportHost(host: Host): Boolean

    ///////////////////////////////////////////////////////////////////////////
    // Configuration
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates the options of the tool, with their default values, and returns them.
     *
     * ```kotlin
     * override fun ExtensionConfigurationScope<NinjaExtension>.configureExtension(): NinjaExtension =
     *     createExtension {
     *         extension.version.convention("1.12.1")
     *     }
     * ```
     *
     * Komple calls it on every machine, even on one that [supportHost] refuses.
     */
    public fun ExtensionConfigurationScope<Ext>.configureExtension(): Ext

    /**
     * Registers the task that downloads the tool, and returns it. [url][komple.tool.task.url] is
     * enough for a single file.
     *
     * A tool that downloads nothing returns [skip][DownloadTaskRegistrationScope.skip].
     */
    public fun DownloadTaskRegistrationScope<Ext>.registerDownloadTask(): TaskProvider<*>

    /**
     * Registers the task that checks the downloaded files, and returns it.
     * [checksum][komple.tool.task.checksum] is enough for a single file with a checksum.
     *
     * A tool that trusts its files, or whose download already checks them, returns
     * [skip][IntegrityTaskRegistrationScope.skip].
     */
    public fun IntegrityTaskRegistrationScope<Ext>.registerIntegrityTask(): TaskProvider<*>

    /**
     * Registers the task that extracts the downloaded files, and returns it.
     * [unzip][komple.tool.task.unzip], [untarGzip][komple.tool.task.untarGzip],
     * [untarXz][komple.tool.task.untarXz] and [dmg][komple.tool.task.dmg] know the usual formats.
     *
     * A tool that downloads no archive returns [skip][ExtractTaskRegistrationScope.skip].
     */
    public fun ExtractTaskRegistrationScope<Ext>.registerExtractTask(): TaskProvider<*>

    /**
     * Registers the task that installs the tool from the extracted files, and returns it.
     * [command][komple.tool.task.command] runs a command, like the one that builds the tool.
     *
     * A tool that works as soon as it is extracted returns
     * [skip][InstallTaskRegistrationScope.skip].
     */
    public fun InstallTaskRegistrationScope<Ext>.registerInstallTask(): TaskProvider<*>

    ///////////////////////////////////////////////////////////////////////////
    // Shell
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Says what the commands that use the tool get: folders for their `PATH`, environment
     * variables, and commands that run first.
     */
    public fun ShellEnvironmentBuilderScope<Ext>.configureEnvironment()

    ///////////////////////////////////////////////////////////////////////////
    // Projects
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Adds what the tool brings to a native project, like a compiler. Komple calls it for each
     * project of each module.
     *
     * It calls it on every machine, so that the scripts of the modules compile on all of them.
     * Create the options of the tool first, then check [supportHost] before you offer a compiler.
     */
    public fun ProjectConfigurationScope<Ext>.configureProject()
}