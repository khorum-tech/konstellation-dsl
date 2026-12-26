package org.khorum.oss.konstellation.generatetest

import org.khorum.oss.geordi.UnitSim
import org.khorum.oss.konstellation.generatetest.nested.ShieldEmitter
import org.junit.jupiter.api.Test

/**
 * Tests for @GeneratedDsl(name=...) custom builder naming.
 * ShieldConfig uses @GeneratedDsl(name = "Shield"), so the builder is ShieldDslBuilder.
 */
class GeneratedDslNameTest : UnitSim() {

    @Test
    fun `GeneratedDsl name - custom builder name produces correct instance`() = test {
        given {
            expect {
                ShieldConfig(
                    frequency = 257.4,
                    strength = 100,
                    modulation = "rotating"
                )
            }

            // ShieldDslBuilder is generated from @GeneratedDsl(name = "Shield")
            whenever {
                val builder = ShieldDslBuilder()
                builder.frequency = 257.4
                builder.modulation = "rotating"
                // strength defaults to 100 via @DefaultValue("100")
                builder.build()
            }
        }
    }

    @Test
    fun `GeneratedDsl name - default value applies for strength`() = test {
        given {
            expect {
                ShieldConfig(
                    frequency = 100.0,
                    strength = 100
                )
            }

            whenever {
                val builder = ShieldDslBuilder()
                builder.frequency = 100.0
                // strength not set — uses @DefaultValue("100") = 100
                builder.build()
            }
        }
    }

    @Test
    fun `GeneratedDsl name - custom strength overrides default`() = test {
        given {
            expect {
                ShieldConfig(
                    frequency = 100.0,
                    strength = 50,
                    modulation = null
                )
            }

            whenever {
                val builder = ShieldDslBuilder()
                builder.frequency = 100.0
                builder.strength = 50
                builder.build()
            }
        }
    }

    @Test
    fun `GeneratedDsl name - a class that uses the renamed one builds it with the renamed builder`() = test {
        given {
            expect {
                ShieldGrid(
                    primary = ShieldConfig(frequency = 1.0),
                    backups = listOf(ShieldConfig(frequency = 2.0), ShieldConfig(frequency = 3.0)),
                    byDeck = mapOf("bridge" to ShieldConfig(frequency = 4.0))
                )
            }

            whenever {
                shieldGrid {
                    primary { frequency = 1.0 }
                    backups {
                        shieldConfig { frequency = 2.0 }
                        add(ShieldConfig(frequency = 3.0))
                    }
                    byDeck {
                        shieldConfig("bridge") { frequency = 4.0 }
                    }
                }
            }
        }
    }

    @Test
    fun `GeneratedDsl name - renamed generic builder from another package`() = test {
        given {
            expect {
                ShieldGrid(
                    emitter = ShieldEmitter(1),
                    emitters = listOf(ShieldEmitter(2)),
                    emittersByDeck = mapOf("bridge" to ShieldEmitter(3))
                )
            }

            whenever {
                shieldGrid {
                    emitter { output = 1 }
                    emitters { shieldEmitter { output = 2 } }
                    emittersByDeck { shieldEmitter("bridge") { output = 3 } }
                }
            }
        }
    }
}
