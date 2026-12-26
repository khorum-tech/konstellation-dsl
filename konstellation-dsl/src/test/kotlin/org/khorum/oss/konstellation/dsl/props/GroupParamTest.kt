package org.khorum.oss.konstellation.dsl.props

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.asTypeName
import org.khorum.oss.geordi.UnitSim
import org.khorum.oss.konstellation.dsl.domain.PropertyAnnotationMetadata
import org.khorum.oss.konstellation.dsl.schema.GroupPropSchema
import org.junit.jupiter.api.Test

class GroupParamTest : UnitSim() {
    val propTypeName = LIST.parameterizedBy(TestObj::class.asTypeName() as TypeName).copy(nullable = true)
    val groupBuilderName = ClassName("test", "TestObj")

    @Test
    fun `toPropertySpec - happy path`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName)

            expect {
                "protected var test: kotlin.collections.List<test.TestObj>? = null"
            }

            whenever {
                val propSpec = param.toPropertySpec()

                propSpec.toString().trimIndent()
            }
        }
    }

    @Test
    fun `accessors - happy path`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName)

            expect {
                """
                    |public fun test(block: test.TestObjDslBuilder.Group.() -> kotlin.Unit) {
                    |  this.test = test.TestObjDslBuilder.Group().apply(block).items()
                    |}
                """.trimMargin()
            }

            whenever { param.accessors().first().toString().trimIndent() }
        }
    }

    @Test
    fun `accessors - vararg function takes built items`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName)

            expect {
                """
                    |public fun test(vararg items: test.TestObj) {
                    |  this.test = items.toList()
                    |}
                """.trimMargin()
            }

            whenever { param.accessors()[1].toString().trimIndent() }
        }
    }

    @Test
    fun `accessors - vararg function keeps the type arguments of generic items`() = test {
        given {
            val itemType = groupBuilderName.parameterizedBy(STRING)
            val param = GroupPropSchema(
                "test", LIST.parameterizedBy(itemType), groupBuilderName,
                builderTypeArguments = listOf(STRING), builtTypeName = itemType
            )

            expect { true }
            whenever {
                param.accessors()[1].toString().contains("vararg items: test.TestObj<kotlin.String>")
            }
        }
    }

    @Test
    fun `accessors - withVararg false leaves only the block function`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName, withVararg = false)

            expect { listOf("block") }
            whenever { param.accessors().map { it.parameters.single().name } }
        }
    }

    @Test
    fun `accessors - block function uses the given builder class`() = test {
        given {
            val param = GroupPropSchema(
                "test", propTypeName, groupBuilderName, builderClassName = ClassName("test", "RenamedDslBuilder")
            )

            expect {
                """
                    |public fun test(block: test.RenamedDslBuilder.Group.() -> kotlin.Unit) {
                    |  this.test = test.RenamedDslBuilder.Group().apply(block).items()
                    |}
                """.trimMargin()
            }

            whenever { param.accessors().first().toString().trimIndent() }
        }
    }

    @Test
    fun `isCollection returns true`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName)
            expect { true }
            whenever { param.isCollection() }
        }
    }

    @Test
    fun `isMap returns false`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName)
            expect { false }
            whenever { param.isMap() }
        }
    }

    @Test
    fun `propertyValueReturn - nullable returns propName`() = test {
        given {
            val param = GroupPropSchema("test", propTypeName, groupBuilderName, nullableAssignment = true)
            expect { "test" }
            whenever { param.propertyValueReturn() }
        }
    }

    @Test
    fun `accessors - includes KDoc from docString`() = test {
        given {
            val metadata = PropertyAnnotationMetadata(docString = "The group of items")
            val param = GroupPropSchema("items", propTypeName, groupBuilderName, annotationMetadata = metadata)
            expect { true }
            whenever { param.accessors().first().toString().contains("The group of items") }
        }
    }

    @Test
    fun `accessors - no KDoc when no description`() = test {
        given {
            val param = GroupPropSchema("items", propTypeName, groupBuilderName)
            expect { false }
            whenever { param.accessors().first().toString().contains("/**") }
        }
    }

    class TestObj
}
