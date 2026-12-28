# Custom tools

How to bring a tool that Komple does not have. [Environments](environments.md) tells how to use a
tool once it is there. The [built-in tools](../komple-tool) are examples of everything that this
guide shows.

- [A first tool](#a-first-tool)
- [The steps of an installation](#the-steps-of-an-installation)
- [The environment of a tool](#the-environment-of-a-tool)
- [Adding something to the projects](#adding-something-to-the-projects)
- [Adding a compiler](#adding-a-compiler)
- [Keeping what did not change](#keeping-what-did-not-change)

## A first tool

A tool is a plugin that registers a configurator. The configurator says how to get the tool. This
one installs [Ninja](https://ninja-build.org), in a `build-logic` build that applies `kotlin-dsl`
and depends on `kompleLibs.kompleGradlePlugin`.

```kotlin
// build-logic/src/main/kotlin/NinjaPlugin.kt
class NinjaPlugin : KompleToolPlugin() {

    override fun configure(
        project: Project,
        komple: KompleRootExtension
    ) {
        komple.registerTool<NinjaConfigurator>("Ninja")
    }
}

/**
 * The options of the tool, in the block `komple { ninja { } }`.
 */
interface NinjaExtension : KompleToolExtension, HasVersionSupport, HasChecksumSupport

abstract class NinjaConfigurator @Inject constructor(name: String) :
    DefaultKompleToolConfigurator<NinjaExtension>(name) {

    override fun supportHost(host: Host): Boolean =
        host.operatingSystem == OperatingSystem.MacOS || host.architecture == Architecture.X64

    override fun ExtensionConfigurationScope<NinjaExtension>.configureExtension(): NinjaExtension =
        createExtension {
            extension.version.convention("1.12.1")
        }

    override fun DownloadTaskRegistrationScope<NinjaExtension>.registerDownloadTask(): TaskProvider<*> {
        val system = when (host.operatingSystem) {
            OperatingSystem.Linux -> "linux"
            OperatingSystem.MacOS -> "mac"
            OperatingSystem.Windows -> "win"
        }

        return url(extension.version.map { version ->
            "https://github.com/ninja-build/ninja/releases/download/v$version/ninja-$system.zip"
        })
    }

    override fun IntegrityTaskRegistrationScope<NinjaExtension>.registerIntegrityTask(): TaskProvider<*> =
        checksum(extension.checksum, DigestAlgorithm.SHA_256)

    override fun ExtractTaskRegistrationScope<NinjaExtension>.registerExtractTask(): TaskProvider<*> =
        unzip()

    override fun ShellEnvironmentBuilderScope<NinjaExtension>.configureEnvironment() {
        path(installDirectory)
    }
}
```

The root project applies the plugin like the one of a built-in tool. The name of the tool gives the
one of its block, `ninja`, and of its tasks, like `ninjaDownload`.

```kotlin
plugins {
    alias(kompleLibs.plugins.komple)
    id("ninja")
}

komple {
    ninja {
        // The one of ninja-linux.zip
        checksum = "6f98805688d19672bd699fbbfa2c2cf0fc054ac3df1f0e6a47664d963d530255"
    }
}
```

`configureExtension` runs on every host, so that the scripts compile on all of them. On a host that
the tool does not support, the installation fails with a message that says so.

## The steps of an installation

Each step registers a task, and the next one works on the files that it leaves. A step that a tool
does not need returns `skip()`, which `DefaultKompleToolConfigurator` does for every step.

| Step                    | Files                          | Ready to use                                             |
|-------------------------|--------------------------------|----------------------------------------------------------|
| `registerDownloadTask`  | `.komple/downloads/<tool>`     | `url`                                                    |
| `registerIntegrityTask` | None. It checks the download.  | `checksum`                                               |
| `registerExtractTask`   | `.komple/extracts/<tool>`      | `unzip`, `untarGzip`, `untarXz`, `dmg`, `command`        |
| `registerInstallTask`   | `.komple/installs/<tool>`      | `command`                                                |

`unzip`, `untarGzip` and `untarXz` take `enclosedContent = true` for an archive whose files are all
in one folder. The folder goes, and its content stays.

`command` gives the command that builds the tool. An installation runs it in a copy of the extracted
files.

```kotlin
override fun InstallTaskRegistrationScope<Extension>.registerInstallTask(): TaskProvider<*> =
    command { outputDirectory ->
        Command("./configure", "--prefix=$outputDirectory/build") {
            then("make", "install")
        }
    }
```

For anything else, write a task that extends `DownloadTask`, `IntegrityTask`, `ExtractTask` or
`InstallTask`, and register it with `download`, `integrity`, `extract` or `install`. These functions
fill the folders and the environment of the task.

`installDirectory` is the folder of the last step that the tool has. Ninja has no installation step,
so it stays in `.komple/extracts/ninja`. The task `ninjaClean` deletes the folders of all the steps.

## The environment of a tool

`configureEnvironment` says what the commands that use the tool get.

```kotlin
override fun ShellEnvironmentBuilderScope<Extension>.configureEnvironment() {
    path(installDirectory.map { it.dir("bin") })
    variable("MY_TOOL_HOME", installDirectory)

    // Runs before each command. The first one registered runs first.
    command(installDirectory.map { Command("source", it.file("environment.sh")) })
}
```

What the tool writes while it runs belongs in `cacheDirectory`. The content of `installDirectory`
never changes after the installation, or Komple installs the tool again.

## Adding something to the projects

`configureProject` runs for each [native project](native-projects.md) of each module. The tool can
add an extension to the project and register tasks in the module.

```kotlin
override fun ProjectConfigurationScope<Extension>.configureProject() {
    val kProject = configurator.project

    // The task `sqliteMyToolFormat` of a project named `sqlite`, in the environment of the tool
    registerExecTask<FormatTask>("format") {
        sources.from(kProject.sourceFiles)
    }
}
```

This function runs on every host too. Check `supportHost(host)` before you add what only works on
some of them.

## Adding a compiler

A compiler is a task and a work action. `CppCompileTask` takes C and C++ projects, and is
[incubating](../README.md#project-state). For a compiler of C alone, extend `CCompileTask` and
`CCompileWorkAction`. Komple does not offer it to a C++ project.

```kotlin
@CacheableTask
abstract class GccCompileTask : CppCompileTask<GccCompileAction.Parameters, GccCompileAction>() {

    override val workActionClass: KClass<GccCompileAction>
        get() = GccCompileAction::class

    override fun GccCompileAction.Parameters.configure() {}
}

abstract class GccCompileAction : CppCompileWorkAction<GccCompileAction.Parameters>() {

    override fun execute() {
        when (parameters.libraryType.get()) {
            CLibraryType.Shared -> compileShared(
                compilerFlags = arrayOf("gcc", "-fPIC"),
                cppCompilerFlags = arrayOf("g++", "-fPIC"),
                linkerFlags = arrayOf("-shared")
            )

            CLibraryType.Static -> compileStatic(
                compilerFlags = arrayOf("gcc"),
                cppCompilerFlags = arrayOf("g++"),
                archiverFlags = arrayOf("ar")
            )
        }
    }

    interface Parameters : CppCompileWorkAction.Parameters
}
```

The configurator registers the task with the platforms that it compiles for.

```kotlin
override fun ProjectConfigurationScope<Extension>.configureProject() {
    when (val configurator = configurator) {
        is CProjectConfigurator -> configurator.registerCompileTask<GccCompileTask> { platform ->
            platform == Platform.linuxX64
        }
    }
}
```

`compileShared` and `compileStatic` add the sources, the include folders and the options of the
project. The parameters of the action carry the rest, like the options of the tool.

## Keeping what did not change

Gradle runs a task again when the code of the build changes, even for a comment. For a download of a
gigabyte, Komple compares the inputs and the files of the last run itself, and skips the work when
they are the same. Its functions turn this on for every step of a tool.

A task of a build gets the same with `track`.

```kotlin
@DisableCachingByDefault
abstract class FetchModelTask : DefaultTask() {

    // Not an input, since it reads the inputs
    @get:Internal
    abstract val tracker: Property<TaskStateTracker>

    @get:Input
    abstract val url: Property<String>

    @get:OutputFile
    abstract val model: RegularFileProperty

    @TaskAction
    fun fetch() {
        if (tracker.get().hasChanged()) {
            // Download the model
        }
    }
}

tasks.register<FetchModelTask>("fetchModel") {
    track { tracker ->
        tracker.enableTracking()

        this.tracker = tracker
        url = "https://example.com/model.bin"
        model = layout.buildDirectory.file("model.bin")
    }
}
```

An action that comes after `track`, like a `doLast`, is not part of what the tracker compares.
