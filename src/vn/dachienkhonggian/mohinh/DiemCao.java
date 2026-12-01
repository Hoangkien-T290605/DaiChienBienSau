package vn.dachienkhonggian.mohinh;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Mô hình một kết quả chơi, gồm tên, điểm, cấp đạt được và thời gian. */
public class DiemCao {
    // Dữ liệu bất biến của một bản ghi bảng xếp hạng.
    private final String playerName;
    private final int score;
    private final int levelReached;
    private final LocalDateTime dateAchieved;
    
    /** Tạo bản ghi từ dữ liệu đọc trong SQLite. */
    public DiemCao(String playerName, int score, int levelReached, String dateAchieved) {
        this.playerName = playerName;
        this.score = score;
        this.levelReached = levelReached;
        // Chuyển chuỗi thời gian trong cơ sở dữ liệu thành LocalDateTime.
        this.dateAchieved = LocalDateTime.parse(dateAchieved.replace(" ", "T"));
    }
    
    // Hàm dựng dùng khi tạo kết quả mới trong ván hiện tại.
    /** Tạo kết quả mới với thời điểm hiện tại. */
    public DiemCao(String playerName, int score, int levelReached) {
        this.playerName = playerName;
        this.score = score;
        this.levelReached = levelReached;
        this.dateAchieved = LocalDateTime.now();
    }
    
    // Các phương thức truy xuất dữ liệu của kết quả.
    public String getPlayerName() { return playerName; }
    public int getScore() { return score; }
    public int getLevelReached() { return levelReached; }
    public LocalDateTime getDateAchieved() { return dateAchieved; }
    
    /** Định dạng thời điểm để trình bày trên bảng xếp hạng. */
    public String getFormattedDate() {
        return dateAchieved.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }
    
    /** Tạo chuỗi tóm tắt dùng khi ghi log hoặc gỡ lỗi. */
    @Override
    public String toString() {
        return String.format("%s - %d pts (Level %d) - %s", 
                           playerName, score, levelReached, getFormattedDate());
    }
}
