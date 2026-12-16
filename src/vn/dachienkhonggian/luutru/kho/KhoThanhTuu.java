package vn.dachienkhonggian.luutru.kho;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import vn.dachienkhonggian.luutru.cauhinh.CauHinhCoSoDuLieu;

/** Tiến trình chung của máy trong bảng SQLite riêng. */
public final class KhoThanhTuu {
    /** Ảnh chụp tiến trình gồm số quái, đồ đã nhặt, ván thắng, cấp sạch, cờ thắng còn một mạng và điểm tốt nhất. */
    public record TienTrinh(long quai, long vatPham, long thang, long capSach, boolean motMang, int kyLuc) {}
    // Ràng buộc khóa chính chỉ cho phép id = 1 nên mọi ván cùng cập nhật một dòng.
    private static final String TABLE = """
        CREATE TABLE IF NOT EXISTS achievement_progress (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            kills INTEGER NOT NULL, items INTEGER NOT NULL, wins INTEGER NOT NULL,
            clean_levels INTEGER NOT NULL, one_life_win INTEGER NOT NULL, best_score INTEGER NOT NULL
        )
        """;
    // Lần đầu chèn mới. Khi trùng id, excluded chứa dữ liệu ván vừa chơi để cộng dồn các bộ đếm.
    private static final String SAVE = """
        INSERT INTO achievement_progress VALUES (1,?,?,?,?,?,?)
        ON CONFLICT(id) DO UPDATE SET
            kills=kills+excluded.kills, items=items+excluded.items, wins=wins+excluded.wins,
            clean_levels=clean_levels+excluded.clean_levels,
            one_life_win=max(one_life_win,excluded.one_life_win),
            best_score=max(best_score,excluded.best_score)
        RETURNING best_score
        """;

    /** Chỉ cung cấp thao tác tĩnh nên không cần tạo đối tượng kho. */
    private KhoThanhTuu() {}

    /** Ghi số quái kills, số đồ items, cờ thắng win, số cấp sạch cleanLevels, cờ thắng một mạng oneLife và điểm score. Trả kỷ lục sau khi ghi. */
    public static int ghiVan(int kills,int items,boolean win,int cleanLevels,boolean oneLife,int score) throws SQLException {
        // Các khối try tự đóng kết nối, câu lệnh và kết quả kể cả khi phát sinh SQLException.
        try (Connection db=DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             Statement ddl=db.createStatement()){
            ddl.executeUpdate(TABLE);
            try(var save=db.prepareStatement(SAVE)){
                // Gán sáu giá trị theo vị trí dấu hỏi, bắt đầu từ 1. Hai cờ được truyền dưới dạng boolean.
                save.setInt(1,kills);
                save.setInt(2,items);
                save.setBoolean(3,win);
                save.setInt(4,cleanLevels);
                save.setBoolean(5,oneLife);
                save.setInt(6,score);
                try(ResultSet rows=save.executeQuery()){
                    // Đọc cột đầu của RETURNING. Thiếu dòng kết quả thì báo lỗi cho nơi gọi.
                    if(rows.next())return rows.getInt(1);
                    throw new SQLException("Thiếu kết quả ghi thành tựu");
                }
            }
        }
    }

    /** Đọc tiến trình tích lũy, trả bộ giá trị ban đầu nếu chưa có ván nào và chuyển lỗi SQL cho nơi gọi. */
    public static TienTrinh doc() throws SQLException {
        try (Connection db=DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             Statement query=db.createStatement()){
            query.executeUpdate(TABLE);
            // Chỉ đọc dòng duy nhất có id = 1, ánh xạ từng tên cột sang trường tương ứng của TienTrinh.
            try(ResultSet rows=query.executeQuery("SELECT * FROM achievement_progress WHERE id=1")){
                if(rows.next())return new TienTrinh(rows.getLong("kills"),rows.getLong("items"),rows.getLong("wins"),
                        rows.getLong("clean_levels"),rows.getBoolean("one_life_win"),rows.getInt("best_score"));
                return new TienTrinh(0,0,0,0,false,0);
            }
        }
    }
}
