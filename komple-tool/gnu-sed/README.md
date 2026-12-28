# Komple Tool GNU sed

Installs [GNU sed](https://www.gnu.org/software/sed/) and puts `sed` on the `PATH`. It runs on
macOS, and on Linux with glibc 2.26 or later.

GNU publishes sources only. The binaries come from the
[xPack](https://github.com/xpack-dev-tools/sed-xpack) project.

## Options

```kotlin
// build.gradle.kts of the root project
plugins {
    alias(kompleLibs.plugins.komple)
    alias(kompleLibs.plugins.tool.gnuSed)
}
```

| Option                                                              | What it is                                        |
|---------------------------------------------------------------------|---------------------------------------------------|
| `version`                                                           | The version of the xPack release, like `4.9.0-3`. |
| `checksums.linuxAarch64`, `linuxX64`, `macosAarch64` and `macosX64` | The SHA-256 of the archive for each system.       |

The defaults are in
[`komple.properties`](../../komple-gradle-plugin/src/main/resources/komple.properties).
