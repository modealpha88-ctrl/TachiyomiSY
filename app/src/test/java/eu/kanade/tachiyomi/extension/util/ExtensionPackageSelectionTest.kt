package eu.kanade.tachiyomi.extension.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ExtensionPackageSelectionTest {
    private data class Package(val name: String, val version: Int, val shared: Boolean)

    private fun choose(first: Package?, second: Package?): Package? = when {
        first == null -> second
        second == null -> first
        first.version >= second.version -> first
        else -> second
    }

    @Test
    fun privateApksAreReadExactlyOnceEvenForLargeBatches() {
        var reads = 0
        val packages = (1..1000).asSequence().map {
            reads++
            Package("ext.$it", 1, false)
        }
        val resolved = resolveExtensionPackages(emptySequence(), packages, Package::name, ::choose)
        assertEquals(1000, reads)
        assertEquals(1000, resolved.size)
    }

    @Test
    fun higherVersionWinsAndSharedWinsTies() {
        val shared = sequenceOf(Package("a", 2, true), Package("b", 1, true))
        val private = sequenceOf(Package("a", 2, false), Package("b", 3, false), Package("c", 1, false))
        val result = resolveExtensionPackages(shared, private, Package::name, ::choose)
        assertEquals(listOf(Package("a", 2, true), Package("b", 3, false), Package("c", 1, false)), result)
    }

    @Test
    fun multiplePrivateEntriesDoNotOverrideSharedPackage() {
        val shared = Package("a", 1, true)
        val result = resolveExtensionPackages(
            sequenceOf(shared),
            sequenceOf(Package("a", 2, false), Package("a", 3, false)),
            Package::name,
            ::choose,
        )
        assertEquals(listOf(shared), result)
    }
}
