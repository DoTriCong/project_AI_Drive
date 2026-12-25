# Wayly Backend (Spring Boot)

API tạo / chỉnh lịch trình du lịch bằng LLM (Gemini hoặc OpenRouter). Chỉ có API, giao diện nằm ở `../wayly-frontend`.

## Chạy
1. Cần JDK 17+. Mở thư mục này bằng IntelliJ (Open as Project → `build.gradle`).
2. Sao chép `.env.example` thành `.env`, điền `GEMINI_API_KEY` (hoặc `OPENROUTER_API_KEY`).
   File `.env` được tìm lần lượt ở thư mục đang chạy, `wayly-backend/`, `wayly/wayly-backend/`. Nếu `DB_URL` còn chữ mẫu `HOST_CUA_NEON` thì app tự dùng H2.
3. Chạy `WaylyBackendApplication` hoặc `./gradlew bootRun` → API ở <http://localhost:8080>.
4. Test: `./gradlew test`.

## API
| Method | Đường dẫn | Mô tả |
|---|---|---|
| POST | `/api/itinerary` | Tạo lịch trình |
| POST | `/api/itinerary/edit` | Chỉnh lịch trình bằng câu lệnh |
| GET | `/api/sample?name=dalat\|danang\|hanoi` | Lịch trình mẫu (không cần API key) |
| POST | `/api/auth/register` | Đăng ký `{email, password}` → 201; 409 nếu email đã có |
| POST | `/api/auth/login` | Đăng nhập → `{token, email, role}`; 401 nếu sai; 429 nếu sai quá 5 lần/15 phút |
| GET | `/api/auth/me` | Thông tin tài khoản, gửi header `Authorization: Bearer <token>` |

## CORS
Biến `CORS_ALLOWED_ORIGINS` (mặc định `http://localhost:5173`). Khi deploy frontend, thêm domain thật vào đây.

## Tài khoản (F12)
- Mật khẩu băm BCrypt; token JWT (HS256) hết hạn sau 120 phút (`JWT_TTL_MINUTES`).
- Đặt `JWT_SECRET` (ít nhất 32 ký tự). Nếu bỏ trống, mỗi lần chạy lại sẽ dùng khoá ngẫu nhiên và mọi người phải đăng nhập lại.
- Admin đầu tiên: đặt `ADMIN_EMAIL` và `ADMIN_PASSWORD` (>= 12 ký tự), chạy một lần rồi xoá hai biến này.
- CSDL: mặc định H2 dạng file ở `./data/` (đã nằm trong `.gitignore`). Khi deploy đặt `DB_URL`, `DB_USER`, `DB_PASSWORD` tới PostgreSQL.

## API cần đăng nhập (gửi `Authorization: Bearer <token>`)
| Method | Đường dẫn | Mô tả |
|---|---|---|
| POST | `/api/trips` | Lưu lịch trình `{result, people?, title?}` (tối đa 50 mỗi tài khoản) |
| GET | `/api/trips` | Danh sách lịch trình đã lưu của mình |
| GET | `/api/trips/{id}` | Mở một lịch trình (chỉ chủ tài khoản) |
| DELETE | `/api/trips/{id}` | Xoá lịch trình |
| POST | `/api/feedback` | Gửi góp ý (đăng nhập hoặc không; tối đa 5 lần/giờ/IP) |

## API admin (chỉ role ADMIN, kiểm tra lại từ CSDL mỗi lần)
`GET /api/admin/overview`, `GET /api/admin/users?q=`, `GET /api/admin/feedback`, `POST /api/admin/feedback/{id}/read`.
Số lượt gọi AI được ghi vào bảng `usage_events` mỗi lần tạo hoặc chỉnh lịch trình thành công (theo giờ Việt Nam).
