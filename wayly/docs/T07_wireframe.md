# T07 – Wireframe form nhập và màn hình lịch trình

Phác theo giao diện hiện có trong `wayly-frontend/index.html` (vẽ lại sau khi đã có mã, không phải bản thiết kế trước khi code).

## 1. Form nhập (máy tính)
```
+--------------------------------------------------------------+
| (logo) Wayly   Cách hoạt động | Mẫu | Điều khoản | Đăng nhập |
+--------------------------------------------------------------+
| Tiêu đề + mô tả                 | Ví dụ một ngày ở Đà Lạt     |
+--------------------------------------------------------------+
| Chuyến đi của bạn                                            |
| Điểm đến   [______________________]                          |
|            (Đà Lạt) (Đà Nẵng) (Hội An) ...                   |
| Số ngày [- 3 +]   Số người [- 2 +]   Ngân sách [5000000] đ   |
|            (2 triệu) (5 triệu) (10 triệu) (20 triệu)         |
| Sở thích   (Ẩm thực) (Cà phê) (Thiên nhiên) ...              |
|            [Tự mô tả thêm_______________]                    |
|            ! Đừng nhập thông tin cá nhân                     |
| [ Tạo lịch trình ]                                           |
+--------------------------------------------------------------+
```
Lỗi nhập hiện ngay dưới từng ô.

## 2. Màn hình lịch trình
```
+--------------------------------------------------------------+
| Điểm đến · số ngày · số người · số hoạt động                 |
| Cảnh báo (mẫu / vượt ngân sách)                              |
| (Vòng % ngân sách)  Tổng chi phí · Ngân sách · Còn lại/Vượt  |
|                     Ngày 1 ████████   Ngày 2 █████           |
| [Tất cả] [Ngày 1] [Ngày 2] [Ngày 3]                          |
| (1) Tiêu đề ngày                              chi phí ngày   |
|   08:00 o Địa điểm – hoạt động                      120.000 đ|
|   09:30 o Địa điểm – hoạt động                      Miễn phí |
| Lưu ý                                                        |
| Chỉnh bằng câu lệnh: [______________________] [Áp dụng]      |
| [Lưu] [Tải JSON] [Sao chép] [In] [Tạo mới]                   |
+--------------------------------------------------------------+
```

## 3. Trạng thái khác
- **Đang tải:** vòng quay, các bước tiến trình, số giây đã chờ, nút Huỷ.
- **Lỗi:** thông báo, chi tiết, nút xem lịch trình mẫu, quay lại lịch trình cũ (khi lỗi lúc chỉnh sửa).

## 4. Điện thoại
Các cột xếp chồng thành một cột theo đúng thứ tự trên.
