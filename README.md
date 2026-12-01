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

Chiến cơ dùng sprite `player.png`, di chuyển bằng phím mũi tên với tốc độ cơ bản 300 px/giây. Giữ SPACE để bắn mỗi 0,25 giây. Vũ khí có tối đa ba làn; mỗi làn gây 100 sát thương, hoặc 200 khi hiệu ứng đạn vàng đang bật.

## Quái và Boss

| Loại | HP cơ sở | Tốc độ cơ sở |
|---|---:|---:|
| Cá thường | 500 | 120 px/giây |
| Cá nhanh | 1.000 | 230 px/giây |
| Cá bọc giáp | 2.000 | 75 px/giây |
| Cá phun nước | 2.500 | 90 px/giây |
| Sứa điện | 3.000 | 100 px/giây |
| Vua Cá Biển Sâu | 10.000 | Thay đổi theo giai đoạn |

Loại quái được mở dần từ cấp 1 đến cấp 5; các cấp tiếp theo phối hợp các loại quái đã mở. Boss có ba giai đoạn dựa trên HP: trên 6.666, từ 3.334 đến 6.666, và dưới ngưỡng đó.

## Kỹ năng

Q dùng Khiên chặn tối đa hai lần trúng đòn, hồi chiêu 60 giây. W tăng tốc gấp đôi trong 30 giây; hồi chiêu 15 giây bắt đầu sau khi hiệu lực kết thúc. E phóng xoáy nước gây 350 sát thương, hồi chiêu 20 giây. Vật phẩm kỹ năng bổ sung lượt dùng.

## Vật phẩm

Quái có thể rơi tăng làn đạn, Khiên, Tốc độ, Cào, Sao, Nam châm hoặc Tim. Tỷ lệ trong mã lần lượt là 7,8%, 5%, 5%, 4%, 4,2%, 4% và 2%; 68% còn lại không rơi vật phẩm. Sao chỉ xuất hiện từ cấp 5 đến cấp 10. Nam châm hút vật phẩm trong 60 giây, phạm vi 150 px. Sao tăng đường đạn thực tế tối đa lên ba làn và đồng thời bật đạn vàng trong 60 giây; nhặt lại Sao khi hiệu ứng còn hạn sẽ tính lại đầy đủ 60 giây mà vẫn giữ quy tắc tăng đường đạn.

## Điều khiển

| Phím | Chức năng |
|---|---|
| Mũi tên | Di chuyển |
| SPACE | Bắn |
| Q / W / E | Dùng Khiên / Tốc độ / Cào |
| P hoặc ESC | Tạm dừng / tiếp tục |
| Nút THOÁT GAME khi tạm dừng | Trở về menu chính, không đóng ứng dụng |
| R | Chơi lại sau khi kết thúc |
| M | Trở về menu sau khi kết thúc |
| F11 | Bật/tắt toàn màn hình |

Trong menu, dùng mũi tên để chọn, ENTER/SPACE để xác nhận hoặc nhấp chuột. ESC trở về menu chính từ bảng xếp hạng hoặc hướng dẫn.
Chọn THOÁT GAME từ khung tạm dừng sẽ kết thúc màn hiện tại và trở về menu; ván mới được khởi tạo sạch khi chọn BẮT ĐẦU, còn dữ liệu bảng xếp hạng được giữ nguyên.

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

Cần cài Java 17 trở lên để chạy source hoặc JAR. Nhấp đúp `LaunchGame.vbs` hoặc `run-game.bat`: nếu JAR phát triển mới hơn JAR bên trong app-image, launcher chạy JAR mới bằng `javaw` để tránh mở nhầm gói EXE cũ; nếu app-image đã cập nhật hoặc JAR phát triển không mới hơn, launcher chạy `Releases/DaiChienBienSau/DaiChienBienSau.exe` cùng Java Runtime đi kèm. Nếu chưa có gói app-image, launcher kiểm tra Java và SQLite rồi chạy JAR. JAR chứa các asset trong classpath; manifest của JAR phát triển tham chiếu SQLite bằng đường dẫn tương đối `../lib/sqlite-jdbc-3.50.1.0.jar`.

Để tạo EXE và runtime độc lập trên Windows bằng JDK (cần `JAVA_HOME` trỏ tới JDK), chạy:

```powershell
powershell -ExecutionPolicy Bypass -File .\build-package.ps1
```

Gói dạng app-image được tạo tại `Releases/DaiChienBienSau/`; chạy `DaiChienBienSau.exe` bên trong thư mục này hoặc dùng launcher ở thư mục gốc. Đây là thư mục ứng dụng hoàn chỉnh, gồm runtime và SQLite JDBC, không phải một EXE đơn lẻ có thể tách khỏi các file bên cạnh. Bản đóng gói lưu điểm tại `%APPDATA%\DaiChienBienSau\diem_cao_tro_choi.db`; nếu đây là lần chạy đầu, dữ liệu database hiện tại được sao chép vào đó. Việc chuyển thư mục app-image không làm thay đổi vị trí dữ liệu người dùng. Bộ runtime được tạo cho kiến trúc Windows của máy build; chưa xác nhận trên máy Windows sạch hoặc máy khác kiến trúc.

Shortcut `Đại Chiến Biển Sâu` trên Desktop mở `LaunchGame.vbs` bằng Windows Script Host và dùng `Bieu_tuong_game.ico`. Nếu chuyển thư mục dự án sang vị trí khác, cập nhật Target và Start in của shortcut; launcher bên trong thư mục vẫn tự xác định đường dẫn dựa trên vị trí của nó.

## Biên dịch source

Mở PowerShell tại thư mục dự án và chạy:

```powershell
powershell -ExecutionPolicy Bypass -File .\build-game.ps1
```

Lệnh này biên dịch toàn bộ Java source trong `src/` với API/bytecode Java 17, sao chép asset vào `bin/assets/` và tạo `Releases/DaiChienBienSau.jar` với Main-Class cùng classpath SQLite trong `DaiChienBienSau.mf`. Để chạy lớp vừa biên dịch hoặc JAR, giữ thư mục dự án làm working directory:

```powershell
java -cp '.\bin;.\lib\*' KhoiDong
java -jar .\Releases\DaiChienBienSau.jar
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
