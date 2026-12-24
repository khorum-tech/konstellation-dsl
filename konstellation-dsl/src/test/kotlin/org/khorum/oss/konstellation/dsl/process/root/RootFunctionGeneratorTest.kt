package org.khorum.oss.konstellation.dsl.process.root

import com.google.devtools.ksp.symbol.KSAnnotation
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSName
import com.google.devtools.ksp.symbol.KSTypeParameter
import com.google.devtools.ksp.symbol.KSTypeReference
import com.google.devtools.ksp.symbol.KSValueArgument
import com.google.devtools.ksp.symbol.Variance
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.khorum.oss.geordi.UnitSim
import org.khorum.oss.konstellation.dsl.domain.BuilderConfig
import org.khorum.oss.konstellation.dsl.utils.Logger
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RootFunctionGeneratorTest : UnitSim() {
    private val generator = DefaultRootFunctionGenerator()
    private val domain: KSClassDeclaration = mockk()

    @BeforeEach
    fun setup() {
        mockkStatic(KSClassDeclaration::toClassName)
        every { domain.toClassName() } returns ClassName("org.test", "StarShip")
        every { domain.typeParameters } returns emptyList()
        val simpleName: KSName = mockk()
        every { simpleName.asString() } returns "StarShip"
        every { domain.simpleName } returns simpleName
        val packageName: KSName = mockk()
        every { packageName.asString() } returns "org.test"
        every { domain.packageName } returns packageName
        every { domain.annotations } returns emptySequence()
        every { domain.docString } returns ""
    }

    @AfterEach
    fun teardown() {
        unmockkStatic(KSClassDeclaration::toClassName)
    }

    private fun builderConfig() = BuilderConfig(
        mapOf(
            "projectRootClasspath" to "org.test",
            "dslBuilderClasspath" to "org.test"
        ),
        Logger("RootFunctionGeneratorTest")
    )

    @Test
    fun `generate produces function with lowercase first char name`() = test {
        given {
            expect { "starShip" }
            whenever { generator.generate(domain, builderConfig()).name }
        }
    }

    @Test
    fun `generate function returns domain class type`() = test {
        given {
            expect { true }
            whenever { generator.generate(domain, builderConfig()).returnType.toString().contains("StarShip") }
        }
    }

    @Test
    fun `generate function has block parameter`() = test {
        given {
            expect { 1 }
            whenever { generator.generate(domain, builderConfig()).parameters.size }
        }
    }

    @Test
    fun `generate function body contains builder build`() = test {
        given {
            expect { true }
            whenever { generator.generate(domain, builderConfig()).body.toString().contains("builder.build()") }
        }
    }

    @Test
    fun `generate with customName uses custom name instead of class name`() = test {
        given {
            expect { true }
            whenever {
                // Call without customName first to satisfy @BeforeEach mock stubs
                generator.generate(domain, builderConfig())
                // Now verify customName overrides the generated function name
                generator.generate(domain, builderConfig(), "myCustomName").name == "myCustomName"
            }
        }
    }

    @Test
    fun `generate with null customName uses lowercase class name`() = test {
        given {
            expect { "starShip" }
            whenever { generator.generate(domain, builderConfig(), null).name }
        }
    }

    @Test
    fun `generate includes KDoc from domain docString`() = test {
        given {
            every { domain.docString } returns " A powerful starship\n"
            expect { true }
            whenever {
                generator.generate(domain, builderConfig()).toString().contains("A powerful starship")
            }
        }
    }

    @Test
    fun `generate without docString has no KDoc`() = test {
        given {
            every { domain.docString } returns ""
            expect { false }
            whenever {
                generator.generate(domain, builderConfig()).toString().contains("/**")
            }
        }
    }

    @Test
    fun `generate builds the default builder class name`() = test {
        given {
            expect { "org.test.StarShipDslBuilder" }
            whenever {
                generator.generate(domain, builderConfig()).body.toString()
                    .lineSequence().first().substringAfter("val builder = ").substringBefore("()")
            }
        }
    }

    @Test
    fun `generate uses the builder name set by GeneratedDsl name`() = test {
        given {
            every { domain.annotations } returns sequenceOf(generatedDslAnnotation("Vessel"))
            expect { true }
            whenever {
                val fn = generator.generate(domain, builderConfig())
                val text = fn.toString()
                fn.name == "starShip" &&
                    text.contains("org.test.VesselDslBuilder") &&
                    !text.contains("StarShipDslBuilder")
            }
        }
    }

    @Test
    fun `generate ignores a blank GeneratedDsl name`() = test {
        given {
            every { domain.annotations } returns sequenceOf(generatedDslAnnotation(" "))
            expect { true }
            whenever { generator.generate(domain, builderConfig()).toString().contains("org.test.StarShipDslBuilder") }
        }
    }

    @Test
    fun `generate declares the type parameters of a generic domain`() = test {
        given {
            val bound: KSTypeReference = mockk()
            val typeParameter: KSTypeParameter = mockk()
            val parameterName: KSName = mockk()
            every { parameterName.getShortName() } returns "T"
            every { typeParameter.name } returns parameterName
            every { typeParameter.variance } returns Variance.COVARIANT
            every { typeParameter.bounds } returns sequenceOf(bound)
            mockkStatic("com.squareup.kotlinpoet.ksp.KsTypesKt")
            io.mockk.every { bound.toTypeName(any()) } returns ClassName("org.test", "StarShip", "Type")
            every { domain.typeParameters } returns listOf(typeParameter)

            expect {
                """
                public fun <T : org.test.StarShip.Type> starShip(block: org.test.StarShipDslBuilder<T>.() -> kotlin.Unit): org.test.StarShip<T> {
                  val builder = org.test.StarShipDslBuilder<T>()
                  builder.block()
                  return builder.build()
                }
                """.trimIndent()
            }
            whenever {
                generator.generate(domain, builderConfig()).toString().trim()
                    .also { unmockkStatic("com.squareup.kotlinpoet.ksp.KsTypesKt") }
            }
        }
    }

    private fun generatedDslAnnotation(name: String): KSAnnotation {
        val ann: KSAnnotation = mockk()
        val shortName: KSName = mockk()
        every { shortName.asString() } returns "GeneratedDsl"
        every { ann.shortName } returns shortName
        val argName: KSName = mockk()
        every { argName.asString() } returns "name"
        val arg: KSValueArgument = mockk()
        every { arg.name } returns argName
        every { arg.value } returns name
        every { ann.arguments } returns listOf(arg)
        return ann
    }
}
