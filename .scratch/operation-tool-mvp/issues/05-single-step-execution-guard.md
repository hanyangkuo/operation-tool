# 05: 單步驟執行與影響列數護欄

**What to build:** Admin 對一個只有一個 Step 的 Task 按下執行後，工具真的在對應的 Target 上跑這句 SQL，並且在影響列數超出預期時擋下來而不是默默執行；執行完看到這一步的結果，並能複製成文字留存。

**Blocked by:** 04

**Status:** ready-for-agent

- [ ] 引入 `TargetSessionFactory` / `TargetSession` 介面作為唯一的 JDBC 接縫；`TargetSession` 的實作不做任何判斷（不解讀 `maxAffectedRows`、不決定 commit/rollback）
- [ ] `AffectedRowsGuard` 為純函式：`(affectedRows, max) → 放行／攔截`，不認識 JDBC，有獨立單元測試涵蓋邊界值
- [ ] 執行 API：送入 Task id 與參數鍵值，同步執行、同步回應
- [ ] 參數一律以具名參數綁定送進 JDBC，任何情況下都不做字串拼接
- [ ] Built-in Parameter（`:operator` 執行者、`:runId` 本次 Run 的識別碼、`:now` 應用伺服器時間）在執行時自動注入，Admin 無法提供或覆寫
- [ ] 影響列數超過該 Step 的 `maxAffectedRows`（未指定時套用全域預設 1）→ rollback 並中止 Run；未超過 → commit
- [ ] Run 結果回傳該 Step 的狀態（`COMMITTED`/`ROLLED_BACK`/`FAILED`）、實際影響列數、失敗時資料庫的原始錯誤訊息原樣回傳
- [ ] 前端執行結果畫面顯示上述內容，並提供「複製為文字」
- [ ] 測試從 HTTP 層進入，`TargetSessionFactory` 換成記錄呼叫（開了哪些 session、收到哪些綁定後的敘述、最後 commit 或 rollback）的假實作，依劇本回傳影響列數或拋出例外；涵蓋放行、攔截、資料庫錯誤三種情境，且都斷言送進假實作的參數與使用者輸入一致
