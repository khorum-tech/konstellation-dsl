package org.khorum.oss.konstellation.dsl.process.root

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.ksp.toClassName
import org.khorum.oss.konstellation.dsl.builder.kotlinPoet
import org.khorum.oss.konstellation.dsl.domain.BuilderConfig
import org.khorum.oss.konstellation.dsl.domain.DslNaming
import org.khorum.oss.konstellation.dsl.utils.cleanDocString
import org.khorum.oss.konstellation.dsl.utils.typeVariableNames
import org.khorum.oss.konstellation.dsl.utils.withTypeArguments

/**
 * Interface for generating the root DSL function.
 */
interface RootFunctionGenerator {
    fun generate(
        domain: KSClassDeclaration,
        builderConfig: BuilderConfig,
        customName: String? = null
    ): FunSpec
}

/**
 * Default implementation of [RootFunctionGenerator].
 * This class generates a root function for the DSL that initializes a builder for the given domain.
 */
class DefaultRootFunctionGenerator : RootFunctionGenerator {
    override fun generate(
        domain: KSClassDeclaration,
        builderConfig: BuilderConfig,
        customName: String?
    ): FunSpec = kotlinPoet {
        function {
            val domainTypeVariables = domain.typeVariableNames()
            val domainTypeName = domain.toClassName().withTypeArguments(domainTypeVariables)
            val domainBuilderTypeName = DslNaming.builderClassName(domain).withTypeArguments(domainTypeVariables)
            funName = customName ?: domain.simpleName.asString().let { n ->
                n.first().lowercase() + n.substring(1)
            }

            typeVariables(domainTypeVariables)

            cleanDocString(domain.docString)?.let { kdoc(it) }

            param {
                lambdaType {
                    receiver = domainBuilderTypeName
                }
            }

            returns = domainTypeName

            statements {
                addLine("val builder = %T()", domainBuilderTypeName)
                addLine("builder.block()")
                addLine("return builder.build()")
            }
        }
    }
}
