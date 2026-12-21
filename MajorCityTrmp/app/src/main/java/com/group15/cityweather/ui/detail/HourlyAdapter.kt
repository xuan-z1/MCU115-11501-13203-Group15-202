package com.group15.cityweather.ui.detail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.group15.cityweather.data.ForecastItem
import com.group15.cityweather.data.Format
import com.group15.cityweather.data.WeatherIcons
import com.group15.cityweather.databinding.ItemHourlyBinding

class HourlyAdapter(
    private val items: List<ForecastItem>,
    private val tzOffset: Int
) : RecyclerView.Adapter<HourlyAdapter.VH>() {

    inner class VH(val b: ItemHourlyBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemHourlyBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val it = items[position]
        holder.b.tvTime.text = Format.clock(it.dt, tzOffset)
        holder.b.ivIcon.setImageResource(WeatherIcons.forCondition(it.condition))
        holder.b.tvTemp.text = Format.temp(it.main.temp)
        holder.b.tvPop.text = Format.percent(it.pop)
        holder.b.tvPop.alpha = if (it.pop >= 0.1) 1f else 0.45f
    }
}
