package com.group15.translator.ui.models

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.group15.translator.R
import com.group15.translator.databinding.FragmentModelsBinding
import kotlinx.coroutines.launch

class ModelsFragment : Fragment() {

    private val vm: ModelsViewModel by viewModels()
    private var _b: FragmentModelsBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentModelsBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = ModelAdapter(
            onDownload = { vm.download(it) },
            onDelete = { lang ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(getString(R.string.models_delete_confirm_title, lang.nameZh))
                    .setMessage(R.string.models_delete_confirm_message)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.models_delete) { _, _ -> vm.delete(lang) }
                    .show()
            },
        )
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter
        b.rv.itemAnimator = null

        b.etSearch.doAfterTextChanged { vm.query.value = it?.toString().orEmpty().trim() }
        b.swWifi.isChecked = vm.wifiOnly.value
        b.swWifi.setOnCheckedChangeListener { _, checked -> vm.setWifiOnly(checked) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.ui.collect { ui ->
                        adapter.submitList(ui.rows)
                        b.tvEmpty.isVisible = ui.rows.isEmpty()
                        b.tvStat.text = getString(R.string.models_stat, ui.downloadedCount, ui.total)
                        b.statProgress.max = ui.total
                        b.statProgress.setProgressCompat(ui.downloadedCount, true)
                    }
                }
                launch {
                    vm.messages.collect {
                        Snackbar.make(b.root, it, Snackbar.LENGTH_SHORT)
                            .setBackgroundTint(requireContext().getColor(R.color.ink))
                            .setTextColor(requireContext().getColor(R.color.ivory))
                            .show()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}
