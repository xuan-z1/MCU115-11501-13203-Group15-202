package com.group15.translator.ui.translate

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.group15.translator.data.Language
import com.group15.translator.databinding.ItemLanguageBinding

data class LanguageRow(val language: Language, val downloaded: Boolean, val selected: Boolean)

class LanguageAdapter(private val onPick: (Language) -> Unit) :
    ListAdapter<LanguageRow, LanguageAdapter.VH>(Diff) {

    inner class VH(val b: ItemLanguageBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemLanguageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = getItem(position)
        val lang = row.language
        with(holder.b) {
            tvName.text = lang.nameZh
            tvSub.text = if (lang.isAuto) lang.nameEn else "${lang.nameEn} · ${lang.code}"
            tvTag.isVisible = row.downloaded && !lang.isAuto
            ivCheck.isVisible = row.selected
            card.strokeColor = root.context.getColor(
                if (row.selected) com.group15.translator.R.color.copper else com.group15.translator.R.color.rule
            )
            card.setOnClickListener { onPick(lang) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<LanguageRow>() {
        override fun areItemsTheSame(a: LanguageRow, b: LanguageRow) = a.language.code == b.language.code
        override fun areContentsTheSame(a: LanguageRow, b: LanguageRow) = a == b
    }
}
