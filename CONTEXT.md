# Operation Tools

一個內部管理工具：Admin 從預先定義好的操作清單中選一項、填入參數，工具便依序在指定的資料庫上執行預先寫好的 SQL。

## Language

**Target**:
一個具名的目標資料庫。名稱是邏輯代號，與該資料庫實際的 database 或 schema 名稱無關。
_Avoid_: DB 名稱, datasource, 連線

**SQL Template**:
一段帶具名參數佔位符的 SQL 敘述句。本身不可執行，必須綁定參數值後才成為一次實際的敘述。
_Avoid_: SQL prototype, SQL 範本, query

**Task**:
一個具名、可重複執行的操作，由輸入參數的宣告與一串有序的 Step 組成。
_Avoid_: job, 作業, 腳本

**Step**:
Task 中的一環，在單一 Target 上以綁定後的參數執行單一 SQL Template。
_Avoid_: 步驟, action

**Run**:
一次實際的 Task 執行。狀態、結果與事後追溯都掛在 Run 上，而不是掛在 Task 上。
_Avoid_: execution, 執行紀錄, instance

**Parameter**:
Task 宣告的具名輸入，值由發起 Run 的 Admin 在執行前填寫。永遠不會從前一個 Step 的結果推導而來。
_Avoid_: 變數, 欄位, input

**Built-in Parameter**:
不需宣告、由系統在每次 Run 自動提供的具名值（如執行者、Run 識別碼、執行時間）。SQL Template 引用方式與 Parameter 相同，但 Admin 無法填寫或竄改。
_Avoid_: 系統變數, context, magic parameter

**Category**:
Task 在清單畫面上的歸類。純粹是給人找東西用的，不影響執行語意，也不影響權限。
_Avoid_: group, 群組, tag

**Admin**:
`preferred_username` 出現在設定檔清單中的登入者。只有 Admin 能看見與執行 Task。
_Avoid_: user, operator, 管理者
