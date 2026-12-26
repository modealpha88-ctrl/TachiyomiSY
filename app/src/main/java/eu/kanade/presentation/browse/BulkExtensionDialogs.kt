package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.ui.browse.extension.ExtensionsScreenModel
import tachiyomi.i18n.MR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * SY-specific file
 */
@Composable
fun <T : Extension> BulkExtensionSelectionDialog(
    extensions: List<T>,
    operation: ExtensionsScreenModel.BulkOperation,
    initialSelection: Set<String>,
    canStart: Boolean,
    onConfirm: (List<T>) -> Unit,
    onDismiss: () -> Unit,
) {
    val isInstall = operation == ExtensionsScreenModel.BulkOperation.Install
    var selection by remember { mutableStateOf(initialSelection.intersect(extensions.map { it.pkgName }.toSet())) }
    val selected = extensions.filter { it.pkgName in selection }
    val allSelected = extensions.isNotEmpty() && selected.size == extensions.size

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (isInstall) SYMR.strings.bulk_extension_install else SYMR.strings.bulk_extension_trust))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(
                        if (isInstall) SYMR.strings.bulk_extension_private_explanation else SYMR.strings.bulk_extension_trust_explanation,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!canStart) {
                    Text(stringResource(SYMR.strings.bulk_extension_busy))
                }
                if (extensions.isEmpty()) {
                    Text(stringResource(SYMR.strings.bulk_extension_empty))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(SYMR.strings.bulk_extension_selected, selected.size, extensions.size),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                selection = if (allSelected) emptySet() else extensions.map { it.pkgName }.toSet()
                            },
                        ) {
                            Text(stringResource(if (allSelected) SYMR.strings.bulk_extension_clear else MR.strings.action_select_all))
                        }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(extensions, key = { it.pkgName }) { extension ->
                            val checked = extension.pkgName in selection
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { value ->
                                            selection = if (value) selection + extension.pkgName else selection - extension.pkgName
                                        },
                                    )
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(extension.name, style = MaterialTheme.typography.bodyMedium)
                                    val subtitle = when (extension) {
                                        is Extension.Available -> "${extension.store.name} · ${extension.versionName}"
                                        is Extension.Untrusted -> "${extension.versionName} · ${extension.signatureHash}"
                                        else -> extension.versionName
                                    }
                                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canStart && selected.isNotEmpty(),
                onClick = { onConfirm(selected) },
            ) {
                Text(stringResource(if (isInstall) SYMR.strings.bulk_extension_approve_install else SYMR.strings.bulk_extension_approve_trust))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}

@Composable
fun BulkExtensionProgressDialog(
    progress: ExtensionsScreenModel.BulkProgress,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (progress.operation == ExtensionsScreenModel.BulkOperation.Install) {
                        SYMR.strings.bulk_extension_install
                    } else {
                        SYMR.strings.bulk_extension_trust
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    progress = { progress.completed.toFloat() / progress.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(
                        SYMR.strings.bulk_extension_progress,
                        progress.completed - progress.failures.size,
                        progress.failures.size,
                        progress.total - progress.completed,
                    ),
                )
                progress.currentName?.let { Text(it) }
                if (progress.stopRequested && progress.running) {
                    Text(stringResource(SYMR.strings.bulk_extension_stopping))
                }
                if (progress.failures.isNotEmpty()) {
                    Text(stringResource(SYMR.strings.bulk_extension_failed))
                    LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                        items(progress.failures) { name -> Text(name, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_close)) }
        },
        dismissButton = {
            if (progress.running) {
                TextButton(enabled = !progress.stopRequested, onClick = onStop) {
                    Text(stringResource(SYMR.strings.action_stop))
                }
            }
        },
    )
}
