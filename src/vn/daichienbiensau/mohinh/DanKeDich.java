// Tính đường bay, tốc độ và vùng va chạm của đạn địch.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.THOI_GIAN_MOI_BUOC_GIAY;

import java.awt.*;

public class DanKeDich {
    // Đạn xoay một vòng trong 1,5 giây. Giảm còn 1.0 để xoay nhanh hơn.
    private static final double CHU_KY_XOAY_GIAY = 1.5;

    public enum LoaiDan {
        // Số đầu là tốc độ tối đa tính bằng px/s.
        GIOT(235, "Dan_ca_thuong.png", 24, 24, 10, false),
        // Giới hạn 265 px/s. Giảm còn 255 để hạ tốc độ tối đa.
        CUA(265, "Dan_ca_nhanh.png", 30, 32, 10, false),
        // Giới hạn 260 px/s.
        NUOC(260, "Dan_CaPhunNuoc.png", 42, 28, 22, true),
        // Giới hạn 225 px/s.
        DIEN(225, "Dan_sua_dien.png", 28, 28, 10, false),
        // Giới hạn 245 px/s.
        TOA_TRON(245, "Dan_ca_boc_giap.png", 28, 28, 10, false),
        // Giới hạn 260 px/s.
        VUA_BAN_THANG(260, TaiNguyenAnh.DAN_TRON_VUA, 24, 24, 22, false),
        // Giới hạn 245 px/s.
        VUA_BAN_TOA(245, TaiNguyenAnh.DAN_TRON_VUA, 16, 16, 10, false),
        // Giới hạn 146 px/s.
        BAO_DAN_XOAN_OC(146, "Dan_VuaCaBienSau_Chiêu_2.png", 30, 30, 10, false),
        // Giới hạn 210 px/s.
        MUA_DAN(210, "Dan_VuaCaBienSau_Chiêu_3.png", 46, 24, 10, false),
        // Lưới đạn rơi 114 px/s.
        LUOI_DAN(114, TaiNguyenAnh.XOAY_VUA, 38, 22, 10, false);
        private final double tocDoToiDa;
        private final String anhHienThi;

        private final int chieuRong, chieuCao, rongVaCham;
        private final boolean coXoay;

        LoaiDan(
                double tocDoToiDa,
                String anhHienThi,
                int chieuRong,
                int chieuCao,
                int rongVaCham,
                boolean coXoay) {
            this.tocDoToiDa = tocDoToiDa;
            this.anhHienThi = anhHienThi;
            this.chieuRong = chieuRong;
            this.chieuCao = chieuCao;
            this.rongVaCham = rongVaCham;
            this.coXoay = coXoay;
        }

        public String anhHienThi() {
            return anhHienThi;
        }

        public double tocDoToiDa() {
            return tocDoToiDa;
        }
    }

    private double x, y, dx, dy;
    private LoaiDan kieu;
    private int tuoi = 0;
    private final Rectangle vungVaCham = new Rectangle();

    public DanKeDich(int x, int y) {
        this(x, y, 0, 192, LoaiDan.GIOT);
    }

    public DanKeDich(int x, int y, double dx, double dy) {
        this(x, y, dx, dy, LoaiDan.GIOT);
    }

    public DanKeDich(int x, int y, double dx, double dy, LoaiDan kieu) {
        datLai(x, y, dx, dy, kieu);
    }

    public DanKeDich datLai(int x, int y, double dx, double dy, LoaiDan kieu) {
        this.x = x;
        this.y = y;
        this.dx = dx;
        this.dy = dy;
        this.kieu = kieu;
        gioiHanTocDo();
        tuoi = 0;
        capNhatVungVaCham();
        return this;
    }

    public void diChuyen() {
        x += dx * THOI_GIAN_MOI_BUOC_GIAY;
        y += dy * THOI_GIAN_MOI_BUOC_GIAY;
        tuoi++;

        if (kieu == LoaiDan.DIEN) {
            // Lắc ngang với mức 0.9 mỗi bước.
            dx += Math.sin(tuoi * .18) * 0.9;
            gioiHanTocDo();
        }
        capNhatVungVaCham();
    }

    // Giảm đều tốc độ ngang và dọc nếu đạn bay quá nhanh để giữ đúng hướng.
    private void gioiHanTocDo() {
        double doLon = Math.hypot(dx, dy);
        if (doLon > kieu.tocDoToiDa) {
            double tyLe = kieu.tocDoToiDa / doLon;
            dx *= tyLe;
            dy *= tyLe;
        }
    }

    public void ve(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (kieu == LoaiDan.VUA_BAN_THANG || kieu == LoaiDan.VUA_BAN_TOA) {
            TaiNguyenAnh.veDanTronVua(
                    g2,
                    (int) vungVaCham.getCenterX(),
                    (int) vungVaCham.getCenterY(),
                    kieu.chieuRong);
        } else if (kieu == LoaiDan.LUOI_DAN) {
            double soVong = tuoi * THOI_GIAN_MOI_BUOC_GIAY / CHU_KY_XOAY_GIAY;
            TaiNguyenAnh.veXoayVua(
                    g2, vungVaCham.getCenterX(), vungVaCham.getCenterY(), soVong * 2 * Math.PI);
        } else if (kieu.coXoay) {
            java.awt.geom.AffineTransform cu = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(Math.atan2(dy, dx));
            TaiNguyenAnh.ve(
                    g2,
                    kieu.anhHienThi,
                    -kieu.chieuRong / 2,
                    -kieu.chieuCao / 2,
                    kieu.chieuRong,
                    kieu.chieuCao);
            g2.setTransform(cu);
        } else {
            TaiNguyenAnh.ve(
                    g2,
                    kieu.anhHienThi,
                    (int) x - kieu.chieuRong / 2,
                    (int) y - kieu.chieuCao / 2,
                    kieu.chieuRong,
                    kieu.chieuCao);
        }
    }

    public Rectangle layVungVaCham() {
        return vungVaCham;
    }

    private void capNhatVungVaCham() {
        int s = kieu.rongVaCham;
        vungVaCham.setBounds((int) x - s / 2, (int) y - s / 2, s, s + 8);
    }

    public int layY() {
        return (int) y;
    }

    public int layX() {
        return (int) x;
    }
}
