# Contributing

How to build, test and release Komple. The [README](README.md) tells what it is for.

Bug reports and pull requests are welcome, for a fix as well as for a new tool of [general
purpose](#adding-a-tool). For anything beyond a small fix, open an issue first to discuss the
approach.

## Building

The build needs a JDK, 17 or later, to run Gradle. Gradle downloads the JDK of the toolchain when
the machine lacks it.

| Goal                                              | Command                          |
|---------------------------------------------------|----------------------------------|
| Build every module, check the API and run the tests | `./gradlew build`              |
| Unit tests of one module                          | `./gradlew :komple:test`         |
| Test builds                                       | `./gradlew :komple-tests:test`   |
| Installation of the largest tools                 | `./gradlew installationTest`     |
| API reference, in `docs/api/<version>`            | `./gradlew :dokkaGenerate`       |
| Publish to the local Maven repository             | `./gradlew publishToMavenLocal`  |

The compiler options, the publication and Dokka are set up by
[Konventions](https://github.com/manriif/konventions). `konventions.version` names its version.
`build-logic` holds what only Komple needs.

The modules are compiled for the Kotlin of Gradle 9.0, since the scripts of its users read them. The
build prints two warnings about it, "Unsupported Kotlin compiler version" and "Unsupported Kotlin
plugin version". They are expected.

## Testing

`komple-tests` runs real builds, with
[TestKit](https://docs.gradle.org/current/userguide/test_kit.html). They resolve Komple from
`build/test-repository`, where the modules are published first. So they use the plugins, the catalog
and the metadata that a user gets.

| Suite                 | What it checks                                                                                                                              | Where                 |
|-----------------------|---------------------------------------------------------------------------------------------------------------------------------------------|-----------------------|
| `UsageTest`           | A build that uses every name of the API, with the oldest supported Gradle and Kotlin, with the current ones, and with Isolated Projects.      | Everywhere            |
| `CustomToolTest`      | A tool from an included build: its download, its checksum, its extraction, its environment and its state.                                   | Everywhere            |
| `AppleXcodeTest`      | The libraries of C and C++ projects, which a C program calls.                                                                               | macOS                 |
| `CInteropTest`        | The bindings for Kotlin/Native.                                                                                                             | macOS                 |
| `ZigTest`             | The libraries for Linux and Windows.                                                                                                        | Everywhere            |
| `JextractTest`        | The Java bindings.                                                                                                                          | Everywhere            |
| `ToolInstallationTest` | The other tools, which `installationTest` installs and runs. It downloads about 2 GB.                                                       | Everywhere            |

`UsageTest` protects the builds of the users. When one of its scripts has to change, so do theirs.
Tell it in the [migration guide](docs/migration.md).

The test builds keep their downloads in `.gradle/test-kit` and `.gradle/test-builds`, which `clean`
leaves alone.

## Public API

The modules use the explicit API mode, and warnings are errors.

The public API is recorded in the `api` folder of each module. The build fails when the API no
longer matches the record. After an intended change, update the record with `./gradlew
updateKotlinAbi` and commit it.

A change can add lines to a record. A line that changes or goes away breaks the builds of the users,
so it waits for the next major version. Only the types marked `@Incubating` can change before.

## Adding a tool

A built-in tool is of general purpose: projects of many kinds can use it, like a compiler or a build
tool. A tool that serves a single project or product belongs in a plugin of its own, since every
build can bring [custom tools](docs/custom-tools.md).

1. Create its module in `komple-tool`, and add it to `settings.gradle.kts` and to the `dokka`
   dependencies of the root project. Its folder gives its artifact, its plugin and its alias in the
   catalog.
2. Write its configurator, as for a custom tool.
3. Put its default version and its checksums in
   `komple-gradle-plugin/src/main/resources/komple.properties`.
4. Install it in `ToolInstallationTest`.
5. Describe it in the `README.md` of the module, and add it to the table of the README.

## Lock file of the workflows

The workflows name the versions of the GitHub actions, and `.github/workflows/actions.lock` pins the
commit of each one. GitHub only runs these commits, and a workflow fails on an action that the file
misses. After a change to a `uses:` line, update the file with `gh actions-lock` and commit it.

The command is an extension of the [GitHub CLI](https://cli.github.com). Install it once with `gh
extension install github/gh-actions-lock`.

## Releasing

The version is `komple` in `gradle/libs.versions.toml`.

A release is a tag made of that version, like `1.0.0`. A candidate adds a suffix, like `1.0.0-rc1`.
Pushing the tag runs two workflows:

- `Publish to Maven Central and Gradle Plugin Portal` signs the modules and releases them, then
  publishes the plugins to the Portal.
- `Deploy Dokka to GitHub Pages` adds the API reference of that version to the `gh-pages` branch.
  The documentation link opens the last release, or the last candidate before the first release.

Both stop at once when the tag is not the version of the catalog.

The publication reads six secrets from an environment named `publishing`: `MAVEN_CENTRAL_USERNAME`,
`MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY`, `SIGNING_KEY_PASSWORD`, `GRADLE_PUBLISH_KEY` and
`GRADLE_PUBLISH_SECRET`.

GitHub Pages deploys from the `gh-pages` branch, folder `/`. The first run of `Deploy Dokka to
GitHub Pages` creates this branch. Turn GitHub Pages on after it, in the settings of the repository.

Before a release, run `./gradlew build installationTest` and `./gradlew publishToMavenLocal`, and
check that a project works with the modules of the local repository.
