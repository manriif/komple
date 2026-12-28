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

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input

/**
 * What a command finds in its shell: tools on its `PATH`, environment variables, and commands that
 * prepare the shell. Each tool brings its own.
 *
 * An [ExtendableExecEnvironment] brings several of them together. It only shows its own values
 * here, not theirs.
 */
public interface ShellEnvironment {

    /**
     * The commands that run before the one of the task, in the same shell and in this order.
     */
    @get:Input
    public val commands: ListProperty<Command>

    /**
     * The folders to add to the `PATH`. They come before those of the machine, and the last one
     * comes first.
     */
    @get:Input
    public val paths: ListProperty<String>

    /**
     * The environment variables to set, by name. They replace those of the machine.
     */
    @get:Input
    public val variables: MapProperty<String, String>

    /**
     * The versions of the tools of this environment, by name of the tool.
     *
     * A tool keeps its folder when its version changes. Its version makes the tasks that use it run
     * again.
     */
    @get:Input
    public val toolVersions: MapProperty<String, String>
}