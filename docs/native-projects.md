# Native projects

How to declare a C or C++ project, compile its libraries and bind them to Kotlin and Java. The
[README](../README.md#getting-started) tells how to add Komple to a build, and
[Environments](environments.md) how to run a compiler by hand.

- [Declaring a project](#declaring-a-project)
- [Options per platform](#options-per-platform)
- [C++](#c)
- [Compiling a library](#compiling-a-library)
- [Binding a library to Kotlin/Native](#binding-a-library-to-kotlinnative)
- [Generating Java bindings](#generating-java-bindings)

## Declaring a project

The root project declares a project once, whatever the number of modules and platforms that use it.

```kotlin
// build.gradle.kts of the root project
import komple.project.c.COptimization
import komple.project.c.CProject

komple {
    projects {
        register<CProject>("sqlite") {
            packageName = "sqlite"
            headerFile = file("sqlite/sqlite3.h")
            sourceFiles.from(file("sqlite/sqlite3.c"))
            includeDirectories.from(file("sqlite"))

            definitions.put("SQLITE_OMIT_AUTOINIT", "1")
            compilerOptions.addAll("-g0", "-Wall")
            linkerOptions.add("-lpthread")
            optimization = COptimization.Level2
        }
    }
}
```

| Property             | What it is                                                                                      |
|----------------------|-------------------------------------------------------------------------------------------------|
| `headerFile`         | The header that the bindings read. It is required.                                              |
| `sourceFiles`        | The C files to compile.                                                                         |
| `includeDirectories` | The folders where the compiler looks for headers.                                               |
| `packageName`        | The package of the bindings, for Kotlin and for Java. A project without bindings needs none.    |
| `libraryName`        | The name of the library files. It is the name of the project by default.                        |
| `headerFilters`      | The headers whose declarations go into the Kotlin bindings. It is `headerFile` by default.      |
| `definitions`        | The macros to define. The compiler gets each value as it is, quotes and spaces included.        |
| `compilerOptions`    | Options of the compiler. The shell reads them, so that an element can hold several options.     |
| `linkerOptions`      | Options of the linker. A shared library is linked with them, and Kotlin/Native gets them too.   |
| `optimization`       | The optimization level. Without one, the default of the compiler applies.                       |

A source can come from a tool. The project then waits for the installation of the tool.

```kotlin
sourceFiles.from(tools.sqlite.installDirectory.map { it.file("sqlite3.c") })
```

## Options per platform

The definitions, the options and the optimization of a platform come on top of those of every
platform.

```kotlin
register<CProject>("sqlite") {
    // ...

    definition(Platform.linuxX64) {
        put("HAVE_FDATASYNC", "1")
    }

    linkerOptions(Platform.linuxX64) {
        add("-lm")
    }

    // Replaces the level of the project
    optimization(Platform.androidArm64, COptimization.Size)
}
```

Several calls for the same platform add up. For `optimization`, the last one counts.

## C++

A `CppProject` is a C project with C++ sources. The C++ compiler takes `cppSourceFiles`, and the C
compiler takes `sourceFiles`. This part of the API is [incubating](../README.md#project-state).

```kotlin
import komple.project.cpp.CppProject
import komple.project.cpp.CppStandard

komple {
    projects {
        register<CppProject>("engine") {
            packageName = "engine"
            headerFile = file("engine/include/engine.h")
            cppSourceFiles.from(fileTree("engine/src") { include("**/*.cpp") })
            includeDirectories.from(file("engine/include"))
            cppStandard = CppStandard.Cpp20 // The default of the compiler otherwise
        }
    }
}
```

`headerFile` is a C header, since cinterop and jextract only read C. Declare the functions that the
bindings need as `extern "C"`.

```cpp
#ifdef __cplusplus
extern "C" {
#endif

int engine_start(void);

#ifdef __cplusplus
}
#endif
```

A shared library holds or loads the C++ standard library that it needs. A static library leaves it
to the final link. [Things to know](things-to-know.md#projects) tells what this means for
Kotlin/Native on Linux and Windows.

## Compiling a library

A module asks for the library of a platform. The first tool that supports the platform compiles it,
when a task needs the file.

| Platform                            | Tool        | Shared       | Static |
|-------------------------------------|-------------|--------------|--------|
| Android                             | Android NDK | No           | Yes    |
| iOS, macOS, tvOS, watchOS           | Apple Xcode | macOS only   | Yes    |
| Linux and Windows, on Arm64 and X64 | Zig         | Yes          | Yes    |

```kotlin
// build.gradle.kts of a module
import komple.platform.Platform
import komple.project.c.CLibraryType

val libraries = listOf(Platform.linuxX64, Platform.macosArm64, Platform.mingwX64)
    .filter { komple.projects.sqlite.hasCompiler(it) }
    .map { komple.projects.sqlite.createLibrary(CLibraryType.Shared, it) }

tasks.named<ProcessResources>("jvmProcessResources") {
    libraries.forEach { library ->
        // Compiles the library before the copy
        from(library.libraryFile) {
            into(library.compilation.platform.map { "native/${it.name}" })
        }
    }
}
```

`createLibrary` fails when no tool supports the platform. `createLibraryOrNull` returns `null`
instead, and `hasCompiler` tells beforehand. A build that runs on several systems needs one of them,
since Xcode only compiles on a Mac.

## Binding a library to Kotlin/Native

Given a target instead of a platform, `createLibrary` also binds the library to the target. The
module needs the Kotlin Multiplatform plugin.

```kotlin
kotlin {
    komple.projects.sqlite.createLibrary(CLibraryType.Static, linuxX64()) {
        // Leaves a function out of the bindings
        excludedFunctions.add("sqlite3_win32_set_directory8")

        // Gives a pointer instead of a Kotlin String
        noStringConversion.add("sqlite3_prepare_v2")

        // Any option of the cinterop tool. Kotlin has this one from 2.3.20 on.
        extraOpts("-Xccall-mode", "direct")
    }
}
```

The bindings are in the package `packageName`. A static library is inside the klib of the module. A
shared one stays outside, and the program looks for it when it starts. Put it next to the program on
Windows, and in a folder of its run path on macOS and Linux.

`generateDefFileTaskProvider` gives the task that writes the `.def` file, for a build that adds a
dependency to it.

## Generating Java bindings

The jextract tool adds a `jextract` block to every project of a module. [Its
page](../komple-tool/jextract/README.md#generating-bindings) shows how to generate the classes that
call the library from the JVM.
