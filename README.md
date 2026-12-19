# Đại Chiến Biển Sâu

[Đọc báo cáo Đại Chiến Biển Sâu (PDF)](docs/BaoCao_DaiChienBienSau_PDF.pdf)

## Giới thiệu

Đại Chiến Biển Sâu là game bắn quái 2D dành cho máy tính, xây dựng bằng Java Swing/AWT. Người chơi điều khiển chiến cơ mèo, vượt qua 10 cấp quái biển và đối đầu Boss cuối. Điểm cao được lưu bằng SQLite.

| Thư viện / API | Công dụng trong game |
| --- | --- |
| Java Swing (`javax.swing`) | Xây dựng cửa sổ, menu, giao diện và vòng lặp game. |
| Java AWT (`java.awt`) | Xử lý bàn phím, chuột và va chạm giữa các đối tượng. |
| Java 2D (`Graphics2D`) | Vẽ chiến cơ, quái cá, đạn, Boss và hiệu ứng đồ họa. |
| JDBC (`java.sql`) | Kết nối Java với cơ sở dữ liệu. |
| SQLite JDBC | Trình điều khiển kết nối cơ sở dữ liệu SQLite. |

## Gameplay

- Người chơi bắt đầu với 3 mạng. Sau hai lần trúng đòn sẽ mất một mạng; sau khi hồi sinh có 10 giây bất tử.
- Hai vạch cạnh số mạng sáng khi còn chịu được hai đòn. Một vạch sáng báo đòn tiếp theo lọt qua bảo vệ sẽ làm mất mạng. Đòn bị Khiên chặn không làm mất vạch.
- Thanh HUD riêng phía trên hiển thị chiến cơ, điểm, ba kỹ năng, nam châm, đạn vàng, bất tử hồi sinh và tiến trình cấp hoặc Boss. Các bộ đếm đứng yên khi tạm dừng.
- Bộ đếm số lần mất mạng là tích lũy trong cả ván. Sau mỗi hai lần mất mạng, đường đạn giảm một làn; mức tối thiểu là một đường đạn.
- Quái chết có thể rơi vật phẩm; vật phẩm dừng ở đáy màn hình và tự biến mất sau 2 giây.
- Sau đội hình cấp 10, Cá Vua tiến vào từ mép trên. Điểm được cộng khi tiêu diệt quái và vượt cấp.
- Điểm cao được lưu cục bộ trong `diem_cao_tro_choi.db`; bảng xếp hạng hiển thị tối đa 10 kết quả.

## Chiến cơ

Chiến cơ dùng sprite `player.png`. Chế độ bàn phím dùng phím mũi tên với tốc độ 240 px/giây, tăng lên 480 px/giây khi kích hoạt Tốc. Trong chế độ chuột, tâm chiến cơ bám trực tiếp vị trí con trỏ và được chặn tại mép vùng chơi. Giữ SPACE để bắn mỗi 0,25 giây; có thể gán bắn bằng một phím hoặc chuột trái/phải, hoặc bật tự động bắn. Đạn thường và đạn vàng bay 380 px/giây. Vũ khí có tối đa ba làn; mỗi làn gây 100 sát thương, hoặc 200 khi hiệu ứng đạn vàng đang bật. Khi Khiên còn hiệu lực, chiến cơ dùng sprite `player_khien.png` thay vì vẽ thêm vòng khiên. Có thể đổi các phím điều khiển trong CÀI ĐẶT → ĐIỀU CHỈNH ĐIỀU KHIỂN.

## Quái và Boss

| Loại | HP cơ sở | Tốc độ cơ sở |
|---|---:|---:|
| Cá thường | 500 | 105 px/giây |
| Cá nhanh | 1.000 | 195 px/giây |
| Cá bọc giáp | 2.000 | 75 px/giây |
| Cá phun nước | 2.500 | 90 px/giây |
| Sứa điện | 3.000 | 132 px/giây (giới hạn ngang) |
| Vua Cá Biển Sâu | 50.000 | Thay đổi theo giai đoạn |

Quái bơi từ ngoài vùng chiến đấu đến vị trí đội hình theo từng nhóm nhỏ. Chúng bắt đầu tấn công sau khi vào vị trí và được tính là mục tiêu ngay khi cấp bắt đầu. Loại quái được mở dần từ cấp 1 đến cấp 5; các cấp tiếp theo phối hợp các loại quái đã mở. Quái bắn luân phiên với khoảng nghỉ từ 850 ms ở cấp thấp đến 550 ms ở cấp cao; tổng đạn quái/Boss đang tồn tại được giới hạn ở 48 viên và các volley chỉ được tạo khi đủ chỗ. Giai đoạn Boss dựa trên tỷ lệ máu còn lại. Pha 1 từ hai phần ba HP trở lên (33.334–50.000 HP), pha 2 từ một phần ba đến dưới hai phần ba (16.667–33.333 HP) và pha 3 dưới một phần ba (1–16.666 HP).

## Kỹ năng

Mặc định Q dùng Khiên chặn tối đa hai lần trúng đòn, hồi chiêu 60 giây. W tăng tốc gấp đôi trong 30 giây; hồi chiêu 15 giây bắt đầu sau khi hiệu lực kết thúc. E phóng xoáy nước gây 350 sát thương, hồi chiêu 20 giây. Phím của từng kỹ năng có thể gán riêng; vật phẩm kỹ năng bổ sung lượt dùng.

Mỗi ván mới, kể cả khi chơi lại, có sẵn một lượt Khiên. Qua cấp hoặc tiếp tục sau tạm dừng giữ số lượt đang có. Từng ô kỹ năng hiển thị phím đã gán, số lượt và trạng thái. Số lượt hiển thị cạnh tên kỹ năng. Ô kỹ năng ưu tiên hiển thị trạng thái đang dùng hoặc thời gian hồi, rồi đến sẵn sàng hoặc hết lượt.

Trang CHIẾN CƠ trong BÁCH KHOA hiển thị hướng dẫn di chuyển và bắn theo cấu hình hiện tại. Ở pha 3 của Boss, trước đòn lưới, các cột bán trong suốt đánh dấu đường đạn. Khoảng trống giữa các cột ở giữa màn là đường né của đòn lưới. Dòng **Sắp tấn công** trên thanh HUD báo trước các đợt đạn dày.

Trong Bách khoa, dùng chuột hoặc phím trái/phải để chuyển giữa **Chiến cơ**, **Kẻ địch**, **Kỹ năng** và **Vật phẩm**. Dùng con lăn, thanh cuộn hoặc các phím lên/xuống và Page Up/Page Down để xem mục bên dưới. Esc hoặc nút **Quay lại** đưa về menu.

Chiêu đạn thẳng và tỏa ở pha 1 dùng quả cầu đỏ từ `Dan_VuaCaBienSau_Chiêu_1.png` cho cả viên ngắm và năm viên tỏa. Bão đạn xoắn ốc dùng ảnh chiêu 2 và xuất hiện ở pha 2 lẫn pha 3. Mưa khóa vị trí dùng ảnh chiêu 3 ở pha 2, còn đòn lưới pha 3 dùng sprite nước. Các thẻ trong Bách khoa lấy hình đạn và thông số chiến đấu từ cùng mã nguồn với gameplay.

## Vật phẩm

Quái có thể rơi tăng làn đạn, Khiên, Tốc độ, Cào, Sao, Nam châm hoặc Tim. Tỷ lệ trong mã lần lượt là 7,8%, 5%, 5%, 4%, 4,2%, 4% và 2%; 68% còn lại không rơi vật phẩm. Sao chỉ xuất hiện từ cấp 5 đến cấp 10. Nam châm hút vật phẩm trong 60 giây, phạm vi 150 px. Sao tăng đường đạn thực tế tối đa lên ba làn và đồng thời bật đạn vàng trong 60 giây; nhặt lại Sao khi hiệu ứng còn hạn sẽ tính lại đầy đủ 60 giây mà vẫn giữ quy tắc tăng đường đạn.

## Điều khiển

| Phím | Chức năng |
|---|---|
| Mũi tên | Di chuyển mặc định |
| SPACE | Bắn mặc định |
| Q / W / E | Dùng Khiên / Tốc độ / Cào mặc định |
| P hoặc ESC | Tạm dừng / tiếp tục, kể cả hồi chiêu và hiệu ứng tính giờ |
| Nút VỀ MENU khi tạm dừng | Kết thúc ván hiện tại và trở về menu chính |
| R | Chơi lại sau khi kết thúc |
| M | Trở về menu sau khi kết thúc |
| F11 | Bật/tắt toàn màn hình thực sự |

Menu chính có BẮT ĐẦU, BẢNG XẾP HẠNG, CÀI ĐẶT, BÁCH KHOA BIỂN SÂU, THÀNH TỰU và THOÁT. Bách khoa có hướng dẫn theo cấu hình hiện tại, thông tin kẻ địch, kỹ năng và vật phẩm. Phím bắn, kỹ năng, di chuyển, các công tắc, trạng thái âm thanh, mức âm lượng và chất lượng đồ họa được lưu tại `%APPDATA%\DaiChienBienSau\controls.properties`. Chọn THOÁT sẽ hỏi xác nhận và đóng ứng dụng khi chọn ĐỒNG Ý; HỦY giữ nguyên menu.

## Tổng kết và thành tựu

Bảng cuối ván tổng kết điểm, cấp, quái, vật phẩm, kỹ năng, lần mất mạng, thời gian chơi trừ thời gian tạm dừng và trạng thái Boss. Hai nút Chơi lại và Về menu hỗ trợ chuột và phím tắt.

Trang Thành tựu theo dõi số quái và vật phẩm tích lũy, số trận thắng, cấp hoàn thành không trúng đòn và chiến thắng khi còn một mạng. Tiến trình và kỷ lục trên máy nằm trong bảng SQLite riêng `achievement_progress`, cùng tệp với bảng xếp hạng.

## Hiển thị và hiệu năng

Thanh HUD cao 80 pixel thiết kế. Vùng đấu bên dưới giữ hệ tọa độ 1280×720 và tỷ lệ đồng nhất khi thay đổi cửa sổ. Nền cuộn 40 pixel thiết kế/giây. Ba mức đồ họa chỉ đổi mật độ hiệu ứng trang trí và luôn giữ cảnh báo, đạn, kỹ năng cùng hiệu ứng chiến đấu.

Game dùng một Swing Timer cho màn chơi, bước mô phỏng cố định 60 Hz và đồng hồ chung cho chuyển động, va chạm và hiệu lực. Mô phỏng dừng khi Pause hoặc mất focus. Mỗi nhịp Swing bù tối đa bốn bước; phần thời gian vượt quá ngân sách không làm nhảy nhân vật, nền hay bộ đếm. Bộ đệm sprite được tạo theo độ phân giải hiển thị và PNG gốc vẫn được đóng gói trong JAR.

## Cấu trúc dự án

```text
DaiChienBienSau/
├── src/
│   ├── KhoiDong.java
│   ├── assets/                 # 38 ảnh PNG và 21 tệp âm thanh WAV
│   └── vn/daichienbiensau/
│       ├── dieukhien/          # Cấu hình và vòng đời ứng dụng
│       ├── dieuphoi/           # Điều phối menu và gameplay
│       ├── giaodien/           # Các màn hình Swing
│       ├── luutru/             # SQLite, DAO và kho điểm cao
│       └── mohinh/             # Người chơi, quái, đạn, vật phẩm, hiệu ứng
├── lib/                        # SQLite JDBC
├── DaiChienBienSau.mf         # Khai báo lớp khởi động KhoiDong
├── Bieu_tuong_game.ico        # Biểu tượng Windows
├── build-game.ps1             # Biên dịch source và tạo JAR
├── build-icon.ps1             # Tạo ICO nhiều kích thước từ PNG gốc
├── build-package.ps1          # Tạo app-image EXE kèm Java Runtime
└── README.md
```

## Biên dịch và chạy trên Windows

Cài JDK 21 trở lên và đặt `JAVA_HOME` trỏ đến JDK. Thêm `%JAVA_HOME%\bin` vào `PATH`. Thư viện SQLite JDBC 3.50.1.0 đã có trong thư mục lib. Mở PowerShell tại thư mục gốc của dự án và chạy hai lệnh sau.

```powershell
powershell -ExecutionPolicy Bypass -File .\build-game.ps1
java -jar .\DaiChienBienSau.jar
```

Script biên dịch toàn bộ tệp Java trong `src/`, sao chép tài nguyên và đóng gói SQLite JDBC vào JAR. Git bỏ qua thư mục bin, JAR được tạo, tệp điểm cao và cài đặt cá nhân. Chạy JAR từ cùng một thư mục để tiếp tục dùng dữ liệu cục bộ.

## Đóng gói trên Windows

Đặt JAVA_HOME trỏ đến JDK có jpackage. Chạy `powershell -ExecutionPolicy Bypass -File .\build-package.ps1` để tạo ứng dụng kèm Java Runtime trong `Releases\DaiChienBienSau`.

Nếu thư mục dự án có `diem_cao_tro_choi.db`, script sẽ đưa điểm cao hiện có vào bản EXE. Để phát hành với bảng điểm trống, hãy đóng gói từ bản clone mới trước khi chạy game.

Để tạo lại ICO nhiều kích thước từ `src/assets/Bieu_tuong_game.png`, chạy `powershell -ExecutionPolicy Bypass -File .\build-icon.ps1`. Kích thước ICO gồm 16, 24, 32, 48, 64, 128 và 256 px.

## Tài nguyên hình ảnh và âm thanh

Ảnh PNG được lưu trong `src/assets/` và nạp qua `TaiNguyenAnh` từ classpath `/assets/`. Menu dùng `Backgroud_Modau.png`; gameplay dùng nền cuộn `Backgroud_cuon.png`; biểu tượng gốc là `Bieu_tuong_game.png` và biểu tượng Windows được đóng gói thành `Bieu_tuong_game.ico`. Các nút menu dùng nền xanh biển sâu và viền cyan. Nút BẮT ĐẦU có độ sáng cao hơn các mục phụ. HUD dùng nền tối và hiển thị cảnh báo trước các đợt đạn dày của Boss. Các sprite nhân vật, quái, Boss, đạn, vật phẩm, kỹ năng và hiệu ứng cũng được tham chiếu từ thư mục này. Bộ âm thanh gồm 18 hiệu ứng và 3 nhạc nền trong `src/assets/DaiChienBienSau_Hybrid_Audio/`, được `QuanLyAmThanh` nạp từ classpath và đóng gói cùng JAR. Tiếng bắn, va chạm, hạ quái, một số đòn Boss và tiếng bấm đã được giảm mức đỉnh và làm mềm dải cao. Ba bản nhạc nền được cân lại mức âm. Bật/tắt âm thanh và âm lượng nhạc nền/hiệu ứng được lưu trong `audioEnabled`, `musicVolume` và `effectsVolume` tại `controls.properties`.

## Lưu ý phát triển

- Giữ nguyên tên asset và đường dẫn tương đối trong classpath khi thêm tài nguyên.
- Khi build, sao chép toàn bộ `src/assets/` vào `bin/assets/`.
- Dùng JDK tương thích (Java 21 trở lên) và giữ SQLite JDBC trong `lib/`.
- Bản source/JAR phát triển tiếp tục lưu database tương đối với thư mục làm việc; bản EXE lưu dữ liệu người dùng trong `%APPDATA%\DaiChienBienSau`.
- Xem [hướng dẫn chỉnh gameplay](docs/ChinhGameplay.md) để tìm đúng thông số di chuyển, bắn, hồi chiêu và vật phẩm.
- [Báo cáo Việt hóa](docs/VietHoa.md) liệt kê các tệp đã đổi và kết quả kiểm tra. [Bảng tra tên](docs/BangDoiTen.csv) giúp tìm lại định danh cũ.
