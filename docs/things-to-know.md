# Things to know

What can surprise a build that uses Komple, grouped by topic. The [README](../README.md) tells how
to set it up, and [Custom tools](custom-tools.md) how to write a tool.

## Tools

- **Each project has its own copy of the tools.** Komple installs them in the `.komple` folder of
  the root project, so a second clone downloads them again. The [clean tasks](../README.md#tools)
  free the space.
- **A new version needs its checksum.** Komple only knows the checksums of its default versions. Set
  `checksum`, or the one of your system in `checksums`, next to `version`. The build fails
  otherwise, with the checksum of the file that it got. Zig is the exception. Komple checks its
  signature, which works for every version.
- **WABT does not install under a path with a space.** Its own build scripts fail on it. The other
  tools accept such a path.
- **The scripts of jextract fail under a path with a space** when a task runs `jextract` itself. The
  generated bindings are not concerned, since Komple does not go through these scripts.
- **`emscriptenVersion = "latest"` is not the last version that exists.** It is the last one that
  emsdk knows, so it only changes with `version`. Name a version.
- **An unsupported tool only fails when a task needs its files.** The scripts compile on every host.
  The installation then fails with "Host is not supported". A command in an environment with this
  tool runs without it.

## Projects

- **The header of a C++ project is read as C** by cinterop and by jextract. A class or a reference
  in this header fails the bindings. Declare C functions there, inside `extern "C"`.
- **A static C++ library can fail to link into a Kotlin/Native program for Linux or Windows.** Zig
  compiles C++ against the `libc++` of LLVM, while Kotlin/Native links these programs with the
  `libstdc++` of GCC. A library that uses the C++ standard library misses its symbols. Android and
  Apple targets have no such difference.
- **An option is shell code, and a definition is not.** The shell reads `compilerOptions` and
  `linkerOptions`, so quote what holds a space or a `$`. Cinterop reads them without a shell, and
  only knows double quotes. A value of `definitions` reaches the compiler as it is.
- **A platform goes to the first tool that supports it**, in the order of the `plugins` block. A
  custom compiler for a platform of Zig comes before Zig there.
- **Shared libraries are for macOS, Linux and Windows.** Asking for one on Android, iOS, tvOS or
  watchOS fails the task.

## Modules

- **The root project cannot use its own projects.** `createLibrary` and the bindings are only there
  in a module, so a build with a single project moves its code into one.
- **A module must not change an environment.** The modules share the environments of the root
  project. A value that a module sets, like `komple.execEnvironments.wasm.variables`, changes for
  the others too, and Gradle reports nothing. Set it in the root project. A native project has no
  such limit, since each module gets its own copy.
- **The name of a project or of a tool changes in the scripts.** A name of several words becomes
  camel case, like `androidNdk` for `Android NDK`. A name of one word becomes lower case, so
  `register<CProject>("myLib")` gives `komple.projects.mylib`.

## Cache

- **A new command in a custom tool does not install it again.** Komple compares the inputs and the
  files of a task, not its code, since a change of the build scripts would download everything
  again. Run the clean task of the tool, like `ninjaClean`, or change its version.
- **A new version of Komple does not compile the libraries again**, for the same reason, unless it
  changes these inputs, like the version of Zig. Run `clean` to compile them again.
- **The libraries go into the build cache of Gradle, and some tools do not.** The Android NDK,
  Emscripten and WABT stay in `.komple` only. So does what a custom tool installs with a command.

## Windows

- **GNU sed and WABT are not available.** xPack has no GNU sed for Windows, and the installation of
  WABT compiles it with `make`.
- **An archive loses its symbolic links.** Windows keeps the creation of a link for administrators,
  so a link becomes a small file or an empty one. No built-in tool is concerned.
