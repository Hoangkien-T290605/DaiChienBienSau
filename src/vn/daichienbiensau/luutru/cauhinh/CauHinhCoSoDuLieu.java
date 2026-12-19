// Xác định nơi lưu dữ liệu và các lệnh dùng cho bảng điểm.
package vn.daichienbiensau.luutru.cauhinh;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class CauHinhCoSoDuLieu {
    public static final String DIA_CHI_DU_LIEU = taoDiaChiDuLieu();

    private static String taoDiaChiDuLieu() {
        // Bản JAR dùng thư mục làm việc, bản cài đặt dùng thư mục dữ liệu cá nhân.
        if (!Boolean.getBoolean("dachienbienSau.packaged")) {
            return "jdbc:sqlite:diem_cao_tro_choi.db";
        }

        String duLieuUngDung = System.getenv("APPDATA");
        Path thuMucDuLieu =
                duLieuUngDung == null || duLieuUngDung.isBlank()
                        ? Path.of(System.getProperty("user.home"), ".dai-chien-bien-sau")
                        : Path.of(duLieuUngDung, "DaiChienBienSau");
        Path coSoDuLieu = thuMucDuLieu.resolve("diem_cao_tro_choi.db");
        try {
            Files.createDirectories(thuMucDuLieu);

            if (Files.notExists(coSoDuLieu)) {
                try (InputStream banGoc =
                        CauHinhCoSoDuLieu.class.getResourceAsStream("/diem_cao_tro_choi.db")) {
                    if (banGoc != null) {
                        Files.copy(banGoc, coSoDuLieu);
                    }
                }
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }

        return "jdbc:sqlite:" + coSoDuLieu.toAbsolutePath().toString().replace('\\', '/');
    }

    public static final String TEN_BANG = "high_scores";
    public static final int SO_DIEM_CAO_TOI_DA = 10;
    public static final String LENH_TAO_BANG =
            """
        CREATE TABLE IF NOT EXISTS high_scores (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            player_name TEXT NOT NULL,
            score INTEGER NOT NULL,
            level_reached INTEGER NOT NULL,
            date_achieved NGÀYTIME DEFAULT CURRENT_TIMESTAMP
        )
    """;
    public static final String LENH_THEM_DIEM =
            "INSERT INTO high_scores (player_name, score, level_reached) VALUES (?, ?, ?)";
    public static final String LENH_LAY_DIEM_CAO =
            "SELECT player_name, score, level_reached, date_achieved "
                    + "FROM high_scores ORDER BY score DESC LIMIT ?";
    public static final String LENH_DEM_DIEM = "SELECT COUNT(*) FROM high_scores";
    public static final String LENH_LAY_DIEM_THAP_NHAT =
            "SELECT MIN(score) FROM high_scores WHERE score IN "
                    + "(SELECT score FROM high_scores ORDER BY score DESC LIMIT ?)";
    public static final String LENH_XOA_DIEM_CU =
            "DELETE FROM high_scores WHERE id NOT IN "
                    + "(SELECT id FROM high_scores ORDER BY score DESC LIMIT ?)";
}
