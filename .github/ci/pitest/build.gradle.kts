/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

plugins {
    java
    id("com.github.ben-manes.versions") version "0.67.0"
    id("se.patrikerdes.use-latest-versions") version "0.2.19"
}

group = "io.valkyrja"
version = "26.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

sourceSets {
    main {
        java {
            srcDirs("../../../src/main/java", "../../../src/gleipnir/java")
        }
    }
    // The tests that decide whether a mutant is noticed are those of the JUnit build.
    test {
        java {
            srcDirs("../junit/src/test/java")
        }
    }
}

// PIT runs as a program of its own, so the framework and the tests never see its classes.
val pitest: Configuration by configurations.creating

dependencies {
    pitest("org.pitest:pitest-command-line:1.31.1")
    pitest("org.pitest:pitest-junit5-plugin:1.2.3")

    implementation("com.fasterxml.jackson.core:jackson-databind:2.23.1")
    compileOnly("org.jspecify:jspecify:1.0.1")
    implementation("io.grpc:grpc-api:1.86.0")

    // Compile the optional worker adapters of each application.entry package.
    compileOnly("org.eclipse.jetty:jetty-server:12.1.16")
    compileOnly("org.eclipse.jetty.ee10:jetty-ee10-servlet:12.1.16")
    compileOnly("io.netty:netty-codec-http:4.2.22.Final")
    compileOnly("org.apache.tomcat.embed:tomcat-embed-core:11.0.30")
    compileOnly("io.grpc:grpc-servlet-jakarta:1.86.0")
    compileOnly("io.grpc:grpc-netty-shaded:1.86.0")

    // Mirrors the JUnit build's test classpath, because PIT runs the same tests.
    testImplementation("io.valkyrja:ci-forseti")
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testImplementation("org.mockito:mockito-core:5.25.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.25.0")
    testImplementation("io.grpc:grpc-netty-shaded:1.86.0")
    testImplementation("io.grpc:grpc-servlet-jakarta:1.86.0")
    testImplementation("org.eclipse.jetty:jetty-server:12.1.16")
    testImplementation("org.eclipse.jetty.ee10:jetty-ee10-servlet:12.1.16")
    testImplementation("io.netty:netty-codec-http:4.2.22.Final")
    testImplementation("org.apache.tomcat.embed:tomcat-embed-core:11.0.30")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}

tasks.named<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask>("dependencyUpdates") {
    rejectVersionIf { isNonStable(candidate.version) }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

// The JUnit build runs the tests. This build only lends them to PIT.
tasks.test {
    enabled = false
}

// `run-component.sh` names the component.
val component = providers.gradleProperty("component").getOrElse("")
val reports = layout.buildDirectory.get().asFile.resolve(component)

tasks.register<JavaExec>("pitest") {
    description = "Mutation test the component that -Pcomponent names"
    dependsOn(tasks.classes, tasks.testClasses)

    classpath = pitest
    mainClass.set("org.pitest.mutationtest.commandline.MutationCoverageReport")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    // A test can write to the working directory.
    workingDir = reports

    // The classes that start a server, that stop the JVM, or that are no production logic. The
    // JUnit build leaves them out of the coverage and gives the reason for each one.
    args(
            "--classPath", sourceSets.test.get().runtimeClasspath.files.joinToString(","),
            "--mutableCodePaths", sourceSets.main.get().output.classesDirs.asPath,
            "--sourceDirs", sourceSets.main.get().java.srcDirs.joinToString(",") { it.canonicalPath },
            "--targetClasses", "io.valkyrja.$component.*",
            "--excludedClasses", listOf(
                "*.benchmark.*",
                "io.valkyrja.http.application.entry.App",
                "io.valkyrja.grpc.application.entry.jetty.*",
                "io.valkyrja.http.application.entry.jetty.*",
                "io.valkyrja.grpc.application.entry.netty.*",
                "io.valkyrja.http.application.entry.netty.*",
                "io.valkyrja.grpc.application.entry.tomcat.*",
                "io.valkyrja.http.application.entry.tomcat.*",
                "io.valkyrja.cli.server.support.Exiter",
            ).joinToString(","),
            "--targetTests", "io.valkyrja.tests.unit.$component.*,io.valkyrja.tests.functional.$component.*,io.valkyrja.$component.*",
            "--reportDir", reports.path,
            "--outputFormats", "XML,HTML",
            "--timestampedReports=false",
            "--threads", providers.gradleProperty("threads").getOrElse("4"),
            "--timeoutConst", "10000",
    )

    // PIT exits with 0 when it cannot read an option.
    doLast {
        check(reports.resolve("mutations.xml").isFile) { "PIT wrote no report for $component." }
    }
}
