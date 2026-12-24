package org.khorum.oss.konstellation.crossmoduletest

import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl

/** A generic DSL class whose builder is generated in this module and used from another one. */
@GeneratedDsl
data class CrossModuleEnvelope<T : Any>(
    val payload: T,
    val label: String? = null
)
