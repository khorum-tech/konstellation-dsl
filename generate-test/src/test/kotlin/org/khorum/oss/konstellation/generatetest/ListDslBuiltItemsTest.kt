package org.khorum.oss.konstellation.generatetest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.khorum.oss.konstellation.crossmoduletest.CrossModuleEnvelope

/**
 * Tests for lists whose items have a generated builder: the block form, already-built items passed
 * as varargs, and `add(item)` inside the block.
 */
class ListDslBuiltItemsTest {

    @Test
    fun `block form builds the items in place`() {
        val hold = cargoHold {
            containers {
                cargoContainer { label = "tools" }
                cargoContainer { label = "food" }
            }
        }

        assertEquals(listOf(CargoContainer("tools"), CargoContainer("food")), hold.containers)
    }

    @Test
    fun `vararg form takes items built before`() {
        val cargoContainer = cargoContainer { label = "tools" }

        val hold = cargoHold {
            containers(cargoContainer)
            spares(cargoContainer, CargoContainer("food"))
        }

        assertEquals(listOf(cargoContainer), hold.containers)
        assertEquals(listOf(cargoContainer, CargoContainer("food")), hold.spares)
    }

    @Test
    fun `add puts a built item in the block, in order with the ones built there`() {
        val cargoContainer = cargoContainer { label = "tools" }

        val hold = cargoHold {
            containers {
                cargoContainer { label = "food" }
                add(cargoContainer)
                cargoContainer { label = "water" }
            }
        }

        assertEquals(listOf("food", "tools", "water"), hold.containers.map { it.label })
    }

    @Test
    fun `ListDsl transformations and size limits apply to built items`() {
        val container = CargoContainer("tools")

        assertEquals(listOf(container), cargoHold { containers(container, container) }.containers)
        assertThrows(IllegalArgumentException::class.java) {
            cargoHold { containers(*Array(4) { CargoContainer("$it") }) }
        }
    }

    @Test
    fun `alias gets the vararg form too`() {
        val container = CargoContainer("tools")

        assertEquals(listOf(container), cargoHold { freight(container) }.containers)
    }

    @Test
    fun `withVararg false leaves out only the vararg form`() {
        val parameterTypes = CargoHoldDslBuilder::class.java.methods
            .filter { it.name == "sealed" }
            .map { it.parameterTypes.single() }

        assertEquals(listOf<Class<*>>(Function1::class.java), parameterTypes)

        val container = CargoContainer("tools")
        val hold = cargoHold {
            containers(container)
            sealed { add(container) }
        }
        assertEquals(listOf(container), hold.sealed)
    }

    @Test
    fun `generic items keep their type argument`() {
        val published: RepositoryDispatch<ReleaseType> = repositoryDispatch { types(ReleaseType.PUBLISHED) }
        val created: RepositoryDispatch<ReleaseType> = repositoryDispatch { types(ReleaseType.CREATED) }

        val varargs = workflow { events(published, created) }
        val block = workflow {
            events {
                add(published)
                repositoryDispatch { types(ReleaseType.CREATED) }
            }
        }
        val passedOn: Relay<ReleaseType> = relay {
            primary { types(ReleaseType.PUBLISHED) }
            backups(created)
        }

        assertEquals(listOf(published, created), varargs.events)
        assertEquals(listOf(published.types, created.types), block.events?.map { it.types })
        assertEquals(listOf(created), passedOn.backups)
    }

    @Test
    fun `star projected items take any type argument as varargs`() {
        val release: RepositoryDispatch<ReleaseType> = repositoryDispatch { types(ReleaseType.PUBLISHED) }
        val deploy: RepositoryDispatch<DeployType> = repositoryDispatch { types(DeployType.STAGING) }

        assertEquals(listOf(release, deploy), workflow { anyEvents(release, deploy) }.anyEvents)
    }

    @Test
    fun `items from another module work`() {
        val envelope = CrossModuleEnvelope(payload = ReleaseType.PUBLISHED)

        assertEquals(listOf(envelope), workflow { envelopes(envelope) }.envelopes)
        assertEquals(listOf(envelope), workflow { envelopes { add(envelope) } }.envelopes)
    }
}
