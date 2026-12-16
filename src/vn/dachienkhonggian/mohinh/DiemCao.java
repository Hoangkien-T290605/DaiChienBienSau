package vn.dachienkhonggian.mohinh;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Mô hình một kết quả chơi, gồm tên, điểm, cấp đạt được và thời gian. */
public class DiemCao {
    // Dữ liệu bất biến của một bản ghi bảng xếp hạng.
    // Mỗi kết quả giữ tên, điểm, cấp đạt được và thời điểm ghi nhận, cố định sau khi tạo.
    private final String playerName;
    private final int score;
    private final int levelReached;
    private final LocalDateTime dateAchieved;
    
    /** Khôi phục tên playerName, điểm score, cấp levelReached và chuỗi ngày giờ dateAchieved từ SQLite. */
    public DiemCao(String playerName, int score, int levelReached, String dateAchieved) {
        this.playerName = playerName;
        this.score = score;
        this.levelReached = levelReached;
        // Chuyển chuỗi thời gian trong cơ sở dữ liệu thành LocalDateTime.
        // Thay khoảng trắng giữa ngày và giờ bằng T để LocalDateTime đọc được chuỗi SQLite.
        this.dateAchieved = LocalDateTime.parse(dateAchieved.replace(" ", "T"));
    }
    
    // Hàm dựng dùng khi tạo kết quả mới trong ván hiện tại.
    /** Ghi tên playerName, điểm score và cấp levelReached cùng thời điểm hiện tại của máy. */
    public DiemCao(String playerName, int score, int levelReached) {
        this.playerName = playerName;
        this.score = score;
        this.levelReached = levelReached;
        // Kết quả mới dùng giờ máy hiện tại khi chưa có thời điểm từ cơ sở dữ liệu.
        this.dateAchieved = LocalDateTime.now();
    }
    
    // Các phương thức truy xuất dữ liệu của kết quả.
    /** Trả về tên người chơi gắn với kết quả. */
    public String getPlayerName() { return playerName; }
    /** Trả về số điểm dùng để xếp hạng. */
    public int getScore() { return score; }
    /** Trả về cấp đã đạt khi ghi điểm. */
    public int getLevelReached() { return levelReached; }
    /** Trả về ngày giờ gốc để xử lý trước khi định dạng. */
    public LocalDateTime getDateAchieved() { return dateAchieved; }
    
    /** Định dạng thời điểm để trình bày trên bảng xếp hạng. */
    public String getFormattedDate() {
        // Dùng thứ tự ngày, tháng, năm và giờ 24 giờ đến phút.
        return dateAchieved.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
    
    /** Tạo chuỗi tóm tắt dùng khi ghi log hoặc gỡ lỗi. */
    @Override
    public String toString() {
        // Ghép các thuộc tính thành một dòng có điểm, cấp và ngày đã định dạng.
        return String.format("%s - %d pts (Level %d) - %s", 
                           playerName, score, levelReached, getFormattedDate());
    }
}
