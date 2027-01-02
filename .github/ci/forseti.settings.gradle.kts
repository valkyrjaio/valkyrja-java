/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

// Every CI build that compiles the tests applies this file. It fetches the Forseti test vector
// harness at one commit, and that build then compiles `io.valkyrja:ci-forseti` from the source.
val revision = "2fd6e7df000e5f037f5c948d8154e7199449e6e2"
val repository = "https://github.com/valkyrjaio/ci-forseti-java.git"
// A path here starts at the directory of this file, so every build uses the same checkout.
val checkout = file(".forseti/$revision")
val download = file(".forseti/$revision.download")

fun git(vararg arguments: String) {
    val execution = providers.exec {
        commandLine("git", "-C", download.path, *arguments)
        environment("GIT_TERMINAL_PROMPT", "0")
        // A Git hook sets these three to its own repository.
        environment("GIT_DIR", download.resolve(".git").path)
        environment("GIT_WORK_TREE", download.path)
        environment("GIT_INDEX_FILE", download.resolve(".git/index").path)
        isIgnoreExitValue = true
    }

    if (execution.result.get().exitValue != 0) {
        throw GradleException(
                "Could not fetch commit $revision of $repository, which the tests need. " +
                        "`git ${arguments.first()}` failed: " +
                        execution.standardError.asText.get().trim())
    }
}

if (!checkout.exists()) {
    download.deleteRecursively()
    download.mkdirs()
    git("init", "--quiet")
    git("fetch", "--quiet", "--depth", "1", repository, revision)
    git("checkout", "--quiet", "--detach", "FETCH_HEAD")
    // The last step gives the checkout its name, so a fetch that stopped runs again.
    check(download.renameTo(checkout)) { "Could not rename $download to $checkout." }
}

includeBuild(checkout)
