package org.khorum.oss.konstellation.dsl.schema

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import org.khorum.oss.konstellation.dsl.builder.kotlinPoet
import org.khorum.oss.konstellation.dsl.builder.kpListOf
import org.khorum.oss.konstellation.dsl.domain.DefaultPropertyValue
import org.khorum.oss.konstellation.dsl.domain.DslNaming
import org.khorum.oss.konstellation.dsl.domain.PropertyAnnotationMetadata
import org.khorum.oss.konstellation.dsl.utils.withTypeArguments

/**
 * Schema for a property that represents a group of items in the DSL.
 *
 * @param builtClassName The class of the items.
 * @param builderTypeArguments The type arguments for the items' builder, when their class is generic.
 * @param builtTypeName The type of the items as the property declares it, type arguments included.
 * @param withVararg Whether to generate a vararg function that takes already-built items (default: true).
 * @param builderClassName The generated builder of the items. Differs from the default for a custom name.
 */
@Suppress("LongParameterList")
class GroupPropSchema(
    override val propName: String,
    originalPropertyType: TypeName,
    private val builtClassName: ClassName,
    override val nullableAssignment: Boolean = true,
    override val annotationMetadata: PropertyAnnotationMetadata = PropertyAnnotationMetadata(),
    override val defaultValue: DefaultPropertyValue? = null,
    private val builderTypeArguments: List<TypeName> = emptyList(),
    private val builtTypeName: TypeName = builtClassName,
    val withVararg: Boolean = true,
    private val builderClassName: ClassName = DslNaming.builderClassName(builtClassName)
) : DslPropSchema {
    override val propTypeName: TypeName = originalPropertyType
    override val iterableType: DslPropSchema.IterableType = DslPropSchema.IterableType.COLLECTION

    override fun toPropertySpec(): PropertySpec = kotlinPoet {
        val assignmentType = kpListOf(builtTypeName)

        property {
            protected()
            name = propName
            type(assignmentType)
            mutable()
            defaultValue?.let { initializer = it.codeBlock } ?: initNullValue()
        }
    }

    override fun accessors(): List<FunSpec> = kotlinPoet {
        val receiverName = builderClassName.nestedClass("Group").withTypeArguments(builderTypeArguments)
        val desc = annotationMetadata.effectiveDescription

        functions {
            // Block function: passengers(block: PassengerDslBuilder.Group.() -> Unit)
            add {
                funName = functionName
                desc?.let { kdoc(it) }
                param {
                    lambdaType {
                        receiver = receiverName
                    }
                }
                statements {
                    addLine("this.%N = $receiverName().apply(block).items()", propName)
                }
            }

            // Vararg function: passengers(vararg items: Passenger)
            if (withVararg) {
                add {
                    funName = functionName
                    desc?.let { kdoc(it) }
                    varargParam {
                        type(builtTypeName, nullable = false)
                    }
                    statements {
                        addLine("this.%N = items.toList()", propName)
                    }
                }
            }
        }
    }
}
