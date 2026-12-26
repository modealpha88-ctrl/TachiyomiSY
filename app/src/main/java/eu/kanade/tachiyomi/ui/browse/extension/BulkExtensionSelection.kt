package eu.kanade.tachiyomi.ui.browse.extension

import eu.kanade.tachiyomi.extension.model.Extension

/**
 * SY-specific file
 *
 * A single extension can have multiple source rows with synthetic package IDs.
 */
internal fun List<Extension.Available>.uniquePackagesForBulkInstall(): List<Extension.Available> =
    map { it.copy(pkgName = it.pkgName.substringBefore('-')) }
        .distinctBy { it.pkgName }
