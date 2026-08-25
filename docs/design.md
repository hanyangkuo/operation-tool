# Operation Tools — 設計摘要

這份文件是動工前的完整設計。術語定義見 [CONTEXT.md](../CONTEXT.md)，各項決定的理由見 [docs/adr/](./adr/)。

## 這是什麼、不是什麼

**是**：一個讓 Admin 從預先審核過的清單中挑一個 Task、填入參數、在指定資料庫上執行預先寫好的 SQL 的工具。

**不是**：查詢工具、報表工具、資料庫管理介面、批次作業平台。所有超過秒級的操作都不屬於這裡。

## 架構與部署

- 單一 Maven 專案，最上層分 `frontend/` 與 `backend/`。
- `mvn package` 一次產出完整 jar：`frontend-maven-plugin` 跑 `npm ci && npm run build`，產物進 `target/classes/static/`。`-DskipFrontend` 可跳過（用 property 而非 profile 啟動旗標，避免 `-P` 的啟用/停用語意在多個 profile 並存時混淆）。
- 前端開發時另跑 Vite dev server，proxy 指向 `localhost:8080`（同源，cookie 正常運作）。
- **每個環境各一套部署**，設定檔中不存在其他環境的 Target（ADR-0001）。
- 單一 replica，session 存記憶體，靠 K8s sticky session。pod 重啟 = 重新登入。
- 應用**沒有自己的資料庫**，唯一的狀態是登入 session。

技術棧：Java 17、Maven、Spring Boot（scaffold 時取當下穩定版）、Node 22 LTS + npm、React + TypeScript + Vite、react-router、TanStack Query、Mantine。

## 認證與授權

- OIDC 走 **BFF**：Spring Boot 是 confidential client，authorization code + PKCE，token 留在伺服器端，瀏覽器只有 HttpOnly cookie（ADR-0003）。
- IdP 是 Keycloak，scope `openid profile`。
- 授權：`preferred_username` 必須在 `ops.admins` 清單內。**不在清單內的登入者進到 UI 會看到無權限畫面**，且所有 `/api/**` 一律 403。
- **任何 Admin 都能執行任何 Task**，設定檔中沒有 Task 層級的權限。危險程度靠三件事控制：Task 定義通過 review、Target 的資料庫帳號權限夠小、`maxAffectedRows`。
- 沒有登出功能。session 閒置 1 小時逾時，這是 session 唯一的結束方式。

## 設定

### `application.yaml`（進 git，經 review）

```yaml
server:
  port: 8080
  servlet:
    session:
      timeout: 1h

spring:
  security:
    oauth2:
      client:
        provider:
          keycloak:                                      # 明確填 endpoint，不用 issuer-uri：
            authorization-uri: https://keycloak.corp/realms/ops/protocol/openid-connect/auth   # issuer-uri 會在啟動時
            token-uri: https://keycloak.corp/realms/ops/protocol/openid-connect/token           # 立刻打一次 discovery，
            user-info-uri: https://keycloak.corp/realms/ops/protocol/openid-connect/userinfo    # Keycloak 連不上時
            jwk-set-uri: https://keycloak.corp/realms/ops/protocol/openid-connect/certs          # 整個 app 起不來
            user-name-attribute: preferred_username
        registration:
          keycloak:
            client-id: operation-tools
            client-secret: ${KEYCLOAK_CLIENT_SECRET}
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
            scope: openid,profile

management:
  endpoints:
    web:
      exposure:
        include: health          # 其餘全關，/actuator/env 會吐出解析後的密碼
  endpoint:
    health:
      show-details: never

ops:
  admins: [alice, bob]

  categories:                     # 白名單，同時決定側欄顯示順序
    - id: billing
      label: 帳務
    - id: member
      label: 會員

  defaults:
    max-affected-rows: 1
    step-timeout: 10s
    run-timeout: 30s
    run-timeout-hard-limit: 120s  # Task 覆寫不得超過

  targets:
    billing-oracle:
      jdbc-url: jdbc:oracle:thin:@//db-host:1521/BILLPDB
      username: ops_tool
      password: ${BILLING_ORACLE_PASSWORD}
    member-mysql:
      jdbc-url: jdbc:mysql://db2-host:3306/member
      username: ops_tool
      password: ${MEMBER_MYSQL_PASSWORD}
```

密碼與 client secret **只以環境變數注入**，yaml 裡永遠是 `${...}` 佔位符（ADR-0005）。

> 佔位符寫在 yaml、而非讓環境變數直接綁 `targets` 這個 Map，是刻意的：Spring Boot 的 relaxed binding 綁 Map 時會吃掉連字號，`TARGETS_BILLINGORACLE_PASSWORD` 會產生 key `billingoracle` 而不是 `billing-oracle`，且**啟動時不會報錯**。

### 資料庫帳號權限

每個 Target 配一個工具專屬帳號，**只授予它真正需要動到的那幾張表的 DML 權限**，不給 DDL、不給 `DROP`。這是整套設計裡投報率最高的防線，因為它在資料庫層生效，應用層繞不過去。

### Task 檔（`backend/src/main/resources/tasks/<task-id>.yaml`，一個 Task 一檔）

```yaml
id: reset-user-quota
name: 重設使用者額度
category: billing
description: 將指定使用者的額度歸零，並在紀錄表留下一筆。

parameters:
  - name: userId
    label: 使用者 ID
    required: true
    pattern: '^\d{1,10}$'
    description: 純數字，可在後台使用者頁面右上角查到
  - name: reason
    label: 原因
    required: true
    pattern: '^.{1,200}$'
    description: 會寫進紀錄表，請寫清楚

steps:
  - id: zero-quota
    target: billing-oracle
    maxAffectedRows: 1            # 省略則套用全域預設 1
    sql: |
      UPDATE user_quota
         SET quota = 0, updated_at = SYSDATE
       WHERE user_id = TO_NUMBER(:userId)

  - id: write-trail
    target: billing-oracle        # 與上一步同 Target 且連續 → 同一個交易
    sql: |
      INSERT INTO quota_change_log (user_id, changed_by, run_id, reason, changed_at)
      VALUES (TO_NUMBER(:userId), :operator, :runId, :reason, SYSDATE)
```

**Parameter 只有字串型別**，驗證靠 `required` + `pattern` + `description`。因此 **SQL Template 自己負責一切型別轉換**（`TO_NUMBER` / `TO_DATE` / `CAST` / `STR_TO_DATE`）。在 Oracle 上這不是可選的：拿 `VARCHAR2` 比對 `NUMBER` 欄位會觸發隱式轉換，輕則索引失效變全表掃描，重則 `ORA-01722`。

**Built-in Parameter**（不需宣告、Admin 無法竄改）：

| 名稱 | 內容 |
|---|---|
| `:operator` | 當次登入者的 `preferred_username` |
| `:runId` | 該次 Run 的 UUID |
| `:now` | 應用伺服器時間，ISO-8601 字串（要資料庫時間請直接用 `SYSDATE` / `NOW()`） |

### 啟動驗證

| 檢查 | 失敗時 |
|---|---|
| Task 引用的 `target` 存在 | **拒絕啟動** |
| Task 引用的 `category` 在白名單內 | **拒絕啟動** |
| Task id、同一 Task 內的 Step id 唯一 | **拒絕啟動** |
| Parameter 宣告 ↔ SQL 具名佔位符雙向對應（Built-in 除外） | **拒絕啟動** |
| Task 覆寫的 timeout 未超過硬上限 | **拒絕啟動** |
| Target 實際連得上 | 不阻止啟動，UI 標示該 Target 不可用 |
| 同 Target 但不連續的 Step 排列 | warning |

絕不「跳過壞掉的 Task 繼續跑」——那會讓錯誤潛伏到有人按下按鈕才爆。

## 執行語意

### 交易切分

**同一 Target 上連續的 Step 合併為單一交易，換 Target 就切開**（ADR-0004）。`S1→A, S2→A, S3→B, S4→A` 切成 `{S1,S2}` / `{S3}` / `{S4}` 三個交易。`S4` 無法與第一個交易合併，因為那個交易早已 commit。

跨 Target 沒有原子性，也不做任何補償。任一 Step 失敗即中止整個 Run。

**連坐**：同一交易內任一 Step 被攔下或失敗，該交易內所有 Step 一併回復——包含本身完全正常的那些。

### 流程

1. 前端送 `taskId` + 參數值
2. 檢查登入與 admin 清單（否則 403）
3. 驗證參數（`required`、`pattern`）
4. 產生 `runId`，依交易計畫執行
5. 每個 Step：綁定參數（宣告的 + Built-in）→ 執行 → 取得影響列數 → 比對 `maxAffectedRows`，超過則 **rollback 當前交易並中止整個 Run**
6. 回傳 Run 結果

**同步執行**：HTTP request 跑完才回應。Step statement timeout 10 秒、Run 總上限 30 秒（Task 可覆寫，硬上限 120 秒）。不做應用層併發鎖，交給資料庫本身的鎖處理。

### Run 結果

Step 狀態必須區分四種，否則人會誤判資料庫的實際狀態：

- `COMMITTED` — 已執行且所在交易已提交
- `ROLLED_BACK` — 已執行但所在交易被回復（連坐的情況）
- `FAILED` — 這一步就是失敗的那一步
- `NOT_RUN` — 因為前面中止而未執行

Run 狀態：`SUCCESS` / `PARTIAL`（有交易已 commit、也有失敗）/ `FAILED`。

**錯誤訊息原樣回傳給前端**，包含 `ORA-` 原始訊息。使用者是通過 OIDC 與清單雙重把關的內部人員，而這些 schema 細節他本來就從 Task 定義檔裡看得到；藏起來只會讓工具難用。

## 後端模組切分

```
backend/src/main/java/.../
  config/     設定綁定、啟動驗證
  task/       Task 檔載入與 schema
  plan/       TransactionPlanner —— 純函式，List<Step> → List<Transaction>
  guard/      AffectedRowsGuard —— 純函式，(affectedRows, max) → 放行／攔截
  exec/       RunExecutor —— 只碰 JDBC，不做任何決策
  security/   OIDC 設定、admin 清單檢查
  web/        Controller
```

`plan/` 與 `guard/` 是純函式，這是測試策略逼出來的結構（ADR-0008）。

## 前端

| 畫面 | 內容 |
|---|---|
| Task 清單 | 左側 category 側欄 + 搜尋框（純前端過濾，比對 id/name/description/category）+ 平鋪清單 |
| 參數表單 | 依 Task 宣告產生欄位，`description` 顯示在輸入框旁，`pattern` 即時驗證 |
| 確認畫面 | Task 名稱、每個參數的鍵與值、每個 Step 的 Target 與 **SQL Template 全文**（佔位符**不展開**——展開會讓人誤以為那是最終送出的字串，但實際是綁定執行） |
| 執行結果 | 逐 Step 的狀態／影響列數／耗時／錯誤訊息，加一個「複製為文字」按鈕 |
| 無權限 | 非 Admin 登入後看到的畫面 |

**沒有 Run 歷史畫面**——沒有稽核儲存就沒有東西可查，結果重新整理就消失，所以才有「複製為文字」。

## 測試

只做純邏輯測試，**不打真實資料庫**。

- `TransactionPlanner`：各種 Step 排列的切分結果，含 `A,B,A`
- `AffectedRowsGuard`：邊界值
- Task 檔載入與各項啟動驗證：每條規則都要有一個失敗案例
- 參數綁定與 Built-in Parameter 注入
- 前端：參數表單的驗證邏輯。不做 E2E

## 本機開發

直接連測試環境的 Keycloak 與資料庫，密碼走環境變數。**不做繞過認證的 local profile**——認證是這個工具唯一的門，不該有後門。

## 已知缺口

刻意留下的，動工前先列清楚：

1. **無稽核、無 Run 歷史**（ADR-0007）——事後無法回答「這筆資料是誰改的」。部分彌補是用 `:operator` / `:runId` 寫進目標資料庫自己的紀錄表，但要靠每個 Task 記得這麼做。
2. **無資料庫整合測試**（ADR-0008）——Oracle 與 MySQL 在影響列數上的行為差異需要手動驗證一次。
3. **任何 Admin 可執行任何 Task**——設定檔中沒有分級。
4. **無登出功能**——只能等 1 小時閒置逾時。
5. **`preferred_username` 若在 Keycloak 被改動，該使用者會默默失去權限**，且舊名字可能被他人取得。已決定不處理。
6. **單一 replica**——pod 重啟即需重新登入，且沒有可用性保障。
