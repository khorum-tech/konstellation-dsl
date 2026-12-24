package org.khorum.oss.konstellation.dsl.utils

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeArgument
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.ksp.toTypeName
import com.squareup.kotlinpoet.ksp.toTypeParameterResolver

/**
 * The type parameters declared on this class, with their bounds, ready to be declared again on the
 * generated builder. Empty for a class without type parameters.
 *
 * Declaration-site variance (`out T` / `in T`) is dropped on purpose: a builder both reads and
 * writes its properties, so its own type parameters have to be invariant.
 */
fun KSClassDeclaration.typeVariableNames(): List<TypeVariableName> {
    val parameters = typeParameters
    if (parameters.isEmpty()) return emptyList()

    val resolver = parameters.toTypeParameterResolver()
    return parameters.map { parameter ->
        val variable = resolver[parameter.name.getShortName()]
        TypeVariableName(variable.name, bounds = variable.bounds)
    }
}

/**
 * This class name with [arguments] applied, or the class name itself when there are none.
 */
fun ClassName.withTypeArguments(arguments: List<TypeName>): TypeName =
    if (arguments.isEmpty()) this else parameterizedBy(arguments)

/**
 * These type variables without their bounds. Kotlin does not allow bounds on the type parameters
 * of a type alias.
 */
fun List<TypeVariableName>.withoutBounds(): List<TypeVariableName> = map { TypeVariableName(it.name) }

/**
 * The type arguments to use when the generated builder of this type is instantiated.
 *
 * A builder can only be created with concrete arguments, so projections are replaced:
 * - `Event<Push>` uses `Push`
 * - `Event<out Push>` and `Event<in Push>` use `Push`
 * - `Event<*>` uses the bound of the type parameter, or `Any?` when it has none
 *
 * @return the arguments (empty for a type without any), or null when a star projection has no
 * concrete type to stand in for it: several bounds, or a bound that refers to a type parameter,
 * such as `T : Comparable<T>`.
 */
fun KSType.builderTypeArguments(): List<TypeName>? {
    if (arguments.isEmpty()) return emptyList()

    val parameters = declaration.typeParameters
    return arguments.mapIndexed { i, argument ->
        argument.type?.resolve()?.toTypeName()
            ?: parameters.getOrNull(i)?.starProjectionStandIn()
            ?: return null
    }
}

private fun KSTypeParameter.starProjectionStandIn(): TypeName? {
    val bounds = bounds.map { it.resolve() }.toList()
    return when {
        bounds.isEmpty() -> ANY.copy(nullable = true)
        bounds.size == 1 && !bounds.single().refersToTypeParameter() -> bounds.single().toTypeName()
        else -> null
    }
}

private fun KSType.refersToTypeParameter(): Boolean =
    declaration is KSTypeParameter || arguments.any { it.refersToTypeParameter() }

private fun KSTypeArgument.refersToTypeParameter(): Boolean = type?.resolve()?.refersToTypeParameter() == true
