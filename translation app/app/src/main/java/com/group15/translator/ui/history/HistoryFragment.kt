package com.group15.translator.ui.history

import android.graphics.Canvas
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.group15.translator.R
import com.group15.translator.databinding.FragmentHistoryBinding
import com.group15.translator.ui.translate.TranslateViewModel
import kotlinx.coroutines.launch
import com.google.android.material.bottomnavigation.BottomNavigationView

class HistoryFragment : Fragment() {

    private val vm: HistoryViewModel by viewModels()
    private val translateVm: TranslateViewModel by activityViewModels()
    private var _b: FragmentHistoryBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentHistoryBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = HistoryAdapter(
            onClick = { item ->
                translateVm.loadFromHistory(item)
                requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav).selectedItemId = R.id.translateFragment
            },
            onFavorite = { vm.toggleFavorite(it.id) },
        )
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter
        b.rv.itemAnimator = null

        // 左右滑動刪除，Snackbar 可復原
        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(r: RecyclerView, v: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false

            override fun onSwiped(holder: RecyclerView.ViewHolder, direction: Int) {
                val item = adapter.getItem(holder.bindingAdapterPosition)
                vm.remove(item)
                Snackbar.make(b.root, R.string.history_deleted, Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo) { vm.restore(item) }
                    .setActionTextColor(requireContext().getColor(R.color.copper_light))
                    .setBackgroundTint(requireContext().getColor(R.color.ink))
                    .setTextColor(requireContext().getColor(R.color.ivory))
                    .show()
            }

            override fun onChildDraw(
                c: Canvas, rv: RecyclerView, holder: RecyclerView.ViewHolder,
                dX: Float, dY: Float, actionState: Int, isActive: Boolean,
            ) {
                holder.itemView.alpha = 1f - (kotlin.math.abs(dX) / holder.itemView.width).coerceIn(0f, 1f) * 0.6f
                super.onChildDraw(c, rv, holder, dX, dY, actionState, isActive)
            }
        }).attachToRecyclerView(b.rv)

        b.toggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) vm.onlyFavorites.value = checkedId == R.id.btnFavs
        }
        b.btnClearAll.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.history_clear_confirm_title)
                .setMessage(R.string.history_clear_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm) { _, _ -> vm.clearAll() }
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.items.collect { list ->
                    adapter.submitList(list)
                    val empty = list.isEmpty()
                    b.tvEmpty.isVisible = empty
                    b.tvEmpty.setText(if (vm.onlyFavorites.value) R.string.history_empty_fav else R.string.history_empty_all)
                    b.btnClearAll.isEnabled = !empty || vm.onlyFavorites.value
                }
            }
        }
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}
