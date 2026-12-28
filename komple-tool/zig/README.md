# Komple Tool Zig

Installs [Zig](https://ziglang.org/) and compiles C and C++ projects for Linux and Windows with it,
through `zig cc` and `zig c++`.

It runs on macOS, Linux and Windows. It compiles shared and static libraries for Linux and Windows,
on Arm64 and X64, whatever the system of the machine.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.zig)
}

komple {
    zig {
        compilationParams {
            linuxGlibcVersionMin = "2.28"
        }
    }
}
```

| Option                                   | What it is                                                              |
|------------------------------------------|-------------------------------------------------------------------------|
| `version`                                | The version of Zig.                                                     |
| `publicKey`                              | The key that checks the signature of the archive.                       |
| `compilationParams.linuxGlibcVersionMin` | The oldest version of glibc that the libraries run with.                |
| `compilationParams.windowsVersionMin`    | The oldest version of Windows that the libraries run on, like `win10`.  |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties). A module can
set its own parameters for a project.

```kotlin
// build.gradle.kts of a module
komple.projects.sqlite.zig.linuxGlibcVersionMin = "2.31"
```

## Download

The archive comes from one of the [community
mirrors](https://ziglang.org/download/community-mirrors.txt), taken at random. Komple checks its
signature and goes on with the next mirror when it is wrong. `ziglang.org` comes last.

## C++

A shared library holds the C++ standard library of Zig, LLVM's `libc++`, so it needs none on the
machine that runs it. A static library leaves it to the final link.
