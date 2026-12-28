# Komple Tool Jextract

Installs [jextract](https://jdk.java.net/jextract/) and generates the Java classes that call a C or
C++ project through the foreign function API of Java 22.

It runs on macOS, Linux and Windows X64.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.jextract)
}
```

| Option                                                                              | What it is                                                              |
|-------------------------------------------------------------------------------------|-------------------------------------------------------------------------|
| `version`                                                                           | The build of jextract, like `6-47`.                                     |
| `jdkVersion`                                                                        | The version of Java that the build is for.                              |
| `checksums.linuxAarch64`, `linuxX64`, `macosAarch64`, `macosX64` and `windowsX64`    | The SHA-256 of the archive for each system.                             |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties).

## Generating bindings

Each project of a module has a `jextract` block, which holds generators. A generator reads
`headerFile` and writes the Java sources to a folder of its own, in the package `packageName`.

```kotlin
// build.gradle.kts of a module
val bindings = komple.projects.sqlite.jextract.bindingGenerators.register("java") {
    options {
        // Without a name, jextract takes the one of the header, like `sqlite3_h`
        headerClassName = "Sqlite3"
        includeFunctions.addAll("sqlite3_open_v2", "sqlite3_close_v2")
        includeConstants.addAll("SQLITE_OK", "SQLITE_OPEN_READWRITE")
    }
}

sourceSets.main {
    // Generates the sources before their compilation
    java.srcDir(bindings.flatMap { it.generateDirectory })
}
```

The `include` options name what goes into the bindings: `includeFunctions`, `includeConstants`,
`includeStructs`, `includeUnions`, `includeTypedefs` and `includeVars`. Without any, jextract takes
everything that the header declares, system headers included.
