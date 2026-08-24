import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// 開發時前端跑在 5173，後端在 8080。以下路徑全部代理到後端，
// 讓 OIDC 流程與 API 都維持同源，cookie 才會正常運作。
//
// 注意：Keycloak 的 client 必須同時註冊 http://localhost:5173/login/oauth2/code/keycloak
// 這個 redirect URI，否則開發時的登入流程會被擋下。
const backend = 'http://localhost:8080';

export default defineConfig({
  plugins: [react()],
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: backend, changeOrigin: false },
      '/oauth2': { target: backend, changeOrigin: false },
      '/login': { target: backend, changeOrigin: false },
      '/logout': { target: backend, changeOrigin: false },
    },
  },
});
