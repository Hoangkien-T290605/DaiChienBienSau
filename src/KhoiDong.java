// Mở trò chơi và khởi tạo giao diện.
import vn.daichienbiensau.dieukhien.DieuKhienUngDung;

import javax.swing.SwingUtilities;

public class KhoiDong {
    public static void main(String[] thamSo) {
        SwingUtilities.invokeLater(
                () -> {
                    DieuKhienUngDung ungDung = new DieuKhienUngDung();

                    ungDung.batDau();
                });
    }
}
