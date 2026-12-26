package eu.kanade.tachiyomi.extension.util

/**
 * SY-specific file.
 *
 * Index each private package once, preserving shared-first ordering and the existing
 * version selection policy. Multiple private entries for one package are not treated
 * as a unique private override.
 */
internal fun <T : Any> resolveExtensionPackages(
    sharedPackages: Sequence<T>,
    privatePackages: Sequence<T>,
    packageName: (T) -> String,
    select: (T?, T?) -> T?,
): List<T> {
    val privateList = privatePackages.toList()
    val privateByName = privateList.groupBy(packageName)
    return (sharedPackages + privateList.asSequence())
        .distinctBy(packageName)
        .mapNotNull { firstPackage ->
            select(firstPackage, privateByName[packageName(firstPackage)]?.singleOrNull())
        }
        .toList()
}
