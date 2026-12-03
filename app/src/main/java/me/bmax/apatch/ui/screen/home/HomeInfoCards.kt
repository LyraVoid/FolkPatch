package me.bmax.apatch.ui.screen.home

import android.content.SharedPreferences
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.theme.tokens.FolkType
import android.os.Build
import android.system.Os
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.R
import me.bmax.apatch.ui.theme.LocalThemePreviewSnapshot
import me.bmax.apatch.ui.component.TonalCard
import me.bmax.apatch.ui.component.copyableInfo
import me.bmax.apatch.ui.component.folk.FolkWrapSafeText
import me.bmax.apatch.util.Version
import me.bmax.apatch.util.Version.getManagerVersion
import me.bmax.apatch.util.getSELinuxStatus

private val managerVersion = getManagerVersion()

@Composable
fun InfoCard(kpState: APApplication.State, apState: APApplication.State) {
    val info = rememberHomeInfo()
    val suPath = remember { Natives.suPath() }

    TonalCard(flat = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size24)
        ) {
            val contents = StringBuilder()
            val uname = Os.uname()

            @Composable
            fun InfoCardItem(label: String, content: String, icon: ImageVector? = null) {
                contents.appendLine(label).appendLine(content).appendLine()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .copyableInfo(label, content),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            modifier = Modifier.size(FolkDimens.Size20),
                            tint = homeSupportingColor(),
                        )
                        Spacer(Modifier.width(FolkDimens.Size16))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = label, style = FolkType.Summary)
                        FolkWrapSafeText(
                            text = content,
                            style = FolkType.Machine,
                            color = homeSupportingColor(MaterialTheme.colorScheme.outline),
                        )
                    }
                }
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && !info.hideKpatchVersion) {
                InfoCardItem(
                    stringResource(R.string.home_kpatch_version), Version.installedKPVString(), icon = Icons.Filled.Extension
                )

                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && !info.hideSuPath) {
                InfoCardItem(stringResource(R.string.home_su_path), suPath, icon = Icons.Filled.Code)

                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (apState != APApplication.State.UNKNOWN_STATE && apState != APApplication.State.ANDROIDPATCH_NOT_INSTALLED) {
                InfoCardItem(
                    stringResource(R.string.home_apatch_version), managerVersion.second.toString(), icon = Icons.Filled.Android
                )
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            InfoCardItem(stringResource(R.string.home_device_info), getDeviceInfo(), icon = Icons.Filled.Smartphone)

            Spacer(Modifier.height(FolkDimens.Size16))
            InfoCardItem(stringResource(R.string.home_kernel), uname.release, icon = Icons.Filled.DeveloperBoard)

            Spacer(Modifier.height(FolkDimens.Size16))
            InfoCardItem(stringResource(R.string.home_system_version), getSystemVersion(), icon = Icons.Filled.Info)

            Spacer(Modifier.height(FolkDimens.Size16))
            if (!info.hideFingerprint) {
                InfoCardItem(stringResource(R.string.home_fingerprint), Build.FINGERPRINT, icon = Icons.Filled.Fingerprint)

                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && info.zygiskImplement != "None" && !info.hideZygisk) {
                InfoCardItem(stringResource(R.string.home_zygisk_implement), info.zygiskImplement, icon = Icons.Filled.Vaccines)

                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && info.mountImplement != "None" && !info.hideMount) {
                InfoCardItem(stringResource(R.string.home_mount_implement), info.mountImplement, icon = Icons.Filled.Layers)

                Spacer(Modifier.height(FolkDimens.Size16))
            }

            InfoCardItem(stringResource(R.string.home_selinux_status), getSELinuxStatus(), icon = Icons.Filled.Security)

        }
    }
}

@Composable
fun ListInfoCard(kpState: APApplication.State, apState: APApplication.State, showIcons: Boolean = false) {
    val info = rememberHomeInfo()
    val suPath = remember { Natives.suPath() }

    TonalCard(flat = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FolkDimens.Size20, vertical = FolkDimens.Size24)
        ) {
            val uname = Os.uname()

            @Composable
            fun InfoCardItem(icon: ImageVector, label: String, content: String) {
                if (showIcons) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .copyableInfo(label, content),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = FolkDimens.Size2)
                                .size(FolkDimens.Size20),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(FolkDimens.Size12))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                            FolkWrapSafeText(text = content, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .copyableInfo(label, content)
                    ) {
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                        FolkWrapSafeText(text = content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && !info.hideKpatchVersion) {
                InfoCardItem(Icons.Outlined.Extension, stringResource(R.string.home_kpatch_version), Version.installedKPVString())
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && !info.hideSuPath) {
                InfoCardItem(Icons.Outlined.Code, stringResource(R.string.home_su_path), suPath)
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (apState != APApplication.State.UNKNOWN_STATE && apState != APApplication.State.ANDROIDPATCH_NOT_INSTALLED) {
                InfoCardItem(Icons.Outlined.Android, stringResource(R.string.home_apatch_version), managerVersion.second.toString())
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            InfoCardItem(Icons.Outlined.PhoneAndroid, stringResource(R.string.home_device_info), getDeviceInfo())
            Spacer(Modifier.height(FolkDimens.Size16))

            InfoCardItem(Icons.Outlined.DeveloperBoard, stringResource(R.string.home_kernel), uname.release)
            Spacer(Modifier.height(FolkDimens.Size16))

            InfoCardItem(Icons.Outlined.Info, stringResource(R.string.home_system_version), getSystemVersion())
            Spacer(Modifier.height(FolkDimens.Size16))

            if (!info.hideFingerprint) {
                InfoCardItem(Icons.Outlined.Fingerprint, stringResource(R.string.home_fingerprint), Build.FINGERPRINT)
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && info.zygiskImplement != "None" && !info.hideZygisk) {
                InfoCardItem(Icons.Outlined.Layers, stringResource(R.string.home_zygisk_implement), info.zygiskImplement)
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            if (kpState != APApplication.State.UNKNOWN_STATE && info.mountImplement != "None" && !info.hideMount) {
                InfoCardItem(Icons.Outlined.SdStorage, stringResource(R.string.home_mount_implement), info.mountImplement)
                Spacer(Modifier.height(FolkDimens.Size16))
            }

            InfoCardItem(Icons.Outlined.Shield, stringResource(R.string.home_selinux_status), getSELinuxStatus())
        }
    }
}

internal data class HomeInfo(
    val hideSuPath: Boolean,
    val hideKpatchVersion: Boolean,
    val hideFingerprint: Boolean,
    val hideZygisk: Boolean,
    val hideMount: Boolean,
    val zygiskImplement: String = "None",
    val mountImplement: String = "None",
)

@Composable
internal fun rememberHomeInfo(): HomeInfo {
    val prefs = APApplication.sharedPreferences
    var info by remember(prefs) { mutableStateOf(prefs.homeInfo()) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
            if (key == null || key in homeInfoKeys) {
                info = preferences.homeInfo().copy(
                    zygiskImplement = info.zygiskImplement,
                    mountImplement = info.mountImplement,
                )
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    if (LocalThemePreviewSnapshot.current == null) LaunchedEffect(Unit) {
        try {
            val (zygisk, mount) = withContext(Dispatchers.IO) {
                me.bmax.apatch.util.getZygiskImplement() to me.bmax.apatch.util.getMountImplement()
            }
            info = info.copy(zygiskImplement = zygisk, mountImplement = mount)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            android.util.Log.w("HomeInfo", "Could not read device capabilities", failure)
        }
    }
    return info
}

private val homeInfoKeys = setOf("hide_su_path", "hide_kpatch_version", "hide_fingerprint", "hide_zygisk", "hide_mount")

private fun SharedPreferences.homeInfo() = HomeInfo(
    hideSuPath = getBoolean("hide_su_path", false),
    hideKpatchVersion = getBoolean("hide_kpatch_version", false),
    hideFingerprint = getBoolean("hide_fingerprint", false),
    hideZygisk = getBoolean("hide_zygisk", false),
    hideMount = getBoolean("hide_mount", false),
)
