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
package komple.gradle.tool

import komple.exec.HasShellEnvironment
import komple.tool.KompleTool

/**
 * A tool in the root project, which decides how the tools work together.
 */
public interface RootKompleTool : KompleTool, HasShellEnvironment {

    /**
     * Turns off the tasks that install this tool, for a machine that already has it. The commands
     * then find the one of the machine.
     *
     * It suits a tool that only adds a folder to the `PATH`, like CMake or GNU sed. The Android
     * NDK, Emscripten and jextract need the files that Komple installs. A copy that Komple has
     * already installed still comes first, until the clean task of the tool deletes it.
     *
     * ```kotlin
     * komple {
     *     tools {
     *         // The sed of Linux is already the one of GNU
     *         if (host.operatingSystem == OperatingSystem.Linux) {
     *             gnuSed.disableInstallationTasks()
     *         }
     *     }
     * }
     * ```
     */
    public fun disableInstallationTasks()

    /**
     * Makes this tool need [other]. Komple installs [other] first, and the commands of this tool
     * find it, from its installation on.
     *
     * ```kotlin
     * komple {
     *     tools {
     *         wabt dependsOn cmake
     *     }
     * }
     * ```
     *
     * What [other] needs itself comes with it. A named environment is not concerned, and only holds
     * the tools that it names.
     *
     * The call fails when [other] already needs this tool. On a machine that [other] does not
     * support, the installation of this tool fails.
     */
    public infix fun dependsOn(other: RootKompleTool)
}