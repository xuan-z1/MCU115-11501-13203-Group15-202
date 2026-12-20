package com.group15.translator.ui.translate

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.group15.translator.R
import com.group15.translator.data.Language
import com.group15.translator.databinding.SheetLanguagePickerBinding
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** 可搜尋的語言選擇面板；來源清單第一項是「自動偵測」 */
class LanguagePickerBottomSheet : BottomSheetDialogFragment() {

    private val vm: TranslateViewModel by activityViewModels()
    private var _b: SheetLanguagePickerBinding? = null
    private val b get() = _b!!
    private val isSource get() = requireArguments().getBoolean(ARG_SOURCE)
    private val query = MutableStateFlow("")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetLanguagePickerBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvSheetTitle.setText(if (isSource) R.string.lang_pick_source else R.string.lang_pick_target)
        // 面板固定為螢幕高度的 85%，避免搜尋時高度跳動
        b.sheetRoot.layoutParams.height = (resources.displayMetrics.heightPixels * 0.85).toInt()

        val adapter = LanguageAdapter { lang ->
            if (isSource) vm.setSource(lang.code) else vm.setTarget(lang.code)
            dismiss()
        }
        b.rvLanguages.adapter = adapter
        b.etSearch.doAfterTextChanged { query.value = it?.toString().orEmpty().trim() }

        vm.refreshDownloaded()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(query, vm.downloaded, vm.source, vm.target) { q, downloaded, src, tgt ->
                    val selected = if (isSource) src else tgt
                    val list = Language.all.filter {
                        q.isEmpty() || it.nameZh.contains(q, true) || it.nameEn.contains(q, true) ||
                            it.code.contains(q, true)
                    }.sortedByDescending { it.code in downloaded } // 穩定排序：已下載的在前
                    val withAuto = if (isSource && (q.isEmpty() || Language.auto.nameZh.contains(q))) {
                        listOf(Language.auto) + list
                    } else list
                    withAuto.map { LanguageRow(it, it.code in downloaded, it.code == selected) }
                }.collect {
                    adapter.submitList(it)
                    b.tvEmpty.isVisible = it.isEmpty()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    companion object {
        private const val ARG_SOURCE = "is_source"
        const val TAG = "language_picker"

        fun newInstance(isSource: Boolean) = LanguagePickerBottomSheet().apply {
            arguments = Bundle().apply { putBoolean(ARG_SOURCE, isSource) }
        }
    }
}
