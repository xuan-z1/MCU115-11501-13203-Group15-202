package com.group15.cityweather.data

import androidx.annotation.DrawableRes
import com.group15.cityweather.R

/** 依 OpenWeather 的 weather id 與 icon（結尾 d/n）對應自製向量圖示 */
object WeatherIcons {
    @DrawableRes
    fun forCondition(c: Condition): Int {
        val night = c.icon?.endsWith("n") == true
        return when (c.id) {
            in 200..232 -> R.drawable.ic_wx_thunder
            in 300..321, in 500..531 -> R.drawable.ic_wx_rain
            in 600..622 -> R.drawable.ic_wx_snow
            in 700..781 -> R.drawable.ic_wx_mist
            800 -> if (night) R.drawable.ic_wx_clear_night else R.drawable.ic_wx_clear_day
            801 -> if (night) R.drawable.ic_wx_few_night else R.drawable.ic_wx_few_day
            802, 803 -> R.drawable.ic_wx_cloudy
            804 -> R.drawable.ic_wx_overcast
            else -> R.drawable.ic_wx_cloudy
        }
    }
}
