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

import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider

/**
 * What the task of an installation receives.
 */
public interface InstallTaskContext : OutputToolTaskContext {

    /**
     * The folder for what the tool writes while it runs, `.komple/caches/<tool>`. Komple does not
     * create it. The clean task of the tool deletes it.
     */
    public val cacheDirectory: Provider<Directory>

    /**
     * The folder of the extracted files, or the one of the downloaded files for a tool without an
     * extraction.
     */
    public val inputDirectory: Provider<Directory>

    /**
     * The folder to install the tool to, `.komple/installs/<tool>`.
     */
    override val outputDirectory: Directory
}