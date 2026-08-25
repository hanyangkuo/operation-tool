# 03: Task 目錄載入與清單畫面

**What to build:** Admin 登入後看到一份可執行 Task 的清單，可依 Category 篩選、可用關鍵字搜尋；清單背後的 Task 定義來自版控中的 YAML 檔，寫錯的 Task 檔會讓應用程式直接拒絕啟動而不是悄悄帶病上線。

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] Task 以 YAML 定義，一個 Task 一個檔案，放在 `backend/src/main/resources/tasks/`，打包進 jar，不支援執行期重新載入
- [ ] Task schema 含 id、name、description、category、一串有序的 Step（每個 Step 有 target、可選的 `maxAffectedRows`、SQL Template），此票只做載入與結構驗證，`maxAffectedRows` 的實際攔截邏輯留到 05
- [ ] Target 與 Category 白名單在 `application.yaml` 設定（進 git）；每個 Target 各自建立獨立的連線池（不可用 Spring Boot 預設的單一 DataSource 自動組態）；密碼透過環境變數注入，且佔位符必須寫在 yaml（不可讓環境變數直接綁 Target 的 Map，因為 relaxed binding 在 Map 上會吃掉連字號且啟動時不會報錯）
- [ ] 設定支援依 Spring profile 切換環境，確保單一部署的設定裡不會出現其他環境的 Target
- [ ] 以下任一失敗即拒絕啟動：Task 引用的 Target 不存在、Task 引用的 Category 不在白名單、Task id 重複、同一 Task 內 Step id 重複
- [ ] Target 連不上不擋啟動；改標記該 Target 為不可用，反映在清單 API 上
- [ ] `GET` Task 清單 API：回傳每個 Task 的 id、名稱、說明、Category，以及它用到的 Target 是否可用；不包含 SQL
- [ ] 前端清單畫面：左側 Category 側欄、關鍵字搜尋框（純前端過濾，比對 id、名稱、說明、Category）、平鋪清單
- [ ] 測試涵蓋每一條拒絕啟動規則（各一個失敗案例，斷言啟動失敗且錯誤訊息指出問題）與「Target 連不上不擋啟動」；清單 API 與畫面的測試從 HTTP 層進入
