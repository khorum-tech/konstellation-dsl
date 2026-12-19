import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import com.vanniktech.maven.publish.SourcesJar
import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.DetektCreateBaselineTask

val dslVersion: String by rootProject.extra
val metaDslVersion: String by rootProject.extra

plugins {
    id("io.gitlab.arturbosch.detekt")
    id("org.jetbrains.dokka-javadoc")
    `java-library`
    id("com.vanniktech.maven.publish")
}

group = "org.khorum.oss.konstellation"
// -Psnapshot=true publishes VERSION-SNAPSHOT to the Central Portal snapshot repository.
val isSnapshot = providers.gradleProperty("snapshot").orNull == "true"
version = dslVersion + if (isSnapshot) "-SNAPSHOT" else ""

dependencies {
    implementation(rootProject.libs.konstellation.meta.dsl)
    implementation(kotlin("stdlib"))
    implementation(rootProject.libs.kotlin.reflect)
    implementation(rootProject.libs.kotlinpoet)
    implementation(rootProject.libs.kotlinpoet.ksp)
    implementation(rootProject.libs.ksp.api)
    implementation(rootProject.libs.google.auto.service)

    testImplementation(project(":core-test"))
    testImplementation(rootProject.libs.mockk)

    constraints {
        // auto-service 1.1.1 brings guava 32.0.1-jre, which has a known vulnerability;
        // this lifts it to the fixed version from the version catalog.
        implementation(rootProject.libs.guava)
    }
}

tasks.jar {
    archiveBaseName.set("konstellation-dsl")
}

kover {
    reports {
        filters {
            excludes {
                annotatedBy("org.khorum.oss.konstellation.dsl.common.ExcludeFromCoverage")
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom("$projectDir/detekt.yml")
    source.setFrom("src/main/kotlin")
}

tasks.withType<Detekt>().configureEach {
    reports {
        html.required.set(true)
        xml.required.set(true)
        txt.required.set(true)
        sarif.required.set(true)
        md.required.set(true)
    }
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = JavaVersion.VERSION_21.majorVersion
}

tasks.withType<DetektCreateBaselineTask>().configureEach {
    jvmTarget = JavaVersion.VERSION_21.majorVersion
}

mavenPublishing {
    // Builds the -sources.jar and the Dokka -javadoc.jar that Maven Central requires.
    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationJavadoc"),
            sourcesJar = SourcesJar.Sources(),
        )
    )

    coordinates("org.khorum.oss.konstellation", "konstellation-dsl", version.toString())

    // Central Portal upload. Needs the mavenCentralUsername / mavenCentralPassword Gradle
    // properties (a Portal user token). `publishToMavenCentral` uploads and leaves the
    // deployment in the Portal for review; `publishAndReleaseToMavenCentral` also releases it.
    publishToMavenCentral()

    // Central requires signatures. Sign only when a key is supplied (CI passes it as
    // ORG_GRADLE_PROJECT_signingInMemoryKey), so publishToMavenLocal works without one.
    if (!providers.gradleProperty("signingInMemoryKey").orNull.isNullOrBlank()) {
        signAllPublications()
    }

    pom {
        name.set("Konstellation DSL Builder")
        description.set("An annotation based DSL Builder for Kotlin.")
        url.set("https://github.com/khorum-tech/konstellation-dsl")

        licenses {
            license {
                name.set("Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0")
            }
        }

        developers {
            developer {
                id.set("khorum-oss")
                name.set("Khorum OSS Team")
                email.set("khorum.oss@gmail.com")
                organization.set("Khorum OSS")
                organizationUrl.set("https://github.com/khorum-tech")
            }
        }

        scm {
            url.set("https://github.com/khorum-tech/konstellation-dsl")
            connection.set("scm:git:https://github.com/khorum-tech/konstellation-dsl.git")
            developerConnection.set("scm:git:ssh://git@github.com/khorum-tech/konstellation-dsl.git")
        }
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}
