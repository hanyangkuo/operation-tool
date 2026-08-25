import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// 開發時前端跑在 5173，後端在 8080。/api 代理到後端，
// 讓 API 呼叫維持同源，cookie 才會正常運作。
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
    },
  },
  test: {
    environment: 'node',
  },
});
