package org.khorum.oss.konstellation.dsl.domain

import com.google.devtools.ksp.getDeclaredFunctions
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.symbol.FileLocation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFunctionDeclaration
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import org.khorum.oss.konstellation.dsl.utils.AnnotationLookup
import org.khorum.oss.konstellation.dsl.utils.typeVariableNames
import org.khorum.oss.konstellation.dsl.utils.withTypeArguments
import java.io.File

/**
 * Configuration for a domain in the DSL.
 * This class holds the necessary information to generate the DSL builder and related files.
 *
 * @param builderConfig The configuration for the DSL builder.
 * @param singleEntryTransformByClassName A map of class names to their corresponding
 *                                       KSClassDeclaration for single entry transformations.
 * @param domain The KSClassDeclaration representing the domain.
 * @property dslBuilderPostfix The postfix to be used for the DSL builder class name.
 * @property dslBuildFilePostfix The postfix to be used for the DSL build file class name.
 * @property packageName The package name of the domain.
 * @property typeName The simple name of the domain class.
 * @property domainClassName The ClassName of the domain class.
 * @property typeVariables The type parameters of the domain class, with their bounds. Empty when it has none.
 * @property domainTypeName The domain class with its own type parameters applied, e.g. `Event<T>`.
 * @property builderName The name of the DSL builder class.
 * @property builderClassName The ClassName of the DSL builder class.
 * @property builderTypeName The builder class with the domain's type parameters applied, e.g. `EventDslBuilder<T>`.
 * @property dslBuilderInterface The ClassName of the DSL builder interface.
 * @property parameterizedDslBuilder The parameterized type name for the DSL builder interface with the domain class.
 * @property fileClassName The ClassName for the DSL build file.
 * @property dependencies The dependencies for the generated files, including the domain's source file.
 * @constructor Creates a DomainConfig instance with the specified parameters.
 */
open class DomainConfig(
    val builderConfig: BuilderConfig,
    val singleEntryTransformByClassName: Map<String, KSClassDeclaration>,
    var domain: KSClassDeclaration,
    val debug: Boolean
) {
    open val dslBuilderPostfix: String = DslNaming.BUILDER_POSTFIX
    open val dslBuildFilePostfix: String = "Dsl"
    val packageName = domain.packageName.asString()
    val typeName = domain.simpleName.asString()
    val domainClassName: ClassName = domain.toClassName()
    val typeVariables: List<TypeVariableName> = domain.typeVariableNames()
    val domainTypeName: TypeName = domainClassName.withTypeArguments(typeVariables)

    /**
     * The custom name override from `@GeneratedDsl(name = "...")`.
     * If provided and non-empty, this overrides the default builder name.
     */
    val customName: String? = DslNaming.customName(domain)

    /**
     * The base name used for the builder. If [customName] is provided, uses that;
     * otherwise falls back to the class type name.
     */
    val builderBaseName: String = customName ?: typeName

    val builderName = "${builderBaseName}$dslBuilderPostfix"
    val builderClassName = ClassName(packageName, builderName)
    val builderTypeName: TypeName = builderClassName.withTypeArguments(typeVariables)
    val dslBuilderInterface = ClassName(builderConfig.dslBuilderClasspath, dslBuilderPostfix)
    val parameterizedDslBuilder = dslBuilderInterface.parameterizedBy(domainTypeName)

    open val fileClassName = ClassName(packageName, "${builderBaseName}$dslBuildFilePostfix")
    val dependencies = Dependencies(aggregating = false, sources = listOfNotNull(domain.containingFile).toTypedArray())

    /**
     * Methods annotated with `@InjectDslMethod` on the domain class body.
     * These are copied into the generated builder.
     */
    val injectedMethods: List<InjectedMethod> = resolveInjectedMethods()

    private fun resolveInjectedMethods(): List<InjectedMethod> {
        return domain.getDeclaredFunctions()
            .filter { AnnotationLookup.hasAnnotationByName(it.annotations, "InjectDslMethod") }
            .mapNotNull { fn -> extractInjectedMethod(fn) }
            .toList()
    }

    private fun extractInjectedMethod(fn: KSFunctionDeclaration): InjectedMethod? {
        val name = fn.simpleName.asString()
        val returnTypeRef = fn.returnType ?: return null
        val returnType = returnTypeRef.toTypeName()
        val parameters = fn.parameters.mapNotNull { param ->
            val ksName = param.name ?: return@mapNotNull null
            val paramName = ksName.asString()
            val paramType = param.type.toTypeName()
            InjectedMethodParameter(paramName, paramType)
        }
        val body = extractFunctionBody(fn) ?: return null

        return InjectedMethod(name, parameters, returnType, body)
    }

    @Suppress("ReturnCount")
    private fun extractFunctionBody(fn: KSFunctionDeclaration): String? {
        val location = fn.location as? FileLocation ?: return null
        val filePath = location.filePath
        val startLine = location.lineNumber // 1-based

        val sourceLines = try {
            File(filePath).readLines()
        } catch (_: Exception) {
            return null
        }

        if (startLine < 1 || startLine > sourceLines.size) return null

        val fnLines = sourceLines.subList(startLine - 1, sourceLines.size)
        val joined = fnLines.joinToString("\n")

        return parseFunctionBody(joined)
    }

    companion object {
        /**
         * Parses a function body from source text starting at the function declaration.
         * Handles both expression-body (`= expr`) and block-body (`{ ... }`) functions.
         */
        internal fun parseFunctionBody(source: String): String? {
            val eqIndex = findExpressionBodyStart(source)
            if (eqIndex != null) {
                val exprBody = extractExpressionBody(source, eqIndex)
                if (exprBody != null) return exprBody.trim()
            }
            return extractBlockBody(source)?.trim()
        }

        /**
         * Finds the `=` that starts an expression body, skipping any `=` inside the parameter list.
         */
        internal fun findExpressionBodyStart(source: String): Int? {
            var parenDepth = 0
            var i = 0
            while (i < source.length) {
                when (source[i]) {
                    '(' -> parenDepth++
                    ')' -> parenDepth--
                    '=' -> if (parenDepth == 0 && isExpressionBodyEquals(source, i)) return i
                    '{' -> if (parenDepth == 0) return null
                }
                i++
            }
            return null
        }

        /**
         * Checks if the `=` at position [i] is a single `=` (expression body) rather than `==`.
         */
        private fun isExpressionBodyEquals(source: String, i: Int): Boolean =
            i + 1 < source.length && source[i + 1] != '='

        internal fun extractExpressionBody(source: String, eqIndex: Int): String? {
            val afterEq = source.substring(eqIndex + 1)
            var depth = 0
            val result = StringBuilder()
            for (ch in afterEq) {
                val isTerminator = (ch == '\n' || ch == ')' || ch == '}') && depth == 0
                if (isTerminator) break
                when (ch) {
                    '(', '{' -> { depth++; result.append(ch) }
                    ')', '}' -> { depth--; result.append(ch) }
                    else -> result.append(ch)
                }
            }
            val body = result.toString().trim()
            return body.ifEmpty { null }
        }

        internal fun extractBlockBody(source: String): String? {
            val braceStart = source.indexOf('{')
            if (braceStart == -1) return null

            var depth = 0
            var i = braceStart
            while (i < source.length) {
                when (source[i]) {
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            return source.substring(braceStart, i + 1)
                        }
                    }
                    else -> Unit
                }
                i++
            }
            return null
        }
    }
}
