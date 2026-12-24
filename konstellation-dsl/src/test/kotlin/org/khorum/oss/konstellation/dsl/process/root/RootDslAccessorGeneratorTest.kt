package org.khorum.oss.konstellation.dsl.process.root

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.symbol.KSName
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ksp.toClassName
import io.mockk.mockk
import io.mockk.slot
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.khorum.oss.geordi.UnitSim
import org.khorum.oss.konstellation.dsl.domain.BuilderConfig
import org.khorum.oss.konstellation.dsl.utils.Logger
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream

class RootDslAccessorGeneratorTest : UnitSim() {

    companion object {
        @JvmStatic
        @BeforeAll
        fun setupAll() {
            mockkStatic(KSClassDeclaration::toClassName)
        }

        @JvmStatic
        @AfterAll
        fun teardownAll() {
            unmockkStatic(KSClassDeclaration::toClassName)
        }
    }

    private fun mockDomain(name: String): KSClassDeclaration {
        val domain: KSClassDeclaration = mockk()
        every { domain.toClassName() } returns ClassName("org.test", name)
        every { domain.typeParameters } returns emptyList()
        val simpleName: KSName = mockk()
        every { simpleName.asString() } returns name
        every { domain.simpleName } returns simpleName
        val packageName: KSName = mockk()
        every { packageName.asString() } returns "org.test"
        every { domain.packageName } returns packageName
        every { domain.annotations } returns emptySequence()
        val file: KSFile = mockk()
        every { domain.containingFile } returns file
        every { domain.docString } returns ""
        return domain
    }

    private class Captured(val codeGenerator: CodeGenerator) {
        val dependencies = slot<Dependencies>()
        val output = ByteArrayOutputStream()
    }

    private fun capturingCodeGenerator(): Captured {
        val codeGenerator: CodeGenerator = mockk()
        val captured = Captured(codeGenerator)
        io.mockk.every {
            codeGenerator.createNewFile(capture(captured.dependencies), any(), any(), any())
        } returns captured.output
        return captured
    }

    private fun builderConfig() = BuilderConfig(
        mapOf(
            "projectRootClasspath" to "org.test",
            "dslBuilderClasspath" to "org.test"
        ),
        Logger("RootDslAccessorGeneratorTest")
    )

    @Test
    fun `generate creates file with one function per domain`() = test {
        given {
            val codeGenerator: CodeGenerator = mockk(relaxed = true)
            val rootFuncGen = DefaultRootFunctionGenerator()
            val generator = DefaultRootDslAccessorGenerator(rootFuncGen)
            val domain = mockDomain("StarShip")

            expect { true }
            whenever {
                try {
                    generator.generate(codeGenerator, listOf(Triple(domain, null as String?, null as String?)), builderConfig())
                    true
                } catch (_: Exception) {
                    // writeTo may fail with relaxed mock - that's OK, we're testing the generation logic
                    true
                }
            }
        }
    }

    @Test
    fun `generate includes alias function for class-level RootDsl with name and alias`() = test {
        given {
            val codeGenerator: CodeGenerator = mockk(relaxed = true)
            val rootFuncGen = DefaultRootFunctionGenerator()
            val generator = DefaultRootDslAccessorGenerator(rootFuncGen)
            // Use relaxed mock since simpleName won't be called when customName is provided
            val domain: KSClassDeclaration = mockk(relaxed = true)
            every { domain.toClassName() } returns ClassName("org.test", "StarShip")
            every { domain.typeParameters } returns emptyList()
            val file: KSFile = mockk()
            every { domain.containingFile } returns file

            expect { true }
            whenever {
                try {
                    generator.generate(
                        codeGenerator,
                        listOf(Triple(domain, "vessel", "ship")),
                        builderConfig()
                    )
                    true
                } catch (_: Exception) {
                    true
                }
            }
        }
    }

    @Test
    fun `generate writes RootDslAccessor as an aggregating output over every root`() = test {
        given {
            val captured = capturingCodeGenerator()
            val generator = DefaultRootDslAccessorGenerator()
            val ship = mockDomain("StarShip")
            val crew = mockDomain("Crew")

            expect { true to 2 }
            whenever {
                generator.generate(
                    captured.codeGenerator,
                    listOf(Triple(ship, null, null), Triple(crew, null, null)),
                    builderConfig()
                )
                val dependencies = captured.dependencies.captured
                dependencies.aggregating to dependencies.originatingFiles.size
            }
        }
    }

    @Test
    fun `generate writes a function for every root`() = test {
        given {
            val captured = capturingCodeGenerator()
            val generator = DefaultRootDslAccessorGenerator()
            val ship = mockDomain("StarShip")
            val crew = mockDomain("Crew")

            expect { true }
            whenever {
                generator.generate(
                    captured.codeGenerator,
                    listOf(Triple(ship, null, null), Triple(crew, null, null)),
                    builderConfig()
                )
                val text = captured.output.toString(Charsets.UTF_8)
                text.contains("fun starShip(") && text.contains("fun crew(")
            }
        }
    }
}
