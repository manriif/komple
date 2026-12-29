# Komple

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-dokka-green)](https://manriif.github.io/komple/docs/)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.manriif.komple/komple-gradle-plugin?label=Maven%20Central&logo=apache-maven)](https://central.sonatype.com/artifact/io.github.manriif.komple/komple-gradle-plugin)
[![Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.manriif.komple?label=Plugin%20Portal&logo=gradle)](https://plugins.gradle.org/plugin/io.github.manriif.komple)

A Gradle plugin that downloads, verifies and installs native development tools, like compilers and
SDKs, and compiles C and C++ projects with them.

```kotlin
// build.gradle.kts of the root project
import komple.project.c.CProject

plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.zig)
}

komple {
    projects {
        register<CProject>("sqlite") {
            headerFile = file("sqlite/sqlite3.h")
            sourceFiles.from(file("sqlite/sqlite3.c"))
        }
    }
}
```

```kotlin
// build.gradle.kts of a module
import komple.platform.Platform
import komple.project.c.CLibraryType

plugins {
    alias(kompleLibs.plugins.komple)
}

// Installs Zig the first time that a task needs the library
val library = komple.projects.sqlite.createLibrary(CLibraryType.Shared, Platform.linuxX64)
```

## Table of contents

- [Why Komple](#why-komple)
- [What it offers](#what-it-offers)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Usage](#usage)
- [Project state](#project-state)
- [Modules](#modules)
- [Documentation](#documentation)
- [Contributing](#contributing)
- [License](#license)

## Why Komple

Komple started as part of [Ksqlite](https://github.com/manriif/ksqlite), a Kotlin Multiplatform
library that binds SQLite. The build of Ksqlite needed more and more toolchains, like the Android
NDK, Xcode and Emscripten, which had nothing to do with SQLite. That part became Komple.

## What it offers

- **Tools that the build declares.** Nobody installs a package or prepares a CI image. Komple
  downloads a tool, checks it, and installs it in the folder of the project, only when a task needs
  it. [Built-in tools](#built-in-tools) lists those that come with Komple.
- **C and C++ projects.** The root project declares the sources once. A module asks for a shared or
  a static library for a platform, and the tool that supports the platform compiles it. The built-in
  tools cover Android, Linux, Windows and the platforms of Apple.
- **Kotlin/Native bindings.** A library for a Kotlin/Native target comes with its cinterop.
- **Java bindings.** jextract generates them from the header of the project.
- **Environments.** A task runs commands with the tools that it names on its `PATH`.
- **Custom tools.** A build brings its own tools through the API that the built-in ones use.

Komple supports the configuration cache and Isolated Projects of Gradle.

## Requirements

- Gradle 9.0 or later.
- JDK 17 or later.
- Build scripts in Kotlin. Groovy is not tested.
- `bash` and `tar` on macOS and Linux, which nearly every machine has.
  [Another shell](docs/environments.md#the-shell) can take the place of `bash`.

Some tools need more, like Xcode. The table of the [built-in tools](#built-in-tools) tells what.

The Kotlin plugin is only needed to bind a project to Kotlin/Native, from version 2.2.21 on.

## Getting started

Komple publishes a version catalog that names its plugins. Import it in the settings.

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }

    versionCatalogs {
        create("kompleLibs") {
            from("io.github.manriif.komple:komple-catalog:1.0.1")
        }
    }
}
```

Apply `komple` to the root project, with one plugin per tool, and `komple` alone to each module that
uses the tools.

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.cmake)
    alias(kompleLibs.plugins.tool.zig)
}
```

```kotlin
// build.gradle.kts of a module
plugins {
    alias(kompleLibs.plugins.komple)
}
```

Without the catalog, the plugins are `io.github.manriif.komple` and
`io.github.manriif.komple-tool-<name>`, like `io.github.manriif.komple-tool-cmake`.

Komple installs the tools in the `.komple` folder of the root project. Git ignores this folder, with
the `.gitignore` that Komple writes in it.

## Usage

**Read [Things to know](docs/things-to-know.md) first.** It lists the pitfalls of the tools, of the
projects and of the cache.

### Tools

Each tool has a block in the `komple` extension of the root project. Every option has a default, so
a tool works without any.

```kotlin
komple {
    androidNdk {
        compilationParams {
            minSdk = "24"
        }
    }

    tools {
        // Installs CMake first, and puts it on the PATH of the installation of WABT
        wabt dependsOn cmake
    }
}
```

A module finds the same tools in `komple.tools`.

```kotlin
tasks.register<Copy>("copyNdkNotice") {
    // Installs the NDK before the copy
    from(komple.tools.androidNdk.installDirectory.map { it.file("NOTICE") })
    into(layout.buildDirectory)
}
```

Each of the [built-in tools](#built-in-tools) has a page with its options.

Three kinds of tasks delete tools from `.komple`. A tool that a build needs is installed again.

```shell
./gradlew emscriptenClean    # One tool, with its cache. Each tool has such a task
./gradlew kompleCleanUnused  # What no tool uses, like the files of a tool that left the build
./gradlew kompleClean        # Everything
```

The `clean` task of Gradle leaves the tools alone.

### C and C++ projects

The root project declares a project, and a module asks for its libraries.

```kotlin
// build.gradle.kts of the root project
import komple.project.cpp.CppProject
import komple.project.cpp.CppStandard

komple {
    projects {
        register<CppProject>("engine") {
            packageName = "engine"
            headerFile = file("engine/include/engine.h")
            cppSourceFiles.from(fileTree("engine/src") { include("**/*.cpp") })
            includeDirectories.from(file("engine/include"))
            cppStandard = CppStandard.Cpp20
        }
    }
}
```

```kotlin
// build.gradle.kts of a module
import komple.project.c.CLibraryType

kotlin {
    // Compiles the library and binds it to the target
    komple.projects.engine.createLibrary(CLibraryType.Static, linuxX64())
}
```

[Native projects](docs/native-projects.md) has every option, the shared libraries and the bindings.

### Environments

An environment brings several tools together. A task runs its commands in it.

```kotlin
// build.gradle.kts of the root project
import komple.exec.addEnvironments

komple {
    execEnvironments {
        register("wasm") {
            // The commands of this environment find `emcc`, `sed` and `wat2wasm`
            addEnvironments(tools.emscripten, tools.gnuSed, tools.wabt)
        }
    }
}
```

[Environments](docs/environments.md) tells how to write such a task.

### Custom tools

A tool is a class that says how to download, check, extract and install it. Komple brings the tasks
for the usual cases.

```kotlin
override fun DownloadTaskRegistrationScope<Extension>.registerDownloadTask(): TaskProvider<*> =
    url(extension.version.map { "https://example.com/tool-$it.zip" })

override fun ExtractTaskRegistrationScope<Extension>.registerExtractTask(): TaskProvider<*> =
    unzip()
```

[Custom tools](docs/custom-tools.md) builds one from start to end.

## Project state

Komple is used in production by [Ksqlite](https://github.com/manriif/ksqlite), which compiles SQLite
for every target of Kotlin with it.

The API is stable. Only a new major version can break a build, and the [migration
guide](docs/migration.md) tells what to change. A minor version can add to the API and bring newer
default versions of the tools. C++ support is incubating, so it can still change in a minor version.

The tests run on macOS, Linux and Windows, with the oldest supported Gradle and with the current
one.

## Modules

| Module                                         | Plugin                                      | Description                                                         |
|------------------------------------------------|---------------------------------------------|---------------------------------------------------------------------|
| [`komple`](komple)                             | -                                           | The API that a tool builds on.                                      |
| [`komple-gradle-plugin`](komple-gradle-plugin) | `io.github.manriif.komple`                  | The plugin that installs the tools and compiles the projects.       |
| [`komple-catalog`](komple-catalog)             | -                                           | The version catalog.                                                |
| [`komple-tool`](komple-tool)                   | `io.github.manriif.komple-tool-<name>`      | One module per built-in tool.                                       |
| [`komple-tests`](komple-tests)                 | -                                           | The builds that test the published modules. It is not published.    |

### Built-in tools

The tools that Komple brings, the systems that they run on, and what they need there.

| Tool                                   | What it gives                                        | Hosts                         | Needs                                  |
|----------------------------------------|------------------------------------------------------|-------------------------------|----------------------------------------|
| [Android NDK](komple-tool/android-ndk) | Compiles C and C++ for Android                       | macOS, Linux X64, Windows X64 | 4 GB of disk space                     |
| [Apple Xcode](komple-tool/apple-xcode) | Compiles C and C++ for macOS, iOS, tvOS and watchOS  | macOS                         | Xcode                                  |
| [CMake](komple-tool/cmake)             | `cmake`                                              | macOS, Linux, Windows         | -                                      |
| [Emscripten](komple-tool/emscripten)   | `emcc` and the rest of the Emscripten SDK            | macOS, Linux, Windows         | Python 3, 2 GB of disk space           |
| [GNU sed](komple-tool/gnu-sed)         | `sed`                                                | macOS, Linux                  | -                                      |
| [jextract](komple-tool/jextract)       | Generates Java bindings for the foreign function API | macOS, Linux, Windows X64     | -                                      |
| [WABT](komple-tool/wabt)               | `wat2wasm`, `wasm2wat` and the rest of the toolkit   | macOS, Linux                  | `make`, a C++ compiler, the CMake tool |
| [Zig](komple-tool/zig)                 | Compiles C and C++ for Linux and Windows             | macOS, Linux, Windows         | -                                      |

## Documentation

- [API reference](https://manriif.github.io/komple/docs/)
- [Native projects](docs/native-projects.md): C and C++ projects, their libraries and their
  bindings.
- [Environments](docs/environments.md): running commands with the tools.
- [Custom tools](docs/custom-tools.md): writing a tool, from its download to its compiler.
- [Things to know](docs/things-to-know.md): the pitfalls.
- [Migration](docs/migration.md): moving a build from one version to the next.

## Contributing

[CONTRIBUTING.md](CONTRIBUTING.md) tells how to build, test and release Komple.

## License

Komple is released under the [MIT License](LICENSE).
