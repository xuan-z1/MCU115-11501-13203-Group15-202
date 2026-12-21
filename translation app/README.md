# 譯・YI 離線翻譯 App

以 Google ML Kit 打造的 Android 離線翻譯 App（Kotlin + XML + ViewBinding）。配色沿用期末專題「原・語」的象牙白 × 銅色 × 墨黑。

## 與老師範例的功能對照

| 項目 | 老師範例 | 本專案 |
|---|---|---|
| 畫面 | 單一 Fragment | 翻譯／紀錄／語言包 三分頁（膠囊底部導覽） |
| 選語言 | Spinner | 可搜尋的 BottomSheet，標示已下載，來源可「自動偵測」 |
| 語言偵測 | 無 | ML Kit language-id，顯示「偵測到：日文」 |
| 翻譯時機 | 每打一字就翻 | Debounce 400ms + 翻譯按鈕 |
| 輸入 | 純文字框 | 字數 n / 5000、清除、貼上、語音輸入 |
| 結果 | 純文字 | 複製、分享、朗讀（TTS）、收藏、下載／翻譯進度 |
| 錯誤 | setError | 紅色提示卡（如離線無法下載模型） |
| 交換語言 | 簡單互換 | 旋轉動畫，並把譯文帶回輸入框 |
| 歷史 | 無 | 全部／收藏、左滑刪除＋復原、清除全部、點擊回填，最多 200 筆 |
| 語言包 | 一行文字列出 | 統計卡、搜尋、僅 Wi-Fi 下載、下載／刪除（含確認） |
| 記憶 | 無 | 記住上次語言與設定 |

## 架構

```
com.group15.translator
├─ MainActivity.kt                 NavHost + BottomNavigation
├─ data/  Language, Prefs, HistoryStore, TranslationRepository
├─ ui/translate/  TranslateFragment, TranslateViewModel, LanguagePickerBottomSheet, LanguageAdapter
├─ ui/history/    HistoryFragment, HistoryViewModel, HistoryAdapter
└─ ui/models/     ModelsFragment, ModelsViewModel, ModelAdapter
```

- `TranslateViewModel` 以 `activityViewModels()` 共用，讓紀錄頁點擊可回填翻譯頁。
- `TranslationRepository` 以 LruCache 快取 `Translator`，被擠出或 ViewModel 結束時 `close()`。
- 紀錄以 SharedPreferences + JSON 儲存。

## VS Code 開發

1. 需要 JDK 17、Android SDK（`local.properties` 的 `sdk.dir`）。
2. `Cmd+Shift+B` 執行「Build (assembleDebug)」，或 `./gradlew assembleDebug`。
3. 先用「Start emulator (Pixel_8)」啟動模擬器，再執行「Install & Run」。
4. 「Logcat (this app)」查看日誌。

## ML Kit API

- `Translation.getClient(TranslatorOptions)`、`translator.downloadModelIfNeeded()`、`translator.translate()`
- `RemoteModelManager`：`getDownloadedModels` / `download` / `deleteDownloadedModel`
- `LanguageIdentification.getClient().identifyLanguage()`
- 版本：translate 17.0.3、language-id 17.0.6（`gradle/libs.versions.toml`）
