package vn.dachienkhonggian.luutru.kho;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import vn.dachienkhonggian.luutru.cauhinh.CauHinhCoSoDuLieu;

/** Tiến trình chung của máy trong bảng SQLite riêng. */
public final class KhoThanhTuu {
    public record TienTrinh(long quai, long vatPham, long thang, long capSach, boolean motMang, int kyLuc) {}
    private static final String TABLE = """
        CREATE TABLE IF NOT EXISTS achievement_progress (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            kills INTEGER NOT NULL, items INTEGER NOT NULL, wins INTEGER NOT NULL,
            clean_levels INTEGER NOT NULL, one_life_win INTEGER NOT NULL, best_score INTEGER NOT NULL
        )
        """;
    private static final String SAVE = """
        INSERT INTO achievement_progress VALUES (1,?,?,?,?,?,?)
        ON CONFLICT(id) DO UPDATE SET
            kills=kills+excluded.kills, items=items+excluded.items, wins=wins+excluded.wins,
            clean_levels=clean_levels+excluded.clean_levels,
            one_life_win=max(one_life_win,excluded.one_life_win),
            best_score=max(best_score,excluded.best_score)
        RETURNING best_score
        """;

    private KhoThanhTuu() {}

    public static int ghiVan(int kills,int items,boolean win,int cleanLevels,boolean oneLife,int score) throws SQLException {
        try (Connection db=DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             Statement ddl=db.createStatement()){
            ddl.executeUpdate(TABLE);
            try(var save=db.prepareStatement(SAVE)){
                save.setInt(1,kills);
                save.setInt(2,items);
                save.setBoolean(3,win);
                save.setInt(4,cleanLevels);
                save.setBoolean(5,oneLife);
                save.setInt(6,score);
                try(ResultSet rows=save.executeQuery()){
                    if(rows.next())return rows.getInt(1);
                    throw new SQLException("Thiếu kết quả ghi thành tựu");
                }
            }
        }
    }

    public static TienTrinh doc() throws SQLException {
        try (Connection db=DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             Statement query=db.createStatement()){
            query.executeUpdate(TABLE);
            try(ResultSet rows=query.executeQuery("SELECT * FROM achievement_progress WHERE id=1")){
                if(rows.next())return new TienTrinh(rows.getLong("kills"),rows.getLong("items"),rows.getLong("wins"),
                        rows.getLong("clean_levels"),rows.getBoolean("one_life_win"),rows.getInt("best_score"));
                return new TienTrinh(0,0,0,0,false,0);
            }
        }
    }
}
