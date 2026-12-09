# Konstellation

A robust Kotlin Symbol Processing (KSP) library for automatically generating type-safe Kotlin DSLs from annotated data classes.

> **This project is currently in active development and APIs may change.**

## Overview

Konstellation eliminates the boilerplate of creating Kotlin DSLs by automatically generating builder patterns, DSL markers, and type-safe configuration interfaces from your existing data classes. Simply annotate your classes and let KSP handle the rest.

## Features

- **Zero Runtime Overhead** - Pure compile-time code generation
- **Type Safety** - Generated DSLs maintain full type safety
- **Minimal Setup** - Just add annotations to existing classes
- **Rich Logging** - Tiered debug output for development insights
- **Flexible Configuration** - Customizable through KSP arguments

## Quick Start

Konstellation is on Maven Central under `org.khorum.oss.konstellation`. The snippets below match
[examples/quickstart](examples/quickstart), which CI builds and runs against the published
artifacts. CI also checks the versions shown here against the version catalog and the latest
release, so they stay in step with each release.

### 1. Add the plugins and dependencies

In your `build.gradle.kts`:

```kotlin
plugins {
    kotlin("jvm") version "2.1.20"
    id("com.google.devtools.ksp") version "2.1.20-1.0.32"
    application
}

dependencies {
    implementation("org.khorum.oss.konstellation:konstellation-meta-dsl:1.0.16")
    ksp("org.khorum.oss.konstellation:konstellation-dsl:2.0.15")
}
```

KSP adds the generated sources to the build for you.

### 2. Configure KSP

<!-- quickstart: examples/quickstart/build.gradle.kts -->
```kotlin
ksp {
    arg("projectRootClasspath", "com.example.app")
    arg("dslBuilderClasspath", "com.example.app")
    arg("dslMarkerClass", "com.example.app.AppDsl")
}
```

### 3. Add your DSL marker and builder interface

Generated builders implement a `DslBuilder` interface that lives in the `dslBuilderClasspath`
package, and are scoped by your `@DslMarker` annotation:

<!-- quickstart: examples/quickstart/src/main/kotlin/com/example/app/DslBuilder.kt -->
```kotlin
@DslMarker
annotation class AppDsl

@AppDsl
interface DslBuilder<T> : CoreDslBuilder<T> {
    override fun build(): T
}
```

### 4. Annotate your classes

`@GeneratedDsl` generates the builder. `@RootDsl` also generates the top-level
`databaseConfig { }` function:

<!-- quickstart: examples/quickstart/src/main/kotlin/com/example/app/DatabaseConfig.kt -->
```kotlin
@RootDsl
@GeneratedDsl
data class DatabaseConfig(
    val host: String,
    val port: Int,
    val database: String,
    val ssl: Boolean = false
)
```

### 5. Use your generated DSL

Boolean properties get an accessor function, so `ssl()` turns SSL on:

<!-- quickstart: examples/quickstart/src/main/kotlin/com/example/app/Main.kt -->
```kotlin
    val config = databaseConfig {
        host = "localhost"
        port = 5432
        database = "myapp"
        ssl()
    }
```

## Annotations

Konstellation provides a comprehensive set of annotations to control DSL generation. Here is a quick overview; for full details and examples see [docs/ANNOTATION_REFERENCE.md](docs/ANNOTATION_REFERENCE.md).

### Class-Level

| Annotation | Purpose |
|---|---|
| `@GeneratedDsl` | Core entry point — marks a data class for DSL builder generation, with an optional custom builder `name` |
| `@RootDsl` | Generates a top-level DSL entry-point function for the class, with optional custom `name` and `alias` |

### Property-Level

| Annotation | Purpose |
|---|---|
| `@DefaultValue` | Sets the builder property's initial value instead of `null` |
| `@ListDsl` | Configures list properties: size constraints, `uniqueElements`, `sorted`, accessor control |
| `@MapDsl` | Configures map properties: size constraints, accessor control |
| `@DslDescription` | Adds KDoc comments to generated builder properties and accessors |
| `@DslAlias` | Creates alternative accessor function names for a property |
| `@DeprecatedDsl` | Marks generated accessors as `@Deprecated` with optional `replaceWith` |
| `@ValidateDsl` | Generates a `require()` check in the `build()` method |
| `@TransientDsl` | Excludes a property from the generated builder entirely |
| `@DslProperty` | Controls vararg/provider accessor generation (superseded by `@ListDsl`/`@MapDsl`) |
| `@PublicDslProperty` | Controls accessor visibility for public properties |
| `@PrivateDslProperty` | Controls accessor visibility for private properties |
| `@SingleEntryTransformDsl` | Generates a convenience transform function |

## Real-World Example

```kotlin
@GeneratedDsl
data class ServiceConfig(
    val name: String,

    @DslDescription("Maximum warp speed")
    val maxWarpSpeed: Float? = null,

    @DslAlias(names = ["active"])
    val activated: Boolean? = null,

    @DeprecatedDsl(message = "Use 'activated' instead", replaceWith = "activated")
    val docked: Boolean? = null,

    @ValidateDsl(expression = "it?.let { v -> v > 0 } ?: true", message = "must be positive")
    val capacity: Int? = null,

    @ListDsl(minSize = 1, maxSize = 10, uniqueElements = true, sorted = true)
    val tags: List<String>,

    @MapDsl(minSize = 1, maxSize = 5)
    val metadata: Map<String, String>,

    @DefaultValue("DEFAULT")
    val region: String = "DEFAULT",

    @TransientDsl(reason = "Internal tracking only")
    val internalId: String? = null,

    val nested: DatabaseConfig? = null
)

@GeneratedDsl
data class DatabaseConfig(
    val host: String,
    @DefaultValue("5432")
    val port: Int = 5432,
    val database: String
)
```

Generated usage:

```kotlin
val service = serviceConfig {
    name = "data-processor"
    maxWarpSpeed = 9.5f           // KDoc: "Maximum warp speed"
    activated = true
    active(true)                   // alias for 'activated'
    capacity = 100                 // validated: must be positive
    tags("alpha", "beta")          // vararg; distinct + sorted + min 1, max 10
    metadata("key" to "value")     // vararg; min 1, max 5

    nested {                       // nested DSL block
        host = "localhost"
        database = "myapp"
    }
}
```

## Configuration Options

| KSP Argument | Description | Example |
|---|---|---|
| `projectRootClasspath` | Root package for your project | `com.yourcompany.project` |
| `dslBuilderClasspath` | Package where builders are generated | `com.yourcompany.project.dsl` |
| `dslMarkerClass` | Custom DSL marker annotation class | `com.yourcompany.project.MyDSL` |
| `enableDebugLogging` | Enable debug logging during generation | `true` |

## Development & Debugging

Run with debug logging: `./gradlew clean build -Ddebug=true`

```
konstellation DEBUG [····DSL_BUILDER] *>> +++ DOMAIN: DatabaseConfig +++
konstellation DEBUG [····DSL_BUILDER] *>>   |__ package: com.yourcompany.project
konstellation DEBUG [····DSL_BUILDER] *>>   |__ type: DatabaseConfig
konstellation DEBUG [····DSL_BUILDER] *>>   |__ builder: DatabaseConfigBuilder
konstellation DEBUG [····DSL_BUILDER] *>>   |__ Properties added
konstellation DEBUG [····DSL_BUILDER] *>>       |__ host
konstellation DEBUG [····DSL_BUILDER] *>>       |   |__ type: kotlin.String
```

Or configure in `build.gradle.kts`:

```kotlin
ksp {
    arg("enableDebugLogging", "true")
}
```

## Project Structure

```
konstellation-dsl/
├── konstellation-dsl/   # KSP processor implementation (published)
├── core-test/           # Shared testing framework (Geordi)
├── generate-test/       # Integration tests with generated DSL
├── cross-module-test/   # Builders consumed from another module
├── examples/quickstart/ # README quick start, built against Maven Central in CI
└── docs/                # Additional documentation
```

The annotations live in their own repository,
[konstellation-meta-dsl](https://github.com/khorum-tech/konstellation-meta-dsl).

To build against an unreleased konstellation-meta-dsl from your local Maven repository, publish
it there and pass `-PuseMavenLocal=true`. Maven Local is off by default and only serves
`org.khorum` artifacts.

## Documentation

- [Annotation Reference](docs/ANNOTATION_REFERENCE.md) - Complete guide to all annotations with examples
- [Implementation Guide](docs/IMPLEMENTATION_GUIDE.md) - KSP processor implementation details

## Requirements

- Kotlin 2.1+
- KSP 2.1+
- Gradle 8.0+
- JDK 21+

## Contributing

We welcome contributions! Please see our [Contributing Guide](CONTRIBUTING.md) for details.

## Roadmap

- [ ] Support for generic types
- [ ] Fix logging issues

## License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

## Support

- [Issue Tracker](https://github.com/khorum-tech/konstellation-dsl/issues)

---

*Built by the Khorum OSS team*
