/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

// Every CI build that compiles the tests applies this file. It fetches the Forseti test vector
// harness at one commit, and that build then compiles `io.valkyrja:ci-forseti` from the source.
val revision = "8bb78403ea847081a618dcd4d0851c676d3917d6"
val repository = "https://github.com/valkyrjaio/ci-forseti-java.git"
val checkout = file(".forseti/$revision")

fun git(vararg arguments: String) {
    val execution = providers.exec {
        commandLine("git", "-C", checkout.path, *arguments)
        environment("GIT_TERMINAL_PROMPT", "0")
        isIgnoreExitValue = true
    }

    if (execution.result.get().exitValue != 0) {
        throw GradleException(
                "Could not fetch commit $revision of $repository, which the tests need. " +
                        "`git ${arguments.first()}` failed: " +
                        execution.standardError.asText.get().trim())
    }
}

// The build script is there only after the last command, so a fetch that stopped runs again.
if (!checkout.resolve("build.gradle.kts").exists()) {
    checkout.mkdirs()
    git("init", "--quiet")
    git("fetch", "--quiet", "--depth", "1", repository, revision)
    git("checkout", "--quiet", "--detach", "FETCH_HEAD")
}

includeBuild(checkout)
