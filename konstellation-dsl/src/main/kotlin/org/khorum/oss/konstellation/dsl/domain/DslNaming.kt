package org.khorum.oss.konstellation.dsl.domain

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.ClassName
import org.khorum.oss.konstellation.dsl.utils.AnnotationLookup
import org.khorum.oss.konstellation.metaDsl.annotation.GeneratedDsl

/**
 * Single place that decides what a domain's generated builder is called.
 *
 * Both the builder writer ([DomainConfig]) and the root accessor generator use this, so a custom
 * name from `@GeneratedDsl(name = "...")` produces a builder and a root function that agree.
 */
object DslNaming {
    const val BUILDER_POSTFIX: String = "DslBuilder"

    /**
     * The custom name from `@GeneratedDsl(name = "...")`, or null when it is missing or blank.
     */
    fun customName(domain: KSClassDeclaration): String? {
        val annotation = AnnotationLookup.findAnnotation(domain.annotations, GeneratedDsl::class)
            ?: return null
        val name = AnnotationLookup.findArgumentValue<String>(annotation, GeneratedDsl::name.name)
        return name?.takeIf { it.isNotBlank() }
    }

    /**
     * The base name of the builder: the custom name when set, otherwise the class's simple name.
     */
    fun builderBaseName(domain: KSClassDeclaration): String =
        customName(domain) ?: domain.simpleName.asString()

    /**
     * The generated builder's class name, in the domain's package.
     */
    fun builderClassName(domain: KSClassDeclaration, postfix: String = BUILDER_POSTFIX): ClassName =
        ClassName(domain.packageName.asString(), builderBaseName(domain) + postfix)
}
