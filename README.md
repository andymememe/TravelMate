# TravelMate

以每趟旅行為單位的 Kotlin 原生 Android 旅遊伴侶，方便旅途中離線查閱每日安排、交通、住宿與消費。

- [產品目標與候選功能](GOALS.md)
- [目前進度與待決事項](status.md)
- [開發與驗收流程](AGENTS.md)

## 本機檢查

在專案根目錄以 PowerShell 執行以下指令，檢查 Git、開發環境和文件目錄。

```powershell
git status --short --branch
git diff --check
java -version
gradle --version
Test-Path "$env:ANDROID_HOME\platform-tools\adb.exe"
Test-Path doc/milestone
Test-Path doc/task
```

目前只有初始化文件與設定。尚未建立 Android 模組或 Gradle Wrapper。Git 不追蹤空目錄，日後若從乾淨副本開始，可執行下列指令補齊目錄。

```powershell
New-Item -ItemType Directory -Force -Path doc/milestone,doc/task
```
