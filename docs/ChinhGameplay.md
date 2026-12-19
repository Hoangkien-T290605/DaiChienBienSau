# Hướng dẫn chỉnh thông số gameplay

Các thông số cấu hình chính nằm trong
[`CauHinhUngDung.java`](../src/vn/daichienbiensau/dieukhien/CauHinhUngDung.java).
Chỉnh giá trị hiện có, không đổi tên hằng số nếu chưa cập nhật các nơi sử dụng.

| Nhóm | Một số hằng số |
| --- | --- |
| Kích thước sân và nền | `CHIEU_RONG_SAN`, `CHIEU_CAO_SAN`, `CHIEU_CAO_THANH_TRANG_THAI`, `TOC_DO_TROI_NEN` |
| Nhịp mô phỏng | `SO_BUOC_MOI_GIAY`, `CHU_KY_CAP_NHAT_MS`, `SO_BUOC_BU_TOI_DA` |
| Chiến cơ và đạn | `TOC_DO_NGUOI_CHOI`, `TOC_DO_DAN_NGUOI_CHOI`, `SAT_THUONG_DAN_THUONG`, `SAT_THUONG_DAN_VANG`, `KHOANG_CACH_LUOT_BAN_MS` |
| Mạng và kỹ năng | `SO_MANG_BAN_DAU`, `SO_DON_MAT_MANG`, `THOI_GIAN_BAO_VE_HOI_SINH_MS`, các hằng số `THOI_GIAN_*` và `HOI_CHIEU_*` |
| Quái và Boss | `KHOANG_BAN_DICH_DAU_MS`, `MUC_GIAM_KHOANG_BAN_MS`, `TOC_DO_VUA_GIAI_DOAN_*` |
| Vật phẩm và điểm | các hằng số `TY_LE_ROI_*`, `TONG_SO_CAP`, `DIEM_*` |

Một số chi tiết về cách bắn, di chuyển, va chạm và tiến trình màn chơi được xử lý trong
[`TrinhDieuPhoiTroChoi.java`](../src/vn/daichienbiensau/dieuphoi/TrinhDieuPhoiTroChoi.java)
và các lớp mô hình trong `src/vn/daichienbiensau/mohinh/`. Chỉ thay đổi các phần đó
khi chủ đích điều chỉnh cơ chế, không chỉ đổi thông số.

Sau khi chỉnh, chạy `powershell -ExecutionPolicy Bypass -File .\build-game.ps1` từ
thư mục gốc rồi chạy `java -jar .\DaiChienBienSau.jar`. Kiểm tra menu, điều khiển,
màn chơi, kỹ năng và lưu điểm phù hợp với thay đổi. Giữ nguyên tên asset và đường dẫn
tương đối trong `src/assets/`.

Tùy chọn điều khiển và đồ họa người chơi được lưu riêng trong
`%APPDATA%\DaiChienBienSau\controls.properties`; đây không phải tệp cấu hình gameplay.
