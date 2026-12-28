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
package komple.tool.task

import komple.exec.HasExecEnvironment
import komple.platform.HasHost
import komple.task.TaskStateTracker
import org.gradle.api.file.Directory

/**
 * What the task of a step receives. Its environment holds the tools that this one depends on, not
 * the tool itself.
 */
public interface ToolTaskContext : HasExecEnvironment, HasHost

/**
 * What the task of a step that writes files receives.
 */
public interface OutputToolTaskContext : ToolTaskContext {

    /**
     * Tells whether the step has something to do. It is off until
     * [enableTracking][komple.task.enableTracking] turns it on.
     */
    public val tracker: TaskStateTracker

    /**
     * The folder to write to, where the next step finds its files.
     */
    public val outputDirectory: Directory
}