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

import android.graphics.Typeface
import android.os.SystemClock
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import rikka.sui.R
import rikka.sui.ktx.resolveColor
import rikka.sui.server.SuiConfig
import rikka.sui.util.BridgeServiceClient
import rikka.sui.util.MiuixPopupDimOverlay
import rikka.sui.util.applyMiuixPopupStyle

internal class ManagementMenus(
    private val fragment: ManagementFragment,
    private val viewModel: ManagementViewModel,
    private val performBatchUpdate: (Int) -> Unit,
) {
    private var lastMenuClickTime = 0L
    private var lastPopupDismissTime = 0L
    private var overflowPopupMenu: PopupMenu? = null

    fun dismiss() {
        overflowPopupMenu?.dismiss()
    }

    fun show(anchorView: View) {
        val currentTime = SystemClock.elapsedRealtime()
        if (currentTime - lastPopupDismissTime < 200 || currentTime - lastMenuClickTime < 300) {
            return
        }
        lastMenuClickTime = currentTime

        if (overflowPopupMenu != null) {
            overflowPopupMenu?.dismiss()
            overflowPopupMenu = null
            return
        }

        val contextWrapper = ContextThemeWrapper(fragment.requireContext(), R.style.Theme_Sui_PopupMenu_OverflowRightOffset)
        val popupMenu = PopupMenu(contextWrapper, anchorView, Gravity.END)
        overflowPopupMenu = popupMenu
        popupMenu.inflate(R.menu.overflow_popup_menu)

        anchorView.isActivated = true
        popupMenu.setOnDismissListener {
            MiuixPopupDimOverlay.hide()
            anchorView.isActivated = false
            lastPopupDismissTime = SystemClock.elapsedRealtime()
            if (overflowPopupMenu === popupMenu) {
                overflowPopupMenu = null
            }
        }
        MiuixPopupDimOverlay.show(fragment.requireActivity())

        val highlightColor = fragment.requireContext().theme.resolveColor(R.attr.colorPrimary)
        val options = mapOf(
            R.id.action_filter_shizuku to viewModel.showOnlyShizukuApps,
            R.id.action_monet to viewModel.isMonetEnabled,
            R.id.action_legacy_shizuku_binder_compat to viewModel.isLegacyShizukuBinderCompatEnabled,
            R.id.action_ksu_no_escape to viewModel.isKsuNoEscapeEnabled,
            R.id.action_adb_root to (viewModel.adbRootMode != ManagementViewModel.ADB_ROOT_OFF),
        )
        options.forEach { (id, selected) ->
            val item = popupMenu.menu.findItem(id) ?: return@forEach
            if (id != R.id.action_adb_root) item.isChecked = selected
            if (selected) {
                val title = SpannableString(item.title ?: return@forEach)
                title.setSpan(ForegroundColorSpan(highlightColor), 0, title.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                item.title = title
            }
        }

        popupMenu.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_filter_shizuku -> {
                    val newState = !viewModel.showOnlyShizukuApps
                    val context = fragment.requireContext()
                    viewModel.toggleShizukuFilter(newState, context) { success ->
                        if (!success) {
                            android.widget.Toast.makeText(context, "Failed to apply filter", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    true
                }

                R.id.action_batch_unconfigured -> {
                    showBatchOptionsMenu(anchorView)
                    true
                }

                R.id.action_add_shortcut -> {
                    try {
                        BridgeServiceClient.requestPinnedShortcut()
                        Toast.makeText(fragment.requireContext(), R.string.toast_request_shortcut, Toast.LENGTH_SHORT).show()
                    } catch (e: Throwable) {
                        android.util.Log.e("SuiShortcutRPC", "Failed to request pinned shortcut via RPC", e)
                        Toast.makeText(fragment.requireContext(), fragment.getString(R.string.toast_request_shortcut_failed, e.message), Toast.LENGTH_LONG).show()
                    }
                    true
                }

                R.id.action_about -> {
                    fragment.showManagementAbout(viewModel.isMonetEnabled)
                    true
                }

                R.id.action_monet -> {
                    val context = fragment.requireContext()
                    viewModel.toggleMonetSetting(context) { success ->
                        if (success) {
                            fragment.activity?.recreate()
                        } else {
                            android.widget.Toast.makeText(context, "Failed to toggle Monet", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    true
                }

                R.id.action_legacy_shizuku_binder_compat -> {
                    val context = fragment.requireContext()
                    viewModel.toggleLegacyShizukuBinderCompat { success ->
                        if (!success) {
                            Toast.makeText(
                                context,
                                R.string.toast_legacy_shizuku_binder_compat_failed,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                    true
                }

                R.id.action_ksu_no_escape -> {
                    val context = fragment.requireContext()
                    viewModel.toggleKsuNoEscape { success ->
                        Toast.makeText(
                            context,
                            if (success) {
                                R.string.toast_restart_device
                            } else {
                                R.string.toast_ksu_no_escape_failed
                            },
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    true
                }

                R.id.action_adb_root -> {
                    showAdbRootOptionsMenu(anchorView)
                    true
                }

                else -> false
            }
        }
        popupMenu.applyMiuixPopupStyle()
    }

    private fun showAdbRootOptionsMenu(anchorView: View) {
        val contextWrapper = ContextThemeWrapper(fragment.requireContext(), R.style.Theme_Sui_PopupMenu_OverflowRightOffset)
        val popupMenu = PopupMenu(contextWrapper, anchorView, Gravity.END)
        popupMenu.inflate(R.menu.adb_root_options_menu)

        anchorView.isActivated = true
        popupMenu.setOnDismissListener {
            MiuixPopupDimOverlay.hide()
            anchorView.isActivated = false
        }
        MiuixPopupDimOverlay.show(fragment.requireActivity())

        when (viewModel.adbRootMode) {
            ManagementViewModel.ADB_ROOT_ONCE -> popupMenu.menu.findItem(R.id.adb_root_once)?.isChecked = true
            ManagementViewModel.ADB_ROOT_ALWAYS -> popupMenu.menu.findItem(R.id.adb_root_always)?.isChecked = true
            else -> popupMenu.menu.findItem(R.id.adb_root_off)?.isChecked = true
        }

        val highlightColor = fragment.requireContext().theme.resolveColor(R.attr.colorPrimary)
        val menu = popupMenu.menu
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            if (item.isChecked) {
                val title = item.title?.toString() ?: continue
                val spannableTitle = SpannableString(title)
                spannableTitle.setSpan(
                    ForegroundColorSpan(highlightColor),
                    0,
                    spannableTitle.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                item.title = spannableTitle
            }
        }

        popupMenu.setOnMenuItemClickListener { item ->
            val mode = when (item.itemId) {
                R.id.adb_root_once -> ManagementViewModel.ADB_ROOT_ONCE
                R.id.adb_root_always -> ManagementViewModel.ADB_ROOT_ALWAYS
                R.id.adb_root_off -> ManagementViewModel.ADB_ROOT_OFF
                else -> return@setOnMenuItemClickListener false
            }
            val context = fragment.requireContext()
            viewModel.setAdbRootMode(mode) { success ->
                Toast.makeText(
                    context,
                    if (success) R.string.toast_restart_device else R.string.toast_adb_root_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
            true
        }
        popupMenu.applyMiuixPopupStyle()
    }

    private fun showBatchOptionsMenu(anchorView: View) {
        val contextWrapper = ContextThemeWrapper(fragment.requireContext(), R.style.Theme_Sui_PopupMenu_OverflowRightOffset)
        val popupMenu = PopupMenu(contextWrapper, anchorView, Gravity.END)
        popupMenu.inflate(R.menu.batch_options_menu)

        anchorView.isActivated = true
        popupMenu.setOnDismissListener {
            MiuixPopupDimOverlay.hide()
            anchorView.isActivated = false
        }
        MiuixPopupDimOverlay.show(fragment.requireActivity())

        val currentDefaultMode = viewModel.appList.value?.data?.firstOrNull()?.defaultFlags
            ?.and(SuiConfig.MASK_PERMISSION) ?: 0

        val highlightColor = fragment.requireContext().theme.resolveColor(R.attr.colorPrimary)

        val menu = popupMenu.menu
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)

            val isSelected = when (item.itemId) {
                R.id.batch_allow -> currentDefaultMode == SuiConfig.FLAG_ALLOWED
                R.id.batch_allow_shell -> currentDefaultMode == SuiConfig.FLAG_ALLOWED_SHELL
                R.id.batch_deny -> currentDefaultMode == SuiConfig.FLAG_DENIED
                R.id.batch_hidden -> currentDefaultMode == SuiConfig.FLAG_HIDDEN
                R.id.batch_ask -> currentDefaultMode == 0
                else -> false
            }
            if (isSelected) {
                item.isChecked = true
                val spannableTitle = SpannableString(item.title)
                spannableTitle.setSpan(
                    ForegroundColorSpan(highlightColor),
                    0,
                    spannableTitle.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                spannableTitle.setSpan(
                    StyleSpan(Typeface.BOLD),
                    0,
                    spannableTitle.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )

                item.title = spannableTitle
            }
        }
        popupMenu.setOnMenuItemClickListener { item ->
            val targetMode = when (item.itemId) {
                R.id.batch_allow -> SuiConfig.FLAG_ALLOWED
                R.id.batch_allow_shell -> SuiConfig.FLAG_ALLOWED_SHELL
                R.id.batch_deny -> SuiConfig.FLAG_DENIED
                R.id.batch_hidden -> SuiConfig.FLAG_HIDDEN
                R.id.batch_ask -> 0
                else -> -1
            }

            if (targetMode != -1) {
                performBatchUpdate(targetMode)
            }
            true
        }
        popupMenu.applyMiuixPopupStyle()
    }
}
