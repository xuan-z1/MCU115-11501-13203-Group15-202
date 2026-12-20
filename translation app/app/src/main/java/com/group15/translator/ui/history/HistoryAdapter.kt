package com.group15.translator.ui.history

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.group15.translator.R
import com.group15.translator.data.HistoryItem
import com.group15.translator.data.Language
import com.group15.translator.databinding.ItemHistoryBinding
import java.util.Date

class HistoryAdapter(
    private val onClick: (HistoryItem) -> Unit,
    private val onFavorite: (HistoryItem) -> Unit,
) : ListAdapter<HistoryItem, HistoryAdapter.VH>(Diff) {

    inner class VH(val b: ItemHistoryBinding) : RecyclerView.ViewHolder(b.root)

    public override fun getItem(position: Int): HistoryItem = super.getItem(position)

    override fun getItemId(position: Int) = getItem(position).id

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.b.root.context
        with(holder.b) {
            tvPair.text = ctx.getString(
                R.string.lang_pair, Language.of(item.source).nameZh, Language.of(item.target).nameZh
            )
            tvTime.text = DateFormat.format("yyyy/MM/dd HH:mm", Date(item.time))
            tvSrc.text = item.srcText
            tvDst.text = item.dstText
            btnFav.setImageResource(if (item.favorite) R.drawable.ic_star_filled else R.drawable.ic_star)
            btnFav.setColorFilter(ctx.getColor(if (item.favorite) R.color.copper else R.color.copper_deep))
            card.setOnClickListener { onClick(item) }
            btnFav.setOnClickListener { onFavorite(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<HistoryItem>() {
        override fun areItemsTheSame(a: HistoryItem, b: HistoryItem) = a.id == b.id
        override fun areContentsTheSame(a: HistoryItem, b: HistoryItem) = a == b
    }
}
