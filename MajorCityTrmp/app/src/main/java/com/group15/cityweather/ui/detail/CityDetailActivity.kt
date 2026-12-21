package com.group15.cityweather.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.group15.cityweather.R
import com.group15.cityweather.data.Cities
import com.group15.cityweather.data.CityDetail
import com.group15.cityweather.data.DailyForecasts
import com.group15.cityweather.data.Format
import com.group15.cityweather.data.TempBand
import com.group15.cityweather.data.WeatherIcons
import com.group15.cityweather.databinding.ActivityCityDetailBinding
import com.group15.cityweather.databinding.ItemMetricBinding
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class CityDetailActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_CITY = "city_id"
    }

    private lateinit var b: ActivityCityDetailBinding
    private val vm: DetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val city = Cities.byId(intent.getStringExtra(EXTRA_CITY))
        if (city == null) {
            finish()
            return
        }
        b = ActivityCityDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        b.tvCity.text = city.name
        b.tvPlace.text = "${city.english} · ${city.place}"
        b.btnBack.setOnClickListener { finish() }
        b.btnRetry.setOnClickListener { vm.load() }

        vm.start(city)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { render(it) }
            }
        }
    }

    private fun render(s: DetailState) {
        b.stateLoading.visibility = if (s is DetailState.Loading) View.VISIBLE else View.GONE
        b.stateError.visibility = if (s is DetailState.Error) View.VISIBLE else View.GONE
        b.scroll.visibility = if (s is DetailState.Success) View.VISIBLE else View.GONE
        when (s) {
            is DetailState.Error -> b.tvError.text = s.message
            is DetailState.Success -> bind(s.detail)
            DetailState.Loading -> Unit
        }
    }

    private fun bind(d: CityDetail) {
        val cur = d.current
        val tz = cur.timezone
        val fc = d.forecast

        // 主卡
        b.ivHero.setImageResource(WeatherIcons.forCondition(cur.condition))
        b.tvTemp.text = Format.temp(cur.main.temp)
        b.tvDesc.text = cur.condition.description ?: ""
        b.tvFeels.text = getString(R.string.feels_like, Format.temp(cur.main.feelsLike))
        // 今日最高/最低：優先用預報當日資料，否則用目前資料
        val today = DailyForecasts.from(fc).firstOrNull { it.label == "今天" }
        val hi = maxOf(cur.main.tempMax, today?.max ?: cur.main.tempMax)
        val lo = minOf(cur.main.tempMin, today?.min ?: cur.main.tempMin)
        b.tvRange.text = getString(R.string.today_range, Format.temp(hi), Format.temp(lo))
        val band = TempBand.of(cur.main.temp)
        b.tvBand.text = band.label
        b.tvBand.setBackgroundResource(band.bgRes)
        b.tvBand.setTextColor(getColor(band.fgRes))
        b.tvLocalTime.text = getString(R.string.local_time, Format.clock(cur.dt, tz, "M/d HH:mm"))

        // 數據格
        val pop = fc.list.firstOrNull()?.pop ?: 0.0
        val metrics = listOf(
            Triple(R.drawable.ic_drop, R.string.metric_humidity, "${cur.main.humidity}%"),
            Triple(R.drawable.ic_wind, R.string.metric_wind,
                getString(R.string.wind_value, cur.wind.speed, Format.windDirection(cur.wind.deg))),
            Triple(R.drawable.ic_gauge, R.string.metric_pressure, getString(R.string.pressure_value, cur.main.pressure)),
            Triple(R.drawable.ic_eye, R.string.metric_visibility, getString(R.string.visibility_value, cur.visibility / 1000.0)),
            Triple(R.drawable.ic_cloud, R.string.metric_clouds, getString(R.string.percent_value, cur.clouds.all)),
            Triple(R.drawable.ic_thermo, R.string.metric_pop, Format.percent(pop)),
            Triple(R.drawable.ic_sunrise, R.string.metric_sunrise, Format.clock(cur.sys.sunrise, tz)),
            Triple(R.drawable.ic_sunset, R.string.metric_sunset, Format.clock(cur.sys.sunset, tz))
        )
        b.gridMetrics.removeAllViews()
        metrics.forEach { (icon, label, value) -> addMetric(icon, label, value) }

        // 空氣品質
        val air = d.air?.list?.firstOrNull()
        if (air != null) {
            val aqi = air.main.aqi.coerceIn(1, 5)
            val (fg, bg) = Format.aqiColors(aqi)
            b.tvAqiNum.text = aqi.toString()
            b.tvAqi.text = Format.aqiLabel(aqi)
            b.tvAqi.setTextColor(getColor(fg))
            b.tvAqi.background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 8f * resources.displayMetrics.density
                setColor(getColor(bg))
            }
            b.tvPm25.text = getString(R.string.air_pm25, air.components.pm25)
            b.tvPm10.text = getString(R.string.air_pm10, air.components.pm10)
            bindAqiBar(aqi)
        } else {
            b.tvAqiNum.text = ""
            b.tvAqi.text = getString(R.string.air_unavailable)
            b.tvAqi.background = null
            b.tvAqi.setTextColor(getColor(R.color.slate))
            b.tvPm25.text = ""
            b.tvPm10.text = ""
            b.aqiBar.removeAllViews()
        }

        // 24 小時（前 8 筆）
        b.rvHourly.adapter = HourlyAdapter(fc.list.take(8), fc.city.timezone.takeIf { it != 0 } ?: tz)
        // 5 天
        b.rvDaily.adapter = DailyAdapter(DailyForecasts.from(fc).take(5))
    }

    private fun bindAqiBar(aqi: Int) {
        val bar = b.aqiBar
        bar.removeAllViews()
        val colors = intArrayOf(R.color.success_fg, R.color.olive_deep, R.color.warning_fg, R.color.danger_fg, R.color.danger_fg)
        val gap = (3 * resources.displayMetrics.density).roundToInt()
        for (i in 1..5) {
            val seg = View(this)
            seg.layoutParams = android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                .also { it.marginEnd = if (i < 5) gap else 0 }
            seg.background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 3f * resources.displayMetrics.density
                setColor(if (i <= aqi) getColor(colors[i - 1]) else getColor(R.color.rule))
            }
            bar.addView(seg)
        }
    }

    private fun addMetric(@DrawableRes icon: Int, label: Int, value: String) {
        val mb = ItemMetricBinding.inflate(LayoutInflater.from(this), b.gridMetrics, false)
        mb.ivIcon.setImageResource(icon)
        mb.tvLabel.setText(label)
        mb.tvValue.text = value
        val lp = GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f)
        ).apply { width = 0 }
        b.gridMetrics.addView(mb.root, lp)
    }
}
