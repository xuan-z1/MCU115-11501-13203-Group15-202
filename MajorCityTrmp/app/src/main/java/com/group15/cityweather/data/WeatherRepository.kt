package com.group15.cityweather.data

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** 首頁載入結果：每個城市成功或失敗各自獨立 */
data class OverviewResult(
    val data: Map<String, CurrentWeather>,
    val failed: Set<String>,
    val savedAt: Long,
    val fromCache: Boolean
)

/** 並行抓取、SharedPreferences 快取、10 分鐘節流 */
class WeatherRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("weather_cache", Context.MODE_PRIVATE)

    companion object {
        private const val KEY = "snapshot"
        const val FRESH_MS = 10 * 60 * 1000L
        private const val CONCURRENCY = 6
    }

    fun cached(): WeatherSnapshot? = runCatching {
        prefs.getString(KEY, null)?.let { WeatherApi.gson.fromJson(it, WeatherSnapshot::class.java) }
    }.getOrNull()?.takeIf { it.entries.isNotEmpty() }

    fun isFresh(s: WeatherSnapshot?): Boolean =
        s != null && System.currentTimeMillis() - s.savedAt < FRESH_MS

    /** 抓 20 個城市；失敗的城市保留舊快取（若有），並標記為 failed。 */
    suspend fun loadOverview(): OverviewResult = coroutineScope {
        val old = cached()
        val gate = Semaphore(CONCURRENCY)
        val results = Cities.all.map { city ->
            city to async {
                gate.withPermit { runCatching { WeatherApi.current(city) } }
            }
        }.map { (city, d) -> city to d.await() }

        val fresh = results.filter { it.second.isSuccess }.associate { it.first.id to it.second.getOrThrow() }
        val failedIds = results.filter { it.second.isFailure }.map { it.first.id }.toSet()

        if (fresh.isEmpty()) {
            val err = results.first().second.exceptionOrNull()
            if (old != null) {
                return@coroutineScope OverviewResult(old.entries, failedIds, old.savedAt, true)
            }
            throw (err ?: WeatherException("無法取得天氣資料"))
        }
        val merged = (old?.entries ?: emptyMap()) + fresh
        val now = System.currentTimeMillis()
        // 只有全部成功才更新時間戳，否則保留舊時間讓下次重抓
        val savedAt = if (failedIds.isEmpty()) now else (old?.savedAt ?: 0L)
        prefs.edit().putString(KEY, WeatherApi.gson.toJson(WeatherSnapshot(savedAt, merged))).apply()
        OverviewResult(merged, failedIds, now, false)
    }

    suspend fun loadOne(city: City): CurrentWeather {
        val cur = WeatherApi.current(city)
        val old = cached()
        val merged = (old?.entries ?: emptyMap()) + (city.id to cur)
        prefs.edit().putString(KEY, WeatherApi.gson.toJson(WeatherSnapshot(old?.savedAt ?: 0L, merged))).apply()
        return cur
    }

    suspend fun loadDetail(city: City): CityDetail = coroutineScope {
        val cur = async { WeatherApi.current(city) }
        val fc = async { WeatherApi.forecast(city) }
        // 空氣品質失敗不影響主要內容
        val air = async { runCatching { WeatherApi.air(city) }.getOrNull() }
        CityDetail(cur.await(), fc.await(), air.await())
    }
}
