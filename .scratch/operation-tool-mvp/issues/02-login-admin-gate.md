# 02: 登入與 Admin 授權閘門

**What to build:** Admin 用公司 Keycloak 帳號登入後可以通過閘門；非 Admin 登入者看到明確的無權限畫面，且無法用直接呼叫 API 的方式繞過。

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] OIDC 走 BFF：後端是 confidential client，authorization code + PKCE，token 留在伺服器端 session，瀏覽器只有 HttpOnly cookie
- [ ] Keycloak client secret 只透過環境變數注入，yaml 內是 `${...}` 佔位符；環境變數缺漏時啟動失敗
- [ ] `ops.admins` 白名單在 `application.yaml` 中設定（進 git），比對 `preferred_username`，比對前正規化為小寫
- [ ] `GET /api/me` 回傳目前使用者的 `preferred_username` 與是否為 Admin
- [ ] 非 Admin 呼叫任何 `/api/**` 一律回 403，即使直接呼叫 API 而非透過畫面操作
- [ ] 前端：非 Admin 登入後看到明確的無權限畫面；Admin 登入後看到主畫面殼層
- [ ] 沒有登出功能；session 閒置 1 小時逾時
- [ ] 開發者本機可直接指向共用測試環境的 Keycloak 執行、通過登入流程，不需要在本機架設 Keycloak
- [ ] 測試從 HTTP 層進入：Admin 可通過閘門、非 Admin 得到 403，涵蓋直接呼叫 API 的情境
