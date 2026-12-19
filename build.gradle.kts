buildscript {
    dependencies {
        constraints {
            // Kover's coverage reporter still pulls freemarker 2.3.32, which has a known
            // vulnerability; this lifts it to the fixed version from the version catalog.
            classpath(libs.freemarker)
        }
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.dokka.javadoc) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.sonarqube)
    application
    alias(libs.plugins.maven.publish) apply false
}

group = "org.khorum.oss.konstellation"

extra["dslVersion"] = file("VERSION").readText().trim()
extra["metaDslVersion"] = libs.versions.meta.dsl.get()

// Maven Local is for local development only (e.g. testing an unreleased konstellation-meta-dsl).
// Turn it on with -PuseMavenLocal=true or useMavenLocal=true in ~/.gradle/gradle.properties.
// It only serves org.khorum artifacts, so nothing else can be swapped in from ~/.m2.
val useMavenLocal = providers.gradleProperty("useMavenLocal").map { it.toBoolean() }.getOrElse(false)

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

sharedRepositories()

allprojects {
    apply {
        plugin("org.jetbrains.kotlin.jvm")
        plugin("org.jetbrains.dokka")
        plugin("application")
        plugin("org.jetbrains.kotlinx.kover")
    }

    sharedRepositories()

    dependencies {
        implementation(kotlin("stdlib"))
        implementation(rootProject.libs.kotlin.reflect)
        implementation(rootProject.libs.kotlin.logging)

        testImplementation(kotlin("test"))
        testImplementation(rootProject.libs.junit.jupiter.api)
        testRuntimeOnly(rootProject.libs.junit.platform.launcher)
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }

    kotlin {
        compilerOptions {
            freeCompilerArgs.addAll("-Xjsr305=strict")
        }
    }
}

fun Project.sharedRepositories() {
    repositories {
        if (useMavenLocal) {
            mavenLocal {
                content { includeGroupByRegex("org\\.khorum(\\..*)?") }
            }
        }
        mavenCentral()
        google()
        maven { url = uri("https://www.jetbrains.com/intellij-repository/releases") }
    }
}

tasks.register("koverMergedReport") {
    group = "verification"
    description = "Generates coverage report for the dsl module"

    dependsOn(project(":konstellation-dsl").tasks.named("koverXmlReport"))
}

sonar {
    properties {
        property("sonar.projectKey", "khorum-oss_konstellation-dsl")
        property("sonar.organization", "khorum-oss")
        property("sonar.host.url", "https://sonarcloud.io")
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            "${project(":konstellation-dsl").layout.buildDirectory.get()}/reports/kover/report.xml"
        )
    }
}
