/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask

plugins {
    java
    id("com.vanniktech.maven.publish") version "0.37.0"
    id("com.github.ben-manes.versions") version "0.67.0"
    id("se.patrikerdes.use-latest-versions") version "0.2.19"
}

fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}

group = "io.valkyrja"
// Sourced from VERSION.md so the release pipeline (which bumps VERSION.md) drives the
// version that gets published. The leading "v" is stripped for Maven compatibility.
version = file("VERSION.md").readText().trim().removePrefix("v")

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

sourceSets {
    main {
        java {
            srcDir("src/gleipnir/java")
        }
    }
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly("org.jspecify:jspecify:1.0.1")
    compileOnly("io.grpc:grpc-api:1.86.0")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.23.1")

    // Runtime-entry SDKs for the optional worker adapters of each application.entry package.
    // compileOnly (non-transitive) so core still builds and is consumable with none of them on the
    // runtime classpath — a consumer that picks a runtime adds that runtime's dependency itself.
    compileOnly("org.eclipse.jetty:jetty-server:12.1.16")
    compileOnly("org.eclipse.jetty.ee10:jetty-ee10-servlet:12.1.16")
    compileOnly("io.netty:netty-codec-http:4.2.22.Final")
    compileOnly("org.apache.tomcat.embed:tomcat-embed-core:11.0.30")
    compileOnly("io.grpc:grpc-servlet-jakarta:1.86.0")
    compileOnly("io.grpc:grpc-netty-shaded:1.86.0")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.named<DependencyUpdatesTask>("dependencyUpdates") {
    rejectVersionIf { isNonStable(candidate.version) }
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates(group.toString(), "valkyrja", version.toString())

    pom {
        name.set("Valkyrja")
        description.set("The Valkyrja Java Framework.")
        url.set("https://github.com/valkyrjaio/valkyrja-java")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
            }
        }
        developers {
            developer {
                id.set("melechmizrachi")
                name.set("Melech Mizrachi")
                email.set("melechmizrachi@gmail.com")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/valkyrjaio/valkyrja-java.git")
            developerConnection.set("scm:git:ssh://github.com/valkyrjaio/valkyrja-java.git")
            url.set("https://github.com/valkyrjaio/valkyrja-java")
        }
    }
}

// CI tasks — run from the project root without cd-ing into each CI directory

// A GradleBuild task cannot run a build that includes another one, and the test builds include the
// Forseti test vector harness.
fun Exec.runCiBuild(directory: String, vararg names: String) {
    workingDir = file(".github/ci/$directory")
    // The new process does not take the options of this one.
    val options = listOfNotNull(
            "--refresh-dependencies".takeIf { gradle.startParameter.isRefreshDependencies },
            "--offline".takeIf { gradle.startParameter.isOffline })
    commandLine(listOf(gradle.gradleHomeDir!!.resolve("bin/gradle").path) + options + names)
}

tasks.register<Exec>("spotlessCheck") {
    group = "CI"
    description = "Check code formatting via Spotless"
    runCiBuild("spotless", "spotlessCheck")
}

tasks.register<Exec>("spotlessApply") {
    group = "CI"
    description = "Apply code formatting via Spotless"
    runCiBuild("spotless", "spotlessApply")
}

tasks.register<Exec>("archunit") {
    group = "CI"
    description = "Run ArchUnit architecture tests"
    runCiBuild("archunit", "test")
}

tasks.register<Exec>("errorprone") {
    group = "CI"
    description = "Run Error Prone static analysis"
    runCiBuild("errorprone", "build")
}

tasks.register<Exec>("spotbugs") {
    group = "CI"
    description = "Run SpotBugs static analysis"
    runCiBuild("spotbugs", "check")
}

tasks.register<Exec>("junit") {
    group = "CI"
    description = "Run JUnit unit tests and verify 100% coverage"
    // jacocoTestCoverageVerification is what makes the coverage report a gate rather than a printout.
    runCiBuild("junit", "test", "jacocoTestCoverageVerification")
}

listOf("spotless", "archunit", "errorprone", "spotbugs", "junit", "pitest").forEach { ci ->
    tasks.register<Exec>("${ci}OutdatedCheck") {
        group = "CI"
        description = "Check $ci dependencies for available updates"
        runCiBuild(ci, "dependencyUpdates")
    }
}

tasks.register("outdatedCheck") {
    group = "CI"
    description = "Check all CI dependencies for available updates"
    dependsOn("spotlessOutdatedCheck", "archunitOutdatedCheck", "errorproneOutdatedCheck", "spotbugsOutdatedCheck", "junitOutdatedCheck", "pitestOutdatedCheck")
}

tasks.register("ci") {
    group = "CI"
    description = "Run all CI checks"
    dependsOn("spotlessCheck", "archunit", "errorprone", "spotbugs", "junit")
}
