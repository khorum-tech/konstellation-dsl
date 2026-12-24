package org.khorum.oss.konstellation.generatetest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Regression tests for properties that aren't constructor parameters.
 *
 * The builder used to pass every property of the class to its constructor, so a property declared in
 * the class body produced code that didn't compile. The generated builders in this module compiling
 * is the core of the regression; the tests check what they expose and build.
 */
class ConstructorPropertyTest {

    private fun Class<*>.generatedFieldNames(): Set<String> =
        declaredFields.map { it.name }.filterNot { it.startsWith("$") }.toSet()

    @Test
    fun `body property with a fixed value stays out of the builder and keeps its value`() {
        val input = StringInputDslBuilder().apply {
            description = "Target environment"
            required()
        }.build()

        assertEquals("Target environment", input.description)
        assertEquals(true, input.required)
        assertNull(input.default)
        assertEquals(Input.Type.STRING, input.type)
        assertEquals("STRING: Target environment", input.label)
        assertEquals(
            setOf("description", "required", "default"),
            StringInputDslBuilder::class.java.generatedFieldNames()
        )
    }

    @Test
    fun `computed, delegated, lateinit and inherited properties stay out of the builder`() {
        val probe = ProbeDslBuilder().apply {
            id = "p1"
            seed = 4
            range = 10
        }.build()

        assertEquals("p1", probe.id)
        assertEquals(5, probe.seed)
        assertEquals(20, probe.doubled)
        assertEquals("base", probe.origin)
        assertEquals(setOf("id", "seed", "range"), ProbeDslBuilder::class.java.generatedFieldNames())
    }

    @Test
    fun `class without constructor parameters builds with an empty builder`() {
        assertEquals(30, HeartbeatDslBuilder().build().interval)
        assertFalse("interval" in HeartbeatDslBuilder::class.java.generatedFieldNames())
    }

    @Test
    fun `body property that a secondary constructor takes stays settable`() {
        val antenna = AntennaDslBuilder().apply {
            gain = 3
            band = "X"
        }.build()

        assertEquals("X", antenna.band)
    }
}
