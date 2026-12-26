package org.khorum.oss.konstellation.dsl.schema

import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import org.khorum.oss.konstellation.dsl.builder.kotlinPoet
import org.khorum.oss.konstellation.dsl.builder.kpMapOf
import org.khorum.oss.konstellation.dsl.domain.DefaultPropertyValue
import org.khorum.oss.konstellation.dsl.domain.DslNaming
import org.khorum.oss.konstellation.dsl.domain.PropertyAnnotationMetadata

/**
 * Schema for a property that represents a group of items in the DSL
 *
 * @param builderTypeArguments The type arguments for the values' builder, when their class is generic.
 * @param builderClassName The generated builder of the values, or null for the default name.
 */
@Suppress("LongParameterList")
class MapGroupPropSchema(
    override val propName: String,
    val mapKeyType: TypeName = STRING,
    val mapValueType: TypeName,
    override val nullableAssignment: Boolean = true,
    override val annotationMetadata: PropertyAnnotationMetadata = PropertyAnnotationMetadata(),
    override val defaultValue: DefaultPropertyValue? = null,
    private val builderTypeArguments: List<TypeName> = emptyList(),
    private val builderClassName: ClassName? = null
) : DslPropSchema {
    override val propTypeName: TypeName = kpMapOf(mapKeyType, mapValueType, nullable = true)
    override val iterableType: DslPropSchema.IterableType = DslPropSchema.IterableType.MAP

    override val verifyNotNull: Boolean = false
    override val verifyNotEmpty: Boolean = true

    override fun toPropertySpec(): PropertySpec = kotlinPoet {
        property {
            protected()
            variable()
            name = propName
            type(propTypeName)

            defaultValue?.let { initializer = it.codeBlock } ?: initNullValue()
        }
    }

    override fun accessors(): List<FunSpec> = kotlinPoet {
        val valueClassName = when (mapValueType) {
            is ParameterizedTypeName -> mapValueType.rawType
            else -> mapValueType.copy(nullable = false) as ClassName
        }
        val valueBuilderClassName = builderClassName ?: DslNaming.builderClassName(valueClassName)
        val mapGroupClass = valueBuilderClassName.nestedClass("MapGroup")
            .parameterizedBy(listOf(mapKeyType.copy(nullable = false)) + builderTypeArguments)
        val desc = annotationMetadata.effectiveDescription

        functions {
            add {
                funName = functionName
                desc?.let { kdoc(it) }
                param {
                    lambdaType {
                        receiver = mapGroupClass
                    }
                }

                statements {
                    addLine("this.%N = %T().apply(block).items().toMap()", propName, mapGroupClass)
                }
            }
        }
    }
}
