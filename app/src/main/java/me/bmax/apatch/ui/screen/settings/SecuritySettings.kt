package me.bmax.apatch.ui.screen.settings

import androidx.biometric.BiometricPrompt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSection
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.util.APatchKeyHelper
import me.bmax.apatch.ui.component.folk.ExpressiveConfirmDialog
import androidx.compose.material.icons.outlined.*

@Composable
fun SecuritySettingsContent(
    snackBarHost: SnackbarHostState,
    kPatchReady: Boolean,
    authentication: Boolean = false,
    flat: Boolean = false,
    highlightKey: String? = null,
) {
    val prefs = APApplication.sharedPreferences
    val context = LocalContext.current

    if (authentication) {
        AuthenticationSettingsContent(flat = flat, highlightKey = highlightKey)
    }

    if (!authentication && kPatchReady) {
    SegmentedSection(title = stringResource(R.string.settings_section_security_key)) {
        SegmentedColumn(flat = flat, highlightKey = highlightKey) {
            item(key = "security_clear_superkey", visible = kPatchReady) {
                val title = stringResource(id = R.string.clear_super_key)
                val clearDialog = rememberConfirmDialog {
                    APatchKeyHelper.clearConfigKey()
                    APApplication.setSuperKeyAndRefresh("su")
                }
                SegmentedNavigationItem(
                    icon = Icons.Outlined.DeleteForever,
                    title = title,
                    onClick = {
                        clearDialog.showConfirm(
                            title = title,
                            content = context.getString(R.string.settings_clear_super_key_dialog),
                        )
                    },
                )
            }

            item(key = "security_no_store_superkey", visible = kPatchReady) {
                var noStoreKey by remember {
                    mutableStateOf(APatchKeyHelper.shouldSkipStoreSuperKey())
                }
                SegmentedSwitchItem(
                    icon = Icons.Outlined.Key,
                    title = stringResource(id = R.string.settings_donot_store_superkey),
                    summary = stringResource(id = R.string.settings_donot_store_superkey_summary),
                    checked = noStoreKey,
                    onCheckedChange = {
                        noStoreKey = it
                        APatchKeyHelper.setShouldSkipStoreSuperKey(it)
                    },
                )
            }
        }
    }
    }
}
