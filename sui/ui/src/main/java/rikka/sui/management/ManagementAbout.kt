/*
 * This file is part of Sui.
 *
 * Sui is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Sui is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Sui.  If not, see <https://www.gnu.org/licenses/>.
 *
 * Copyright (c) 2021-2026 Sui Contributors
 */
package rikka.sui.management

import android.content.res.Configuration
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.RelativeSizeSpan
import android.text.style.URLSpan
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import rikka.sui.BuildConfig
import rikka.sui.R
import rikka.sui.ktx.resolveColor
import rikka.sui.util.MiuixSmoothCardDrawable
import rikka.sui.util.MiuixSquircleUtils
import rikka.sui.widget.MiuixBottomSheetDialog

@android.annotation.SuppressLint("StringFormatInvalid")
internal fun ManagementFragment.showManagementAbout(isMonetEnabled: Boolean) {
    val versionName = try {
        BuildConfig.VERSION_NAME
    } catch (e: Exception) {
        "Unknown"
    }
    val message = SpannableStringBuilder().apply {
        append(getString(R.string.about_version, versionName))
        val break1 = length
        append("\n\n")
        setSpan(RelativeSizeSpan(0.5f), break1, break1 + 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        append(getString(R.string.about_license_part1))
        append(" ")
        val startGithub = length
        append(getString(R.string.about_license_part2))
        setSpan(URLSpan("https://github.com/XiaoTong6666/Sui"), startGithub, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        append(" ")
        append(getString(R.string.about_license_part3))
        val break2 = length
        append("\n\n")
        setSpan(RelativeSizeSpan(0.5f), break2, break2 + 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val githubLinks = mapOf(
            "RikkaW" to "https://github.com/RikkaW",
            "XiaoTong6666" to "https://github.com/XiaoTong6666",
            "yangFenTuoZi" to "https://github.com/yangFenTuoZi",
            "yujincheng08" to "https://github.com/yujincheng08",
            "0xSoul24" to "https://github.com/0xSoul24",
            "Howard20181" to "https://github.com/Howard20181",
            "Kr328" to "https://github.com/Kr328",
            "binyaminyblatt" to "https://github.com/binyaminyblatt",
            "Re*Index.(ot_inc)" to "https://github.com/reindex-ot",
            "IshaParihariya" to "https://github.com/IshaParihariya",
            "soralis0912" to "https://github.com/soralis0912",
        )

        val contributorsNamesString = githubLinks.keys.joinToString(", ")
        val contributorsText = getString(R.string.about_contributors, contributorsNamesString)
        val spannableContributors = SpannableStringBuilder(contributorsText)

        for ((name, link) in githubLinks) {
            val index = contributorsText.indexOf(name)
            if (index != -1) {
                spannableContributors.setSpan(
                    object : URLSpan(link) {
                        override fun updateDrawState(ds: android.text.TextPaint) {
                        }
                    },
                    index,
                    index + name.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }
        append(spannableContributors)
    }

    val contentView = layoutInflater.inflate(R.layout.miuix_about_bottom_sheet, null)

    val root = contentView.findViewById<android.widget.LinearLayout>(R.id.miuix_bottom_sheet_root)
    val titleView = contentView.findViewById<android.widget.TextView>(R.id.text_title)
    val textView = contentView.findViewById<android.widget.TextView>(R.id.text_about)
    val buttonOk = contentView.findViewById<android.widget.TextView>(R.id.button_ok)
    val density = requireContext().resources.displayMetrics.density

    val sheetColor = ContextCompat.getColor(requireContext(), R.color.miuix_bottom_sheet_bg_color)
    val baseRadiusPx = MiuixSquircleUtils.getBottomCornerRadius(requireContext())
    val dynamicRadiusPx = baseRadiusPx + 12f * density
    root?.background = MiuixSmoothCardDrawable(dynamicRadiusPx, sheetColor, topCornersOnly = false)

    val primaryColor = requireContext().theme.resolveColor(R.attr.colorPrimary)
    val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val btnColor = if (isMonetEnabled) {
        if (isNight) {
            ColorUtils.blendARGB(sheetColor, primaryColor, 0.20f)
        } else {
            ColorUtils.blendARGB(sheetColor, primaryColor, 0.10f)
        }
    } else {
        requireContext().getColor(R.color.miuix_button_bg_color)
    }
    val btnRadiusPx = 16f * density
    buttonOk?.background = MiuixSmoothCardDrawable.createSelectorWithOverlay(
        requireContext(),
        btnColor,
        16f,
        topCornersOnly = false,
    )

    val dialogDiagonalOffset = dynamicRadiusPx * 0.2928f
    val buttonDiagonalOffset = btnRadiusPx * 0.2928f
    val bottomPaddingOffset = (dialogDiagonalOffset - buttonDiagonalOffset).coerceAtLeast(0f)
    val basePaddingBottomPx = 24f * density

    if (root != null) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.setPadding(
                v.paddingLeft,
                v.paddingTop,
                v.paddingRight,
                (basePaddingBottomPx + bottomPaddingOffset + navBars.bottom).toInt(),
            )
            insets
        }
    }

    titleView?.text = "Sui"
    textView?.text = message
    textView?.movementMethod = LinkMovementMethod.getInstance()

    val bottomSheetDialog = MiuixBottomSheetDialog(requireContext(), contentView)
    buttonOk?.setOnClickListener {
        bottomSheetDialog.dismiss()
    }

    bottomSheetDialog.show()
}
