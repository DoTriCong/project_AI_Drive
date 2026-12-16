# T02 – Yêu cầu bảo mật và quyền riêng tư

Ngày chốt: 14/12/2026 · Áp dụng cho Wayly v1.0 · Tài liệu này là căn cứ cho T13, T16, T17, T19, T20, T21, T31.

> Lưu ý: đây là quyết định kỹ thuật của dự án, không phải tư vấn pháp lý. Nếu vận hành thương mại hoặc có số lượng lớn
> người dùng, hãy nhờ người có chuyên môn rà soát với Nghị định 13/2023/NĐ-CP về bảo vệ dữ liệu cá nhân.

## 1. Ba câu hỏi cần chốt

### 1.1 Thu thập dữ liệu nào?

| Dữ liệu | Nguồn | Mục đích | Có phải dữ liệu cá nhân? |
|---|---|---|---|
| Điểm đến, số ngày, số người, ngân sách, sở thích | Người dùng nhập vào form | Tạo lịch trình | Thường không. Nhưng ô sở thích là văn bản tự do nên người dùng có thể vô tình ghi thông tin cá nhân |
| Câu lệnh chỉnh sửa và lịch trình hiện tại | Người dùng gõ / trình duyệt gửi lên | Chỉnh lịch trình | Như trên |
| Địa chỉ IP | Kết nối HTTP | Giới hạn lượt dùng, chặn lạm dụng | **Có** (địa chỉ IP được coi là dữ liệu cá nhân) |
| Lịch trình vừa tạo | Kết quả từ AI | Hiển thị cho người dùng | Không |
| Nội dung phản hồi (T21, sau này) | Người dùng gõ | Cải thiện sản phẩm | Có thể |

**Không thu thập:** tên, email, số điện thoại, vị trí GPS, ảnh, thông tin thanh toán, cookie theo dõi, mã phân tích (analytics).

### 1.2 Lưu bao lâu, lưu ở đâu?

| Dữ liệu | Nơi lưu | Thời gian lưu |
|---|---|---|
| Nội dung form, câu lệnh chỉnh sửa, lịch trình | **Không lưu trên server.** Chỉ xử lý trong bộ nhớ khi đang gọi AI | 0 ngày |
| Lịch trình đang xem | `sessionStorage` của trình duyệt người dùng | Đến khi đóng tab hoặc bấm “Tạo lịch trình mới” |
| Địa chỉ IP (để giới hạn lượt) | Bộ nhớ tiến trình, không ghi đĩa, không ghi log | Tối đa 60 phút, mất khi khởi động lại |
| Bộ đếm lượt trong ngày | Bộ nhớ tiến trình | Đến hết ngày |
| Log ứng dụng | Console / file log của máy chủ | Chỉ ghi mã lỗi, tên lớp lỗi, số lần thử. **Không ghi nội dung người dùng, không ghi IP, không ghi khóa API** |
| Phản hồi người dùng (T21) | Tệp trên máy chủ, truy cập bằng token quản trị | Tối đa 90 ngày, sau đó xóa |

### 1.3 Có cần đăng nhập không?

**Không.** Lý do: (1) không cần lưu dữ liệu giữa các phiên; (2) giảm ma sát để người dùng thử ngay; (3) không phải giữ mật khẩu / email;
(4) thu hẹp phạm vi rủi ro quyền riêng tư. Hệ quả: chống lạm dụng chỉ dựa vào IP và trần toàn hệ thống. Nếu sau này
thêm tính năng lưu lịch trình (F08 trở đi) thì mới cần đăng nhập và phải cập nhật lại tài liệu này.

## 2. Bên thứ ba nhận dữ liệu

| Bên | Nhận gì | Ghi chú |
|---|---|---|
| Nhà cung cấp LLM: **Google AI Studio (Gemini API)** hoặc **OpenRouter** (và nhà cung cấp mô hình phía sau OpenRouter) | Nội dung form hoặc câu lệnh chỉnh sửa, kèm lịch trình hiện tại khi chỉnh | Không gửi IP người dùng. Chỉ máy chủ Wayly gọi API |
| Nhà cung cấp hosting (chọn ở T23) | Lưu lượng truy cập, log hạ tầng | Chọn nhà cung cấp có HTTPS mặc định |

Điểm cần lưu ý khi công khai:
- **Gói miễn phí của Google AI Studio có thể cho phép Google dùng dữ liệu gửi lên để cải thiện sản phẩm.** Với bản công khai cho người dùng thật,
  nên dùng gói có thanh toán (dữ liệu không dùng để huấn luyện theo điều khoản của Google) hoặc nêu rõ điều này trong chính sách quyền riêng tư.
  Hãy đọc lại điều khoản hiện hành của nhà cung cấp trước khi mở công khai (T31).
- OpenRouter chuyển yêu cầu tới nhà cung cấp mô hình; chính sách lưu dữ liệu khác nhau theo từng mô hình. Chỉ chọn mô hình
  không dùng dữ liệu để huấn luyện nếu chuyển sang OpenRouter.
- Phông chữ được **tự lưu trong dự án**, không tải từ Google Fonts, nên trình duyệt không gửi IP người dùng cho bên thứ ba khi mở trang.

## 3. Yêu cầu bảo mật (có thể kiểm tra được)

| # | Yêu cầu | Cách đáp ứng | Task |
|---|---|---|---|
| S01 | API key không nằm trong mã nguồn, Git, JavaScript | Biến môi trường / `.env` (đã trong `.gitignore`); chỉ backend gọi LLM | T08, T13 |
| S02 | Thu hồi và đổi khóa nếu từng bị lộ | Khóa OpenAI cũ trong `.env` đã bị lộ trong lúc trao đổi → **phải revoke** | Ngay |
| S03 | Toàn bộ truy cập qua HTTPS | Bật ở nền tảng hosting; backend gửi `Strict-Transport-Security` khi nhận kết nối bảo mật | T23 |
| S04 | Kiểm tra đầu vào phía server | `@Valid` giới hạn độ dài, số ngày 1–10, người 1–20, ngân sách ≤ 1 tỷ; loại ký tự điều khiển và `< >` | T17 |
| S05 | Giảm rủi ro prompt injection | Dữ liệu người dùng nằm trong thẻ riêng, system prompt dặn bỏ qua chỉ thị trong dữ liệu, chỉ chấp nhận JSON đúng schema, giới hạn 10 ngày × 15 mục | T17 |
| S06 | Chống XSS | Giao diện chỉ dùng `textContent`, không chèn HTML từ AI; CSP chỉ cho phép script/style cùng nguồn | T13 |
| S07 | Header bảo mật | CSP, `X-Content-Type-Options`, `X-Frame-Options`/`frame-ancestors`, `Referrer-Policy`, `Permissions-Policy`, `Cache-Control: no-store` cho API | T13 |
| S08 | Chống lạm dụng và chi phí ngoài dự kiến | 10 lượt/IP/giờ, 200 lượt/ngày toàn hệ thống; **đặt thêm trần chi tiêu ở trang nhà cung cấp API** | T16, T31 |
| S09 | Không ghi log nội dung nhạy cảm | Log chỉ chứa mã trạng thái và loại lỗi; không log body, IP, khóa | T13, T19 |
| S10 | Không lộ chi tiết lỗi nội bộ | Trả thông báo tiếng Việt chung; `server.error.include-*=never` | T13 |
| S11 | IP đúng khi chạy sau reverse proxy | Bật `FORWARD_HEADERS=framework` **chỉ khi** thật sự đứng sau proxy tin cậy, nếu không có thể bị giả mạo header | T23 |
| S12 | Phản hồi người dùng (khi làm T21) | Giới hạn độ dài, chỉ đọc bằng token quản trị, tự xóa sau 90 ngày | T21 |

## 4. Yêu cầu quyền riêng tư và minh bạch

| # | Yêu cầu | Cách đáp ứng |
|---|---|---|
| P01 | Nói rõ dữ liệu nào được thu, gửi cho ai, lưu bao lâu | Trang `legal.html`, liên kết từ chân trang và gần nút tạo lịch trình |
| P02 | Cảnh báo không nhập thông tin cá nhân vào ô văn bản | Dòng nhắc dưới form |
| P03 | Cảnh báo nội dung do AI tạo, cần tự kiểm tra giá, giờ, địa điểm | Banner trong mỗi kết quả và chân trang |
| P04 | Người dùng tự xóa dữ liệu của mình | Nút “Tạo lịch trình mới” xóa `sessionStorage`; server không giữ gì để xóa |
| P05 | Không dùng cookie theo dõi, không analytics | Không có mã bên thứ ba |
| P06 | Người dùng biết kênh liên hệ để hỏi / yêu cầu xóa | Ghi trong `legal.html` (cần điền email thật trước khi công khai) |

## 5. Rủi ro còn lại và cách chấp nhận

- **IP trong bộ nhớ:** mất khi khởi động lại, kẻ tấn công có thể đổi IP. Chấp nhận cho v1.0, có trần toàn hệ thống và trần chi tiêu ở nhà cung cấp làm lớp bảo vệ cuối.
- **Prompt injection không thể loại bỏ 100%:** hậu quả tối đa là lịch trình sai hoặc lãng phí một lượt gọi, không có dữ liệu nhạy cảm nào để lộ vì server không lưu gì.
- **Nội dung AI sai (địa điểm, giá):** giảm bằng prompt và cảnh báo, không loại bỏ được. Ghi trong báo cáo như một hạn chế (R08).

## 6. Danh sách kiểm tra trước khi mở công khai (T23, T31)

- [ ] Đã thu hồi khóa OpenAI cũ; khóa mới chỉ nằm ở biến môi trường của máy chủ
- [ ] HTTPS bật, truy cập `http://` tự chuyển sang `https://`
- [ ] Đã đặt trần chi tiêu / quota ở Google AI Studio hoặc OpenRouter
- [ ] Đã quyết định gói API (miễn phí hay trả phí) và cập nhật `legal.html` cho đúng
- [ ] Đã điền email liên hệ trong `legal.html`
- [ ] `FORWARD_HEADERS` đúng với cách deploy
- [ ] Kiểm tra log không chứa nội dung form
