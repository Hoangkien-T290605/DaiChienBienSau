// Di chuyển và vẽ đạn thường, đạn vàng của chiến cơ.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.*;

import java.awt.*;

public class DanNguoiChoi {
    private int x;
    private double y;
    private int satThuong;
    private boolean danVang;
    private final Rectangle vungVaCham = new Rectangle();
    // Vùng trúng đạn 12×30 px. Tăng chiều rộng lên 14 để dễ trúng hơn.
    private static final int CHIEU_RONG = 12, CHIEU_CAO = 30;

    public DanNguoiChoi(int x, int y) {
        this(x, y, SAT_THUONG_DAN_THUONG, false);
    }

    public static String anhHienThi(boolean danVang) {
        return danVang ? "claw_gold.png" : "claw.png";
    }

    public DanNguoiChoi(int x, int y, int satThuong, boolean danVang) {
        this.x = x;
        this.y = y;
        this.satThuong = satThuong;
        this.danVang = danVang;
        capNhatVungVaCham();
    }

    public DanNguoiChoi datLai(int x, int y, int satThuong, boolean danVang) {
        this.x = x;
        this.y = y;
        this.satThuong = satThuong;
        this.danVang = danVang;
        capNhatVungVaCham();
        return this;
    }

    public void diChuyen() {
        y -= TOC_DO_DAN_NGUOI_CHOI * THOI_GIAN_MOI_BUOC_GIAY;
        capNhatVungVaCham();
    }

    public int laySatThuong() {
        return satThuong;
    }

    public void ve(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;

        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        TaiNguyenAnh.ve(g2, anhHienThi(danVang), x - 14, layY() - 4, 36, 38);
    }

    private void capNhatVungVaCham() {
        vungVaCham.setBounds(x - 5, layY(), CHIEU_RONG, CHIEU_CAO);
    }

    public Rectangle layVungVaCham() {
        return vungVaCham;
    }

    public int layY() {
        return (int) Math.floor(y);
    }
}
