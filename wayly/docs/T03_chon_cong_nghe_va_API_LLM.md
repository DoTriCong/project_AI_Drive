# T03 – Chọn công nghệ, API key LLM, hạn mức miễn phí và giá
Cập nhật: 16/12/2026. Số liệu lấy từ trang giá của Google và OpenRouter; **hãy mở lại trang gốc trước khi chốt**, vì giá và hạn mức đổi thường xuyên.

## 1. Công nghệ đã chọn (khớp code hiện tại)
| Lớp | Lựa chọn | Lý do |
|---|---|---|
| Backend | Spring Boot 3, Java 17, Gradle | Đã chạy, có test, có giới hạn lượt gọi |
| Frontend | Vite + HTML/CSS/JS thuần | Nhẹ, không cần framework cho đồ án |
| LLM | Gemini API (chính), OpenRouter (dự phòng) | Backend đã hỗ trợ cả hai |

## 2. So sánh nhà cung cấp LLM
| | Gemini API | OpenRouter (`:free`) | Requesty (free) |
|---|---|---|---|
| Gói miễn phí | Có, không tính tiền (tuỳ model) | 20 yêu cầu/phút, **50 yêu cầu/ngày** | 200 yêu cầu/ngày |
| Nâng hạn mức | Bật thanh toán để lên gói trả phí | Mua tín dụng tối thiểu $10 → 1.000 yêu cầu/ngày | Tổ chức trả phí: 1.000/ngày |
| Dữ liệu | Gói miễn phí **được dùng để cải thiện sản phẩm của Google**; gói trả phí thì không | Tuỳ nhà cung cấp phía sau model | Tuỳ model |
| Giá model rẻ nhất (trả phí) | gemini-3.1-flash-lite: $0,25 / 1 triệu token vào, $1,50 / 1 triệu token ra | Model trả phí không bị OpenRouter giới hạn cứng | – |

Lưu ý quan trọng:
- Trang giá Gemini cho thấy **một số model Flash tăng giá từ 1/1/2027** (ví dụ gói Standard $0,75 → $1,50 cho 1 triệu token vào). Nếu chọn model đó, tính theo giá mới cho giai đoạn nộp bài và demo.
- Hạn mức theo model (RPM/RPD) của Gemini **mình chưa đọc được con số cụ thể**. Xem trong Google AI Studio → Rate limits và ghi vào bảng bên dưới.
- Gói miễn phí lấy dữ liệu để cải thiện sản phẩm ⇒ giữ nguyên cảnh báo "đừng nhập thông tin cá nhân" trên form.

## 3. Khuyến nghị
1. Dev và demo: **Gemini free tier** với model nhẹ (ví dụ `gemini-3.1-flash-lite`).
2. Dự phòng khi bị 429: OpenRouter. Backend **không tự chuyển**: phải đặt `LLM_PROVIDER=openrouter` và `OPENROUTER_API_KEY` rồi chạy lại.
3. Giữ giới hạn lượt dùng theo IP/ngày ở backend để không cạn hạn mức miễn phí khi cả lớp thử cùng lúc.

## 4. Ước tính chi phí mỗi lịch trình (giả định, cần đo lại ở T05)
Giả định: ~1.500 token vào + ~2.500 token ra, model `gemini-3.1-flash-lite` trả phí.
`1.500 × 0,25/1.000.000 + 2.500 × 1,50/1.000.000 ≈ $0,0041` ≈ **100 đồng/lịch trình** (tỉ giá ~25.000 đ/USD). 1.000 lịch trình ≈ $4,1.

## 5. Cấu hình đang dùng (ghi ngày 25/12/2026)
- `LLM_PROVIDER=gemini`, `GEMINI_MODEL=gemini-flash-latest`. Đây là **bí danh**: Google tự đổi model phía sau khi có bản mới, nên hạn mức và giá có thể đổi theo. Muốn ổn định khi demo thì ghi tên model cụ thể.
- Ước tính ở mục 4 tính theo `gemini-3.1-flash-lite`, không áp dụng cho model Flash đầy đủ.
- Hạn mức gói miễn phí không còn công bố theo model trong tài liệu; xem tại https://aistudio.google.com/rate-limit

## 6. Việc còn lại (cần tài khoản của bạn)
- [x] Tạo API key Gemini và OpenRouter, để trong `.env`.
- [ ] Ghi hạn mức thật của model đã chọn:

| Model | RPM | RPD | TPM | Ngày kiểm tra |
|---|---|---|---|---|
| | | | | |

- [ ] Sửa trạng thái T03 trong Excel sau khi điền xong.
