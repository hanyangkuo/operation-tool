# 06: 多步驟交易切分、連坐與中止語意

**What to build:** Admin 執行一個有多個 Step、可能橫跨多個 Target 的 Task 時，工具照著正確的交易邊界執行；任何一步出狀況時，Admin 能清楚看出資料庫現在的真實狀態——哪些已經生效、哪些被回復、哪些根本沒執行——而不是誤以為前面幾步都成功了。

**Blocked by:** 05

**Status:** ready-for-agent

- [ ] `TransactionPlanner` 為純函式：輸入有序的 Step 序列，輸出交易分組；同一 Target 上連續的 Step 合併為單一交易，換 Target 就切開；同 Target 但不連續的排列（如 `A,B,A`）產生三筆獨立交易，不會被誤合併
- [ ] 連坐：同一交易內任一 Step 被攔下或失敗，該交易內所有 Step（含本身正常的）一併回復，回應中狀態為 `ROLLED_BACK` 而非 `COMMITTED`
- [ ] 中止：任一 Step 失敗或被攔下，整個 Run 立即中止，後續 Step 不執行、狀態為 `NOT_RUN`，且假實作從未收到這些 Step 的敘述；已 commit 的交易不回復、不做任何補償
- [ ] Run 整體狀態彙總：全部交易皆 commit → `SUCCESS`；有交易 commit 也有失敗 → `PARTIAL`；沒有任何交易 commit → `FAILED`
- [ ] 啟動時對同一 Target 但排列不連續的 Task 產生一筆 warning（不擋啟動），沿用 `TransactionPlanner`
- [ ] `TransactionPlanner` 有獨立單元測試涵蓋各種 Step 排列，特別是同 Target 不連續的情況
- [ ] 測試從 HTTP 層進入，涵蓋連坐、中止、三種 Run 狀態與四種 Step 狀態的組合
