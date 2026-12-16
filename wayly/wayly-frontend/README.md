# Wayly Frontend (Vite)

Giao diện web của Wayly. Gọi API từ `../wayly-backend`.

## Chạy
```
npm install
npm run dev        # http://localhost:5173 (tự proxy /api -> http://localhost:8080)
```
Hãy chạy backend trước. Không có API key vẫn bấm được "Xem lịch trình mẫu".

## Build / deploy
```
npm run build      # kết quả ở dist/
```
Khi frontend và backend khác domain: đặt `VITE_API_BASE_URL=https://domain-backend` (xem `.env.example`) trước khi build,
và thêm domain frontend vào `CORS_ALLOWED_ORIGINS` của backend.
