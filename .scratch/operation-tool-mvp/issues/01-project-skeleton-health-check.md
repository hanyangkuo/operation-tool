# 01: 專案骨架與可部署的健康檢查

**What to build:** 一個可以用 `mvn package` 建置成單一 jar、啟動後可用健康檢查確認存活的 Spring Boot + React 專案骨架。這是後續所有票的地基，本身不對外提供任何 Operation Tools 的功能。

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] 根目錄 Maven 專案含 `backend` 子模組（frontend 不是 Maven 模組，是純 npm/Vite 專案目錄）
- [ ] `mvn package` 一次產出含前端靜態資源的完整可執行 jar（`frontend-maven-plugin` 跑 `npm ci && npm run build`，產物進 `target/classes/static/`）；`-DskipFrontend` 可跳過前端建置（property 而非 profile 啟動旗標：`-P` 對未知 profile 只會警告並照常建置，不會真的跳過）
- [ ] 前端由 Maven 外掛下載並鎖定 Node 22 LTS，與系統上安裝的 Node 版本無關；repo 內已產生一次 lockfile
- [ ] `GET /actuator/health` 回 200
- [ ] 除了 health 以外的 management/actuator endpoint 全部關閉（包含 `/actuator/env`）
- [ ] 前端開發時可另跑 Vite dev server，將 API 路徑 proxy 到 `localhost:8080`
- [ ] 啟動時缺少必要設定即啟動失敗（fail fast），而不是啟動後在使用時才報錯——這條在骨架階段先立下規則，後續票新增設定時延用同一套機制
- [ ] 有一個從 HTTP 層進入的測試，斷言健康檢查回 200 且非 health 的 actuator 路徑不可達
