package org.khorum.oss.konstellation.dsl.utils

import com.google.devtools.ksp.getConstructors
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration

/**
 * Extension functions for [KSClassDeclaration] to check if it is a DSL class
 * and to retrieve group type information from its annotations.
 */
fun KSClassDeclaration?.isGroupDsl(): Boolean {
    if (this == null) return false
    return AnnotationLookup.hasAnnotationByName(annotations, "GeneratedDsl")
}

/**
 * Extension function to check whether a [KSClassDeclaration] has a `@GeneratedDsl` annotation
 * and can participate in map group generation.
 */
fun KSClassDeclaration?.hasMapDsl(): Boolean {
    if (this == null) return false
    return AnnotationLookup.hasAnnotationByName(annotations, "GeneratedDsl")
}

/**
 * Which of [propertyNames] can be passed to this class's constructor.
 *
 * The builder hands every property over as a named constructor argument, so a property that is only
 * declared in the class body (`override val type = Type.STRING`), computed, or inherited with a value
 * of its own must not reach the builder.
 *
 * When some constructor takes all of them nothing is dropped. Otherwise the primary constructor decides.
 */
fun KSClassDeclaration.constructorPropertyNames(propertyNames: List<String>): Set<String> {
    val constructors = getConstructors().toList()
    val isAllAccepted = constructors.isEmpty() ||
        constructors.any { it.parameterNames().containsAll(propertyNames) }
    val accepted = if (isAllAccepted) null else primaryConstructor?.parameterNames()

    return propertyNames.filter { accepted == null || it in accepted }.toSet()
}

private fun KSFunctionDeclaration.parameterNames(): Set<String> =
    parameters.mapNotNull { it.name?.asString() }.toSet()
