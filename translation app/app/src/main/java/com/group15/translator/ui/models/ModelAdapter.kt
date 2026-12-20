package com.group15.translator.ui.models

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.group15.translator.R
import com.group15.translator.data.Language
import com.group15.translator.databinding.ItemModelBinding

class ModelAdapter(
    private val onDownload: (Language) -> Unit,
    private val onDelete: (Language) -> Unit,
) : ListAdapter<ModelRow, ModelAdapter.VH>(Diff) {

    inner class VH(val b: ItemModelBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemModelBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = getItem(position)
        val lang = row.language
        val ctx = holder.b.root.context
        with(holder.b) {
            tvName.text = lang.nameZh
            tvSub.text = "${lang.nameEn} · ${lang.code}"
            progress.isVisible = row.state == ModelState.DOWNLOADING

            val (labelRes, bg, fg) = when (row.state) {
                ModelState.BUILTIN -> Triple(R.string.models_status_builtin, R.drawable.bg_tag_success, R.color.success_fg)
                ModelState.DOWNLOADED -> Triple(R.string.models_status_downloaded, R.drawable.bg_tag_success, R.color.success_fg)
                ModelState.DOWNLOADING -> Triple(R.string.models_status_downloading, R.drawable.bg_tag_warning, R.color.warning_fg)
                ModelState.NONE -> Triple(R.string.models_status_none, R.drawable.bg_tag, R.color.slate)
            }
            tvStatus.setText(labelRes)
            tvStatus.setBackgroundResource(bg)
            tvStatus.setTextColor(ctx.getColor(fg))

            btnAction.isVisible = row.state != ModelState.BUILTIN
            when (row.state) {
                ModelState.NONE -> {
                    btnAction.isEnabled = true
                    btnAction.setText(R.string.models_download)
                    btnAction.setIconResource(R.drawable.ic_download)
                    btnAction.setOnClickListener { onDownload(lang) }
                }
                ModelState.DOWNLOADED -> {
                    btnAction.isEnabled = true
                    btnAction.setText(R.string.models_delete)
                    btnAction.setIconResource(R.drawable.ic_trash)
                    btnAction.setOnClickListener { onDelete(lang) }
                }
                else -> {
                    btnAction.isEnabled = false
                    btnAction.setText(R.string.models_status_downloading)
                    btnAction.icon = null
                }
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<ModelRow>() {
        override fun areItemsTheSame(a: ModelRow, b: ModelRow) = a.language.code == b.language.code
        override fun areContentsTheSame(a: ModelRow, b: ModelRow) = a == b
    }
}
