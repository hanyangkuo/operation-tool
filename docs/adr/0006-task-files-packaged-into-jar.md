# Task 檔打包進 jar，不從外部目錄載入

Task 定義放在 `backend/src/main/resources/tasks/*.yaml`，隨 jar 一起打包。新增或修改一個 Task 的流程是：改檔 → PR → build → 部署。跑起來的 pod 裡的 Task 無法被修改。

我們考慮過把 Task 檔放在外部目錄、部署時 mount 進 pod，這樣不必重新 build。否決的原因是：那等於留了一條「有 pod 權限的人可以直接改 SQL」的路，繞過 ADR-0002 建立的整個 review 流程。既然費力把 SQL 納入 review，就不該同時留一個不需要 review 的入口。

「新增 Task 需要一次部署」不是這個決定的代價，而是它的目的。
