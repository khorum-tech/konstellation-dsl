package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl
import org.khorum.oss.konstellation.metaDsl.annotation.RootDsl

/**
 * A root DSL whose builder has a custom name.
 *
 * `@GeneratedDsl(name = "Beacon")` makes the builder BeaconDslBuilder, and the root function
 * must build with that same class:
 * - fun beacon(block: BeaconDslBuilder.() -> Unit): BeaconSignal
 */
@RootDsl(name = "beacon")
@GeneratedDsl(name = "Beacon")
data class BeaconSignal(
    val label: String,
    val frequency: String
)
