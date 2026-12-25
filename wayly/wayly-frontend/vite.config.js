import { defineConfig } from 'vite';
import { resolve } from 'node:path';

export default defineConfig({
  server: {
    port: 5173,
    strictPort: true, // cổng khác sẽ bị backend chặn CORS, nên báo lỗi thay vì tự đổi cổng
    // Khi dev, gọi /api sẽ được chuyển sang backend Spring Boot
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
  build: {
    rollupOptions: {
      input: {
        main: resolve(__dirname, 'index.html'),
        legal: resolve(__dirname, 'legal.html'),
        login: resolve(__dirname, 'login.html'),
        register: resolve(__dirname, 'register.html'),
        admin: resolve(__dirname, 'admin.html'),
        myTrips: resolve(__dirname, 'my-trips.html'),
      },
    },
  },
});
