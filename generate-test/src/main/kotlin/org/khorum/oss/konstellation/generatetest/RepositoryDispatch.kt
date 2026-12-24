package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl
import org.khorum.oss.konstellation.metaDsl.annotation.ListDsl
import org.khorum.oss.konstellation.metaDsl.annotation.RootDsl

interface GithubEvent<T : GithubEvent.Type> {
    val types: List<T>?

    interface Type
}

/**
 * A generic DSL class whose bound is an interface nested in the class itself.
 */
@RootDsl
@GeneratedDsl
class RepositoryDispatch<T : RepositoryDispatch.Type>(
    @ListDsl
    override val types: List<T>? = null
) : GithubEvent<T> {
    interface Type : GithubEvent.Type
}
