# Environments

How to run commands with the tools that Komple installs. [Custom tools](custom-tools.md) tells what
a tool adds to an environment.

An environment is a `PATH`, environment variables and commands that prepare the shell, like the
script of Emscripten. Each tool brings its part.

- [Dependencies between tools](#dependencies-between-tools)
- [An environment with several tools](#an-environment-with-several-tools)
- [Running commands in a task](#running-commands-in-a-task)
- [Writing a command](#writing-a-command)
- [The shell](#the-shell)

## Dependencies between tools

A tool that needs another one depends on it. The root project declares it.

```kotlin
komple {
    tools {
        wabt dependsOn cmake
    }
}
```

The installation of WABT waits for the one of CMake, and finds `cmake` on its `PATH`. So does
everything that WABT runs afterwards. A cycle between tools fails the build.

## An environment with several tools

A named environment brings several tools together.

```kotlin
// build.gradle.kts of the root project
import komple.exec.addEnvironments

komple {
    execEnvironments {
        register("wasm") {
            addEnvironments(tools.emscripten, tools.gnuSed, tools.wabt)
        }
    }
}
```

Every module finds it in `komple.execEnvironments`. When two tools have an executable of the same
name, the last one wins.

## Running commands in a task

A task that extends `KompleExecTask` runs its commands in the environment that it gets. Gradle
installs the tools of this environment first, and runs the task again when one of them changes its
version.

```kotlin
// build.gradle.kts of a module
import komple.exec.KompleExecTask
import komple.exec.execute

@CacheableTask
abstract class CompileWasmTask : KompleExecTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: RegularFileProperty

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun compile() {
        // Fails the task when the command fails
        newCommandExecutor().execute("emcc", source.get(), "-O2", "-o", output.get())
    }
}

tasks.register<CompileWasmTask>("compileWasm") {
    execEnvironment = komple.execEnvironments.wasm
    source = layout.projectDirectory.file("src/demo.c")
    output = layout.buildDirectory.file("wasm/demo.wasm")
}
```

`executeWithOutput` returns what the command prints. Both take the folder to run in as
`workingDirectory`.

## Writing a command

A `Command` chains several steps. Each function matches an operator of the shell.

```kotlin
Command("./configure", "--disable-nls") {
    then("make", "-j4")            // &&
    otherwise("echo", "failed")    // ||
}

Command("cat", "names.txt") {
    pipe("sort")                   // |
}
```

**A pipe hides a failure.** The shell only keeps the result of the last command of a pipe, so
`make | tee log.txt` succeeds when `make` fails.

**A text is shell code.** The shell reads it as it is, so an argument can hold several options or a
redirection, like `"2>/dev/null"`. A text with a space makes several arguments.

**A file is one argument.** Give a path as a `File`, or as the `RegularFile` or `Directory` of
Gradle, and Komple adds the quotes that the shell needs. Its text alone breaks on a path with a
space.

```kotlin
val archive = file("my files/tool.zip")

Command("unzip", archive)       // unzip 'my files/tool.zip'
Command("unzip", archive.path)  // unzip my files/tool.zip
```

## The shell

The commands run in `bash` on macOS and Linux, and in `cmd` on Windows. The root project can choose
another interpreter for the whole build. In its `komple` block, `host` gives the system and the
architecture of the machine, so the choice can depend on them.

```kotlin
import komple.exec.Zsh
import komple.platform.OperatingSystem

komple {
    // The other systems keep their default
    if (host.operatingSystem == OperatingSystem.MacOS) {
        commandInterpreter = Zsh
    }
}
```

`Bash`, `Cmd`, `Pwsh` and `Zsh` are there. A build adds its own with the `CommandInterpreter`
interface, in `buildSrc` or in an included build. The worker that compiles a library does not see
what a script declares.

A tool can need a given shell. Emscripten works with `bash` and `zsh` on macOS and Linux, and with
`cmd` on Windows.
