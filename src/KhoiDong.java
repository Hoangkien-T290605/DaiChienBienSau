import vn.dachienkhonggian.dieukhien.DieuKhienUngDung;
import javax.swing.SwingUtilities;

/** Điểm vào ứng dụng; khởi tạo bộ điều khiển cửa sổ và màn hình game. */
public class KhoiDong {
    /**
     * Điểm vào JVM. Bộ điều khiển tự tạo cửa sổ Swing trong constructor; gọi
     * start() để giữ giao diện khởi chạy thống nhất với launcher.
     */
    public static void main(String[] args) {
        // Đưa việc tạo cửa sổ vào hàng đợi sự kiện Swing. Chương trình không dùng các đối số args.
        SwingUtilities.invokeLater(() -> {
            // Bộ điều khiển tạo và hiển thị cửa sổ ngay trong hàm khởi tạo. Hàm start hiện có thân rỗng.
            DieuKhienUngDung app = new DieuKhienUngDung();
            app.start();
        });
    }
}
