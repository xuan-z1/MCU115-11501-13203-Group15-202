# 臺灣天氣 CityWeather

臺灣 20 個縣市即時天氣 Android App（Kotlin + XML + ViewBinding，OkHttp + Gson + coroutines）。配色沿用「原・語」與「譯・YI」的象牙白 × 銅色 × 墨黑。

## 與老師範例的對照

| 項目 | 老師範例 | 本專案 |
|---|---|---|
| 縣市 | Spinner 選一個（含 Jingmen 查錯地方） | 20 個縣市全部同時顯示；一律以經緯度查詢，名稱用自己的中文名 |
| 選城市 | Spinner + Button | 下拉快速查詢（ExposedDropdownMenu）+ 區域篩選 Chip + 排序 |
| 結果 | AlertDialog（溫度、濕度） | 獨立詳細頁：體感、風向風速、氣壓、能見度、雲量、日出日落、降雨機率 |
| 預報 | 無 | 24 小時（3 小時一筆）＋ 5 天預報與溫度範圍條 |
| 空氣品質 | 無 | AQI 1–5、PM2.5、PM10 |
| 載入 | 無 | 骨架佔位、下拉更新、20 城並行抓取、個別失敗可單獨重試 |
| 離線 | 無 | SharedPreferences 快取、警示橫幅；10 分鐘內重開不重抓 |
| 圖示 | 無 | 自製銅色線條向量天氣圖示（日夜版） |
| API Key | 寫死在程式 | `local.properties` → `BuildConfig`，缺少時顯示提示卡 |

## 設定 API Key

在專案根目錄的 `local.properties`（已被 .gitignore，不會進 git）加入：

```
OPENWEATHER_API_KEY=你的金鑰
```

使用 `/data/2.5/weather`、`/forecast`、`/air_pollution`（免費方案可用）。

## 縣市清單

臺北市、新北市（板橋）、基隆市、桃園市、新竹市、苗栗縣（苗栗市）、臺中市、彰化縣（彰化市）、南投縣（南投市）、雲林縣（斗六市）、嘉義市、臺南市、高雄市、屏東縣（屏東市）、宜蘭縣（宜蘭市）、花蓮縣（花蓮市）、臺東縣（臺東市）、澎湖縣（馬公市）、金門縣（金城鎮）、連江縣（南竿）。

## 架構

```
com.group15.cityweather
├─ data/   City, Cities, WeatherModels, WeatherApi, WeatherRepository, WeatherIcons, Format, DailyForecasts
├─ ui/main/    MainActivity, MainViewModel, CityAdapter
└─ ui/detail/  CityDetailActivity, DetailViewModel, HourlyAdapter, DailyAdapter, RangeBarView
```

## VS Code 開發

1. 需要 JDK 17、Android SDK（`local.properties` 的 `sdk.dir`）。
2. `Cmd+Shift+B` 執行「Build (assembleDebug)」，或 `./gradlew assembleDebug`。
3. 先用「Start emulator (Pixel_8)」啟動模擬器，再執行「Install & Run」。
