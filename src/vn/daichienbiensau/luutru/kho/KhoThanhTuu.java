// Lưu kết quả mỗi ván và đọc tiến độ thành tựu.
package vn.daichienbiensau.luutru.kho;

import vn.daichienbiensau.luutru.cauhinh.CauHinhCoSoDuLieu;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class KhoThanhTuu {
    public record TienTrinh(
            long quai, long vatPham, long thang, long capSach, boolean motMang, int kyLuc) {}

    private static final String LENH_TAO =
            """
        CREATE TABLE IF NOT EXISTS achievement_progress (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            kills INTEGER NOT NULL, items INTEGER NOT NULL, wins INTEGER NOT NULL,
            clean_levels INTEGER NOT NULL, one_life_win INTEGER NOT NULL, best_score INTEGER NOT NULL
        )
        """;
    private static final String LENH_LUU =
            """
        INSERT INTO achievement_progress VALUES (1,?,?,?,?,?,?)
        ON CONFLICT(id) DO UPDATE SET
            kills=kills+excluded.kills, items=items+excluded.items, wins=wins+excluded.wins,
            clean_levels=clean_levels+excluded.clean_levels,
            one_life_win=max(one_life_win,excluded.one_life_win),
            best_score=max(best_score,excluded.best_score)
        RETURNING best_score
        """;

    private KhoThanhTuu() {}

    // Cộng thành tích của ván vừa chơi và giữ điểm cao nhất.
    public static int ghiVan(
            int soQuaiDaHa,
            int cacVatPham,
            boolean thang,
            int soCapKhongTrungDon,
            boolean conMotMang,
            int diem)
            throws SQLException {
        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU);
                Statement lenhTao = ketNoi.createStatement()) {
            lenhTao.executeUpdate(LENH_TAO);
            try (var luu = ketNoi.prepareStatement(LENH_LUU)) {
                luu.setInt(1, soQuaiDaHa);
                luu.setInt(2, cacVatPham);
                luu.setBoolean(3, thang);
                luu.setInt(4, soCapKhongTrungDon);

                luu.setBoolean(5, conMotMang);
                luu.setInt(6, diem);
                try (ResultSet cacHang = luu.executeQuery()) {
                    if (cacHang.next()) return cacHang.getInt(1);
                    throw new SQLException("Thiếu kết quả ghi thành tựu");
                }
            }
        }
    }

    public static TienTrinh doc() throws SQLException {
        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU);
                Statement truyVan = ketNoi.createStatement()) {
            truyVan.executeUpdate(LENH_TAO);

            try (ResultSet cacHang =
                    truyVan.executeQuery("SELECT * FROM achievement_progress WHERE id=1")) {
                if (cacHang.next())
                    return new TienTrinh(
                            cacHang.getLong("kills"),
                            cacHang.getLong("items"),
                            cacHang.getLong("wins"),
                            cacHang.getLong("clean_levels"),
                            cacHang.getBoolean("one_life_win"),
                            cacHang.getInt("best_score"));

                return new TienTrinh(0, 0, 0, 0, false, 0);
            }
        }
    }
}
