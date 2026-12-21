package com.group15.cityweather.data

import com.google.gson.annotations.SerializedName

/** 天氣狀況（weather 陣列的一筆） */
data class Condition(
    val id: Int = 800,
    val main: String? = null,
    val description: String? = null,
    val icon: String? = null
)

data class MainInfo(
    val temp: Double = 0.0,
    @SerializedName("feels_like") val feelsLike: Double = 0.0,
    @SerializedName("temp_min") val tempMin: Double = 0.0,
    @SerializedName("temp_max") val tempMax: Double = 0.0,
    val pressure: Int = 0,
    val humidity: Int = 0
)

data class Wind(val speed: Double = 0.0, val deg: Int = 0)
data class Clouds(val all: Int = 0)
data class Sys(val sunrise: Long = 0, val sunset: Long = 0)

/** /data/2.5/weather */
data class CurrentWeather(
    val weather: List<Condition> = emptyList(),
    val main: MainInfo = MainInfo(),
    val visibility: Int = 0,
    val wind: Wind = Wind(),
    val clouds: Clouds = Clouds(),
    val dt: Long = 0,
    val sys: Sys = Sys(),
    val timezone: Int = 0
) {
    val condition: Condition get() = weather.firstOrNull() ?: Condition()
}

/** /data/2.5/forecast 的一筆（3 小時） */
data class ForecastItem(
    val dt: Long = 0,
    val main: MainInfo = MainInfo(),
    val weather: List<Condition> = emptyList(),
    val pop: Double = 0.0
) {
    val condition: Condition get() = weather.firstOrNull() ?: Condition()
}

data class ForecastCity(val timezone: Int = 0)

data class ForecastResponse(
    val list: List<ForecastItem> = emptyList(),
    val city: ForecastCity = ForecastCity()
)

data class AirComponents(
    @SerializedName("pm2_5") val pm25: Double = 0.0,
    val pm10: Double = 0.0
)

data class AirMain(val aqi: Int = 1)
data class AirItem(val main: AirMain = AirMain(), val components: AirComponents = AirComponents())
data class AirPollutionResponse(val list: List<AirItem> = emptyList())

/** 首頁快取用：每個城市的目前天氣 */
data class WeatherSnapshot(
    val savedAt: Long = 0,
    val entries: Map<String, CurrentWeather> = emptyMap()
)

/** 詳細頁整包資料 */
data class CityDetail(
    val current: CurrentWeather,
    val forecast: ForecastResponse,
    val air: AirPollutionResponse?
)

/** 每日預報彙整後的一列 */
data class DailyForecast(
    val label: String,
    val dateText: String,
    val condition: Condition,
    val min: Double,
    val max: Double,
    val pop: Double
)
