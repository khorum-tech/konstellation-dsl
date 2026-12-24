package org.khorum.oss.konstellation.generatetest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * Regression tests for `@GeneratedDsl` on classes with type parameters.
 *
 * The generator used to drop the type parameters, so the builder used `T` without declaring it and
 * the generated code didn't compile. This file and the domains it uses compiling is already the
 * core of the regression; the explicit types below pin the generated signatures.
 */
class GenericDslTest {

    @Test
    fun `root function keeps the type parameter and infers it from the block`() {
        val dispatch: RepositoryDispatch<ReleaseType> = repositoryDispatch {
            types(ReleaseType.PUBLISHED, ReleaseType.CREATED)
        }

        assertEquals(listOf(ReleaseType.PUBLISHED, ReleaseType.CREATED), dispatch.types)
    }

    @Test
    fun `root function infers the type parameter without a declared result type`() {
        val dispatch = repositoryDispatch { types(ReleaseType.CREATED) }

        val types: List<ReleaseType>? = dispatch.types
        assertEquals(listOf(ReleaseType.CREATED), types)
    }

    @Test
    fun `root function takes an explicit type argument when nothing in the block fixes it`() {
        assertNull(repositoryDispatch<ReleaseType> { }.types)
    }

    @Test
    fun `builder is generic and builds the generic domain`() {
        val builder: DslBuilder<RepositoryDispatch<ReleaseType>> = RepositoryDispatchDslBuilder<ReleaseType>()
            .apply { types { add(ReleaseType.PUBLISHED) } }

        assertEquals(listOf(ReleaseType.PUBLISHED), builder.build().types)
    }

    @Test
    fun `scope aliases carry the type parameters`() {
        val scope: RepositoryDispatchDslBuilderScope<ReleaseType> = { types(ReleaseType.PUBLISHED) }
        val group: RepositoryDispatchDslBuilderGroupScope<ReleaseType> = { repositoryDispatch(scope) }
        val mapGroup: RepositoryDispatchDslBuilderMapGroupScope<String, ReleaseType> =
            { repositoryDispatch("release", scope) }

        val list = RepositoryDispatchDslBuilder.Group<ReleaseType>().apply(group).items()
        val map = RepositoryDispatchDslBuilder.MapGroup<String, ReleaseType>().apply(mapGroup).items()

        assertEquals(listOf(ReleaseType.PUBLISHED), list?.single()?.types)
        assertEquals(listOf(ReleaseType.PUBLISHED), map["release"]?.types)
    }

    @Test
    fun `nested generic DSL properties use the declared type argument`() {
        val result = workflow {
            exact { types(ReleaseType.PUBLISHED) }
            produced { types(ReleaseType.CREATED) }
            events {
                repositoryDispatch { types(ReleaseType.PUBLISHED) }
                repositoryDispatch { types(ReleaseType.CREATED) }
            }
            eventsByName {
                repositoryDispatch("release") { types(ReleaseType.PUBLISHED) }
            }
            crate { content = listOf("a", "b") }
        }

        assertEquals(listOf(ReleaseType.PUBLISHED), result.exact?.types)
        assertEquals(listOf(ReleaseType.CREATED), result.produced?.types)
        assertEquals(
            listOf(listOf(ReleaseType.PUBLISHED), listOf(ReleaseType.CREATED)),
            result.events?.map { it.types }
        )
        assertEquals(listOf(ReleaseType.PUBLISHED), result.eventsByName?.get("release")?.types)
        assertEquals(listOf("a", "b"), result.crate?.content)
    }

    @Test
    fun `star projected DSL properties accept anything within the bound`() {
        val result = workflow {
            anyType { types(ReleaseType.PUBLISHED, DeployType.STAGING) }
            anyEvents {
                repositoryDispatch { types(ReleaseType.PUBLISHED) }
                repositoryDispatch { types(DeployType.STAGING) }
            }
            anyEventsByName {
                repositoryDispatch("deploy") { types(DeployType.STAGING) }
            }
            anyCrate { content = 1 }
        }

        assertEquals(listOf(ReleaseType.PUBLISHED, DeployType.STAGING), result.anyType?.types)
        assertEquals(2, result.anyEvents?.size)
        assertEquals(listOf(DeployType.STAGING), result.anyEventsByName?.get("deploy")?.types)
        assertEquals(1, result.anyCrate?.content)
    }

    @Test
    fun `star projections without a stand-in type stay plain properties`() {
        val ranking = Ranking("a", listOf("b"))
        val result = workflow {
            anyRanking = ranking
            anyRankings(ranking)
            anyRankingsByName("letters" to ranking)
        }

        assertEquals(ranking, result.anyRanking)
        assertEquals(listOf(ranking), result.anyRankings)
        assertEquals(ranking, result.anyRankingsByName?.get("letters"))
    }

    @Test
    fun `generic DSL class from another module gets its builder`() {
        val result = workflow {
            envelope {
                payload = ReleaseType.PUBLISHED
                label = "one"
            }
            envelopes {
                crossModuleEnvelope { payload = ReleaseType.CREATED }
            }
        }

        assertEquals(ReleaseType.PUBLISHED, result.envelope?.payload)
        assertEquals("one", result.envelope?.label)
        assertEquals(ReleaseType.CREATED, result.envelopes?.single()?.payload)
    }

    @Test
    fun `type parameter is passed on to a nested generic DSL class`() {
        val result: Relay<ReleaseType> = relay {
            primary { types(ReleaseType.PUBLISHED) }
            backups { repositoryDispatch { types(ReleaseType.CREATED) } }
        }

        assertEquals(listOf(ReleaseType.PUBLISHED), result.primary.types)
        assertEquals(listOf(ReleaseType.CREATED), result.backups?.single()?.types)
    }

    @Test
    fun `several type parameters work, also when one is named like the map key`() {
        val manifest: CargoManifest<String, Int, List<Int>> = manifest {
            entries("crates" to 3)
            ranked = listOf(3, 1)
        }
        val byDeck = CargoManifestDslBuilder.MapGroup<Char, String, Int, List<Int>>()
            .apply { cargoManifest('A') { entries("barrels" to 2) } }
            .items()

        assertEquals(mapOf("crates" to 3), manifest.entries)
        assertEquals(listOf(3, 1), manifest.ranked)
        assertEquals(mapOf("barrels" to 2), byDeck['A']?.entries)
    }

    @Test
    fun `required property of the type parameter is still checked`() {
        val ranking = RankingDslBuilder<String>().apply { top = "first" }.build()

        assertEquals("first", ranking.top)
        assertThrows(IllegalArgumentException::class.java) { RankingDslBuilder<String>().build() }
    }
}
