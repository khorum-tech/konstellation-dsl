package org.khorum.oss.konstellation.generatetest.nested

import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl

/** A generic class with a renamed builder, in another package than the class that uses it. */
@GeneratedDsl(name = "Emitter")
data class ShieldEmitter<T : Any>(
    val output: T
)
