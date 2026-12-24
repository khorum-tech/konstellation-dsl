package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl
import org.khorum.oss.konstellation.metaDsl.annotation.PrivateDslProperty
import org.khorum.oss.konstellation.metaDsl.annotation.TransientDsl

sealed interface Input {
    val description: String
    val required: Boolean
    val type: Type
    val default: String?

    /** Has a default implementation, so a class doesn't have to declare it. */
    val label: String get() = "$type: $description"

    enum class Type {
        BOOLEAN,
        CHOICE,
        ENVIRONMENT,
        STRING
    }
}

/** `type` is fixed in the class body, so it must stay out of the builder and the constructor call. */
@GeneratedDsl
class StringInput(
    override val description: String,
    override val required: Boolean,
    override val default: String? = null
) : Input {
    @PrivateDslProperty(restrictSetter = true, wrapInFunction = false)
    override val type: Input.Type = Input.Type.STRING
}

abstract class Labelled(val id: String) {
    var notes: String? = null
    open val origin: String = "base"
}

/**
 * Every kind of property that isn't a constructor parameter, next to an inherited one (`id`) that is.
 */
@GeneratedDsl
class Probe(
    id: String,
    seed: Int,
    val range: Int,
    @TransientDsl
    val serial: String = "none"
) : Labelled(id) {
    /** Declared in the body, but the constructor has a parameter with this name. */
    val seed: Int = seed + 1
    val doubled: Int get() = range * 2
    val lazyName: String by lazy { "probe-$id" }
    lateinit var operator: String
}

/** No constructor parameters at all, only a body property. */
@GeneratedDsl
class Heartbeat {
    val interval: Int = 30
}

/** The secondary constructor takes every property, so all of them stay settable. */
@GeneratedDsl
class Antenna(val gain: Int) {
    var band: String = "S"
        private set

    constructor(gain: Int, band: String) : this(gain) {
        this.band = band
    }
}
