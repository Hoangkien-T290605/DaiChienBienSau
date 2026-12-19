// Điều khiển vật phẩm rơi, bị hút về chiến cơ và biến mất.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.*;

import java.awt.*;

public class VatPham {
    public enum Loai {
        NANG_CAP("powerup_claw.png"),
        KHIEN("powerup_shield.png"),
        TANG_TOC("powerup_speed.png"),
        CAO("powerup_claw.png"),
        THEM_MANG("powerup_heart.png"),
        NGOI_SAO("star.png"),
        NAM_CHAM("magnet.png");
        private final String anhHienThi;

        Loai(String anhHienThi) {
            this.anhHienThi = anhHienThi;
        }

        public String anhHienThi() {
            return anhHienThi;
        }
    }

    public static final HieuUng.Loai HIEU_UNG_NHAT = HieuUng.Loai.LOANG_NUOC;

    // Chỉ tính thời gian chờ nhặt từ lần đầu chạm đáy.
    private double x, y;
    private long lucChamDayMs = -1;
    private Loai loai;
    // Vật phẩm rộng 46 px.
    private static final int KICH_THUOC = 46;
    private static final int Y_DAY = CHIEU_CAO_SAN - KICH_THUOC;
    private final Rectangle vungVaCham = new Rectangle();

    public VatPham(int x, int y, Loai loai) {
        this.x = x;
        this.y = y;
        this.loai = loai;
        capNhatVungVaCham();
    }

    public VatPham datLai(int x, int y, Loai loai) {
        this.x = x;
        this.y = y;
        this.loai = loai;
        lucChamDayMs = -1;
        capNhatVungVaCham();
        return this;
    }

    private void capNhatVungVaCham() {
        vungVaCham.setBounds((int) x - 2, (int) y - 2, KICH_THUOC + 4, KICH_THUOC + 4);
    }

    public void diChuyen(long hienTai) {
        if (lucChamDayMs >= 0) return;
        y = Math.min(Y_DAY, y + TOC_DO_ROI_VAT_PHAM * THOI_GIAN_MOI_BUOC_GIAY);
        if (y >= Y_DAY) lucChamDayMs = hienTai;
    }

    public void hutVe(NguoiChoi nguoiChoi, double banKinh) {
        double cx = x + KICH_THUOC / 2.0,
                cy = y + KICH_THUOC / 2.0,
                px = nguoiChoi.layX() + 39,
                py = nguoiChoi.layY() + 30,
                dx = px - cx,
                dy = py - cy,
                d = Math.hypot(dx, dy);

        if (d < banKinh && d > 4) {
            double buoc = TOC_DO_HUT * THOI_GIAN_MOI_BUOC_GIAY;
            x += dx / d * Math.min(buoc, d);
            y += dy / d * Math.min(buoc, d);
            if (y >= Y_DAY) y = Y_DAY;
        }
    }

    public boolean hetManHinh(long hienTai) {
        return lucChamDayMs >= 0 && hienTai - lucChamDayMs >= THOI_GIAN_CHO_NHAT_MS;
    }

    public Rectangle layVungVaCham() {
        capNhatVungVaCham();
        return vungVaCham;
    }

    public Loai layLoai() {
        return loai;
    }

    public void ve(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        Stroke netCu = g2.getStroke();
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int nhipSang = 2, cx = (int) x + KICH_THUOC / 2, cy = (int) y + KICH_THUOC / 2;
        Color c = mauSang();

        for (int r = 34 + nhipSang; r >= 20; r -= 7) {
            int doTrong = Math.max(8, Math.min(48, 8 + (34 - r) * 2));
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), doTrong));
            g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        }
        g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 95));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawOval(cx - 27 - nhipSang, cy - 27 - nhipSang, 54 + nhipSang * 2, 54 + nhipSang * 2);
        TaiNguyenAnh.ve(
                g2,
                loai.anhHienThi(),
                (int) x - 8 - nhipSang / 2,
                (int) y - 8 - nhipSang / 2,
                KICH_THUOC + 16 + nhipSang,
                KICH_THUOC + 16 + nhipSang);
        g2.setStroke(netCu);
    }

    private Color mauSang() {
        switch (loai) {
            case KHIEN:
                return new Color(70, 205, 255);
            case THEM_MANG:
                return new Color(255, 70, 170);
            case TANG_TOC:
                return new Color(60, 235, 255);
            case NGOI_SAO:
                return new Color(255, 205, 35);
            case NAM_CHAM:
                return new Color(255, 80, 150);
            default:
                return new Color(90, 210, 255);
        }
    }
}
