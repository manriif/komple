# Komple

The API that a tool of Komple builds on. It says what a tool, an environment and a native project
are, and brings the tasks that download, check, extract and install a tool.

The plugin `io.github.manriif.komple` implements it, and brings it to the build. Only a build that
writes its own tools uses it directly, as in [Custom tools](../docs/custom-tools.md).

| Package                    | What it holds                                                            |
|----------------------------|--------------------------------------------------------------------------|
| `komple.tool`              | The plugin and the configurator of a tool, and the steps that it fills.  |
| `komple.task`              | The tasks of each step, and the tracker that skips what did not change.  |
| `komple.exec`              | The commands, the shells and the environments that run them.             |
| `komple.project`           | The C and C++ projects, and the base of a compiler.                      |
| `komple.platform`          | The hosts and the platforms.                                             |
