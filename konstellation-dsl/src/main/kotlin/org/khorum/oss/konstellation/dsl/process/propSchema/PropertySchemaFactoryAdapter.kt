package org.khorum.oss.konstellation.dsl.process.propSchema

import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.TypeName
import org.khorum.oss.konstellation.dsl.domain.DefaultPropertyValue
import org.khorum.oss.konstellation.dsl.domain.PropertyAnnotationMetadata
/**
 * Adapter for property schema factory, providing details about a property in the DSL.
 */
interface PropertySchemaFactoryAdapter {
    val propName: String
    val actualPropTypeName: TypeName
    val hasSingleEntryTransform: Boolean
    val transformTemplate: String?
    val transformType: TypeName?
    val hasNullableAssignment: Boolean
    val propertyNonNullableClassName: ClassName?
    val hasGeneratedDslAnnotation: Boolean
    val propertyClassDeclarationQualifiedName: String?
    val propertyClassDeclaration: KSClassDeclaration?
    val isGroupElement: Boolean
    val groupElementClassName: ClassName?
    val groupElementClassDeclaration: KSClassDeclaration?
    var mapDetails: MapDetails?
    val mapValueClassDeclaration: KSClassDeclaration?
    val defaultValue: DefaultPropertyValue?

    // Type arguments for the builder behind a nested DSL type, when that type is generic
    val propertyBuilderTypeArguments: List<TypeName> get() = emptyList()
    val groupElementBuilderTypeArguments: List<TypeName> get() = emptyList()
    val mapValueBuilderTypeArguments: List<TypeName> get() = emptyList()

    /** The type of the group's items as declared on the property, type arguments included. */
    val groupElementTypeName: TypeName? get() = groupElementClassName

    // DSL property generation options
    val withVararg: Boolean get() = true
    val withProvider: Boolean get() = true

    // Annotation metadata from new-style annotations
    val annotationMetadata: PropertyAnnotationMetadata get() = PropertyAnnotationMetadata()

    fun mapDetails(): MapDetails? = null

    fun nonNullablePropTypeName(): TypeName = actualPropTypeName.copy(nullable = false)

    /**
     * Interface representing details of a map property in the DSL.
     * This interface provides information about the map's key and value types,
     * as well as the group type of the map.
     */
    interface MapDetails {
        val hasMapGroup: Boolean
        val keyType: TypeName
        val valueType: TypeName

        fun valueClass(): ClassName = valueType.copy(nullable = false) as ClassName
    }
}
