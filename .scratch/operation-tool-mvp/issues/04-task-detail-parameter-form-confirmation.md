# 04: Task 詳情、參數表單與確認畫面

**What to build:** Admin 點進一個 Task 後看到它的說明與每個參數的填寫說明，填寫時當場看到格式錯誤，送出前看到完整的確認畫面（含所有參數值、每個 Step 打到哪個 Target、SQL Template 全文）。

**Blocked by:** 03

**Status:** ready-for-agent

- [ ] `GET` 單一 Task API：額外回傳 Parameter 宣告（含 required、pattern、description）與各 Step 的 Target、SQL Template 全文
- [ ] 以下任一失敗即拒絕啟動：Parameter 宣告與 SQL Template 中的具名佔位符無法雙向對應（Built-in Parameter 除外）、Task 宣告的 Parameter 名稱與 Built-in Parameter（`operator`/`runId`/`now`）衝突、Task 覆寫的 timeout 超過硬上限
- [ ] 前端參數表單：依 Parameter 宣告產生欄位，每個欄位旁顯示 description；`required` 缺漏與 `pattern` 不符時當場顯示錯誤提示；未通過驗證時無法送出
- [ ] 前端確認畫面：列出每個 Parameter 的鍵與使用者填的值、每個 Step 的 Target、SQL Template 全文；SQL Template 的具名佔位符不展開成實際值
- [ ] 測試涵蓋新增的啟動驗證規則（各一個失敗案例）；前端參數表單驗證邏輯的測試；Task 詳情 API 的測試從 HTTP 層進入
