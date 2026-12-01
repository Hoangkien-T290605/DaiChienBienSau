package vn.dachienkhonggian.giaodien;

/**
 * Hợp đồng chuyển qua lại giữa menu và gameplay; bộ điều khiển cửa sổ hiện
 * thực hóa các yêu cầu này để màn hình không tự quản lý JFrame.
 */
public interface QuanLyManHinh {
    /** Yêu cầu hiển thị màn hình tiêu đề. */
    void switchToTitleScreen();
    /** Yêu cầu hiển thị màn hình gameplay. */
    void switchToGameScreen();
}
