# Wayly – Smart Travel Itinerary System

```
wayly/
├── wayly-backend/    Spring Boot 3 (Java 17) – chỉ có API, cổng 8080
└── wayly-frontend/   Vite (HTML/CSS/JS thuần) – giao diện, cổng 5173
```

## Chạy nhanh
1. Backend: mở `wayly-backend` bằng IntelliJ, tạo `.env` từ `.env.example`, chạy `WaylyBackendApplication`.
2. Frontend: `cd wayly-frontend && npm install && npm run dev`, mở http://localhost:5173.

Tài liệu task: `docs/` (T03, T05). Chi tiết xem README trong từng thư mục. Tài liệu phạm vi/bảo mật ở `wayly-backend/docs/`.

## Deploy
Xem `wayly/docs/03_huong_dan_deploy_render.md`. Tóm tắt: `Dockerfile` và `render.yaml` ở thư mục gốc, dữ liệu dùng PostgreSQL (Neon), biến môi trường mẫu ở `wayly/wayly-backend/.env.example`.
