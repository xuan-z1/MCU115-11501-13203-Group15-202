package com.group15.cityweather.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.group15.cityweather.R
import com.group15.cityweather.data.Format
import com.group15.cityweather.data.TempBand
import com.group15.cityweather.data.WeatherIcons
import com.group15.cityweather.databinding.ItemCityBinding
import com.group15.cityweather.databinding.ItemCitySkeletonBinding

class CityAdapter(
    private val onOpen: (CityRow.Ready) -> Unit,
    private val onRetry: (CityRow.Failed) -> Unit
) : ListAdapter<CityRow, RecyclerView.ViewHolder>(Diff) {

    private companion object {
        const val T_LOADING = 0
        const val T_CITY = 1

        val Diff = object : DiffUtil.ItemCallback<CityRow>() {
            override fun areItemsTheSame(a: CityRow, b: CityRow) = a.city.id == b.city.id
            override fun areContentsTheSame(a: CityRow, b: CityRow) = a == b
        }
    }

    override fun getItemViewType(position: Int) =
        if (getItem(position) is CityRow.Loading) T_LOADING else T_CITY

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == T_LOADING) {
            object : RecyclerView.ViewHolder(ItemCitySkeletonBinding.inflate(inf, parent, false).root) {}
        } else CityHolder(ItemCityBinding.inflate(inf, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        (holder as? CityHolder)?.bind(getItem(position))
    }

    inner class CityHolder(private val b: ItemCityBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(row: CityRow) {
            val c = row.city
            b.tvName.text = c.name
            b.tvPlace.text = "${c.english} · ${c.place}"
            when (row) {
                is CityRow.Ready -> {
                    val w = row.weather
                    b.groupOk.visibility = View.VISIBLE
                    b.tvError.visibility = View.GONE
                    b.ivIcon.setImageResource(WeatherIcons.forCondition(w.condition))
                    b.ivIcon.imageTintList = null
                    b.tvTemp.text = Format.temp(w.main.temp)
                    b.tvDesc.text = w.condition.description ?: ""
                    val band = TempBand.of(w.main.temp)
                    b.tvTag.text = band.label
                    b.tvTag.setBackgroundResource(band.bgRes)
                    b.tvTag.setTextColor(b.root.context.getColor(band.fgRes))
                    b.tvRange.text = b.root.context.getString(
                        R.string.city_range, Format.temp(w.main.tempMax), Format.temp(w.main.tempMin)
                    )
                    b.tvHumidity.text = b.root.context.getString(R.string.city_humidity, w.main.humidity)
                    b.card.setOnClickListener { onOpen(row) }
                }
                is CityRow.Failed -> {
                    b.groupOk.visibility = View.GONE
                    b.tvError.visibility = View.VISIBLE
                    b.ivIcon.setImageResource(R.drawable.ic_refresh)
                    b.ivIcon.imageTintList = android.content.res.ColorStateList.valueOf(
                        b.root.context.getColor(R.color.danger_fg)
                    )
                    b.card.setOnClickListener { onRetry(row) }
                }
                is CityRow.Loading -> Unit
            }
        }
    }
}
