package vn.dachienkhonggian.luutru.truyxuat;

import vn.dachienkhonggian.mohinh.DiemCao;
import vn.dachienkhonggian.luutru.cauhinh.CauHinhCoSoDuLieu;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Truy cập trực tiếp bảng high_scores bằng SQLite JDBC; mỗi thao tác tự quản lý kết nối. */
public class DiemCaoDAO {
    
    /** Khởi tạo cơ sở dữ liệu khi DAO được tạo. */
    public DiemCaoDAO() {
        initializeDatabase();
    }
    
    /** Mở kết nối ngắn hạn và tạo bảng nếu cần. */
    private void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL)) {
            if (conn != null) {
                System.out.println("✅ Base de datos SQLite conectada exitosamente");
                createTable(conn);
            }
        } catch (SQLException e) {
            System.err.println("❌ Lỗi al conectar con la base de datos: " + e.getMessage());
        }
    }
    
    /** Thực thi lệnh tạo bảng trên kết nối đang mở nếu bảng chưa tồn tại. */
    private void createTable(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(CauHinhCoSoDuLieu.CREATE_TABLE_SQL);
            System.out.println("✅ Tabla 'high_scores' verificada/creada exitosamente");
        }
    }
    
    /** Chèn bản ghi mới; mọi tài nguyên JDBC được đóng tự động. */
    public boolean insert(DiemCao highScore) {
        try (Connection conn = DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(CauHinhCoSoDuLieu.INSERT_ĐIỂM_SQL)) {
            
            // Truyền tham số bằng PreparedStatement thay vì ghép chuỗi SQL.
            pstmt.setString(1, highScore.getPlayerName());
            pstmt.setInt(2, highScore.getScore());
            pstmt.setInt(3, highScore.getLevelReached());
            
            int rowsAffected = pstmt.executeUpdate();
            
            if (rowsAffected > 0) {
                System.out.println("✅ High score guardado: " + highScore.getPlayerName() + " - " + highScore.getScore());
                return true;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Lỗi al insertar high score: " + e.getMessage());
        }
        
        return false;
    }
    
    /** Đọc danh sách điểm cao theo thứ tự giảm dần. */
    public List<DiemCao> getTopScores(int limit) {
        List<DiemCao> topScores = new ArrayList<>();
        
        try (Connection conn = DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(CauHinhCoSoDuLieu.SELECT_TOP_ĐIỂMS_SQL)) {
            
            pstmt.setInt(1, limit);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    DiemCao highScore = new DiemCao(
                        rs.getString("player_name"),
                        rs.getInt("score"),
                        rs.getInt("level_reached"),
                        rs.getString("date_achieved")
                    );
                    topScores.add(highScore);
                }
            }
            
            System.out.println("✅ Obtenidos " + topScores.size() + " high scores");
            
        } catch (SQLException e) {
            System.err.println("❌ Lỗi al obtener high scores: " + e.getMessage());
        }
        
        return topScores;
    }
    
    /** So sánh điểm mới với số lượng bản ghi và ngưỡng điểm thấp nhất của top 10. */
    public boolean isHighScore(int score) {
        try (Connection conn = DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL)) {
            try (Statement stmt = conn.createStatement();
                 ResultSet countRs = stmt.executeQuery(CauHinhCoSoDuLieu.COUNT_ĐIỂMS_SQL)) {
                // Nếu chưa đủ 10 kết quả thì điểm mới luôn đủ điều kiện.
                if (countRs.next() && countRs.getInt(1) < CauHinhCoSoDuLieu.MAX_HIGH_ĐIỂMS) {
                    return true;
                }
            }

            try (PreparedStatement pstmt = conn.prepareStatement(CauHinhCoSoDuLieu.MIN_TOP_ĐIỂM_SQL)) {
                pstmt.setInt(1, CauHinhCoSoDuLieu.MAX_HIGH_ĐIỂMS);
                try (ResultSet minRs = pstmt.executeQuery()) {
                    // Chỉ nhận điểm cao hơn mốc thấp nhất, không nhận trường hợp bằng điểm.
                    return minRs.next() && score > minRs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Lỗi al verificar high score: " + e.getMessage());
        }
        
        return false;
    }
    
    /** Xóa bản ghi ngoài top 10 sau khi lưu điểm mới. */
    public void cleanupOldScores() {
        try (Connection conn = DriverManager.getConnection(CauHinhCoSoDuLieu.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(CauHinhCoSoDuLieu.CLEANUP_OLD_ĐIỂMS_SQL)) {
            
            pstmt.setInt(1, CauHinhCoSoDuLieu.MAX_HIGH_ĐIỂMS);
            int deletedRows = pstmt.executeUpdate();
            
            if (deletedRows > 0) {
                System.out.println("🧹 Eliminados " + deletedRows + " puntajes antiguos");
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Lỗi al limpiar puntajes antiguos: " + e.getMessage());
        }
    }
}
