package com.group15.cityweather.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group15.cityweather.data.CurrentWeather
import com.group15.cityweather.data.Cities
import com.group15.cityweather.data.City
import com.group15.cityweather.data.Region
import com.group15.cityweather.data.WeatherApi
import com.group15.cityweather.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortMode { GEO, HOT_FIRST, COLD_FIRST;
    fun next() = entries[(ordinal + 1) % entries.size]
}

/** 一張城市卡的狀態 */
sealed interface CityRow {
    val city: City
    data class Loading(override val city: City) : CityRow
    data class Failed(override val city: City) : CityRow
    data class Ready(override val city: City, val weather: CurrentWeather) : CityRow
}

data class MainState(
    val weather: Map<String, CurrentWeather> = emptyMap(),
    val failed: Set<String> = emptySet(),
    val loading: Boolean = false,        // 尚無任何資料、首次載入
    val refreshing: Boolean = false,
    val savedAt: Long = 0,
    val fromCache: Boolean = false,      // 目前資料是否為舊快取
    val offline: Boolean = false,        // 剛剛重新整理失敗
    val fatalError: String? = null,      // 完全沒有資料可顯示
    val missingKey: Boolean = false,
    val region: Region? = null,
    val sort: SortMode = SortMode.GEO
) {
    /** 全臺統計（不受篩選影響） */
    val ready: List<Pair<City, CurrentWeather>>
        get() = Cities.all.mapNotNull { c -> weather[c.id]?.let { c to it } }

    /** 篩選 + 排序後要顯示的卡片 */
    val rows: List<CityRow>
        get() {
            val list = Cities.all.filter { region == null || it.region == region }
                .map { c ->
                    val w = weather[c.id]
                    when {
                        w != null -> CityRow.Ready(c, w)
                        c.id in failed || fatalError != null -> CityRow.Failed(c)
                        else -> CityRow.Loading(c)
                    }
                }
            return when (sort) {
                SortMode.GEO -> list
                SortMode.HOT_FIRST -> list.sortedByDescending { (it as? CityRow.Ready)?.weather?.main?.temp ?: Double.NEGATIVE_INFINITY }
                SortMode.COLD_FIRST -> list.sortedBy { (it as? CityRow.Ready)?.weather?.main?.temp ?: Double.POSITIVE_INFINITY }
            }
        }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = WeatherRepository(app)
    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    init {
        if (!WeatherApi.hasKey) {
            _state.update { it.copy(missingKey = true) }
        } else {
            val cached = repo.cached()
            if (cached != null) {
                _state.update {
                    it.copy(weather = cached.entries, savedAt = cached.savedAt, fromCache = true)
                }
            }
            // 10 分鐘內重開不重抓
            if (!repo.isFresh(cached)) refresh(manual = false)
        }
    }

    fun refresh(manual: Boolean = true) {
        if (!WeatherApi.hasKey) return
        if (_state.value.refreshing || _state.value.loading) return
        val hasData = _state.value.weather.isNotEmpty()
        _state.update { it.copy(loading = !hasData, refreshing = hasData, fatalError = null, failed = emptySet()) }
        viewModelScope.launch {
            try {
                val r = repo.loadOverview()
                _state.update {
                    it.copy(
                        weather = r.data, failed = r.failed, savedAt = r.savedAt,
                        fromCache = r.fromCache, offline = r.fromCache,
                        loading = false, refreshing = false, fatalError = null
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, refreshing = false, offline = true, fatalError = e.message ?: "未知錯誤")
                }
            }
        }
    }

    /** 單一城市重試 */
    fun retry(city: City) {
        _state.update { it.copy(failed = it.failed - city.id, fatalError = null) }
        viewModelScope.launch {
            try {
                val w = repo.loadOne(city)
                _state.update { it.copy(weather = it.weather + (city.id to w)) }
            } catch (e: Exception) {
                _state.update { it.copy(failed = it.failed + city.id) }
            }
        }
    }

    fun setRegion(r: Region?) = _state.update { it.copy(region = r) }
    fun cycleSort() = _state.update { it.copy(sort = it.sort.next()) }
}
