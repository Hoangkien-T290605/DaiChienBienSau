package vn.dachienkhonggian.giaodien;

/** Giao diện Java khai báo hai yêu cầu chuyển màn hình. Bộ điều khiển hiện tự chuyển trang và không khai báo implements giao diện này. */
public interface QuanLyManHinh {
    /** Yêu cầu hiển thị màn hình tiêu đề. */
    void switchToTitleScreen();
    /** Yêu cầu hiển thị màn hình gameplay. */
    void switchToGameScreen();
}
