package com.group15.cityweather.ui.detail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.group15.cityweather.data.DailyForecast
import com.group15.cityweather.data.Format
import com.group15.cityweather.data.WeatherIcons
import com.group15.cityweather.databinding.ItemDailyBinding

class DailyAdapter(private val items: List<DailyForecast>) :
    RecyclerView.Adapter<DailyAdapter.VH>() {

    private val gMin = items.minOfOrNull { it.min } ?: 0.0
    private val gMax = items.maxOfOrNull { it.max } ?: 1.0

    inner class VH(val b: ItemDailyBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemDailyBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val d = items[position]
        holder.b.tvDay.text = d.label
        holder.b.tvDate.text = d.dateText
        holder.b.ivIcon.setImageResource(WeatherIcons.forCondition(d.condition))
        holder.b.tvPop.text = Format.percent(d.pop)
        holder.b.tvPop.alpha = if (d.pop >= 0.1) 1f else 0.4f
        holder.b.tvMin.text = Format.temp(d.min)
        holder.b.tvMax.text = Format.temp(d.max)
        holder.b.range.setRange(d.min, d.max, gMin, gMax)
        holder.b.divider.visibility = if (position == items.lastIndex) android.view.View.GONE else android.view.View.VISIBLE
    }
}
