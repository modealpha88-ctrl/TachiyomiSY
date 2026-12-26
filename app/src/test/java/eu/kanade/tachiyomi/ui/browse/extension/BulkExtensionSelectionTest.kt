package eu.kanade.tachiyomi.ui.browse.extension

import eu.kanade.tachiyomi.extension.model.Extension
import mihon.domain.extension.model.ExtensionStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * SY-specific file
 */
class BulkExtensionSelectionTest {
    private val store = ExtensionStore(
        indexUrl = "https://example.org/index.json",
        name = "Example",
        badgeLabel = "Example",
        signingKey = "test",
        contact = ExtensionStore.Contact("https://example.org", null),
        isLegacy = false,
        extensionListUrl = null,
    )

    private fun row(pkgName: String) = Extension.Available(
        name = pkgName,
        pkgName = pkgName,
        versionName = "1.6.1",
        versionCode = 1,
        libVersion = 1.6,
        lang = "en",
        isNsfw = false,
        sources = emptyList(),
        apkUrl = "https://example.org/extension.apk",
        iconUrl = "https://example.org/icon.png",
        store = store,
    )

    @Test
    fun collapsesMultipleSourceRowsIntoOnePackage() {
        val packages = listOf(row("test.ext-100"), row("test.ext-200"), row("test.other-300"))
            .uniquePackagesForBulkInstall()
        assertEquals(listOf("test.ext", "test.other"), packages.map { it.pkgName })
    }

    @Test
    fun retainsActualPackageAndVersion() {
        val original = row("test.ext")
        assertEquals(listOf(original), listOf(original).uniquePackagesForBulkInstall())
    }

    @Test
    fun emptySelectionRemainsEmpty() {
        assertEquals(emptyList<Extension.Available>(), emptyList<Extension.Available>().uniquePackagesForBulkInstall())
    }
}
