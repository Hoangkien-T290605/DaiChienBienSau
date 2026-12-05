# Đại Chiến Biển Sâu

## Giới thiệu

Đại Chiến Biển Sâu là game bắn quái 2D dành cho máy tính, xây dựng bằng Java Swing/AWT. Người chơi điều khiển chiến cơ mèo, vượt qua 10 cấp quái biển và đối đầu Boss cuối. Điểm cao được lưu bằng SQLite.

## Gameplay

- Người chơi bắt đầu với 3 mạng. Sau hai lần trúng đòn sẽ mất một mạng; sau khi hồi sinh có 10 giây bất tử.
- Bộ đếm số lần mất mạng là tích lũy trong cả ván. Sau mỗi hai lần mất mạng, đường đạn giảm một làn; mức tối thiểu là một đường đạn.
- Quái chết có thể rơi vật phẩm; vật phẩm dừng ở đáy màn hình và tự biến mất sau 2 giây.
- Hoàn thành cấp 10 sẽ mở trận Boss. Điểm được cộng khi tiêu diệt quái và vượt cấp.
- Điểm cao được lưu cục bộ trong `diem_cao_tro_choi.db`; bảng xếp hạng hiển thị tối đa 10 kết quả.

## Chiến cơ

Chiến cơ dùng sprite `player.png`, mặc định di chuyển bằng phím mũi tên với tốc độ cơ bản 300 px/giây. Chế độ chuột di chuyển tới vị trí con trỏ theo delta time, giới hạn tốc độ ở 300 px/giây hoặc 600 px/giây khi có hiệu ứng Tốc, và giới hạn trong vùng chơi. Giữ SPACE để bắn mỗi 0,25 giây; có thể gán bắn bằng một phím hoặc chuột trái/phải, hoặc bật tự động bắn. Vũ khí có tối đa ba làn; mỗi làn gây 100 sát thương, hoặc 200 khi hiệu ứng đạn vàng đang bật. Khi Khiên còn hiệu lực, chiến cơ dùng sprite `player_khien.png` thay vì vẽ thêm vòng khiên. Có thể đổi các phím điều khiển trong CÀI ĐẶT → ĐIỀU CHỈNH ĐIỀU KHIỂN.

## Quái và Boss

| Loại | HP cơ sở | Tốc độ cơ sở |
|---|---:|---:|
| Cá thường | 500 | 120 px/giây |
| Cá nhanh | 1.000 | 230 px/giây |
| Cá bọc giáp | 2.000 | 75 px/giây |
| Cá phun nước | 2.500 | 90 px/giây |
| Sứa điện | 3.000 | 100 px/giây |
| Vua Cá Biển Sâu | 10.000 | Thay đổi theo giai đoạn |

Loại quái được mở dần từ cấp 1 đến cấp 5; các cấp tiếp theo phối hợp các loại quái đã mở. Quái bắn luân phiên với khoảng nghỉ từ 850 ms ở cấp thấp đến 550 ms ở cấp cao; tổng đạn quái/Boss đang tồn tại được giới hạn ở 48 viên và các volley chỉ được tạo khi đủ chỗ. Boss có ba giai đoạn dựa trên HP: trên 6.666, từ 3.334 đến 6.666, và dưới ngưỡng đó; các kiểu tấn công đặc trưng của Boss vẫn được giữ nguyên.

## Kỹ năng

Mặc định Q dùng Khiên chặn tối đa hai lần trúng đòn, hồi chiêu 60 giây. W tăng tốc gấp đôi trong 30 giây; hồi chiêu 15 giây bắt đầu sau khi hiệu lực kết thúc. E phóng xoáy nước gây 350 sát thương, hồi chiêu 20 giây. Phím của từng kỹ năng có thể gán riêng; vật phẩm kỹ năng bổ sung lượt dùng.

## Vật phẩm

Quái có thể rơi tăng làn đạn, Khiên, Tốc độ, Cào, Sao, Nam châm hoặc Tim. Tỷ lệ trong mã lần lượt là 7,8%, 5%, 5%, 4%, 4,2%, 4% và 2%; 68% còn lại không rơi vật phẩm. Sao chỉ xuất hiện từ cấp 5 đến cấp 10. Nam châm hút vật phẩm trong 60 giây, phạm vi 150 px. Sao tăng đường đạn thực tế tối đa lên ba làn và đồng thời bật đạn vàng trong 60 giây; nhặt lại Sao khi hiệu ứng còn hạn sẽ tính lại đầy đủ 60 giây mà vẫn giữ quy tắc tăng đường đạn.

## Điều khiển

| Phím | Chức năng |
|---|---|
| Mũi tên | Di chuyển mặc định |
| SPACE | Bắn mặc định |
| Q / W / E | Dùng Khiên / Tốc độ / Cào mặc định |
| P hoặc ESC | Tạm dừng / tiếp tục |
| Nút THOÁT GAME khi tạm dừng | Trở về menu chính, không đóng ứng dụng |
| R | Chơi lại sau khi kết thúc |
| M | Trở về menu sau khi kết thúc |
| F11 | Bật/tắt toàn màn hình thực sự |

Trong menu chính có bốn lựa chọn BẮT ĐẦU, BẢNG XẾP HẠNG, CÀI ĐẶT và THOÁT. HƯỚNG DẪN nằm trong CÀI ĐẶT. Phím bắn, kỹ năng, di chuyển và hai công tắc được lưu tại `%APPDATA%\DaiChienBienSau\controls.properties`. Chọn THOÁT sẽ hỏi xác nhận và đóng ứng dụng khi chọn ĐỒNG Ý; HỦY giữ nguyên menu. Nút THOÁT GAME trong màn hình tạm dừng chỉ kết thúc màn hiện tại và trở về menu.

## Cấu trúc dự án

```text
DaiChienBienSau/
├── src/
│   ├── KhoiDong.java
│   ├── assets/                 # PNG giao diện, chiến cơ, quái, đạn và vật phẩm
│   └── vn/dachienkhonggian/
│       ├── dieukhien/          # Cấu hình và vòng đời ứng dụng
│       ├── dieuphoi/           # Điều phối menu và gameplay
│       ├── giaodien/           # Các màn hình Swing
│       ├── luutru/             # SQLite, DAO và kho điểm cao
│       └── mohinh/             # Người chơi, quái, đạn, vật phẩm, hiệu ứng
├── lib/                        # SQLite JDBC
├── Releases/                   # JAR chạy được
│   ├── DaiChienBienSau/        # EXE, Java Runtime và SQLite JDBC
│   └── MenuPreview.png         # Ảnh render menu 1280×720
├── bin/                        # Lớp biên dịch
├── build-game.ps1              # Biên dịch source và tạo JAR
├── build-icon.ps1              # Tạo ICO nhiều kích thước từ PNG gốc
├── build-package.ps1           # Tạo app-image EXE kèm Java Runtime
├── LaunchGame.vbs              # Launcher không hiện cửa sổ console
├── run-game.bat                # Launcher dạng batch
└── README.md
```

## Chạy game trên Windows
Cần cài Java 17 trở lên. Người chơi chỉ cần nhấp đúp `DaiChienBienSau.jar` ở thư mục gốc dự án. JAR chứa class ứng dụng, tài nguyên hình ảnh và SQLite JDBC; SQLite đọc/ghi database bên ngoài JAR tại `diem_cao_tro_choi.db` khi chạy từ thư mục dự án.

Các file trong `Releases/` chỉ là bản phát hành/archive cũ và không phải file khởi chạy bắt buộc.

## Biên dịch source

Mở PowerShell tại thư mục dự án và chạy:

```powershell
powershell -ExecutionPolicy Bypass -File .\build-game.ps1
```

Lệnh này biên dịch toàn bộ Java source trong `src/` với API/bytecode Java 17, sao chép asset vào `bin/assets/` và tạo cả JAR phát hành trong `Releases/` lẫn `DaiChienBienSau.jar` tại thư mục gốc. JAR gốc là file tự chứa và không dùng `Class-Path` bên ngoài. Để chạy lớp vừa biên dịch hoặc JAR, giữ thư mục dự án làm working directory:

```powershell
java -cp '.\bin;.\lib\*' KhoiDong
java -jar .\DaiChienBienSau.jar
```

Để tạo lại ICO nhiều kích thước từ `src/assets/Bieu_tuong_game.png`, chạy `powershell -ExecutionPolicy Bypass -File .\build-icon.ps1`. Kích thước ICO gồm 16, 24, 32, 48, 64, 128 và 256 px.

## Tài nguyên hình ảnh và âm thanh

Ảnh PNG được lưu trong `src/assets/` và nạp qua `TaiNguyenAnh` từ classpath `/assets/`. Menu dùng `Backgroud_Modau.png`; gameplay dùng `Background.png`; biểu tượng gốc là `Bieu_tuong_game.png` và biểu tượng Windows được đóng gói thành `Bieu_tuong_game.ico`. Bốn nút menu được vẽ trực tiếp bằng Java2D theo dạng viên nang kính, có gradient xanh biển, phản chiếu, viền cyan và các vệt năng lượng Bezier; màu nhấn tím/vàng phân biệt các mục mà không thêm biểu tượng lên nút. `Releases/MenuPreview.png` là ảnh render offscreen từ Swing panel ở kích thước 1280×720, không phải ảnh chụp cửa sổ game đang chạy. Các sprite nhân vật, quái, Boss, đạn, vật phẩm, kỹ năng và hiệu ứng cũng được tham chiếu từ thư mục này. Dự án hiện không có tệp âm thanh; không có nhạc hoặc hiệu ứng âm thanh được phát trong game.

## Lưu ý phát triển

- Giữ nguyên tên asset và đường dẫn tương đối trong classpath khi thêm tài nguyên.
- Khi build, sao chép toàn bộ `src/assets/` vào `bin/assets/`.
- Dùng JDK tương thích (Java 17 trở lên) và giữ SQLite JDBC trong `lib/`.
- Bản source/JAR phát triển tiếp tục lưu database tương đối với thư mục làm việc; bản EXE lưu dữ liệu người dùng trong `%APPDATA%\DaiChienBienSau`.
- Các thông số di chuyển, bắn, hồi chiêu và vật phẩm tập trung trong `CauHinhUngDung` và bộ điều phối gameplay.
