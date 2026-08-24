# Task 定義走 git 與 PR，不提供 UI 上的 Task CRUD

Task 裡面裝的是要在資料庫上執行的 SQL，而 SQL 就是程式碼。我們決定 Task 定義以 YAML 進入版控、經 PR review、隨部署生效，**刻意不做**讓 Admin 在網頁上新增或修改 Task 的功能。

這對一個「管理工具」而言是反直覺的——後來的人很可能會認為少了這個功能是疏漏。它不是疏漏：一旦 Task 可以在 UI 上編輯，等於任何 Admin 都能對正式資料庫下任意 SQL，而 review 這道防線會完全消失，帳號清單就成了唯一的關卡。

## Consequences

- 新增一個 Task 需要一次部署。急件的解法是「加 Task 然後部署」，不是繞過 review。
