# OIDC 採 BFF 模式，token 不進瀏覽器

Spring Boot 作為 OAuth2 Client 完成 authorization code + PKCE 流程，token 保存在伺服器端 session，瀏覽器只持有 HttpOnly cookie，React 呼叫同源的 `/api/**`。

一般 SPA 的做法是前端自行取得 access token 並以 Bearer 呼叫後端。我們否決它，因為這個後端能對正式資料庫寫入：一旦發生 XSS，暴露在瀏覽器裡的 token 等同於把寫入權限直接送出去。BFF 另外免去了前端處理 token 續期的工作，並讓我們沿用 Spring Security 內建的 session 與 CSRF 防護。
