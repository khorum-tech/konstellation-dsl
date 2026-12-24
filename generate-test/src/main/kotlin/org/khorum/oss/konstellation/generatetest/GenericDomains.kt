package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.konstellation.crossmoduletest.CrossModuleEnvelope
import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl
import org.khorum.oss.konstellation.metaDsl.annotation.RootDsl

/** Type parameter without a bound, declared with variance, used directly as a property type. */
@GeneratedDsl
class Crate<out T>(
    val content: T,
    val spare: T? = null
)

/** Several type parameters, one of them already called `K`, one bound that refers to another. */
@RootDsl(name = "cargoManifest", alias = "manifest")
@GeneratedDsl
class CargoManifest<K, V : Comparable<V>, L : List<V>>(
    val entries: Map<K, V>? = null,
    val ranked: L? = null
)

/** Several bounds on one type parameter. */
@GeneratedDsl
class Ranking<T>(
    val top: T,
    val rest: List<T>? = null
) where T : Comparable<T>, T : CharSequence

/** Passes its own type parameter on to another generic DSL class. */
@RootDsl
@GeneratedDsl
class Relay<T : RepositoryDispatch.Type>(
    val primary: RepositoryDispatch<T>,
    val backups: List<RepositoryDispatch<T>>? = null
)

/** A class without type parameters that uses generic DSL classes in every supported position. */
@RootDsl
@GeneratedDsl
class Workflow(
    val exact: RepositoryDispatch<ReleaseType>? = null,
    val anyType: RepositoryDispatch<*>? = null,
    val produced: RepositoryDispatch<out ReleaseType>? = null,
    val events: List<RepositoryDispatch<ReleaseType>>? = null,
    val anyEvents: List<RepositoryDispatch<*>>? = null,
    val eventsByName: Map<String, RepositoryDispatch<ReleaseType>>? = null,
    val anyEventsByName: Map<String, RepositoryDispatch<*>>? = null,
    val crate: Crate<List<String>>? = null,
    val anyCrate: Crate<*>? = null,
    // No single type can stand in for these stars, so they stay plain properties.
    val anyRanking: Ranking<*>? = null,
    val anyRankings: List<Ranking<*>>? = null,
    val anyRankingsByName: Map<String, Ranking<*>>? = null,
    val envelope: CrossModuleEnvelope<ReleaseType>? = null,
    val envelopes: List<CrossModuleEnvelope<ReleaseType>>? = null
)

enum class ReleaseType : RepositoryDispatch.Type {
    PUBLISHED,
    CREATED
}

enum class DeployType : RepositoryDispatch.Type {
    STAGING
}
