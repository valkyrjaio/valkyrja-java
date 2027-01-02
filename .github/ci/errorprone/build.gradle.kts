/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    id("net.ltgt.errorprone") version "5.2.0"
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
    // The JUnit build's tests are the repo's other Java source tree; analyze them too.
    test {
        java {
            srcDirs("../junit/src/test/java")
        }
    }
}

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.23.1")
    compileOnly("org.jspecify:jspecify:1.0.1")
    compileOnly("io.grpc:grpc-api:1.86.0")
    errorprone("com.google.errorprone:error_prone_core:2.54.0")
    errorprone("com.uber.nullaway:nullaway:0.14.4")

    // Compile the optional worker adapters of each application.entry package.
    compileOnly("org.eclipse.jetty:jetty-server:12.1.16")
    compileOnly("org.eclipse.jetty.ee10:jetty-ee10-servlet:12.1.16")
    compileOnly("io.netty:netty-codec-http:4.2.22.Final")
    compileOnly("org.apache.tomcat.embed:tomcat-embed-core:11.0.30")
    compileOnly("io.grpc:grpc-servlet-jakarta:1.86.0")
    compileOnly("io.grpc:grpc-netty-shaded:1.86.0")

    // Mirrors the JUnit build's test classpath — needed only so the tests compile here.
    testImplementation("io.valkyrja:ci-forseti")
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testImplementation("org.mockito:mockito-core:5.25.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.25.0")
    testImplementation("org.jspecify:jspecify:1.0.1")
    testImplementation("io.grpc:grpc-api:1.86.0")
    testImplementation("io.grpc:grpc-netty-shaded:1.86.0")
    testImplementation("io.grpc:grpc-servlet-jakarta:1.86.0")
    testImplementation("org.eclipse.jetty:jetty-server:12.1.16")
    testImplementation("org.eclipse.jetty.ee10:jetty-ee10-servlet:12.1.16")
    testImplementation("io.netty:netty-codec-http:4.2.22.Final")
    testImplementation("org.apache.tomcat.embed:tomcat-embed-core:11.0.30")
}

// Compiling the tests is the point — running them is the JUnit build's job, so `build` compiles
// the test sources (Error Prone runs as part of that) without executing the suite twice.
tasks.test {
    enabled = false
}

tasks.named("check") {
    dependsOn(tasks.compileTestJava)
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

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.errorprone {
        check("NullAway", CheckSeverity.ERROR)
        option("NullAway:AnnotatedPackages", "io.valkyrja")
    }
}

// NullAway enforces a nullness contract on the framework's own API. The tests deliberately break
// that contract — `new Stream().write(null)`, `StreamFactory.isModeWriteable(null)`,
// `new Metadata().with("k", null)` — because that is the only way to reach the defensive guards
// those methods exist to provide, and the canonical guide requires synthetic inputs to cover
// guards normal input cannot reach. Enforcing NullAway here would mean deleting the tests that
// hold branch coverage at 100%, so it is scoped to `src`; every other Error Prone check still
// applies to the test tree.
tasks.compileTestJava {
    options.errorprone {
        check("NullAway", CheckSeverity.OFF)
    }
}
