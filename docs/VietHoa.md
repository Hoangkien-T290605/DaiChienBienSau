# Báo cáo Việt hóa mã nguồn

Mã nguồn trong `src/vn/daichienbiensau/` sử dụng tên package tiếng Việt không dấu,
thay cho package cũ `vn.dachienkhonggian`. Tên lớp, phương thức, biến và hằng số
được chuẩn hóa theo vai trò tiếng Việt; chú thích mô tả bằng tiếng Việt. Tên và
đường dẫn tài nguyên trong `src/assets/` được giữ nguyên.

Một số lớp đổi tên để mô tả đúng chức năng: `DiemCaoDAO` thành `TruyXuatDiemCao`,
`BossCuoi` thành `CaVuaBienSau`, `QuanLyBackground` thành `QuanLyNen`,
`ThanhHudTroChoi` thành `ThanhTrangThai`, và `PopupTroChoi` thành
`HopThoaiTroChoi`. Xem [`BangDoiTen.csv`](BangDoiTen.csv) để tra tên lớp cũ/mới.

Tài liệu này ghi nhận việc Việt hóa; không phải yêu cầu thay đổi giao diện, thuật
toán, cơ chế chơi hoặc thông số gameplay. Xem [`ChinhGameplay.md`](ChinhGameplay.md)
để tìm vị trí cấu hình nếu cần điều chỉnh gameplay riêng.
