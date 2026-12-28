// Gradle 9.9 deprecates these factories. Their replacement does not exist in Gradle 9.0.
@file:Suppress("UnstableApiUsage", "DEPRECATION")

package komple.gradle.problem

import org.gradle.api.problems.ProblemGroup
import org.gradle.api.problems.ProblemId

internal val KompleProblemGroup = ProblemGroup.create("komple", "Komple")

internal val KompleHostUnsupportedProblemId =
    ProblemId.create("komple-host", "Host is not supported", KompleProblemGroup)