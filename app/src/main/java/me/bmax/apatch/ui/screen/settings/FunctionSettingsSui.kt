package me.bmax.apatch.ui.screen.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.sui.SuiStatus
import me.bmax.apatch.sui.SuiUiState
import me.bmax.apatch.ui.component.SegmentedColumnScope
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem

/**
 * Sui is a Zygisk module, so its switch stays disabled until apd reports a usable provider.
 * The permission UI itself stays Sui's own; these rows only own install, enable and diagnosis.
 *
 * The caller owns the Sui store, so these rows are rebuilt with fresh state whenever the
 * store changes; reading the store inside the column content would leave the item list stale.
 */
internal fun SegmentedColumnScope.functionSuiItems(
    state: SuiUiState,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onRepair: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val status = state.status
    val actionable = status != null && !state.readError && !state.busy

    item(key = "function_sui") {
        val notInstalled = stringResource(R.string.sui_not_installed)
        val stateText = status?.let { stringResource(suiStateRes(it)) }
        val reasonText = status?.let { it.reasonRes()?.let { res -> stringResource(res, it.detail) } }
        val zygiskText = status?.let { stringResource(zygiskStateRes(it)) }.orEmpty()
        val summary = when {
            state.busy -> stringResource(R.string.sui_loading)
            state.readError || status == null -> stringResource(R.string.sui_read_error)
            else -> listOfNotNull(
                stateText,
                reasonText,
                stringResource(R.string.sui_dependency, zygiskText),
            ).joinToString("\n")
        }
        SegmentedSwitchItem(
            icon = Icons.Filled.WaterDrop,
            title = stringResource(R.string.sui_title),
            summary = summary.ifBlank { notInstalled },
            checked = status?.selected == true,
            enabled = actionable && status.conflicts.isEmpty(),
            onCheckedChange = { wanted ->
                if (wanted) onEnable() else onDisable()
            },
        )
    }

    if (status == null) return

    if (status.installed) {
        item(key = "function_sui_manage") {
            SegmentedNavigationItem(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                title = stringResource(R.string.sui_manage),
                summary = stringResource(R.string.sui_manage_summary),
                enabled = !state.busy,
                onClick = onOpenPermissions,
            )
        }
    }

    if (status.needsDiagnostics) {
        item(key = "sui_diag_injection") {
            SegmentedPreferenceItem(
                icon = Icons.Filled.Extension,
                title = stringResource(R.string.sui_diag_injection),
                summary = stringResource(zygiskStateRes(status)),
            )
        }
        item(key = "sui_diag_payload") {
            val payload = when {
                !status.installed -> stringResource(R.string.sui_diag_payload_absent)
                status.payloadCurrent -> stringResource(R.string.sui_diag_payload_ok)
                else -> stringResource(R.string.sui_diag_payload_stale)
            }
            SegmentedPreferenceItem(
                icon = Icons.Filled.Download,
                title = stringResource(R.string.sui_diag_payload),
                summary = "$payload · ${status.payloadVersion.ifBlank { DEFAULT_VERSION }}",
            )
        }
        item(key = "sui_diag_daemons") {
            SegmentedPreferenceItem(
                icon = Icons.Filled.Memory,
                title = stringResource(R.string.sui_diag_daemons),
                summary = stringResource(
                    if (status.daemonHealthy) R.string.sui_diag_daemons_ok
                    else R.string.sui_diag_daemons_stopped,
                ),
            )
        }
        if (status.conflicts.isNotEmpty()) {
            item(key = "sui_diag_conflicts") {
                SegmentedPreferenceItem(
                    icon = Icons.Filled.Warning,
                    title = stringResource(R.string.sui_diag_conflicts),
                    summary = status.conflicts.joinToString(),
                )
            }
        }
        state.managementAvailable?.let { available ->
            item(key = "sui_diag_management") {
                SegmentedPreferenceItem(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = stringResource(R.string.sui_diag_management),
                    summary = stringResource(
                        if (available) R.string.sui_management_ok
                        else R.string.sui_management_unavailable,
                    ),
                )
            }
        }
        if (!status.installed || !status.payloadCurrent) {
            item(key = "sui_repair") {
                SegmentedNavigationItem(
                    icon = Icons.Filled.Build,
                    title = stringResource(R.string.sui_repair),
                    summary = stringResource(R.string.sui_repair_summary),
                    enabled = !state.busy,
                    onClick = onRepair,
                )
            }
        }
    }
}

private const val DEFAULT_VERSION = "-"

@StringRes
internal fun suiStateRes(status: SuiStatus): Int = when (status.state) {
    SuiStatus.STATE_ENABLED -> R.string.sui_state_enabled
    SuiStatus.STATE_PENDING_REBOOT -> R.string.sui_state_pending
    SuiStatus.STATE_EXTERNAL_UNVERIFIED -> R.string.sui_state_external
    SuiStatus.STATE_UNAVAILABLE -> R.string.sui_state_unavailable
    SuiStatus.STATE_ERROR -> R.string.sui_state_error
    else -> R.string.sui_state_disabled
}

@StringRes
private fun SuiStatus.reasonRes(): Int? = when (reason) {
    "zygisk_disabled" -> R.string.sui_reason_zygisk_disabled
    "zygisk_engine_missing" -> R.string.sui_reason_zygisk_engine_missing
    "zygisk_startup_protection" -> R.string.sui_reason_zygisk_startup
    "zygisk_injection_failed" -> R.string.sui_reason_injection_failed
    "conflict_existing_sui" -> R.string.sui_reason_conflict
    "payload_missing" -> R.string.sui_reason_payload_missing
    "module_disabled" -> R.string.sui_reason_module_disabled
    "enabled_externally" -> R.string.sui_reason_enabled_externally
    "not_installed" -> null
    else -> R.string.sui_reason_unknown.takeIf { state == SuiStatus.STATE_ERROR }
}

@StringRes
internal fun zygiskStateRes(status: SuiStatus): Int = when {
    status.externalProviders.isNotEmpty() -> R.string.sui_zygisk_external
    !status.zygiskEnabled || !status.engineAvailable -> R.string.sui_zygisk_disabled
    status.injectionState == "injected" -> R.string.sui_zygisk_injected
    else -> R.string.sui_zygisk_pending
}
