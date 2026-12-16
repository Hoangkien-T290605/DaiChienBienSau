package vn.dachienkhonggian.luutru.cauhinh;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Khai báo vị trí lưu SQLite, giới hạn bảng điểm và câu lệnh SQL dùng chung. */
public class CauHinhCoSoDuLieu {
    // Bản app-image lưu dữ liệu ngoài thư mục cài đặt; chạy từ source dùng DB tương đối.
    public static final String DB_URL = createDatabaseUrl();

    /** Chọn vị trí DB theo chế độ chạy và khởi tạo thư mục dữ liệu của app-image. */
    private static String createDatabaseUrl() {
        // Khi chạy JAR thông thường, SQLite tìm tệp tương đối trong thư mục làm việc của shortcut.
        if (!Boolean.getBoolean("dachienbienSau.packaged")) {
            return "jdbc:sqlite:diem_cao_tro_choi.db";
        }

        // Bản đóng gói ưu tiên APPDATA, nếu thiếu thì dùng thư mục cá nhân của người dùng.
        String appData = System.getenv("APPDATA");
        Path dataDirectory = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".dai-chien-bien-sau")
                : Path.of(appData, "DaiChienBienSau");
        Path database = dataDirectory.resolve("diem_cao_tro_choi.db");
        try {
            Files.createDirectories(dataDirectory);
            // Chỉ chép cơ sở dữ liệu mẫu khi chưa có tệp đích và tìm thấy tài nguyên trong gói.
            if (Files.notExists(database)) {
                try (InputStream seed = CauHinhCoSoDuLieu.class.getResourceAsStream("/diem_cao_tro_choi.db")) {
                    if (seed != null) {
                        Files.copy(seed, database);
                    }
                }
            }
        } catch (IOException e) {
            // Chuyển lỗi tạo thư mục hoặc sao chép thành lỗi khởi tạo để tránh dùng đường dẫn chưa sẵn sàng.
            throw new ExceptionInInitializerError(e);
        }
        // Chuẩn hóa dấu phân cách của đường dẫn tuyệt đối trước khi ghép tiền tố JDBC.
        return "jdbc:sqlite:" + database.toAbsolutePath().toString().replace('\\', '/');
    }
    
    // Tên bảng và giới hạn số kết quả được giữ trong bảng xếp hạng.
    public static final String TABLE_NAME = "high_scores";
    public static final int MAX_HIGH_ĐIỂMS = 10;
    
    /** Tạo bảng kết quả nếu chưa tồn tại. */
    // Nếu bảng chưa có, tạo khóa tự tăng và yêu cầu tên, điểm, cấp. Cột ngày có giá trị mặc định từ SQLite.
    public static final String CREATE_TABLE_SQL = """
        CREATE TABLE IF NOT EXISTS high_scores (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            player_name TEXT NOT NULL,
            score INTEGER NOT NULL,
            level_reached INTEGER NOT NULL,
            date_achieved NGÀYTIME DEFAULT CURRENT_TIMESTAMP
        )
    """;
    
    // Các câu lệnh dùng tham số để tránh ghép dữ liệu người chơi trực tiếp vào SQL.
    /** Chèn kết quả mới bằng tham số PreparedStatement. */
    // Ba dấu hỏi nhận tên, điểm và cấp theo thứ tự. SQLite tự điền mã và thời điểm.
    public static final String INSERT_ĐIỂM_SQL = 
        "INSERT INTO high_scores (player_name, score, level_reached) VALUES (?, ?, ?)";
    
    /** Truy vấn các kết quả đứng đầu theo điểm. */
    // Sắp điểm giảm dần trước khi lấy số dòng do LIMIT quy định.
    public static final String SELECT_TOP_ĐIỂMS_SQL = 
        "SELECT player_name, score, level_reached, date_achieved " +
        "FROM high_scores ORDER BY score DESC LIMIT ?";
    
    // Đếm tất cả bản ghi để biết bảng còn chỗ hay phải so điểm.
    public static final String COUNT_ĐIỂMS_SQL = 
        "SELECT COUNT(*) FROM high_scores";
    
    // Truy vấn con lấy nhóm điểm cao nhất. MIN tìm ngưỡng thấp nhất trong nhóm đó.
    public static final String MIN_TOP_ĐIỂM_SQL = 
        "SELECT MIN(score) FROM high_scores WHERE score IN " +
        "(SELECT score FROM high_scores ORDER BY score DESC LIMIT ?)";
    
    // Giữ mã của các dòng đứng đầu rồi xóa các dòng ngoài nhóm. Không quy định thứ tự phụ khi bằng điểm.
    public static final String CLEANUP_OLD_ĐIỂMS_SQL = 
        "DELETE FROM high_scores WHERE id NOT IN " +
        "(SELECT id FROM high_scores ORDER BY score DESC LIMIT ?)";
}
