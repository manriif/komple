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
plugins {
    `version-catalog`
    alias(konventionsLibs.plugins.common)
    alias(libs.plugins.conventions.tested)
}

local {
    name = "Komple Version Catalog"
    description = "Version catalog for Komple runtime and tools."
}

/**
 * Returns the camel case form of `this` folder name, like `androidNdk` for `android-ndk`.
 */
private fun String.camelCased(): String = split('-')
    .joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
    .replaceFirstChar(Char::lowercaseChar)

catalog {
    versionCatalog {
        val komple = "komple"
        val group = project.group.toString()

        version(komple, project.version.toString())
        plugin(komple, group).versionRef(komple)

        library(komple, group, komple).versionRef(komple)
        library("kompleGradlePlugin", group, "komple-gradle-plugin").versionRef(komple)

        toolNames.forEach { tool ->
            plugin("tool-${tool.camelCased()}", "$group-tool-$tool").versionRef(komple)
        }
    }
}
