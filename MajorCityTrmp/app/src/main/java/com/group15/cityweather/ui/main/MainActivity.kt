package com.group15.cityweather.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.chip.Chip
import com.group15.cityweather.R
import com.group15.cityweather.data.Cities
import com.group15.cityweather.data.Format
import com.group15.cityweather.data.Region
import com.group15.cityweather.databinding.ActivityMainBinding
import com.group15.cityweather.ui.detail.CityDetailActivity
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private val vm: MainViewModel by viewModels()

    private val adapter = CityAdapter(
        onOpen = { openDetail(it.city.id) },
        onRetry = { vm.retry(it.city) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Edge-to-edge：把系統列高度加到根容器 padding
        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        b.rvCities.adapter = adapter
        b.rvCities.itemAnimator = null
        b.swipe.setColorSchemeResources(R.color.copper_deep)
        b.swipe.setProgressBackgroundColorSchemeResource(R.color.surface)
        b.swipe.setOnRefreshListener { vm.refresh(manual = true) }
        b.btnRetry.setOnClickListener { vm.refresh(manual = true) }
        b.btnSort.setOnClickListener { vm.cycleSort() }

        setupChips()
        setupQuickSearch()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { render(it) }
            }
        }
    }

    private fun setupChips() {
        fun addChip(label: String, region: Region?, checked: Boolean) {
            val chip = Chip(this).apply {
                id = View.generateViewId()
                text = label
                isCheckable = true
                isCheckedIconVisible = false
                isChecked = checked
                chipCornerRadius = 20f * resources.displayMetrics.density
                chipStrokeWidth = 1.5f * resources.displayMetrics.density
                setChipStrokeColorResource(R.color.rule)
                setChipBackgroundColorResource(R.color.chip_bg)
                setTextColor(getColorStateList(R.color.chip_text))
                setOnClickListener { vm.setRegion(region) }
            }
            b.chipRegions.addView(chip)
        }
        addChip(getString(R.string.region_all), null, true)
        Region.entries.forEach { addChip(it.label, it, false) }
    }

    private fun setupQuickSearch() {
        val names = Cities.all.map { it.name }
        b.acQuick.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, names))
        b.acQuick.setOnItemClickListener { _, _, pos, _ ->
            val city = Cities.all.first { it.name == b.acQuick.adapter.getItem(pos) as String }
            b.acQuick.setText("", false)
            openDetail(city.id)
        }
    }

    private fun openDetail(id: String) {
        startActivity(Intent(this, CityDetailActivity::class.java).putExtra(CityDetailActivity.EXTRA_CITY, id))
    }

    private fun render(s: MainState) {
        b.swipe.isRefreshing = s.refreshing
        b.cardKey.visibility = if (s.missingKey) View.VISIBLE else View.GONE
        b.cardError.visibility = if (s.fatalError != null && s.weather.isEmpty()) View.VISIBLE else View.GONE
        b.tvError.text = s.fatalError

        // 副標題
        b.tvSubtitle.text = when {
            s.savedAt > 0 && !s.loading -> getString(R.string.main_subtitle, Format.deviceClock(s.savedAt))
            else -> getString(R.string.main_subtitle_loading)
        }

        // 快取 / 離線橫幅
        val showBanner = s.weather.isNotEmpty() && s.savedAt > 0 && s.offline
        b.cardBanner.visibility = if (showBanner) View.VISIBLE else View.GONE
        if (showBanner) b.tvBanner.text = getString(R.string.offline_banner, Format.deviceClock(s.savedAt))

        // 概況卡
        val ready = s.ready
        b.cardSummary.visibility = if (ready.isEmpty()) View.GONE else View.VISIBLE
        if (ready.isNotEmpty()) {
            val hot = ready.maxBy { it.second.main.temp }
            val cold = ready.minBy { it.second.main.temp }
            b.tvHotTemp.text = Format.temp(hot.second.main.temp)
            b.tvHotCity.text = hot.first.name
            b.tvColdTemp.text = Format.temp(cold.second.main.temp)
            b.tvColdCity.text = cold.first.name
            val avg = ready.map { it.second.main.temp }.average()
            b.tvAvgTemp.text = "${avg.roundToInt()}°"
            b.tvAvgNote.text = "${ready.size} 縣市平均"
        }

        // 排序鈕
        b.btnSort.text = getString(
            when (s.sort) {
                SortMode.GEO -> R.string.sort_geo
                SortMode.HOT_FIRST -> R.string.sort_hot
                SortMode.COLD_FIRST -> R.string.sort_cold
            }
        )

        val rows = if (s.missingKey) emptyList() else s.rows
        b.tvCount.text = getString(R.string.city_count, rows.size)
        adapter.submitList(rows)
    }
}
