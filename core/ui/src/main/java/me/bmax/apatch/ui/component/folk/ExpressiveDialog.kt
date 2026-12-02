package me.bmax.apatch.ui.component.folk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import me.bmax.apatch.ui.theme.tokens.FolkShape
import me.bmax.apatch.ui.theme.tokens.FolkTheme
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens
import me.bmax.apatch.util.ui.APDialogBlurBehindUtils

/**
 * The dialog every screen gets by default, shaped like FinaSU's: the component owns the
 * padding, the title and body typography and the button row, so a caller only supplies the
 * slots and cannot drift from the rest of the app.
 *
 * The layout copies Material's alert dialog metrics (24dp padding, headline-small title,
 * body-medium text, end-aligned buttons) because [BasicAlertDialog] is used instead of
 * [androidx.compose.material3.AlertDialog] - the platform width must be ours so the bar's
 * blur-behind can be applied to the dialog window.
 */
/** Material's alert-dialog metrics, copied so the layout survives a Material update untouched. */
private val DialogContentPadding = 24.dp
private val DialogSlotSpacing = 16.dp
private val DialogButtonSpacing = 8.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    width: Dp = 320.dp,
    shape: Shape = FolkShape.materialShapes.extraLarge,
    containerColor: Color = AlertDialogDefaults.containerColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    blurBehind: Boolean = true,
    dialogProperties: DialogProperties = DialogProperties(
        decorFitsSystemWindows = true,
        usePlatformDefaultWidth = false,
    ),
) {
    // A dialog is chrome, not part of the wallpaper: clearing the tokens keeps the M3 roles
    // predictable under every background, the same rule FinaSU applies.
    CompositionLocalProvider(LocalFolkWallpaperTokens provides null) {
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            properties = dialogProperties,
        ) {
            Surface(
                modifier = modifier.width(width).wrapContentHeight(),
                shape = shape,
                tonalElevation = tonalElevation,
                color = containerColor,
            ) {
                Column(
                    modifier = Modifier.padding(DialogContentPadding),
                    verticalArrangement = Arrangement.spacedBy(DialogSlotSpacing),
                ) {
                    icon?.let {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            it()
                        }
                    }
                    title?.let {
                        ProvideTextStyle(
                            value = MaterialTheme.typography.headlineSmall,
                            content = it,
                        )
                    }
                    text?.let {
                        ProvideTextStyle(
                            value = MaterialTheme.typography.bodyMedium,
                            content = it,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DialogButtonSpacing, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                            dismissButton?.invoke()
                            confirmButton()
                        }
                    }
                }

                if (blurBehind) {
                    val view = LocalView.current
                    SideEffect {
                        (view.parent as? DialogWindowProvider)?.let { provider ->
                            APDialogBlurBehindUtils.setupWindowBlurListener(provider.window)
                        }
                    }
                }
            }
        }
    }
}

/** The plain yes/no dialog: title, optional message, confirm and dismiss. */
@Composable
fun ExpressiveConfirmDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    dismissText: String? = null,
    confirmEnabled: Boolean = true,
) {
    ExpressiveDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = message?.let { { Text(it) } },
        confirmButton = {
            FolkTextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(confirmText) }
        },
        dismissButton = dismissText?.let {
            { FolkTextButton(onClick = onDismiss) { Text(it) } }
        },
    )
}

/**
 * A dialog whose body needs its own layout - a cropper, a picker, a form. It keeps the
 * wallpaper overlay colour, the blur-behind and a caller-chosen width, and it owns no
 * typography, so the screen stays responsible for what it draws.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolkDialogSurface(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    /** null lets [modifier] decide the width, for panels that size themselves. */
    width: Dp? = 310.dp,
    shape: Shape = FolkShape.Dialog,
    blurBehind: Boolean = true,
    dialogProperties: DialogProperties = DialogProperties(
        decorFitsSystemWindows = true,
        usePlatformDefaultWidth = false,
    ),
    content: @Composable () -> Unit,
) {
    val wallpaper = LocalFolkWallpaperTokens.current
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = dialogProperties,
    ) {
        Surface(
            modifier = modifier
                .then(if (width != null) Modifier.width(width) else Modifier)
                .wrapContentHeight(),
            shape = shape,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            color = wallpaper?.overlay?.fill ?: FolkTheme.palette.groupedInset,
            contentColor = wallpaper?.overlay?.contentColor ?: MaterialTheme.colorScheme.onSurface,
        ) {
            content()

            if (blurBehind) {
                val dialogWindowProvider = LocalView.current.parent as DialogWindowProvider
                APDialogBlurBehindUtils.setupWindowBlurListener(dialogWindowProvider.window)
            }
        }
    }
}
