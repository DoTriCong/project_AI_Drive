# T01 – Chốt phạm vi và backlog tính năng

Ngày chốt: 14/12/2026 · Người thực hiện: Đỗ Trí Công · Hạn nộp: 15/1/2027 · Phiên bản mục tiêu: **v1.0**

## 1. Sản phẩm là gì

Wayly là ứng dụng web giúp người Việt lập nhanh lịch trình du lịch theo **ngân sách**. Người dùng nhập điểm đến,
số ngày, số người, ngân sách và sở thích. Hệ thống trả về lịch trình từng ngày, từng khung giờ, kèm chi phí ước tính,
so sánh với ngân sách, rồi cho chỉnh bằng một câu lệnh tự nhiên (ví dụ “bỏ bảo tàng ngày 2, thêm quán cà phê”).

**Người dùng mục tiêu:** nhóm bạn, gia đình, sinh viên đi du lịch trong nước 1–10 ngày, cần một bản kế hoạch tham khảo trong vài chục giây.

**Giá trị cốt lõi:** (1) kết quả có cấu trúc và có chi phí, không chỉ là đoạn văn; (2) chỉnh được mà không phải làm lại từ đầu;
(3) dùng được ngay trên điện thoại, không cần đăng ký.

## 2. Nguyên tắc chốt phạm vi

1. Một mục tiêu duy nhất cho v1.0: **tạo – xem – chỉnh – mang đi một lịch trình**.
2. Không có tài khoản, không có cơ sở dữ liệu người dùng (xem T02). Điều này giữ dự án đơn giản và an toàn.
3. Mọi ý tưởng mới ghi vào backlog với ưu tiên “Để sau”, không làm trước hạn nộp (rủi ro R06).
4. Nếu trễ tiến độ, **bỏ theo thứ tự**: F07 → F09 mở rộng → các mục “Nên có”. Không bỏ F01–F06, F10, F11.

## 3. Backlog và trạng thái

| Mã | Tính năng | Ưu tiên | Tuần | Trạng thái hiện tại |
|---|---|---|---|---|
| F01 | Nhập thông tin chuyến đi | Bắt buộc | 2 | Có mã. Form kiểm tra ở trình duyệt và ở server |
| F02 | Tạo lịch trình theo ngày bằng LLM | Bắt buộc | 2 | Có mã. Gọi Google AI Studio hoặc OpenRouter. **Cần thử với khóa API thật** |
| F03 | Chuẩn hoá và kiểm tra JSON | Bắt buộc | 2 | Có mã. Có schema, thử lại tối đa 3 lần gọi, có kiểm thử |
| F04 | Hiển thị lịch trình theo ngày | Bắt buộc | 3 | Có mã. Giao diện mới: tab theo ngày, timeline, dùng được trên điện thoại |
| F05 | Tổng hợp chi phí, so với ngân sách | Bắt buộc | 3 | Có mã. Backend tự tính lại chi phí, cảnh báo khi vượt |
| F06 | Chỉnh lịch trình bằng câu lệnh tự nhiên | Bắt buộc | 4 | Có mã. Cần chạy 10 ca thử ở T24 |
| F07 | Tải lịch trình (JSON) | Có thể có | 5 | Có mã. Thêm sao chép văn bản và in / lưu PDF |
| F08 | Hoàn tác / lịch sử chỉnh sửa | Để sau | – | **Ngoài phạm vi v1.0** |
| F09 | Dữ liệu mẫu và xử lý lỗi | Nên có | 5 | Có 3 lịch trình mẫu (Đà Lạt, Đà Nẵng – Hội An, Hà Nội), có loading và báo lỗi |
| F10 | Giới hạn sử dụng, bảo mật cơ bản | Bắt buộc | 5 | Một phần: giới hạn IP/ngày, kiểm tra đầu vào, header bảo mật. Còn: log chi phí (T19), HTTPS khi deploy (T23) |
| F11 | Điều khoản, cảnh báo AI, phản hồi | Bắt buộc | 4 | Một phần: có trang điều khoản + quyền riêng tư và cảnh báo AI. Còn: form phản hồi (T21) |

## 4. Trong phạm vi / ngoài phạm vi v1.0

**Trong phạm vi**
- Điểm đến trong nước hoặc quốc tế do người dùng gõ tự do, lịch trình 1–10 ngày, 1–20 người.
- Chi phí tính bằng VND cho cả nhóm, là **ước tính tham khảo**.
- Giao diện tiếng Việt, responsive, truy cập được bằng bàn phím.
- Giới hạn 10 lượt/IP/giờ và 200 lượt/ngày toàn hệ thống (chỉnh được bằng cấu hình).

**Ngoài phạm vi (ghi vào backlog “Để sau”)**
- Tài khoản, đăng nhập, lưu nhiều lịch trình trên server.
- Bản đồ, định tuyến, giờ mở cửa thời gian thực, thời tiết.
- Đặt vé, đặt phòng, thanh toán, liên kết affiliate.
- Hoàn tác nhiều bước (F08), chia sẻ lịch trình bằng link, ứng dụng di động.
- Đa ngôn ngữ (chỉ tiếng Việt).

## 5. Tiêu chí hoàn thành v1.0 (Definition of Done)

1. Người dùng mới tạo được lịch trình trong dưới 60 giây, không cần hướng dẫn.
2. Với 10 ca thử khác nhau (điểm đến, số ngày, ngân sách), ít nhất 9 ca trả JSON hợp lệ và đúng số ngày.
3. Tổng chi phí hiển thị luôn do backend tính lại, khớp tổng các mục.
4. Chỉnh sửa không làm mất hoặc đổi các ngày không được yêu cầu (kiểm ở T24).
5. Khi AI lỗi hoặc hết hạn mức, người dùng thấy thông báo rõ và xem được lịch trình mẫu.
6. Không có API key trong mã nguồn hay trình duyệt; vượt giới hạn thì bị chặn với thông báo dễ hiểu.
7. Có điều khoản, chính sách quyền riêng tư và cảnh báo “nội dung do AI tạo” trên mọi kết quả.
8. Chạy được trên web qua HTTPS, thử bởi 3–5 người thật và đã sửa lỗi nghiêm trọng.

## 6. Mốc theo tuần

| Tuần | Mốc | Nội dung chính |
|---|---|---|
| 1 (14–20/12) | Backlog + schema + khung dự án | T01–T08 |
| 2 (21–27/12) | v0.1 tạo lịch trình từ form | F01, F02, F03, bảo mật cấu hình |
| 3 (28/12–3/1) | v0.5 có giao diện và chi phí | F04, F05, giới hạn lượt. 1/1/2027 nghỉ lễ nên chỉ có 4 ngày làm |
| 4 (4–10/1) | v0.9 đủ tính năng trên web | F06, F11, deploy |
| 5 (11–15/1) | v1.0 nộp bài | F07, F09, thử người dùng, báo cáo, demo |

## 7. Rủi ro chính ảnh hưởng đến phạm vi

R06 (phạm vi phình to) và R07 (thời gian ngắn) là hai rủi ro lớn nhất. Cách kiểm soát: mọi yêu cầu mới phải trả lời được
“bỏ gì để có chỗ cho nó?”; chốt F01–F06 trước 8/1/2027.

## 8. Việc cần xác nhận với GVHD (T04)

- Danh sách sản phẩm cần nộp: báo cáo, link demo, mã nguồn, slide?
- Hạn nộp 15/1/2027 và hình thức nộp.
- Có chấp nhận dùng API miễn phí / trả phí của nhà cung cấp LLM cho bản demo công khai không?
