# 設定進 git，只有密碼從環境變數注入；不做設定檔加密

`application.yaml` 進版控，內含 Target 的 JDBC URL、admin 帳號清單、Keycloak issuer 與各項上限——這些都應該被 review。密碼與 client secret 不寫進去，改由 Vault 在部署時注入為環境變數，yaml 裡只留 `${BILLING_ORACLE_PASSWORD}` 這樣的佔位符。

我們曾考慮把密碼對稱加密後直接寫進 yaml。否決的原因是：解密金鑰終究得從外部傳進來，而如果金鑰跟密文放在同一個檔案裡，這層加密不提供任何保護，只是多一個依賴與一個部署時會出錯的環節。

也曾考慮把整份 `application.yaml` 都從 Vault mount 進來。否決的原因是：那會讓 **admin 帳號清單**一併離開 git，「誰能執行這些 SQL」就變成不需要任何人 review 就能改的東西——這跟我們把 SQL 納入 review 的用意（見 ADR-0002）直接矛盾。

## Consequences

- 缺少任一環境變數時，Spring Boot 會在啟動階段就因無法解析佔位符而失敗。這是刻意的。
