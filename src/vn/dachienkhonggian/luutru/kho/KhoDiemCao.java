package vn.dachienkhonggian.luutru.kho;

import vn.dachienkhonggian.mohinh.DiemCao;
import vn.dachienkhonggian.luutru.truyxuat.DiemCaoDAO;
import java.util.List;

/** Lớp trung gian cung cấp các thao tác điểm cao cho phần điều phối. */
public class KhoDiemCao {
    // DAO phụ trách chi tiết kết nối và câu lệnh SQLite.
    // DAO thực hiện SQL, còn kho quyết định thời điểm lưu, dọn và kiểm tra thứ hạng.
    private final DiemCaoDAO highScoreDAO;
    
    /** Tạo DAO và đảm bảo bảng dữ liệu đã được khởi tạo. */
    public KhoDiemCao() {
        this.highScoreDAO = new DiemCaoDAO();
    }
    
    /** Lưu kết quả mới và dọn các bản ghi vượt quá giới hạn top 10. */
    public boolean saveHighScore(String playerName, int score, int levelReached) {
        // Gói tên playerName, điểm score và cấp levelReached thành một bản ghi để truyền cho DAO.
        DiemCao highScore = new DiemCao(playerName, score, levelReached);
        boolean success = highScoreDAO.insert(highScore);
        
        // Chỉ dọn bảng khi chèn thành công. Giá trị trả về phản ánh kết quả chèn.
        if (success) {
            // Dọn các kết quả thấp hơn để chỉ giữ top 10.
            highScoreDAO.cleanupOldScores();
        }
        
        return success;
    }
    
    /** Lấy danh sách tối đa mười điểm cao. */
    public List<DiemCao> getTopHighScores() {
        // Yêu cầu tối đa mười kết quả đã sắp theo điểm giảm dần.
        return highScoreDAO.getTopScores(10);
    }
    
    /** Kiểm tra điểm mới có đủ điều kiện vào bảng xếp hạng. */
    public boolean isQualifyingScore(int score) {
        // Chuyển điểm cần xét cho DAO để so với dữ liệu thực tế trong SQLite.
        return highScoreDAO.isHighScore(score);
    }
}
