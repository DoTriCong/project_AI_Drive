# Hướng dẫn deploy Wayly lên web (Render + Neon)

Kết quả cuối cùng: một địa chỉ `https://wayly-xxxx.onrender.com` chạy cả giao diện lẫn API, có HTTPS, có đăng nhập và trang quản trị, dữ liệu lưu trong PostgreSQL.

> **Về ảnh chụp màn hình:** tài liệu này được viết mà không truy cập được Render hay Neon, nên **không có ảnh chụp thật**. Thay vào đó mỗi bước ghi đúng tên nút (giữ nguyên tiếng Anh như trên màn hình) và mô tả bạn sẽ thấy gì. Giao diện của hai trang này đôi khi đổi vị trí nút. Nếu bị lạc, hãy chụp màn hình đang xem và gửi lại để được chỉ cụ thể.

## Sơ đồ

```
Trình duyệt ──HTTPS──> Render (1 dịch vụ Docker: giao diện + API Spring Boot) ──> Neon (PostgreSQL)
                                          └──> Google AI Studio / OpenRouter (tạo lịch trình)
```

Vì giao diện và API chạy chung một địa chỉ nên **không cần cấu hình CORS** và không cần biến `VITE_API_BASE_URL`.

## Bước 0. Dọn repo GitHub (làm trước tiên)

Repo `project_AI_Drive` đang **Public** và có file `data/wayly.mv.db`, đây là cơ sở dữ liệu của máy bạn (có thể chứa email và mật khẩu đã băm của người dùng). Không nên để công khai.

Vì repo mới có 1 commit nên cách sạch nhất là tạo repo mới:

1. GitHub → repo `project_AI_Drive` → **Settings** → kéo xuống **Danger Zone** → **Delete this repository** (hoặc **Change visibility → Make private** nếu chưa muốn xóa; nhưng lịch sử commit vẫn còn file DB).
2. **New repository** → đặt tên `wayly` → chọn **Private** → **Create repository**.
3. Giải nén file zip dự án mình gửi vào một thư mục mới (không phải thư mục cũ), mở terminal tại đó và chạy:
   ```
   git init
   git add .
   git status
   ```
   Kiểm tra danh sách: **không được có** `.env`, `data/`, `node_modules/`, `.idea/`. File `.gitignore` đã chặn sẵn.
   ```
   git commit -m "Wayly v1.0"
   git branch -M main
   git remote add origin https://github.com/DoTriCong/wayly.git
   git push -u origin main
   ```
4. Mở repo trên GitHub, xác nhận thấy các file `Dockerfile` và `render.yaml` ở thư mục gốc.

## Bước 1. Thu hồi khóa cũ

Trong cuộc trò chuyện trước, khóa OpenAI đã bị lộ. Vào trang quản lý khóa của OpenAI và **Revoke**. Nếu từng đẩy `.env` lên GitHub thì cũng tạo lại khóa Gemini và OpenRouter.

## Bước 2. Tạo cơ sở dữ liệu PostgreSQL (Neon)

Render miễn phí không giữ được file trên đĩa sau mỗi lần khởi động lại, nên **không dùng H2 dạng file** khi deploy. Dùng Neon (gói miễn phí, không hết hạn sau 30 ngày; hãy kiểm tra lại điều khoản hiện hành trên trang giá của Neon).

1. Vào <https://neon.com> → **Sign up** (đăng nhập bằng GitHub cho nhanh).
2. **Create project** → Name: `wayly` → Region: chọn **Singapore** (gần Việt Nam) → **Create**.
3. Ở trang tổng quan của project, bấm **Connect**. Trong hộp thoại:
   - **Tắt** công tắc **Connection pooling** (dùng kết nối trực tiếp).
   - Bạn thấy một chuỗi dạng `postgresql://neondb_owner:MAT_KHAU@ep-xxxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require`.
4. Từ chuỗi đó, tách thành 3 giá trị:

| Biến | Lấy ở đâu | Ví dụ |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://` + phần sau dấu `@` (host/tên DB), thêm `?sslmode=require` | `jdbc:postgresql://ep-xxxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require` |
| `DB_USER` | phần trước dấu `:` (sau `//`) | `neondb_owner` |
| `DB_PASSWORD` | phần giữa `:` và `@` | `npg_xxxxxxxx` |

Chỉ dùng `sslmode=require`, đừng thêm `channel_binding`.

Neon gói miễn phí tự "ngủ" khi không dùng, truy cập đầu tiên sau đó có thể chậm vài giây. Ứng dụng đã được cấu hình để tự nối lại.

## Bước 3. Tạo dịch vụ trên Render

Cách khuyên dùng là **Blueprint** (đọc file `render.yaml`):

1. Vào <https://render.com> → **Get Started** → **GitHub** để đăng nhập, cho phép Render truy cập repo `wayly` khi được hỏi (chọn repo cụ thể, không cần cấp tất cả).
2. Góc trên bên phải bấm **New +** → **Blueprint**.
3. Chọn repo `wayly` → **Connect**. Render đọc `render.yaml` và hiện dịch vụ **wayly** (loại Web Service, runtime Docker, region Singapore).
4. Trang này yêu cầu điền các biến có dấu `sync: false`. Mở file `RENDER_ENV_KHONG_COMMIT.txt` mình gửi kèm và điền:

| Biến | Giá trị |
|---|---|
| `GEMINI_API_KEY` | khóa Gemini của bạn |
| `OPENROUTER_API_KEY` | khóa OpenRouter của bạn |
| `ADMIN_EMAIL` | email admin (trong file env) |
| `ADMIN_PASSWORD` | mật khẩu admin **từ 12 ký tự** (trong file env) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | 3 giá trị ở Bước 2 |

   `JWT_SECRET` được Render tự sinh, không cần điền.
5. Bấm **Apply** (hoặc **Deploy Blueprint**). Render bắt đầu build.
6. Bấm vào dịch vụ **wayly** → tab **Logs**. Lần build đầu mất khoảng 5–10 phút (tải thư viện Java và Node). Khi thấy dòng có chữ `Started WaylyBackendApplication` và trạng thái **Live** màu xanh là xong.
7. Địa chỉ web nằm ngay dưới tên dịch vụ, dạng `https://wayly-xxxx.onrender.com`.

**Nếu không dùng Blueprint:** **New +** → **Web Service** → chọn repo → **Language: Docker** → **Region: Singapore** → **Instance Type: Free** → mở **Advanced** → **Dockerfile Path** để `./Dockerfile` → ở mục **Environment Variables** bấm **Add from .env** và dán nội dung file `RENDER_ENV_KHONG_COMMIT.txt` (đã điền 3 dòng `DB_*`) → **Create Web Service**.

## Bước 4. Kiểm tra sau khi chạy

Làm lần lượt:

1. Mở địa chỉ web. Thấy trang chủ có logo và hiệu ứng.
2. Trang chủ → bấm **Xem lịch trình mẫu** (không dùng AI) → hiện lịch trình.
3. Nhập điểm đến và bấm **Tạo lịch trình** → chờ 10–30 giây → có kết quả thật từ AI. (Nếu lỗi, xem mục "Lỗi thường gặp".)
4. **Đăng nhập** bằng `ADMIN_EMAIL` và `ADMIN_PASSWORD` → tự chuyển sang trang **Quản trị**, thấy số liệu thật.
5. Trong **Logs** có dòng `Đã tạo tài khoản admin ...` (chỉ xuất hiện ở lần chạy đầu tiên).
6. Đăng ký một tài khoản thường, tạo lịch trình, bấm **Lưu vào tài khoản** → vào **Lịch trình của tôi** thấy nó.
7. Gửi một góp ý ở cuối trang chủ → vào trang Quản trị thấy phản hồi.

Sau khi kiểm tra xong, nên **xóa hai biến `ADMIN_EMAIL`, `ADMIN_PASSWORD`** trong Render (Environment) để mật khẩu admin không nằm lại trong cấu hình. Tài khoản admin đã nằm trong cơ sở dữ liệu nên không mất.

## Lỗi thường gặp

| Hiện tượng | Nguyên nhân và cách xử lý |
|---|---|
| Build lỗi `npm ci` hoặc không thấy `package-lock.json` | Chưa đẩy file `wayly/wayly-frontend/package-lock.json` lên GitHub |
| Build bị dừng đột ngột, log có `Killed` | Hết bộ nhớ khi build Gradle. Bấm **Manual Deploy → Clear build cache & deploy** thử lại |
| Logs: `Connection refused` / `password authentication failed` | Sai `DB_URL`, `DB_USER` hoặc `DB_PASSWORD`. Kiểm tra lại Bước 2, chú ý URL phải bắt đầu bằng `jdbc:postgresql://` |
| Logs: `ADMIN_PASSWORD quá ngắn` | Mật khẩu admin dưới 12 ký tự nên admin không được tạo. Đặt mật khẩu dài hơn rồi **Manual Deploy** |
| Không đăng nhập được admin dù đã đặt biến | Admin chỉ được tạo khi email đó chưa tồn tại. Nếu đã từng đăng ký chính email đó như người dùng thường, hãy dùng email khác cho `ADMIN_EMAIL` |
| Tạo lịch trình báo lỗi khóa API | Khóa sai hoặc hết hạn mức. Tạo khóa mới ở <https://aistudio.google.com/apikey> và cập nhật biến |
| Trang mở rất chậm ở lần đầu (30–60 giây) | Gói Render miễn phí tự ngủ khi 15 phút không có ai truy cập. Mở trang trước buổi demo vài phút |
| Mọi người dùng bị tính chung một IP khi giới hạn lượt | Thiếu `FORWARD_HEADERS=framework`. Kiểm tra biến này |
| Tất cả người dùng bị đăng xuất sau mỗi lần deploy | Thiếu `JWT_SECRET` cố định. Blueprint tự sinh; nếu tạo tay thì phải đặt chuỗi >= 32 ký tự |

## Bước 5. Trước khi công bố cho người dùng thật

- [ ] Điền email liên hệ trong `wayly-frontend/legal.html` (đang có ô nhắc việc màu vàng) và đẩy lên GitHub
- [ ] Xác nhận gói API đang dùng (miễn phí hay trả phí) và sửa đoạn tương ứng trong `legal.html`
- [ ] Đặt trần chi tiêu ở trang Google AI Studio hoặc OpenRouter
- [ ] Xóa `ADMIN_EMAIL`, `ADMIN_PASSWORD` khỏi Render sau khi đã đăng nhập admin thành công
- [ ] Đổi mật khẩu admin nếu từng gửi nó qua chat hoặc ảnh chụp màn hình
- [ ] Repo GitHub ở chế độ **Private**
- [ ] Gói Render miễn phí chỉ nên dùng cho demo. Với người dùng thật nên chuyển sang gói trả phí (không ngủ)

## Cập nhật sau này

Mỗi lần bạn `git push` lên nhánh `main`, Render tự build và deploy lại (`autoDeploy: true`).

## Chạy thử Docker trên máy (không bắt buộc)

```
docker build -t wayly .
docker run --rm -p 8080:8080 --env-file wayly/wayly-backend/.env wayly
```
Mở <http://localhost:8080>.
