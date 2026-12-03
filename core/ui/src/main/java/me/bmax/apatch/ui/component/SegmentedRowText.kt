package me.bmax.apatch.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import me.bmax.apatch.ui.component.folk.FolkSettingsDimens
import me.bmax.apatch.ui.component.folk.folkPreferenceSummaryStyle
import me.bmax.apatch.ui.component.folk.folkPreferenceTitleStyle

@Composable
internal fun RowScope.SegmentedRowText(
    title: String,
    titleColor: Color,
    summaryColor: Color,
    summary: String?,
    titleMaxLines: Int,
    summaryMaxLines: Int,
    content: (@Composable () -> Unit)?,
    support: (@Composable () -> Unit)?,
) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = title,
            style = folkPreferenceTitleStyle(),
            color = titleColor,
            maxLines = titleMaxLines,
            overflow = if (titleMaxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        )
        if (content != null) {
            Spacer(Modifier.height(FolkSettingsDimens.TitleSummarySpacing))
            CompositionLocalProvider(LocalContentColor provides titleColor, content = content)
        }
        if (summary != null) {
            Spacer(Modifier.height(FolkSettingsDimens.TitleSummarySpacing))
            Text(
                text = summary,
                style = folkPreferenceSummaryStyle(),
                color = summaryColor,
                maxLines = summaryMaxLines,
                overflow = if (summaryMaxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
            )
        }
        if (support != null) {
            Spacer(Modifier.height(FolkSettingsDimens.TitleSummarySpacing))
            CompositionLocalProvider(
                LocalContentColor provides summaryColor,
                LocalTextStyle provides folkPreferenceSummaryStyle(),
                content = support,
            )
        }
    }
}
