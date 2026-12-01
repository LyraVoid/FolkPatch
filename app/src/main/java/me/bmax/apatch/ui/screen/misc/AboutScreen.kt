package me.bmax.apatch.ui.screen.misc

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedChevron
import me.bmax.apatch.ui.component.WelcomeGuideDialog
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.FolkTitleStyle
import me.bmax.apatch.util.Version

private sealed interface AboutIcon {
    data class Resource(@DrawableRes val id: Int) : AboutIcon
    data class Vector(val imageVector: ImageVector) : AboutIcon
}

private data class AboutLink(val labelRes: Int, val icon: AboutIcon, val url: String)

private val AboutLinks = listOf(
    AboutLink(
        R.string.about_github,
        AboutIcon.Resource(R.drawable.github),
        "https://github.com/LyraVoid/FolkPatch",
    ),
    AboutLink(
        R.string.about_telegram_channel,
        AboutIcon.Resource(R.drawable.telegram),
        "https://t.me/FolkPatch",
    ),
    AboutLink(
        R.string.about_docs,
        AboutIcon.Vector(Icons.Outlined.Language),
        "https://fp.mysqil.com/",
    ),
)

@Composable
private fun AboutIcon.Icon() {
    when (this) {
        is AboutIcon.Resource -> Icon(painterResource(id), contentDescription = null)
        is AboutIcon.Vector -> Icon(imageVector, contentDescription = null)
    }
}

@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun AboutScreen(navigator: DestinationsNavigator) {
    val uriHandler = LocalUriHandler.current
    var showGuide by remember { mutableStateOf(false) }
    FolkScaffold(
        title = stringResource(R.string.about),
        titleStyle = FolkTitleStyle.Flexible,
        onBack = dropUnlessResumed { navigator.popBackStack() },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.about_icon_anime),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(80.dp)
                    )
                    Text(
                        modifier = Modifier.padding(top = 12.dp),
                        text = stringResource(id = R.string.app_name),
                        fontWeight = FontWeight.Medium,
                        fontSize = MaterialTheme.typography.headlineMedium.fontSize
                    )
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize
                    )
                    Text(
                        text = stringResource(
                            id = R.string.about_powered_by,
                            "KernelPatch (${Version.buildKPVString()})"
                        ),
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize
                    )
                }
            }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    AboutLinks.forEachIndexed { index, link ->
                        SegmentedListItem(
                            shapes = ListItemDefaults.segmentedShapes(index, AboutLinks.size),
                            leadingContent = { link.icon.Icon() },
                            content = { Text(stringResource(link.labelRes)) },
                            trailingContent = { SegmentedChevron() },
                            colors = ListItemDefaults.segmentedColors(),
                            onClick = { uriHandler.openUri(link.url) },
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    SegmentedListItem(
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                            )
                        },
                        content = {
                            Text(stringResource(R.string.guide_about_entry_title))
                        },
                        supportingContent = {
                            Text(stringResource(R.string.guide_about_entry_summary))
                        },
                        trailingContent = { SegmentedChevron() },
                        shapes = ListItemDefaults.segmentedShapes(0, 1),
                        colors = ListItemDefaults.segmentedColors(),
                        onClick = { showGuide = true },
                    )
                }
                Spacer(
                    Modifier.height(
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
                    )
                )
            }
        }
    }

    if (showGuide) {
        WelcomeGuideDialog(onDismiss = { showGuide = false })
    }
}
