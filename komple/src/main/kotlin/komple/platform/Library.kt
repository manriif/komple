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
package komple.platform

/**
 * How a system names the files of its libraries. A library called `demo` is `libdemo.so` or
 * `libdemo.a` on Linux.
 *
 * @property sharedPrefix what comes before the name of a shared library
 * @property sharedSuffix the extension of a shared library, without its dot
 * @property staticPrefix what comes before the name of a static library
 * @property staticSuffix the extension of a static library, without its dot
 */
public enum class Library(
    public val sharedPrefix: String,
    public val sharedSuffix: String,
    public val staticPrefix: String,
    public val staticSuffix: String
) {

    /**
     * The systems of Apple, with `libdemo.dylib` and `libdemo.a`.
     */
    Darwin("lib", "dylib", "lib", "a"),

    /**
     * Linux and Android, with `libdemo.so` and `libdemo.a`.
     */
    Linux("lib", "so", "lib", "a"),

    /**
     * Windows, with `demo.dll` and `libdemo.a`.
     */
    MinGw("", "dll", "lib", "a");
}
