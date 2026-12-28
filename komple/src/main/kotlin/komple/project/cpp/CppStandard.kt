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
package komple.project.cpp

import org.gradle.api.Incubating

/**
 * A version of C++.
 *
 * @property value what follows `-std=c++` in the option of the compiler
 */
@Incubating
public enum class CppStandard(public val value: String) {

    /**
     * C++11, with `-std=c++11`.
     */
    Cpp11("11"),

    /**
     * C++14, with `-std=c++14`.
     */
    Cpp14("14"),

    /**
     * C++17, with `-std=c++17`.
     */
    Cpp17("17"),

    /**
     * C++20, with `-std=c++20`.
     */
    Cpp20("20"),

    /**
     * C++23, with `-std=c++23`.
     */
    Cpp23("23")
}