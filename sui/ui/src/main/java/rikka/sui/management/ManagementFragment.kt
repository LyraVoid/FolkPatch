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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import rikka.sui.R
import rikka.sui.app.AppFragment
import rikka.sui.databinding.ManagementBinding
import rikka.sui.model.AppInfo
import rikka.sui.util.EdgeDragFastScroller
import rikka.sui.util.MiuixBounceEdgeEffectFactory
import rikka.sui.util.MiuixPopupDimOverlay
import rikka.sui.util.MiuixPressHelper
import rikka.sui.util.MiuixPullToRefreshView

class ManagementFragment : AppFragment() {

    private var _binding: ManagementBinding? = null
    val binding: ManagementBinding get() = _binding!!

    private val viewModel by lazy {
        ViewModelProvider(this)[ManagementViewModel::class.java]
    }
    private val adapter by lazy { ManagementAdapter(requireContext()) }

    private val bounceEdgeEffectFactory by lazy {
        MiuixBounceEdgeEffectFactory {
            context?.let { viewModel.reload(it) }
        }
    }

    private val menus by lazy { ManagementMenus(this, viewModel, ::performBatchUpdate) }

    private fun cancelRefreshForFastScroll() {
        if (!bounceEdgeEffectFactory.isRefreshActive() && viewModel.appList.value?.status != Status.LOADING) {
            return
        }

        bounceEdgeEffectFactory.cancelRefresh()
        binding.pullToRefreshIndicator.state = MiuixPullToRefreshView.RefreshState.IDLE
        binding.pullToRefreshIndicator.dragOffset = 0f
        binding.pullToRefreshIndicator.pullProgress = 0f
        viewModel.cancelReload()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = ManagementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(
            object : MenuProvider {
                override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                    menuInflater.inflate(R.menu.management_menu, menu)

                    val searchItem = menu.findItem(R.id.action_search)
                    val searchView = searchItem.actionView as SearchView

                    var isSearchViewInitialized = false
                    searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                        override fun onQueryTextSubmit(query: String?): Boolean = false
                        override fun onQueryTextChange(newText: String?): Boolean {
                            if (!isSearchViewInitialized && newText.isNullOrEmpty()) {
                                isSearchViewInitialized = true
                                return true
                            }
                            viewModel.filter(newText)
                            return true
                        }
                    })
                    val overflowItem = menu.findItem(R.id.action_overflow)
                    requireActivity().findViewById<View>(R.id.toolbar)?.post {
                        val searchButtonView = requireActivity().findViewById<View>(R.id.action_search)
                        if (searchButtonView != null) {
                            searchButtonView.background = ContextCompat.getDrawable(requireContext(), R.drawable.miuix_action_icon_bg)
                            searchButtonView.setOnLongClickListener { true }
                            searchButtonView.setOnTouchListener(MiuixPressHelper())
                        }

                        val overflowButtonView = requireActivity().findViewById<View>(R.id.action_overflow)
                        if (overflowButtonView != null) {
                            overflowButtonView.background = ContextCompat.getDrawable(requireContext(), R.drawable.miuix_action_icon_bg)
                            overflowButtonView.setOnLongClickListener { true }
                            overflowButtonView.setOnTouchListener(MiuixPressHelper())
                            overflowButtonView.setOnClickListener { anchorView ->
                                menus.show(anchorView)
                            }
                        } else {
                            overflowItem.setOnMenuItemClickListener {
                                menus.show(requireActivity().findViewById(R.id.toolbar))
                                true
                            }
                        }
                    }
                }

                override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false
            },
            viewLifecycleOwner,
            Lifecycle.State.RESUMED,
        )

        val context = view.context
        view.post {
            val parentView = view.parent as? ViewGroup
            if (parentView != null) {
                val hostPaddingLeft = parentView.paddingLeft
                val hostPaddingRight = parentView.paddingRight
                if (hostPaddingLeft > 0 || hostPaddingRight > 0) {
                    val layoutParams = view.layoutParams as? ViewGroup.MarginLayoutParams
                    if (layoutParams != null) {
                        layoutParams.leftMargin = -hostPaddingLeft
                        layoutParams.rightMargin = -hostPaddingRight
                        view.layoutParams = layoutParams
                    }
                }
            }
        }
        val density = requireContext().resources.displayMetrics.density

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            val basePaddingBottom = if (navBars.bottom > 0) (32f * density).toInt() else (16f * density).toInt()
            val extraPadding = Integer.max(0, navBars.bottom - basePaddingBottom)

            binding.list.setPadding(
                binding.list.paddingLeft,
                0,
                binding.list.paddingRight,
                basePaddingBottom + extraPadding,
            )

            insets
        }

        bounceEdgeEffectFactory.stateListener = object : MiuixBounceEdgeEffectFactory.PullStateChangeListener {
            override fun onPullStateChanged(dragOffset: Float, state: MiuixPullToRefreshView.RefreshState, thresholdOffset: Float, maxDragDistancePx: Float) {
                _binding?.pullToRefreshIndicator?.apply {
                    this.state = state
                    this.dragOffset = dragOffset
                    this.thresholdOffset = thresholdOffset
                    this.maxDragDistancePx = maxDragDistancePx
                    val progress = dragOffset / thresholdOffset
                    this.pullProgress = progress
                }
            }
        }

        binding.list.apply {
            setHasFixedSize(true)
            adapter = this@ManagementFragment.adapter
            (itemAnimator as DefaultItemAnimator).supportsChangeAnimations = false
            this.edgeEffectFactory = bounceEdgeEffectFactory
            this.setItemViewCacheSize(20)
            this.recycledViewPool.setMaxRecycledViews(0, 20)
            EdgeDragFastScroller(this) {
                cancelRefreshForFastScroll()
            }
        }

        viewModel.appList.observe(viewLifecycleOwner) {
            when (it?.status) {
                Status.LOADING -> onLoading()
                Status.SUCCESS -> onSuccess(it)
                Status.ERROR -> onError(it.error)
                else -> {}
            }
        }
        if (savedInstanceState == null) {
            viewModel.reload(requireContext())
        }
    }
    private fun performBatchUpdate(targetMode: Int) {
        if (adapter.itemCount == 0) {
            binding.pullToRefreshIndicator.state = MiuixPullToRefreshView.RefreshState.REFRESHING
        }
        viewModel.batchUpdate(targetMode, requireContext())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        menus.dismiss()
        MiuixPopupDimOverlay.cleanUp()
        _binding = null
    }

    private fun onLoading() {
        if (adapter.itemCount == 0) {
            binding.list.isGone = true
            binding.pullToRefreshIndicator.apply {
                state = MiuixPullToRefreshView.RefreshState.REFRESHING
                pullProgress = 1f

                post {
                    val targetOffset = (parent as? View)?.height?.toFloat() ?: (resources.displayMetrics.heightPixels.toFloat() * 0.8f)
                    thresholdOffset = targetOffset
                    dragOffset = targetOffset
                    invalidate()
                }
            }
        }
    }

    private fun onError(e: Throwable?) {
        binding.list.isVisible = true
        bounceEdgeEffectFactory.finishRefresh()
        binding.pullToRefreshIndicator.state = MiuixPullToRefreshView.RefreshState.IDLE
    }

    private fun onSuccess(data: Resource<List<AppInfo>?>) {
        binding.list.isVisible = true
        bounceEdgeEffectFactory.finishRefresh()
        binding.pullToRefreshIndicator.state = MiuixPullToRefreshView.RefreshState.IDLE

        data.data?.let {
            adapter.updateData(it)

            if (it.isNotEmpty()) {
                binding.list.scheduleLayoutAnimation()
            }
        }
    }
}
