# TravelMate 專案狀態

- 最後更新日期為 2026-12-29。
- 使用者已核准[產品需求與開發路線圖](ROADMAP.md)。M01、M02 均已驗收並合併至預設分支 `main`，M03 尚未開始規劃。

## 已完成

- 在空白目錄初始化 Git，以 main 的本機初始提交作為專案基準。
- 建立 [產品目標](GOALS.md)、[開發規則](AGENTS.md)、[環境檢查說明](README.md)、.gitignore 及 doc/milestone/、doc/task/ 目錄。
- 本機已找到 Git、Java、Gradle 和 Android SDK。已確認 SDK 包含 Android 36 平台及 adb.exe。
- 已設定 GitHub 遠端 `origin`，確認推送權限及預設分支 `main`。

## 里程碑完成紀錄

### M01　離線安排一趟旅行

- **使用者驗收通過**。飛航模式下移動活動並重開後，活動只出現在正確旅行與日期。縮短日期會提示受影響活動並阻止儲存。取消刪除後資料保留，確認刪除不影響另一趟旅行。
- **技術驗證**　驗收版本 `e49b234` 通過 3 項單元測試、4 項 API 35 模擬器測試及 Debug 建置。Lint 有 0 項錯誤、12 項版本更新警告。實機及其他 API 版本為 UNVERIFIED。詳見[實作規劃](doc/milestone/M01.md)與[進度及驗收證據](doc/task/M01.md)。
- **合併與清理**　2026-12-29 [PR #1](https://github.com/andymememe/TravelMate/pull/1) 已合併至 `main`（`8dc07f8`）。已同步本機 `main`，確認所有 M01 提交均已合併，並刪除本機與遠端的 `milestone/M01` 分支。

### M02　從抵達到入住所需資訊一頁可查

- **使用者驗收通過**。飛航模式下重開後，4/1 顯示台北出發，4/2 顯示東京抵達及更新後的車班時間。4/2、4/3 晚住甲飯店，4/4 換到乙飯店並住至 4/5 晚，4/6 退房且未訂房。切換手機時區後票面時間不變。
- **技術驗證**　驗收版本 `a709bb2` 通過 5 項單元測試、6 項 API 35 模擬器測試及 Debug 建置。Lint 有 0 項錯誤、12 項既有警告。Room 從第 2 版或第 3 版升至第 4 版均保留原有資料。實機及其他 API 版本為 UNVERIFIED。詳見[實作規劃](doc/milestone/M02.md)與[進度及驗收證據](doc/task/M02.md)。
- **合併與清理**　2026-12-29 [PR #2](https://github.com/andymememe/TravelMate/pull/2) 已合併至 `main`（`a55a57a`）。已同步本機 `main`，確認四筆 M02 提交均已合併，合併後的檔案內容與驗收版本一致，並刪除本機與遠端的 `milestone/M02` 分支。

## 下一步

收到 M03「自駕時能找回車輛」規劃請求後，先核對 `main` 與工作區，再建立專屬分支，撰寫 `doc/milestone/M03.md`。實作計畫核准後才開始開發。
