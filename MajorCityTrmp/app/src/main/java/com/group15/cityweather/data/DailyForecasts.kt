package com.group15.cityweather.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** 把 3 小時預報依「當地日期」分組，彙整成每日最高/最低、代表天氣、最大降雨機率 */
object DailyForecasts {
    fun from(resp: ForecastResponse): List<DailyForecast> {
        val tz = TimeZone.getTimeZone("GMT").also { it.rawOffset = resp.city.timezone * 1000 }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.TAIWAN).also { it.timeZone = tz }
        val dowFmt = SimpleDateFormat("EEEE", Locale.TAIWAN).also { it.timeZone = tz }
        val dateFmt = SimpleDateFormat("M/d", Locale.TAIWAN).also { it.timeZone = tz }
        val hourFmt = SimpleDateFormat("H", Locale.TAIWAN).also { it.timeZone = tz }
        val todayKey = keyFmt.format(Date())

        return resp.list.groupBy { keyFmt.format(Date(it.dt * 1000)) }
            .toSortedMap()
            .map { (key, items) ->
                // 代表天氣：取最接近中午的那筆
                val rep = items.minByOrNull { kotlin.math.abs(hourFmt.format(Date(it.dt * 1000)).toInt() - 12) }!!
                val first = Date(items.first().dt * 1000)
                DailyForecast(
                    label = if (key == todayKey) "今天" else dowFmt.format(first).replace("星期", "週"),
                    dateText = dateFmt.format(first),
                    condition = rep.condition,
                    min = items.minOf { it.main.tempMin },
                    max = items.maxOf { it.main.tempMax },
                    pop = items.maxOf { it.pop }
                )
            }
    }
}
