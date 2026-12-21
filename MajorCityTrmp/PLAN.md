# 台灣主要城市天氣 App — 實作計畫（Opus 規劃 → Sonnet 實作）

老師範例：`/Users/yucheng/Downloads/MajorCityTemp`（Spinner 選城市 → Button → OkHttp + Gson 呼叫 OpenWeather `/data/2.5/weather?q=Taipei` → AlertDialog 顯示溫度、濕度）。
作業要求：除了台北，還要顯示以下 19 個縣市（括號為實際查詢的地點）。
本專案要在功能、架構、版面上都明顯優於範例，並沿用使用者在期末專題與上一份翻譯作業的「象牙白 × 銅色 × 墨黑」風格。

## 1. 專案設定
- 專案根目錄：`/Users/yucheng/MCU115-13202-13203-Group15/MajorCityTrmp`（資料夾名稱是使用者開的，不要改）。
- 直接沿用 `../translation app` 的建置設定：AGP 9.3.3（內建 Kotlin）、Gradle 9.5.0 wrapper、`gradle.properties`、`gradle/libs.versions.toml` 寫法、`.gitignore`、`.vscode/`（改套件名稱與啟動的 Activity）。
- `namespace` / `applicationId` = `com.group15.cityweather`；minSdk 26；compile/target 37；ViewBinding；Kotlin + XML，不用 Compose。
- 網路：**跟老師一樣用 OkHttp 4.12.0 + Gson**（作業重點），搭配 coroutines + lifecycle（viewModelScope）。
- **API Key 不可寫死在程式碼或進 git**：寫在 `local.properties` 的 `OPENWEATHER_API_KEY=...`（local.properties 已被 .gitignore），`app/build.gradle.kts` 讀出來放進 `BuildConfig.OPENWEATHER_API_KEY`（`buildFeatures { buildConfig = true }`）。key 沒設定時 App 顯示提示卡而不是崩潰。README 說明如何設定。
  - 使用者的 key 已經由 Opus 寫入 `local.properties`，不要改動、不要印出來、不要寫進其他檔案。
- 可用的 API（已用這把 key 實測）：`/data/2.5/weather` ✅、`/data/2.5/forecast`（5 天 / 3 小時）✅、`/data/2.5/air_pollution` ✅；`/data/2.5/group` ❌（401，不能用）。
- 一律用 **經緯度** 查詢（`lat`、`lon`），`units=metric`、`lang=zh_tw`。用城市名稱查會查錯地方（例如老師文件裡的 Jingmen 其實是 Kinmen）。

## 2. 城市資料（`data/Cities.kt`，依北→南→東→離島排序）
| 中文 | 英文 | 實際地點 | lat | lon | 區域 |
|---|---|---|---|---|---|
| 臺北市 | Taipei City | 臺北市 | 25.0330 | 121.5654 | 北部 |
| 新北市 | New Taipei City | 板橋 | 25.0143 | 121.4672 | 北部 |
| 基隆市 | Keelung City | 基隆 | 25.1276 | 121.7392 | 北部 |
| 桃園市 | Taoyuan City | 桃園 | 24.9936 | 121.3010 | 北部 |
| 新竹市 | Hsinchu City | 新竹 | 24.8039 | 120.9647 | 北部 |
| 苗栗縣 | Miaoli County | 苗栗市 | 24.5602 | 120.8214 | 中部 |
| 臺中市 | Taichung City | 臺中 | 24.1477 | 120.6736 | 中部 |
| 彰化縣 | Changhua County | 彰化市 | 24.0809 | 120.5385 | 中部 |
| 南投縣 | Nantou County | 南投市 | 23.9097 | 120.6838 | 中部 |
| 雲林縣 | Yunlin County | 斗六市 | 23.7092 | 120.5434 | 中部 |
| 嘉義市 | Chiayi City | 嘉義 | 23.4801 | 120.4491 | 南部 |
| 臺南市 | Tainan City | 臺南 | 22.9999 | 120.2270 | 南部 |
| 高雄市 | Kaohsiung City | 高雄 | 22.6273 | 120.3014 | 南部 |
| 屏東縣 | Pingtung County | 屏東市 | 22.6690 | 120.4862 | 南部 |
| 宜蘭縣 | Yilan County | 宜蘭市 | 24.7570 | 121.7533 | 東部 |
| 花蓮縣 | Hualien County | 花蓮市 | 23.9871 | 121.6015 | 東部 |
| 臺東縣 | Taitung County | 臺東市 | 22.7583 | 121.1444 | 東部 |
| 澎湖縣 | Penghu County | 馬公市 | 23.5655 | 119.5793 | 離島 |
| 金門縣 | Kinmen County | 金城鎮 | 24.4366 | 118.3186 | 離島 |
| 連江縣 | Lienchiang County | 南竿 | 26.1597 | 119.9496 | 離島 |

畫面上的城市名稱用我們自己的中文名，不要用 API 回傳的 `name`（例如 API 回傳 "Jincheng"）。

## 3. 配色與風格（同上一份作業）
colors：ivory `#FFF9ED`、ink `#292D31`、slate `#41464B`、copper `#98694C`、copper_deep `#7E5239`、copper_light `#C9976F`、olive_deep `#6F6040`、surface `#FFFFFF`、rule `#E9E2D2`、stat_bg `#F0E3D5`、success/warning/danger 的 fg/bg 組。
Theme `Theme.Material3.Light.NoActionBar`；卡片圓角 16dp、1.5dp rule 邊框、無陰影；按鈕圓角 14dp、按下縮放動畫；標題 serif 粗體。可直接從 `../translation app/app/src/main/res` 複製 `colors.xml`、`themes.xml`、`animator/`、`color/btn_*` 再調整。
- 溫度色階（標籤底色，仍在暖色系內）：< 15°C olive_deep 系（冷）、15–27°C copper 系、≥ 28°C danger 系（熱）。
- 自製一組 vector 天氣圖示（銅色線條風格）：晴（日/夜）、少雲（日/夜）、多雲、陰、雨、雷雨、雪、霧；依 OpenWeather `weather[0].id` 與 `icon` 的 d/n 對應。不要從網路載圖。

## 4. 畫面與功能（★ = 比範例多的）
### 4.1 首頁 MainActivity（城市總覽）
- 標題「臺灣天氣」+ 副標「20 個縣市即時天氣 · 更新於 HH:mm」。
- ★概況卡（stat_bg）：全臺最高溫城市、最低溫城市、平均氣溫。
- ★快速查詢：保留老師的「下拉選城市」概念，用 Material `ExposedDropdownMenu`（AutoCompleteTextView）選城市 → 開啟詳細頁（取代 AlertDialog）。
- ★區域篩選 ChipGroup：全部 / 北部 / 中部 / 南部 / 東部 / 離島。
- ★排序：預設地理順序；可切換「溫度高→低」「溫度低→高」（小 icon 按鈕或 chip）。
- RecyclerView 城市卡：中文縣市名 + 實際地點小字、天氣圖示、中文天氣描述、目前溫度（大字）、最高/最低、濕度、溫度色階標籤。點卡片進詳細頁。
- ★SwipeRefreshLayout 下拉更新；20 個城市用 `async` 並行抓取（OkHttp 共用一個 client，設 timeout），個別失敗只讓該卡顯示「載入失敗，點此重試」，不影響其他卡。
- ★Shimmer 風格的 placeholder（簡單用淺色方塊即可，不另加套件）載入中顯示。
- ★離線快取：最後一次成功資料存 SharedPreferences（Gson 序列化），沒網路時先顯示快取並用 warning 色小卡提示「目前顯示 HH:mm 的資料」。
- ★10 分鐘內重開不重抓（OpenWeather 資料 10 分鐘更新一次），下拉則強制更新。

### 4.2 ★詳細頁 CityDetailActivity
- 頂部：返回鍵、縣市名、實際地點。
- 主卡：大天氣圖示、目前溫度（超大 serif 字）、描述、體感溫度、今日最高/最低。
- 數據格（2 欄 GridLayout 卡片）：濕度、風速（m/s + 中文風向「東北風」）、氣壓、能見度（km）、雲量、日出、日落（依 API `timezone` 換算當地時間）。
- 空氣品質卡（`/air_pollution`）：AQI 1–5 對應「良好／普通／對敏感族群不健康／不健康／非常不健康」與顏色，並顯示 PM2.5、PM10。
- 未來 24 小時（`/forecast` 前 8 筆）：水平 RecyclerView，時間、圖示、溫度、降雨機率 `pop`。
- 未來 5 天：每日一列，依日期分組取最高/最低溫、代表天氣（取中午那筆或出現最多的狀況）、降雨機率最大值；用一條銅色溫度範圍條（相對 5 天最低到最高）呈現，類似 iOS 天氣。
- 載入中 / 錯誤狀態處理。

## 5. 架構
```
com.group15.cityweather
├─ data/
│  ├─ City.kt, Cities.kt          // 20 個城市、區域 enum
│  ├─ WeatherModels.kt            // Gson data classes：CurrentWeather、ForecastResponse、AirPollutionResponse
│  ├─ WeatherApi.kt               // OkHttp + Gson，suspend 函式（withContext(IO)），錯誤轉成例外
│  ├─ WeatherRepository.kt        // 並行抓取、快取、10 分鐘節流
│  └─ WeatherIcons.kt, Format.kt  // 圖示對應、風向、AQI 文字、溫度色階
├─ ui/main/   MainActivity, MainViewModel, CityAdapter
└─ ui/detail/ CityDetailActivity, DetailViewModel, HourlyAdapter, DailyAdapter
```
所有 UI 字串放 strings.xml（繁體中文），註解用繁體中文。

## 6. 文件
README.md（繁中，格式同 `../translation app/README.md`）：簡介、與老師範例的對照表、API Key 設定方式、城市清單、架構、VS Code 開發步驟。

## 7. 驗收
- `./gradlew assembleDebug` 成功。
- 不要開模擬器（Opus 會自己測）；不要 git commit；不要改專案資料夾以外的東西。
