package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.konstellation.metaDsl.annotation.DslAlias
import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl
import org.khorum.oss.konstellation.metaDsl.annotation.ListDsl
import org.khorum.oss.konstellation.metaDsl.annotation.RootDsl

/** A list item with its own builder and root function, so it can also be built before the list. */
@RootDsl
@GeneratedDsl
data class CargoContainer(
    val label: String
)

/** Lists of items that have a generated builder, with the different `@ListDsl` accessor settings. */
@RootDsl
@GeneratedDsl
data class CargoHold(
    // Generates: containers { cargoContainer { ... } } and containers(vararg items: CargoContainer)
    @ListDsl(uniqueElements = true, maxSize = 3)
    @DslAlias(names = ["freight"])
    val containers: List<CargoContainer>,

    // No annotation: same defaults as @ListDsl
    val spares: List<CargoContainer>? = null,

    // Generates only: sealed { cargoContainer { ... } }
    @ListDsl(withVararg = false)
    val sealed: List<CargoContainer>? = null
)
