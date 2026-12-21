package com.group15.cityweather.data

import com.group15.cityweather.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/** 溫度色階：冷 / 舒適 / 熱 */
enum class TempBand(val fgRes: Int, val bgRes: Int, val label: String) {
    COLD(R.color.olive_deep, R.drawable.bg_tag_cold, "偏涼"),
    MILD(R.color.copper_deep, R.drawable.bg_tag, "舒適"),
    HOT(R.color.danger_fg, R.drawable.bg_danger_tag, "炎熱");

    companion object {
        fun of(temp: Double) = when {
            temp < 15 -> COLD
            temp >= 28 -> HOT
            else -> MILD
        }
    }
}

object Format {
    fun temp(t: Double): String = "${t.roundToInt()}°"

    /** 以城市時區（timezone 秒數）格式化 Unix 秒數 */
    fun clock(epochSec: Long, tzOffsetSec: Int, pattern: String = "HH:mm"): String {
        val f = SimpleDateFormat(pattern, Locale.TAIWAN)
        f.timeZone = TimeZone.getTimeZone("GMT").also { it.rawOffset = tzOffsetSec * 1000 }
        return f.format(Date(epochSec * 1000))
    }

    fun deviceClock(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale.TAIWAN).format(Date(millis))

    private val dirs = arrayOf("北", "東北", "東", "東南", "南", "西南", "西", "西北")
    fun windDirection(deg: Int): String = dirs[(((deg % 360) + 360) % 360 / 45.0 + 0.5).toInt() % 8] + "風"

    fun aqiLabel(aqi: Int): String = when (aqi) {
        1 -> "良好"
        2 -> "普通"
        3 -> "對敏感族群不健康"
        4 -> "不健康"
        else -> "非常不健康"
    }

    /** AQI 對應的 (文字色, 底色) */
    fun aqiColors(aqi: Int): Pair<Int, Int> = when (aqi) {
        1 -> R.color.success_fg to R.color.success_bg
        2 -> R.color.copper_deep to R.color.stat_bg
        3 -> R.color.warning_fg to R.color.warning_bg
        else -> R.color.danger_fg to R.color.danger_bg
    }

    fun percent(p: Double): String = "${(p * 100).roundToInt()}%"
}
