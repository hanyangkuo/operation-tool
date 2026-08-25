# Operation Tools — 第一版

Status: ready-for-agent

術語一律採用 [CONTEXT.md](../../CONTEXT.md) 的定義（Target、SQL Template、Task、Step、Run、Parameter、Built-in Parameter、Category、Admin）。設計全貌見 [docs/design.md](../../docs/design.md)，各項決定的理由見 [docs/adr/](../../docs/adr/)。

## Problem Statement

系統的維運需求經常需要直接改動資料庫裡的資料——重設某個使用者的額度、補一筆遺漏的對應關係、調整某個旗標。目前這些事情的做法是：找到有資料庫權限的人，請他手動連上正式資料庫，把 SQL 打進去。

這個做法有三個問題。第一，每一次都是一段當場寫出來的 SQL，沒有人事先看過，打錯一個 `WHERE` 條件就是事故。第二，能做這件事的人必須握有正式資料庫的連線與高權限帳號，權限無法收斂。第三，同一件維運需求反覆發生時，每次都要重新寫一次同樣的 SQL。

## Solution

一個網頁工具，讓 Admin 從**預先審核過**的操作清單中挑一個 Task、填入參數、按下執行。SQL 事先寫好、經過 PR review、隨程式一起部署；執行者只提供參數，看不到也改不了 SQL 的內容。

工具本身持有各個 Target 的連線，使用專屬的、權限收斂過的資料庫帳號。執行前會顯示完整的確認畫面，執行時有影響列數上限做為護欄，執行後回報每一個 Step 的實際結果。

## User Stories

### Admin（操作者）

1. As an Admin, I want to 用公司的 Keycloak 帳號登入這個工具, so that 我不必再記一組獨立的帳號密碼。
2. As an Admin, I want to 登入後看到我可以執行的 Task 清單, so that 我知道這個工具能幫我做哪些事。
3. As an Admin, I want to 在清單左側看到 Category 側欄, so that 我可以先縮小到我關心的那一類操作。
4. As an Admin, I want to 用關鍵字搜尋 Task, so that 在 Task 變多之後我還能快速找到要用的那一個。
5. As an Admin, I want to 搜尋時同時比對 Task 的 id、名稱、說明與 Category, so that 我不必記得 Task 的正式名稱也能找到它。
6. As an Admin, I want to 點進 Task 後看到它的說明, so that 我在填參數之前就知道這個操作會做什麼。
7. As an Admin, I want to 看到每個 Parameter 的說明文字, so that 我知道該填什麼、從哪裡查到要填的值。
8. As an Admin, I want to 在填錯格式時當場看到錯誤提示, so that 我不必送出之後才發現填錯。
9. As an Admin, I want to 必填的 Parameter 沒填時無法送出, so that 我不會送出一個不完整的請求。
10. As an Admin, I want to 在真正執行之前先看到一個確認畫面, so that 我有機會在造成影響之前反悔。
11. As an Admin, I want to 確認畫面上列出我填的每一個參數的值, so that 我可以核對自己有沒有填錯。
12. As an Admin, I want to 確認畫面上列出每個 Step 會打到哪一顆 Target, so that 我知道這次操作會影響哪些系統。
13. As an Admin, I want to 確認畫面上看到 SQL Template 的全文, so that 我可以在執行前確認它真的是我以為的那件事。
14. As an Admin, I want to 執行後看到每一個 Step 各自的結果, so that 我知道整個操作實際上做到了哪裡。
15. As an Admin, I want to 看到每個 Step 影響了幾列, so that 我可以判斷結果是否符合預期。
16. As an Admin, I want to 清楚看出哪些 Step 已經生效、哪些被回復、哪些根本沒執行, so that 我知道資料庫現在的真實狀態，不會誤以為前面幾步已經生效。
17. As an Admin, I want to 在失敗時看到資料庫原始的錯誤訊息, so that 我能判斷是參數填錯、資料不存在、還是系統故障。
18. As an Admin, I want to 把執行結果複製成一段文字, so that 我可以貼到工單或聊天室留存——因為這個工具本身不保存歷史。
19. As an Admin, I want to 在某個 Target 連不上時就在 UI 上看到它不可用, so that 我不會白按一次才發現。
20. As an Admin, I want to 一個 Step 影響的列數超出預期時整個操作被擋下來, so that 一個寫錯的條件不會靜悄悄地改掉幾十萬列資料。

### 非 Admin 登入者

21. As a 非 Admin 的登入者, I want to 登入後看到一個明確的無權限畫面, so that 我知道是我沒有權限，而不是系統壞了。
22. As a 非 Admin 的登入者, I want to 無法透過直接呼叫 API 繞過畫面上的限制, so that 授權不是只做在前端。

### Task 作者（開發者）

23. As a Task 作者, I want to 用一個 YAML 檔定義一個 Task, so that 新增維運操作不需要改 Java 程式。
24. As a Task 作者, I want to 每個 Task 是獨立的一個檔案, so that 一個 PR 只會產生一個檔案的 diff，review 起來乾淨。
25. As a Task 作者, I want to 宣告 Task 的輸入 Parameter 與它們的驗證規則, so that 使用者填錯的機會被壓到最低。
26. As a Task 作者, I want to 為每個 Parameter 寫一段說明, so that 使用者知道從哪裡取得要填的值。
27. As a Task 作者, I want to 在 SQL Template 裡用具名參數引用使用者的輸入, so that 我不需要、也不可能用字串拼接組 SQL。
28. As a Task 作者, I want to 在 SQL Template 裡引用 Built-in Parameter 取得執行者與 Run 識別碼, so that 我可以把「誰做的」寫進目標資料庫自己的紀錄表。
29. As a Task 作者, I want to 為每個 Step 指定它要打的 Target, so that 一個 Task 可以跨越多個系統的資料庫。
30. As a Task 作者, I want to 為每個 Step 設定影響列數上限, so that 我在寫下那個數字時被迫想一遍「這句會打中幾列」。
31. As a Task 作者, I want to 把 Task 歸到一個 Category, so that 它會出現在清單畫面上正確的分類底下。
32. As a Task 作者, I want to Task 檔寫錯時應用程式直接拒絕啟動, so that 錯誤在部署階段就爆掉，而不是潛伏到有人按下按鈕。
33. As a Task 作者, I want to 引用了不存在的 Target 或 Category 時得到明確的啟動錯誤, so that 我立刻知道錯在哪裡。
34. As a Task 作者, I want to 宣告了卻沒用到、或用到了卻沒宣告的 Parameter 會讓啟動失敗, so that 我不會部署一個永遠填不對的 Task。
35. As a Task 作者, I want to 把同一顆 Target 的 Step 不小心拆散時收到一個警告, so that 我知道自己失去了那段操作的原子性。

### 部署者 / SRE

36. As a 部署者, I want to 所有非機密設定都在 git 裡, so that 「誰是 Admin」「連哪一顆資料庫」這些事情都經過 review。
37. As a 部署者, I want to 密碼與 client secret 只透過環境變數注入, so that 機密不會出現在版控裡。
38. As a 部署者, I want to 缺少任何一個必要的環境變數時應用程式直接啟動失敗, so that 設定漏掉不會變成上線後才發現的問題。
39. As a 部署者, I want to 正式環境那一套部署的設定裡根本不存在其他環境的 Target, so that 誤打到別的環境在物理上不可能發生。
40. As a 部署者, I want to 一個 `mvn package` 就產出含前端的完整 jar, so that CI 不需要處理兩套建置流程。
41. As a 部署者, I want to 一個健康檢查端點, so that K8s 的 probe 能判斷服務狀態。
42. As a 部署者, I want to 除了健康檢查以外的管理端點全部關閉, so that 設定內容（包含解析後的密碼）不會從管理端點洩漏出去。
43. As a 部署者, I want to 某顆 Target 連不上時應用程式仍然能啟動, so that 一個資料庫的暫時故障不會讓整個工具無法使用。

### 開發者 / 維護者

44. As a 開發者, I want to 交易切分的規則是一個純函式, so that 我可以在不碰資料庫的情況下驗證所有 Step 排列的切分結果。
45. As a 開發者, I want to 影響列數的攔截判斷是一個純函式, so that 邊界值的行為有測試涵蓋。
46. As a 開發者, I want to 從 HTTP 層就能測到完整的執行行為, so that 測試驗證的是外部行為，而不是內部結構。
47. As a 開發者, I want to 本機直接連測試環境跑起來, so that 我不需要在自己的機器上架 Keycloak 與 Oracle。

## Implementation Decisions

### 模組切分

後端分成六塊，界線依照「誰做決策、誰只是執行」來畫：

- **config** — 設定綁定（Admin 清單、Category 白名單、Target 定義、各項預設值）與啟動驗證。
- **task** — Task 檔的載入與結構，含 Parameter 宣告與 SQL Template。
- **plan** — 交易切分。**純函式**，輸入 Step 序列、輸出交易分組，不認識 JDBC。
- **guard** — 影響列數攔截判斷。**純函式**。
- **exec** — Run 的編排：依交易計畫開 session、綁參數、送敘述、呼叫 guard、決定 commit / rollback / 中止。
- **security** — OIDC 設定與 Admin 清單檢查。
- **web** — HTTP 端點與 DTO。

`plan` 與 `guard` 保持純函式是 ADR-0008 的要求，來自「不做資料庫整合測試」這個決定。

### 唯一的接縫

JDBC 被一個介面隔開。這是整個系統唯一需要替身的地方：

```
interface TargetSessionFactory {
    TargetSession open(String targetId, Duration statementTimeout);
}

interface TargetSession extends AutoCloseable {
    int execute(BoundStatement stmt);   // 回傳影響列數
    void commit();
    void rollback();
}
```

`BoundStatement` 攜帶 SQL Template 全文、綁定後的具名參數、以及該 Step 的 `maxAffectedRows`。

關鍵約束：**`TargetSession` 的實作不做任何判斷**。它不知道 `maxAffectedRows` 代表什麼、不決定要不要 rollback、不決定 Run 要不要中止。這些全部留在 `exec` 裡，由 `guard` 的純函式回答。因此測試用的替身可以是一個只記錄呼叫、回傳劇本列數的笨物件，不會複製任何正式邏輯。

### 設定

- Target、Admin 清單、Category 白名單、各項預設值都在 `application.yaml`，進 git。
- 密碼與 client secret 在 yaml 裡一律是 `${ENV_VAR}` 佔位符，值只從環境變數來。**佔位符必須寫在 yaml、不可讓環境變數直接綁 Target 的 Map**：Spring Boot 的 relaxed binding 綁 Map 時會吃掉連字號，`TARGETS_BILLINGORACLE_PASSWORD` 會產生 key `billingoracle` 而非 `billing-oracle`，而且**啟動時不會報錯**。
- Task 檔一個 Task 一個檔案，打包進 jar（ADR-0006）。不支援執行期重新載入。
- 每個 Target 各自建立獨立的連線池。Spring Boot 預設的單一 DataSource 自動組態必須關閉。

### 啟動驗證

以下任一失敗即**拒絕啟動**，絕不跳過壞掉的 Task 繼續跑：

- Task 引用的 Target 不存在
- Task 引用的 Category 不在白名單內
- Task id 重複，或同一 Task 內 Step id 重複
- Parameter 宣告與 SQL Template 中的具名佔位符無法雙向對應（Built-in Parameter 除外）
- Task 覆寫的 timeout 超過硬上限

以下**不阻止啟動**：

- Target 連線失敗 → 標記該 Target 不可用，UI 呈現
- 同一 Target 但不連續的 Step 排列 → 記一筆 warning

### 認證與授權

- OIDC 走 BFF（ADR-0003）：後端是 confidential client，token 留在伺服器端 session，瀏覽器只有 HttpOnly cookie。
- 授權比對 `preferred_username` 是否在 Admin 清單內，比對前正規化為小寫。
- 非 Admin：所有 `/api/**` 回 403；前端據此顯示無權限畫面。授權判斷在後端，前端只是呈現。
- 沒有登出功能。session 閒置 1 小時逾時。
- 除了健康檢查端點以外，其餘管理端點全部關閉。

### 執行語意

- **交易切分**：同一 Target 上**連續**的 Step 合併為單一交易，換 Target 就切開。`S1→A, S2→A, S3→B, S4→A` 切成 `{S1,S2}`、`{S3}`、`{S4}`；`S4` 無法與第一個交易合併。
- **連坐**：同一交易內任一 Step 被攔下或失敗，該交易內所有 Step 一併回復，包含本身正常的那些。
- **中止**：任一 Step 失敗或被攔下，整個 Run 立即中止，後續 Step 不執行。已 commit 的交易不回復，不做任何補償（ADR-0004）。
- **攔截**：實際影響列數超過該 Step 的 `maxAffectedRows` 時，回復當前交易並中止 Run。Task 檔未指定時套用全域預設。
- **同步執行**：HTTP request 跑完才回應。Step statement timeout 與 Run 總上限皆可設定，Task 可覆寫 Run 上限但不得超過硬上限。
- **不做應用層併發鎖**，併發交給資料庫本身的鎖處理。

### 參數

- Parameter 只有字串型別，驗證靠必填、regex、說明文字三者。
- **SQL Template 自行負責所有型別轉換**（`TO_NUMBER` / `TO_DATE` / `CAST` / `STR_TO_DATE`）。在 Oracle 上這是必要的：以字串比對 `NUMBER` 欄位會觸發隱式轉換，可能使索引失效或直接拋錯。
- 參數一律以具名參數綁定送進 JDBC，**任何情況下都不做字串拼接**。
- Built-in Parameter 不需宣告、Admin 無法提供或覆寫：執行者的 `preferred_username`、該次 Run 的識別碼、應用伺服器時間。若 Task 送出的參數名稱與 Built-in Parameter 衝突，視為 Task 檔錯誤，啟動失敗。

### API 契約

- 取得 Task 清單：回傳每個 Task 的 id、名稱、說明、Category，以及它用到的 Target 是否可用。不含 SQL。
- 取得單一 Task：額外回傳 Parameter 宣告與各 Step 的 Target 與 SQL Template 全文（確認畫面需要）。
- 執行 Task：送入 Task id 與參數鍵值，同步回傳 Run 結果。
- 取得當前使用者：回傳 `preferred_username` 與是否為 Admin，供前端決定要顯示主畫面還是無權限畫面。

Run 結果中每個 Step 的狀態必須能區分四種，否則使用者無法判斷資料庫的真實狀態：

```
COMMITTED     已執行，且所在交易已提交
ROLLED_BACK   已執行，但所在交易被回復（連坐）
FAILED        這一步就是失敗的那一步
NOT_RUN       因為前面已中止而未執行
```

Run 整體狀態為 `SUCCESS`（全部提交）、`PARTIAL`（有交易已提交、也有失敗）、`FAILED`（沒有任何交易提交）。

- **錯誤訊息原樣回傳給前端**，包含資料庫的原始訊息。使用者是通過 OIDC 與 Admin 清單雙重把關的內部人員，這些細節他本來就從 Task 定義檔看得到。

### 前端

- 單頁應用，建置產物打包進後端 jar，與後端同源。
- 畫面：Task 清單（Category 側欄 + 搜尋框 + 平鋪清單）、參數表單、確認畫面、執行結果、無權限畫面。
- 搜尋是純前端過濾，比對 id、名稱、說明、Category。
- 確認畫面顯示 SQL Template 全文時，**佔位符不展開**——展開會讓使用者誤以為那是最終送出的字串，但實際上是綁定執行。
- 執行結果提供「複製為文字」，因為工具不保存歷史。
- 開發時前端另跑 dev server，將 API 與 OIDC 相關路徑代理到後端以維持同源。

## Testing Decisions

### 什麼是好的測試

只測外部行為，不測內部結構。測試應該描述「Admin 送出這樣的請求，會得到什麼結果、資料庫收到哪些敘述」，而不是「某個類別的某個方法被呼叫了幾次」。重構內部結構時，測試不應該需要跟著改。

因此測試從**能達到的最高接縫**進入：HTTP 層。一次請求會走過真實的設定綁定、Task 載入、授權、參數驗證、交易切分、攔截判斷與 JSON 序列化，只有最末端的 JDBC 是替身。

### 唯一的替身

`TargetSessionFactory` 的假實作。它記錄：哪些 Target 被開啟、順序為何、每個 session 收到哪些綁定後的敘述與參數、最後是 commit 還是 rollback。它依劇本回傳影響列數，或依劇本拋出例外模擬資料庫錯誤。

**這個替身不含任何判斷邏輯。**如果替身需要知道 `maxAffectedRows` 的意義，就代表正式程式碼的職責放錯地方了——這是一個結構是否正確的檢查點。

### 要測什麼

透過 HTTP 層 + 假替身：

- 交易切分：各種 Step 排列產生的 session 開啟順序與敘述分組，特別是 `A, B, A` 這種同 Target 但不連續的排列。
- 連坐：同一交易內後面的 Step 失敗時，該交易 rollback，且回應中前面的 Step 狀態為 `ROLLED_BACK` 而非 `COMMITTED`。
- 中止：Run 中止後，後續 Step 狀態為 `NOT_RUN`，且替身不曾收到它們的敘述。
- 攔截：影響列數等於上限時放行、超過時攔截並回復，含邊界值。
- 參數綁定：送進替身的參數鍵值與使用者輸入一致；Built-in Parameter 被正確注入且無法被使用者覆寫。
- 參數驗證：必填缺漏與 regex 不符時回 400，且替身完全沒有被呼叫過。
- 授權：非 Admin 呼叫任何 API 得到 403，且替身完全沒有被呼叫過。
- Run 結果：三種 Run 狀態與四種 Step 狀態在各情境下的正確組合。
- 資料庫錯誤：替身拋出例外時，錯誤訊息出現在回應中、當前交易被回復、Run 中止。

透過應用程式啟動：

- 每一條「拒絕啟動」的驗證規則各有一個失敗案例，斷言 context 無法啟動且錯誤訊息指出問題所在。
- 每一條「不阻止啟動」的規則各有一個案例，斷言 context 仍然啟動成功。

前端：只測參數表單的驗證邏輯。不做 E2E——E2E 需要拉起 Keycloak，投報率不成比例。

### 不測什麼

不做打真實資料庫的整合測試（ADR-0008）。這代表 Oracle 與 MySQL 在影響列數上的實際行為差異**沒有自動測試涵蓋**，例如 `UPDATE` 把欄位改成與原值相同時是否計入影響列數。這需要在測試環境以真實連線手動驗證一次，並把結果記錄下來。

### 既有慣例

這是專案的第一批測試，沒有前例可循。這批測試會成為後續的參考範式，因此結構值得多花一點心思：一個共用的假替身、一個共用的測試用 Task 檔集合、每個測試只斷言它真正關心的那件事。

## Out of Scope

以下都是刻意排除的，不是遺漏：

- **稽核與 Run 歷史**（ADR-0007）。不記錄誰在何時用什麼參數跑了什麼，UI 上也沒有歷史畫面。之後再補。
- **Task 層級的權限分級**。任何 Admin 都能執行任何 Task。
- **UI 上的 Task 編輯**（ADR-0002）。Task 只能透過 git 與部署變更。
- **跨 Target 的原子性與補償邏輯**（ADR-0004）。
- **非同步執行與長時間批次作業**。所有 Task 都應該是秒級操作，超過上限即中止。
- **Step 之間的資料傳遞**。前一個 Step 的結果不會成為後一個 Step 的輸入。
- **以查詢產生參數下拉選項**。enum 型別與動態選項都不做——那會引入第二條 SQL 執行路徑，並讓這個工具滑向查詢工具。
- **登出功能**。session 只透過閒置逾時結束。
- **`preferred_username` 變更的處理**。使用者在 Keycloak 改名後會默默失去權限，已決定不處理。
- **多 replica 與 session 共享**。單一 replica，session 存記憶體，靠 K8s sticky session。
- **SQL 方言抽象**。Task 綁定特定 Target，SQL Template 直接寫該資料庫的原生語法。

## Further Notes

### 防線在哪裡

這個工具能對正式資料庫寫入，卻沒有執行紀錄、也沒有權限分級。撐住它的實際上只有三樣東西：

1. Task 定義通過 PR review
2. 每個 Target 的資料庫帳號權限收斂到最小
3. `maxAffectedRows` 的全域預設值是 1

第二項不在這個 repo 裡，得靠 DBA 開帳號時做對，而它是唯一一道在應用層之外、繞不過去的防線。第三項的預設值是刻意保守的：任何要動多列的 Step 都必須在 Task 檔裡明講，而寫下那個數字的當下就是最後一次思考「這句會打中幾列」的機會。把預設值調大等於把這道防線關掉。

### 建置環境

Java 17、Maven 3.9.x、Spring Boot 4.x（其 starter-parent 的 `java.version` 為 17）。前端由 Maven 外掛下載並鎖定 Node 22 LTS，與系統上安裝的 Node 版本無關。首次建置前需在前端目錄產生一次 lockfile，否則 `npm ci` 會失敗。

### 已知風險

Spring Boot 4 帶來 Spring Security 7，其 OIDC 設定的 API 與 3.x 有落差。第一次建置可能需要調整安全設定的寫法。
