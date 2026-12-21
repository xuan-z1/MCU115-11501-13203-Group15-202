package com.group15.cityweather.data

import com.google.gson.Gson
import com.group15.cityweather.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** API 相關錯誤，訊息直接給使用者看 */
class WeatherException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * 以 OkHttp + Gson 呼叫 OpenWeather（與老師範例相同技術），
 * 但改用經緯度查詢、並包成 suspend 函式。
 */
object WeatherApi {
    private const val BASE = "https://api.openweathermap.org/data/2.5/"

    val gson = Gson()

    // 共用同一個 client（連線池、執行緒池）
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    val hasKey: Boolean get() = BuildConfig.OPENWEATHER_API_KEY.isNotBlank()

    suspend fun current(city: City): CurrentWeather =
        get("weather", city, CurrentWeather::class.java)

    suspend fun forecast(city: City): ForecastResponse =
        get("forecast", city, ForecastResponse::class.java)

    suspend fun air(city: City): AirPollutionResponse =
        get("air_pollution", city, AirPollutionResponse::class.java, withLang = false)

    private suspend fun <T> get(
        path: String,
        city: City,
        type: Class<T>,
        withLang: Boolean = true
    ): T = withContext(Dispatchers.IO) {
        if (!hasKey) throw WeatherException("尚未設定 OpenWeather API Key")
        val url = (BASE + path).toHttpUrl().newBuilder()
            .addQueryParameter("lat", city.lat.toString())
            .addQueryParameter("lon", city.lon.toString())
            .addQueryParameter("appid", BuildConfig.OPENWEATHER_API_KEY)
            .apply {
                if (withLang) {
                    addQueryParameter("units", "metric")
                    addQueryParameter("lang", "zh_tw")
                }
            }
            .build()
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.code == 401 -> throw WeatherException("API Key 無效或尚未啟用")
                    resp.code == 429 -> throw WeatherException("請求次數過多，請稍後再試")
                    !resp.isSuccessful -> throw WeatherException("伺服器錯誤（${resp.code}）")
                }
                gson.fromJson(body, type) ?: throw WeatherException("回應內容為空")
            }
        } catch (e: WeatherException) {
            throw e
        } catch (e: IOException) {
            throw WeatherException("網路連線失敗，請檢查網路", e)
        } catch (e: com.google.gson.JsonParseException) {
            throw WeatherException("資料格式錯誤", e)
        }
    }
}
