package org.khorum.oss.konstellation.dsl.process.generator

import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import org.khorum.oss.konstellation.dsl.builder.AnnotationDecorator
import org.khorum.oss.konstellation.dsl.builder.KPFunSpecBuilder
import org.khorum.oss.konstellation.dsl.builder.KPTypeSpecBuilder
import org.khorum.oss.konstellation.dsl.domain.DomainConfig
import org.khorum.oss.konstellation.dsl.utils.AnnotationLookup
import org.khorum.oss.konstellation.dsl.utils.VLoggable

/**
 * Abstract class for generating DSL groups.
 * @param config The configuration for the group generator.
 * @param annotationDecorator The decorator for handling annotations in the DSL group.
 */
abstract class GroupGenerator(
    val config: Config,
    val annotationDecorator: AnnotationDecorator
) : VLoggable {

    /**
     * Configuration class for the group generator.
     * This class holds the necessary information to generate the DSL group.
     * @param namespace The namespace for the DSL group.
     * @property annotationName The annotation simple name to check on the domain class.
     * @property templates The templates used for generating the DSL group.
     * @property propertyTypeAssigner A function to assign the type variable for the DSL group property.
     * @property builtTypeAssigner A function to assign the type variable for the built DSL group.
     */
    class Config(
        val namespace: Namespace,
        val annotationName: String,
        val templates: Templates,
        val propertyTypeAssigner: (typeVariable: TypeName?, domainTypeName: TypeName) -> TypeName,
        val builtTypeAssigner: (typeVariable: TypeName?, domainTypeName: TypeName) -> TypeName,
    )

    /**
     * Namespace class for the group generator.
     * This class holds the namespace information for the DSL group.
     *
     * @property checkName The name used to check if the group is applicable.
     * @property typeName The name of the type for the DSL group.
     * @property typeVariable An optional type variable for the DSL group. It is renamed when the domain
     * class is generic, see [mapKeyVariable].
     */
    class Namespace(
        val checkName: String,
        val typeName: String,
        val typeVariable: String? = null
    )

    /**
     * Templates class for the group generator.
     * This class holds the templates used for generating the DSL group.
     *
     * @property prop The property template for the DSL group.
     * @property itemsReturn The return statement for the items function in the DSL group.
     * @property builderAdd The statement for adding an item to the DSL group builder.
     * @property builtAdd The statement for adding an already-built `item` to the DSL group, or null when
     * the group has no `add` function.
     */
    class Templates(
        val prop: String,
        val itemsReturn: String,
        val builderAdd: String,
        val builtAdd: String? = null
    )

    /**
     * Checks if the given domain configuration is a group based on the presence of the
     * configured annotation (e.g. `@ListDsl`, `@MapDsl`) on the domain class.
     *
     * @param domainConfig The configuration of the domain to check.
     * @return True if the domain is a group, false otherwise.
     */
    protected fun isGroup(domainConfig: DomainConfig): Boolean {
        val isGroup = AnnotationLookup.hasAnnotationByName(
            domainConfig.domain.annotations, config.annotationName
        )
        logger.debug("[DECISION] ${config.namespace.checkName}: $isGroup", tier = 1)

        val typeName = config.namespace.typeName

        logger.debug("$typeName domain", tier = 1, branch = true)
        return isGroup
    }

    /**
     * Generates the DSL group using the provided builder and domain configuration.
     * This method will create a nested type with properties and functions based on the group configuration.
     *
     * @param builder The KotlinPoet builder to generate the DSL group.
     * @param domainConfig The configuration of the domain for which the DSL group is generated.
     */
    fun generate(
        builder: KPTypeSpecBuilder,
        domainConfig: DomainConfig,
        effectiveClassDoc: String? = null
    ) = with(builder) {
        val isGroup = isGroup(domainConfig)

        if (!isGroup) return@with

        val domainTypeName = domainConfig.domainTypeName

        nested {
            val typeVariable = config.namespace.typeVariable?.let {
                mapKeyVariable(domainConfig.typeVariables, default = it)
            }
            addType {
                name = config.namespace.typeName
                // The group is a nested class, not an inner one, so it can't see the builder's own
                // type parameters and has to declare them again.
                typeVariables(listOfNotNull(typeVariable) + domainConfig.typeVariables)
                effectiveClassDoc?.let { kdoc(it) }
                annotations {
                    annotationDecorator
                        .createDslMarkerIfAvailable(domainConfig.builderConfig.dslMarkerClass)
                        ?.also { annotation(it) }
                }
                properties {
                    add {
                        protected()
                        name = "items"
                        type(config.propertyTypeAssigner(typeVariable, domainTypeName))
                        initializer(config.templates.prop)
                    }
                }
                functions {
                    add {
                        funName = "items"
                        returns = config.builtTypeAssigner(typeVariable, domainTypeName)
                        statements {
                            addLine(config.templates.itemsReturn)
                        }
                    }

                    add {
                        val simpleName = domainConfig.domainClassName.simpleName
                        funName = simpleName.first().lowercase() + simpleName.substring(1)

                        typeVariable?.let {
                            param {
                                name = "key"
                                type(it, nullable = false)
                            }
                        }

                        param {
                            lambdaType {
                                receiver = domainConfig.builderTypeName
                            }
                        }
                        statements {
                            addLine(config.templates.builderAdd, domainConfig.builderTypeName)
                        }
                    }

                    config.templates.builtAdd?.let { addBuiltItemFunction(it, domainTypeName) }
                }
            }
        }
    }

    /** Adds the `add(item)` function, which puts an already-built item in the group. */
    private fun KPFunSpecBuilder.Group.addBuiltItemFunction(statement: String, domainTypeName: TypeName) {
        add {
            funName = "add"
            param {
                name = "item"
                type(domainTypeName, nullable = false)
            }
            statements {
                addLine(statement)
            }
        }
    }

    companion object {
        private const val MAP_KEY_NAME = "K"

        /**
         * The type variable for the keys of a map group.
         *
         * A class without type parameters keeps [default]. A generic class gets `K`, or the first free
         * `K2`, `K3`... when it already has a type parameter with that name.
         */
        internal fun mapKeyVariable(
            domainTypeVariables: List<TypeVariableName>,
            default: String = MAP_KEY_NAME
        ): TypeVariableName {
            if (domainTypeVariables.isEmpty()) return TypeVariableName(default)

            val taken = domainTypeVariables.map { it.name }.toSet()
            val name = generateSequence(1) { it + 1 }
                .map { if (it == 1) MAP_KEY_NAME else "$MAP_KEY_NAME$it" }
                .first { it !in taken }
            return TypeVariableName(name)
        }
    }
}
