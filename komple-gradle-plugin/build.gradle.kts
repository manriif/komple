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
    `kotlin-dsl`
    alias(konventionsLibs.plugins.common)
    alias(konventionsLibs.plugins.jvm)
    alias(libs.plugins.conventions.tested)
    alias(libs.plugins.gradle.pluginPublish)
}

local {
    name = "Komple"
    description = "Downloads, verifies, installs and exposes native development tools (compilers, " +
            "SDKs, CLI utilities) directly from your build, through a composable shell " +
            "environment and a native (C and C++) project abstraction."
    tags = setOf("komple", "native", "toolchain", "c", "cpp", "build-tools")
}

dependencies {
    api(projects.komple)
    compileOnly(libs.kotlin.gradlePlugin)
}

kotlin {
    compilerOptions.optIn.add("komple.KompleInternalApi")
}

gradlePlugin {
    plugins.register("komple") {
        id = "io.github.manriif.komple"
        implementationClass = "komple.gradle.KomplePlugin"
    }
}
