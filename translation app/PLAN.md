# 譯・YI 離線翻譯 App — 實作計畫（Opus 規劃 → Sonnet 實作）

參考老師範例：`/Users/yucheng/Downloads/AI ML Kit - translation app`（Google ML Kit Translate quickstart：單一 Fragment、Spinner 選語言、ToggleButton 下載/刪除模型、輸入即翻譯）。
本專案要在功能、架構、版面上都**明顯優於範例**，並沿用使用者在期末專題「原・語 YUAN・YU」定下的配色與元件風格。

## 1. 專案基本設定（照抄期末專題 `../Final project` 的可用設定）
- 專案根目錄：`/Users/yucheng/MCU115-13202-13203-Group15/translation app`
- Kotlin + XML 版面 + ViewBinding，**不使用 Compose**。
- Gradle：Kotlin DSL + `gradle/libs.versions.toml`；直接沿用期末專題的 AGP 9.3.3（內建 Kotlin，不需 kotlin-android plugin）、Gradle 9.5.0 wrapper（從 `../Final project/gradle/wrapper` 與 `gradlew` 複製）、`gradle.properties`（記憶體壓低：8GB RAM Mac）、`local.properties`（sdk.dir）。
- `namespace` / `applicationId` = `com.group15.translator`；minSdk 26；compileSdk/targetSdk 37（同期末專題）。
- VS Code：`.vscode/settings.json`、`.vscode/tasks.json`（Build / Start emulator Pixel_8 / Install & Run / Logcat），格式同期末專題。
- `.gitignore`：build、.gradle、.kotlin、local.properties、*.apk。
- 依賴：`com.google.mlkit:translate`、`com.google.mlkit:language-id`、material、appcompat、constraintlayout、fragment-ktx、lifecycle（viewmodel-ktx、livedata-ktx、runtime-ktx）、navigation-fragment/ui-ktx、recyclerview、kotlinx-coroutines-play-services（`Task.await()`）。歷史紀錄用 SharedPreferences + `org.json`（不要引入 Room/KSP，避免 AGP 9 相容問題）。

## 2. 配色與風格（使用者偏好：期末專題的「象牙白 × 銅色 × 墨黑」）
`values/colors.xml` 直接沿用：
ivory `#FFF9ED`（背景）、ink `#292D31`（主文字）、slate `#41464B`（次文字）、copper `#98694C`、copper_deep `#7E5239`（主色）、copper_light `#C9976F`、olive_deep `#6F6040`（次要色）、surface `#FFFFFF`、rule `#E9E2D2`（邊框）、stat_bg `#F0E3D5`、success/warning/danger 的 fg/bg 組。
- Theme：`Theme.Material3.Light.NoActionBar`，colorPrimary=copper_deep、background=ivory、狀態列/導覽列 ivory + 淺色圖示。
- 元件：卡片圓角 16dp、1.5dp `rule` 邊框、0 陰影；按鈕圓角 14dp、最小高 48dp、按下輕微縮放（`animator/button_press.xml`，可從期末專題複製 `res/animator`、`res/color/btn_*`、`res/anim` 再改名）；輸入框圓角 12dp。
- 標題字：`serif` 粗體（呼應期末專題）；內文 `sans-serif`。
- App 名稱「譯・YI」，自製 vector launcher icon（銅色底 + 象牙白「譯」或 A/文 圖樣）。

## 3. 畫面與功能（比範例多出的部分以 ★ 標示）
單一 `MainActivity` + Bottom Navigation（自訂膠囊樣式，同期末專題 `bg_nav_bar`）+ Navigation Component，三個分頁：

### 3.1 翻譯（TranslateFragment）
- 頂部：App 標題「譯・YI」+ 副標「離線 AI 翻譯 · Google ML Kit」。
- 語言列卡片：來源語言晶片 ⇄ 目標語言晶片。點晶片開 ★`LanguagePickerBottomSheet`（可搜尋、中文語言名稱 `Locale.getDisplayName(Locale.TRADITIONAL_CHINESE)` + 英文/代碼、已下載者顯示「已下載」綠標）。來源清單第一項為 ★「自動偵測」（ML Kit language-id，偵測結果顯示「偵測到：日文」）。
- 交換按鈕 ★旋轉 180° 動畫，並互換文字。
- 輸入卡：多行 EditText、★字數 `n / 5000`、★清除、★貼上、★語音輸入（`RecognizerIntent`，無可用辨識器時 Toast 提示）。
- ★Debounce 400ms 後自動翻譯（coroutines），以免每打一字就翻一次；也有「翻譯」主按鈕。
- 結果卡：翻譯文字（可選取）、★LinearProgressIndicator 顯示「正在下載語言模型…」/「翻譯中…」狀態、★複製、★分享（ACTION_SEND）、★朗讀（`TextToSpeech`，依目標語言設定 Locale，不支援時提示）、★收藏星號。
- 錯誤以 danger 色系小卡顯示（如未連網無法下載模型），不要只塞在 setError。
- 預設：來源 自動偵測、目標 繁體中文（ML Kit 的 `zh`）。預設 en→zh 也行，但需記住上次選擇（SharedPreferences）。

### 3.2 紀錄（HistoryFragment）★
- 分段切換「全部 / 收藏」（MaterialButtonToggleGroup）。
- RecyclerView 卡片：語言對 `英文 → 中文`、原文、譯文、時間；點擊回填到翻譯頁；星號切換收藏；左滑刪除（ItemTouchHelper）+ Snackbar 復原；右上「清除全部」（確認 Dialog）。
- 空狀態插圖文字。最多保存 200 筆，成功翻譯且 debounce 結束後才寫入，重複同句不重複寫。

### 3.3 語言包（ModelsFragment）★（取代範例那行「Downloaded models: [...]」）
- 頂部統計卡（stat_bg）：已下載 n 種 / 共 59 種、說明「下載後可完全離線翻譯，每種約 30MB」。
- ★搜尋框 + ★「僅 Wi-Fi 下載」開關（DownloadConditions.requireWifi）。
- 清單：語言中文名 + 代碼；狀態為「已下載（綠）/ 下載中（進度條 indeterminate）/ 未下載」，按鈕下載或刪除（刪除前確認；英文模型為內建，不可刪，顯示「內建」）。
- 已下載排在前面。

## 4. 架構
```
com.group15.translator
├─ MainActivity.kt                 // NavHost + BottomNav
├─ data/
│  ├─ Language.kt                  // code、中文名、英文名；AUTO 常數
│  ├─ TranslationRepository.kt     // Translator LruCache、translate()、identifyLanguage()、模型下載/刪除/查詢（suspend + await）
│  ├─ HistoryStore.kt              // SharedPreferences JSON；LiveData/StateFlow
│  └─ Prefs.kt                     // 上次語言、僅 Wi-Fi
├─ ui/translate/ TranslateFragment.kt, TranslateViewModel.kt, LanguagePickerBottomSheet.kt, LanguageAdapter.kt
├─ ui/history/   HistoryFragment.kt, HistoryViewModel.kt, HistoryAdapter.kt
└─ ui/models/    ModelsFragment.kt, ModelsViewModel.kt, ModelAdapter.kt
```
- ViewModel 共享：TranslateViewModel 用 `activityViewModels()`，讓紀錄頁點擊可回填。
- Translator 在 ViewModel `onCleared()` 時全部 close（同範例 LruCache 思路）。
- 所有字串放 `strings.xml`（繁體中文）。程式碼註解用繁體中文，簡潔。

## 5. 文件
- `README.md`（繁中）：專案簡介、與老師範例的功能對照表（範例 vs 本專案）、架構圖、VS Code 開發步驟（同期末專題 README 格式）、ML Kit API 說明。

## 6. 驗收
- `./gradlew assembleDebug` 必須成功（0 error）。
- 若 `adb devices` 有已開機的模擬器，`./gradlew installDebug` 並啟動、`adb exec-out screencap -p` 截三個分頁到 `screenshots/`，檢查版面無破版。沒有模擬器就不要自行開啟（8GB RAM）。
- 不要 git commit。
