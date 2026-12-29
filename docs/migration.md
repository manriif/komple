# Migration

What a build changes to move from one version of Komple to the next. The [README](../README.md)
tells how to use the current one.

## From 1.0.0 to 1.0.1

The scripts do not change. The first build installs the tools and compiles the libraries again.
Afterwards, `.komple` can leave your `.gitignore`, since Komple writes one in this folder.

A build that turned `org.gradle.parallel` off to avoid the failure "Valued object is in an
unexpected state." can turn it on again.

## From 0.0.10 to 1.0.0

The scripts of a build on 0.0.10 keep working, unless they set the version or the checksum of GNU
sed, set the checksum of the Android NDK for macOS, or add a tool to an environment with `+`. Read
the first part if you use the built-in tools, and the second one if you write your own.

### Every build

- **The first build installs the tools again.** Komple recognizes the state of its folders in
  another way, so it does not know the one that 0.0.10 left. Run `kompleCleanUnused` afterwards. It
  deletes what 0.0.10 used and 1.0.0 does not, like the sources of GNU sed.
- **The tools have newer versions.** A build that sets its own `version` keeps it. To stay on an old
  one, set it with its checksum. The
  [defaults of 0.0.10](https://github.com/manriif/komple/blob/0.0.10/komple.properties) give both.

  | Tool        | 0.0.10 | 1.0.0  |
  |-------------|--------|--------|
  | Android NDK | r29    | r30    |
  | CMake       | 4.3.2  | 4.5.2  |
  | Emscripten  | 5.0.0  | 6.0.3  |
  | WABT        | 1.0.39 | 1.0.42 |
  | Zig         | 0.16.0 | 0.17.1 |

- **GNU sed is a binary of the [xPack](https://github.com/xpack-dev-tools/sed-xpack) project.** It
  needs neither `make` nor a C compiler. A build that sets its version or its checksum changes both.

  | 0.0.10            | 1.0.0                                                              |
  |-------------------|--------------------------------------------------------------------|
  | `version = "4.9"` | `version = "4.9.0-3"`                                              |
  | `checksum = "…"`  | `checksums { macosAarch64 = "…" }`, with one value for each system |

- **The Android NDK is a zip on macOS**, like on the other systems, and not a disk image. A build
  that sets `checksums.macos` gives the SHA-1 of the zip. The
  [page of the tool](../komple-tool/android-ndk) tells where it is.
- **A download that fails now fails the build.** It used to log an error and go on with an empty
  folder. So does a file that cannot be read for its checksum. Such a build shows its real problem
  now, like a wrong address.
- **The values of `definitions` reach the compiler as they are.** Remove the escapes that were there
  for the shell.

  | 0.0.10                                               | 1.0.0                                          |
  |------------------------------------------------------|------------------------------------------------|
  | `definitions.put("NAME", "\\\"demo\\\"")`            | `definitions.put("NAME", "\"demo\"")`          |

- **The options of a platform add up.** A second `definition`, `compilerOptions` or `linkerOptions`
  for the same platform replaced the first one. Remove a call that counted on it.
- **`environment + tool` is gone.** It changed the environment instead of returning a new one. Write
  `environment += tool`.
- **`linkerOptions` go into the shared libraries.** Only Kotlin/Native got them. Remove an option
  that the C compiler refuses, or give it to the platform that needs it.
- **A shared library for macOS follows `versionMinMacos`**, and its name is `@rpath/<file>` instead
  of the path where it was built. A program that is linked with it needs a run path, like
  `-Wl,-rpath,<folder>`. Loading the library from the JVM changes nothing.
- **A project without a `packageName` fails when its bindings are generated.** They used to go into
  a package named after an error message.
- **`JEXTRACT_JAVA_OPTIONS` has no effect on the bindings.** Set `JDK_JAVA_OPTIONS`, which every
  Java reads.

These workarounds can go:

- `optimization` and `libraryName`, where a project only set them because the build failed
  otherwise.
- The Kotlin plugin in the root project, where only Komple needed it.
- The deletion of `build` after a change in a C source, for a module that binds it to Kotlin/Native.
- The dependency of a `KompleExecTask` on the tools of its environment. The environment brings it.

### Custom tools

- **A few functions are gone.** Those for the inputs or the outputs alone, like `whenInputsChanged`,
  change in the same way, with `hasInputsChanged()` or `hasOutputsChanged()`.

  | 0.0.10                                  | 1.0.0                                                     |
  |-----------------------------------------|-----------------------------------------------------------|
  | `tracker.whenChanged { … }`             | `if (tracker.hasChanged()) { … }`                         |
  | `doFirstWhenChanged(tracker) { … }`     | `doFirst { if (tracker.hasChanged()) { … } }`             |
  | `cProject.allCompilerOptions(platform)` | Its `compilerOptions`, `optimization` and `definitions`   |

- **The configurators of the built-in tools are internal.** Extend `DefaultKompleToolConfigurator`
  for a tool of your own.
- **`DmgContentExtractor.extract` returns nothing.** A lambda needs no change. Remove the returned
  file from a class that implements the interface.
- **`compilerOptions` leaves the definitions out** in the parameters of a work action. A compiler
  that reads them itself, without `compileStatic` or `compileShared`, adds `definitions`, and
  `linkerOptions` for a shared library.
- **The commands of an environment run in the order of their registration.** They ran in the
  opposite order.
- **A `File` in a command is a single argument**, with the quotes that it needs. Remove those that
  you put around it, which only applies to a `File` and not to its path as a text.
- **`ShellEnvironment` has a new property, `toolVersions`.** A class that implements the interface
  adds it.
