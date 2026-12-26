package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.konstellation.generatetest.nested.ShieldEmitter
import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl
import org.khorum.oss.konstellation.metaDsl.annotation.RootDsl

/**
 * Uses classes with a renamed builder in every position a nested builder can take. The generated
 * code has to refer to `ShieldDslBuilder` and `EmitterDslBuilder`, not to the class names.
 */
@RootDsl
@GeneratedDsl
data class ShieldGrid(
    val primary: ShieldConfig? = null,
    val backups: List<ShieldConfig>? = null,
    val byDeck: Map<String, ShieldConfig>? = null,
    val emitter: ShieldEmitter<Int>? = null,
    val emitters: List<ShieldEmitter<Int>>? = null,
    val emittersByDeck: Map<String, ShieldEmitter<Int>>? = null
)
