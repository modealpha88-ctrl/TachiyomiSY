package eu.kanade.tachiyomi.ui.browse.extension

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.browse.BulkExtensionProgressDialog
import eu.kanade.presentation.browse.BulkExtensionSelectionDialog
import eu.kanade.presentation.browse.ExtensionScreen
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.TabContent
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoresScreen
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.ui.browse.extension.details.ExtensionDetailsScreen
import eu.kanade.tachiyomi.ui.webview.WebViewScreen
import eu.kanade.tachiyomi.util.system.isPackageInstalled
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun extensionsTab(
    extensionsScreenModel: ExtensionsScreenModel,
): TabContent {
    val navigator = LocalNavigator.currentOrThrow
    val context = LocalContext.current

    val state by extensionsScreenModel.state.collectAsState()
    var privateExtensionToUninstall by remember { mutableStateOf<Extension?>(null) }
    // SY -->
    var bulkOperation by remember { mutableStateOf<ExtensionsScreenModel.BulkOperation?>(null) }
    var initialSelection by remember { mutableStateOf(emptySet<String>()) }
    var showBulkProgress by remember { mutableStateOf(false) }
    // SY <--

    return TabContent(
        titleRes = MR.strings.label_extensions,
        badgeNumber = state.updates.takeIf { it > 0 },
        searchEnabled = true,
        actions = listOf(
            // SY -->
            AppBar.OverflowAction(
                title = stringResource(SYMR.strings.bulk_extension_install),
                onClick = {
                    initialSelection = emptySet()
                    bulkOperation = ExtensionsScreenModel.BulkOperation.Install
                },
            ),
            AppBar.OverflowAction(
                title = stringResource(SYMR.strings.bulk_extension_trust),
                onClick = {
                    initialSelection = emptySet()
                    bulkOperation = ExtensionsScreenModel.BulkOperation.Trust
                },
            ),
            // SY <--
            AppBar.OverflowAction(
                title = stringResource(MR.strings.action_filter),
                onClick = { navigator.push(ExtensionFilterScreen()) },
            ),
            AppBar.OverflowAction(
                title = stringResource(MR.strings.extensionStores),
                onClick = { navigator.push(ExtensionStoresScreen()) },
            ),
        ) + if (state.bulkProgress != null) {
            listOf(
                AppBar.OverflowAction(
                    title = stringResource(SYMR.strings.bulk_extension_status),
                    onClick = { showBulkProgress = true },
                ),
            )
        } else {
            emptyList()
        },
        content = { contentPadding, _ ->
            BackHandler(enabled = state.searchQuery != null) {
                extensionsScreenModel.search(null)
            }

            ExtensionScreen(
                state = state,
                contentPadding = contentPadding,
                searchQuery = state.searchQuery,
                onLongClickItem = { extension ->
                    when (extension) {
                        // SY -->
                        is Extension.Available -> {
                            initialSelection = setOf(extension.pkgName.substringBefore('-'))
                            bulkOperation = ExtensionsScreenModel.BulkOperation.Install
                        }
                        // SY <--
                        else -> {
                            if (context.isPackageInstalled(extension.pkgName)) {
                                extensionsScreenModel.uninstallExtension(extension)
                            } else {
                                privateExtensionToUninstall = extension
                            }
                        }
                    }
                },
                onClickItemCancel = extensionsScreenModel::cancelInstallUpdateExtension,
                onClickUpdateAll = extensionsScreenModel::updateAllExtensions,
                onOpenWebView = { extension ->
                    extension.sources.getOrNull(0)?.let {
                        navigator.push(
                            WebViewScreen(
                                url = it.baseUrl,
                                initialTitle = it.name,
                                sourceId = it.id,
                            ),
                        )
                    }
                },
                onInstallExtension = extensionsScreenModel::installExtension,
                onOpenExtension = { navigator.push(ExtensionDetailsScreen(it.pkgName)) },
                onTrustExtension = { extensionsScreenModel.trustExtension(it) },
                onUninstallExtension = { extensionsScreenModel.uninstallExtension(it) },
                onUpdateExtension = extensionsScreenModel::updateExtension,
                onRefresh = extensionsScreenModel::findAvailableExtensions,
            )

            // SY -->
            val canStartBulk = state.bulkProgress?.running != true &&
                state.items.values.flatten().none { !it.installStep.isCompleted() }
            bulkOperation?.let { operation ->
                val items = state.items.values.flatten().map { it.extension }
                if (operation == ExtensionsScreenModel.BulkOperation.Install) {
                    val available = items.filterIsInstance<Extension.Available>()
                        .uniquePackagesForBulkInstall()
                    BulkExtensionSelectionDialog(
                        extensions = available,
                        operation = operation,
                        initialSelection = initialSelection,
                        canStart = canStartBulk,
                        onConfirm = {
                            extensionsScreenModel.bulkInstall(it)
                            bulkOperation = null
                            showBulkProgress = true
                        },
                        onDismiss = { bulkOperation = null },
                    )
                } else {
                    BulkExtensionSelectionDialog(
                        extensions = items.filterIsInstance<Extension.Untrusted>(),
                        operation = operation,
                        initialSelection = emptySet(),
                        canStart = canStartBulk,
                        onConfirm = {
                            extensionsScreenModel.bulkTrust(it)
                            bulkOperation = null
                            showBulkProgress = true
                        },
                        onDismiss = { bulkOperation = null },
                    )
                }
            }
            if (showBulkProgress) {
                state.bulkProgress?.let { progress ->
                    BulkExtensionProgressDialog(
                        progress = progress,
                        onStop = extensionsScreenModel::stopBulk,
                        onDismiss = {
                            showBulkProgress = false
                            extensionsScreenModel.clearBulkProgress()
                        },
                    )
                }
            }
            // SY <--

            privateExtensionToUninstall?.let { extension ->
                ExtensionUninstallConfirmation(
                    extensionName = extension.name,
                    onClickConfirm = {
                        extensionsScreenModel.uninstallExtension(extension)
                    },
                    onDismissRequest = {
                        privateExtensionToUninstall = null
                    },
                )
            }
        },
    )
}

@Composable
private fun ExtensionUninstallConfirmation(
    extensionName: String,
    onClickConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        title = {
            Text(text = stringResource(MR.strings.ext_confirm_remove))
        },
        text = {
            Text(text = stringResource(MR.strings.remove_private_extension_message, extensionName))
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onClickConfirm()
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.ext_remove))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        onDismissRequest = onDismissRequest,
    )
}
