package com.group15.cityweather.data

/** 地理區域，用於首頁篩選 */
enum class Region(val label: String) {
    NORTH("北部"), CENTRAL("中部"), SOUTH("南部"), EAST("東部"), ISLAND("離島")
}

/**
 * 一個縣市。畫面顯示用 [name]，查詢天氣用 [lat]/[lon]（比城市名稱準確）。
 * [place] 是實際查詢的地點（例如新北市查板橋）。
 */
data class City(
    val id: String,
    val name: String,
    val english: String,
    val place: String,
    val lat: Double,
    val lon: Double,
    val region: Region
)
