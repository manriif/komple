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
package komple.task


/**
 * Tells a task whether its inputs or its files changed since its last run, so that it can skip a
 * long work.
 *
 * Gradle does the same, but it also runs a task again when the code of the build changes, even for
 * a comment. A task that downloads a gigabyte then asks its tracker first.
 *
 * ```kotlin
 * @TaskAction
 * fun fetch() {
 *     if (!tracker.get().hasChanged()) {
 *         didWork = false
 *         return
 *     }
 *
 *     // Download the file
 * }
 * ```
 *
 * In a tool, `download`, `extract`, `install` and the functions that build on them give a tracker
 * that is already on. Any other task gets one with `track`, from the package `komple.gradle.task`.
 *
 * The tracker compares numbers, texts, enums, files, [Serializable][java.io.Serializable] values,
 * and the collections and the maps that hold them. It ignores an input of any other type.
 */
public interface TaskStateTracker {

    /**
     * Whether the tracker compares the inputs. When it does not, they always count as changed.
     */
    public var isInputTrackingEnabled: Boolean

    /**
     * Whether the tracker compares the files that the task wrote. When it does not, they always
     * count as changed.
     */
    public var isOutputTrackingEnabled: Boolean

    /**
     * Returns whether an input changed since the last run that succeeded. It is also `true` when
     * there was no such run, and when [isInputTrackingEnabled] is `false`.
     */
    public fun hasInputsChanged(): Boolean

    /**
     * Returns whether a file that the task wrote changed since the last run that succeeded. It is
     * also `true` when there was no such run, and when [isOutputTrackingEnabled] is `false`.
     */
    public fun hasOutputsChanged(): Boolean
}

///////////////////////////////////////////////////////////////////////////
// Extensions
///////////////////////////////////////////////////////////////////////////

/**
 * Makes the tracker compare the inputs and the files of the task.
 */
public fun TaskStateTracker.enableTracking() {
    isInputTrackingEnabled = true
    isOutputTrackingEnabled = true
}

/**
 * Makes the tracker compare nothing, so that everything counts as changed.
 */
public fun TaskStateTracker.disableTracking() {
    isInputTrackingEnabled = false
    isOutputTrackingEnabled = false
}

/**
 * Returns whether the task has something to do, since an input or a file that it wrote changed.
 */
public fun TaskStateTracker.hasChanged(): Boolean = hasInputsChanged() || hasOutputsChanged()