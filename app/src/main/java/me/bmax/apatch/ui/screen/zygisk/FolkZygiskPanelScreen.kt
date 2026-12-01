package me.bmax.apatch.ui.screen.zygisk

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.SegmentedSection
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.zygisk.FolkZygiskStatus
import me.bmax.apatch.zygisk.FolkZygiskStore
import me.bmax.apatch.zygisk.PanelAction
import me.bmax.apatch.zygisk.Phase
import me.bmax.apatch.zygisk.failureHint
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun FolkZygiskPanelScreen(navigator: DestinationsNavigator) {
    val state by FolkZygiskStore.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val confirm = rememberConfirmDialog()
    val snackbar = LocalSnackbarHost.current

    LaunchedEffect(Unit) { FolkZygiskStore.refresh() }

    val unknown = stringResource(R.string.folkzygisk_unknown)
    val status = state.status
    val panel = state.panel

    FolkSettingsScaffold(
        title = stringResource(R.string.settings_folk_zygisk),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackbar,
        actions = {
            TextButton(onClick = { scope.launch { FolkZygiskStore.refresh() } }, enabled = !state.busy) {
                Text(stringResource(R.string.folkzygisk_refresh))
            }
        },
    ) {
        item(key = "folkzygisk_status") {
          SegmentedSection {
            SegmentedColumn {
                item {
                    val phase = panel?.phase
                    val hint = when (phase) {
                        Phase.External -> stringResource(phase.hint, status?.externalProviders.orEmpty().joinToString())
                        Phase.Protected -> stringResource(phase.hint, status?.startupFailures ?: 0)
                        null -> stringResource(
                            if (state.readError) R.string.folkzygisk_read_error else R.string.folkzygisk_loading,
                        )
                        else -> stringResource(phase.hint)
                    }
                    val lines = listOfNotNull(
                        hint,
                        state.checked?.let {
                            stringResource(R.string.fz_checked, DateFormat.getDateTimeInstance().format(Date(it)))
                        },
                        status?.takeIf {
                            !state.readError && (it.startupBlocked || it.startupFailures > 0 || it.startupFailureCode != null)
                        }?.let {
                            stringResource(R.string.fz_failures, it.startupFailures, it.startupFailureCode ?: unknown)
                        },
                        status?.startupFailureCode?.takeUnless { state.readError }?.let { stringResource(failureHint(it)) },
                        state.message?.let { stringResource(it) },
                    )
                    SegmentedPreferenceItem(
                        icon = Icons.Filled.Code,
                        title = stringResource(phase?.title ?: R.string.folkzygisk_unverified),
                        summary = lines.joinToString("\n"),
                    )
                }
            }
          }
        }

        if (panel != null && status != null) {
            item(key = "folkzygisk_abis") {
              SegmentedSection {
                SegmentedColumn {
                    for (abi in panel.abis) {
                        item {
                            SegmentedPreferenceItem(
                                icon = Icons.Filled.Memory,
                                title = stringResource(R.string.fz_abi, abi.bits),
                                summary = listOfNotNull(
                                    stringResource(abi.label),
                                    abi.reason,
                                    stringResource(
                                        R.string.fz_pids,
                                        abi.daemonPid?.toString() ?: unknown,
                                        abi.zygotePid?.toString() ?: unknown,
                                    ),
                                ).joinToString("\n"),
                            )
                        }
                    }
                }
              }
            }

            item(key = "folkzygisk_engine") {
              SegmentedSection {
                SegmentedColumn {
                    item {
                        SegmentedPreferenceItem(
                            icon = Icons.Filled.Tag,
                            title = stringResource(R.string.folkzygisk_engine_version),
                            summary = status.engineVersion ?: unknown,
                        )
                    }
                    item {
                        SegmentedPreferenceItem(
                            icon = Icons.Filled.FolderOpen,
                            title = stringResource(R.string.fz_asset),
                            summary = when (status.matchesAssets) {
                                true -> stringResource(R.string.fz_match)
                                false -> stringResource(R.string.fz_update)
                                null -> unknown
                            },
                        )
                    }
                    item {
                        SegmentedPreferenceItem(
                            icon = Icons.Filled.RestartAlt,
                            title = stringResource(
                                if (status.enabled) R.string.folkzygisk_next_enabled
                                else R.string.folkzygisk_next_disabled,
                            ),
                            summary = if (status.pendingRestart || status.rebootRequired == true) {
                                stringResource(R.string.folkzygisk_reboot_required)
                            } else {
                                null
                            },
                        )
                    }
                }
              }
            }

            item(key = "folkzygisk_modules") {
              SegmentedSection(title = stringResource(R.string.module)) {
                SegmentedColumn {
                    if (panel.modules.isEmpty()) {
                        item {
                            SegmentedPreferenceItem(
                                icon = Icons.Filled.Extension,
                                title = stringResource(R.string.settings_folk_zygisk),
                                summary = stringResource(R.string.fz_no_modules),
                            )
                        }
                    } else {
                        for (module in panel.modules) {
                            item {
                                SegmentedPreferenceItem(
                                    icon = Icons.Filled.Extension,
                                    title = module.title,
                                    summary = stringResource(R.string.fz_module_bits, module.abis),
                                )
                            }
                        }
                    }
                }
              }
            }

            if (panel.actions.isNotEmpty()) {
                item(key = "folkzygisk_actions") {
                  SegmentedSection(title = stringResource(R.string.folkzygisk_actions)) {
                    SegmentedColumn {
                        for (action in panel.actions) {
                            item {
                                val title = stringResource(action.title)
                                val hint = stringResource(action.consequence)
                                SegmentedPreferenceItem(
                                    icon = action.icon,
                                    title = title,
                                    summary = hint,
                                    enabled = !state.busy,
                                    onClick = {
                                        scope.launch {
                                            if (confirm.awaitConfirm(title = title, content = hint) is ConfirmResult.Confirmed) {
                                                FolkZygiskStore.refresh(action)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                  }
                }
            }

            item(key = "folkzygisk_diagnostics") {
              SegmentedSection {
                SegmentedColumn {
                    item {
                        SegmentedPreferenceItem(
                            icon = Icons.Filled.ContentCopy,
                            title = stringResource(R.string.fz_copy),
                            summary = stringResource(R.string.fz_copy_hint),
                            onClick = {
                                val clipboard = context.getSystemService(ClipboardManager::class.java)
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("JSON", sanitized(status).toString(2)),
                                )
                                Toast.makeText(context, R.string.fz_copy_done, Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                }
              }
            }
        }
    }
}

internal fun sanitized(s: FolkZygiskStatus) = JSONObject().apply {
    put("schema_version", 1)
    put("enabled", s.enabled)
    put("engine_available", s.engineAvailable)
    put("injection_state", s.injectionState)
    put("startup_blocked", s.startupBlocked)
    put("startup_failures", s.startupFailures)
    put("reboot_required", s.rebootRequired ?: JSONObject.NULL)
    put("startup_failure_code", s.startupFailureCode ?: JSONObject.NULL)
    put("external_provider_count", s.externalProviders.size)
    put(
        "abis",
        s.runtime?.let {
            JSONObject().apply {
                for ((bits, abi) in it.abis) {
                    put(
                        bits,
                        JSONObject()
                            .put("supported", abi.supported)
                            .put("injected", abi.injected)
                            .put("daemon_running", abi.daemonRunning),
                    )
                }
            }
        } ?: JSONObject.NULL,
    )
}
