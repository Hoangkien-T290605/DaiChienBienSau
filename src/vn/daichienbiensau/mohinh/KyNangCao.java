// Điều khiển xoáy nước do kỹ năng Cào tạo ra.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.*;

import java.awt.*;
import java.awt.geom.AffineTransform;

public class KyNangCao {
    private double x, y;
    private int tuoiHieuUng;
    // Xoáy tồn tại 100 bước, rộng 72 px, gây 400 sát thương.
    public static final int TUOI_TOI_DA = 100, KICH_THUOC = 72, SAT_THUONG = 400;
    public static final String ANH = "vortex.png";
    private double gocBan;
    private final Rectangle vungVaCham = new Rectangle();

    public KyNangCao(int x, int y, int lanKhongDung, NguoiChoi nguoiChoi) {
        this.x = x;
        this.y = y;
        nhamVao(nguoiChoi);
    }

    public void diChuyen(NguoiChoi nguoiChoi) {
        y -= TOC_DO_CAO * THOI_GIAN_MOI_BUOC_GIAY;
        tuoiHieuUng++;
        nhamVao(nguoiChoi);
    }

    private void nhamVao(NguoiChoi nguoiChoi) {
        double tamX = x + KICH_THUOC / 2.0, tamY = y + KICH_THUOC / 2.0;
        double xNguoiChoi = nguoiChoi.layX() + 39, yNguoiChoi = nguoiChoi.layY() + 30;
        gocBan = Math.atan2(yNguoiChoi - tamY, xNguoiChoi - tamX);
    }

    public boolean daXong() {
        return tuoiHieuUng >= TUOI_TOI_DA || y < -KICH_THUOC;
    }

    public int layX() {
        return (int) x;
    }

    public int layY() {
        return (int) y;
    }

    public Rectangle layVungVaCham() {
        vungVaCham.setBounds((int) x, (int) y, KICH_THUOC, KICH_THUOC);
        return vungVaCham;
    }

    public int laySatThuong() {
        return SAT_THUONG;
    }

    public void ve(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        Composite cachTronCu = g2.getComposite();
        AffineTransform phepBienDoiCu = g2.getTransform();
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        float doTrong = Math.min(1f, Math.min(tuoiHieuUng / 5f, (TUOI_TOI_DA - tuoiHieuUng) / 10f));
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, doTrong)));
        g2.setColor(new Color(35, 205, 255, 75));
        g2.fillOval((int) x - 8, (int) y - 5, KICH_THUOC + 16, KICH_THUOC + 16);

        g2.rotate(gocBan, x + KICH_THUOC / 2.0, y + KICH_THUOC / 2.0);
        TaiNguyenAnh.ve(g2, ANH, (int) x, (int) y, KICH_THUOC, KICH_THUOC);
        g2.setComposite(cachTronCu);
        g2.setTransform(phepBienDoiCu);
    }
}
