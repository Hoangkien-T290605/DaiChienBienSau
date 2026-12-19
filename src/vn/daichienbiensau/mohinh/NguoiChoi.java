// Điều khiển chiến cơ, giới hạn di chuyển và xử lý hồi sinh.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.TOC_DO_NGUOI_CHOI;

import java.awt.*;

public class NguoiChoi {
    private int x, y, khung = 0;
    private double tocDo = TOC_DO_NGUOI_CHOI, xChinhXac, yChinhXac;
    // Chiến cơ 78×60 px. Đổi thành 84×64 để tăng kích thước.
    private static final int CHIEU_RONG = 78, CHIEU_CAO = 60;
    private final Rectangle vungVaCham = new Rectangle();
    private boolean khien = false, chopNhay = false, vetCaoVang = false;

    public NguoiChoi(int x, int y) {
        this.x = x;
        this.y = y;
        dongBoToaDoThuc();
        capNhatVungVaCham();
    }

    public void diChuyenTheoHuong(
            int dx, int dy, int chieuRongSan, int chieuCaoSan, double soGiayDaQua) {
        if (dx == 0 && dy == 0) return;
        if (!Double.isFinite(soGiayDaQua) || soGiayDaQua <= 0) return;

        // Giúp đi chéo không nhanh hơn đi thẳng.
        double doDai = Math.hypot(dx, dy);
        double khoangCach = tocDo * soGiayDaQua;

        xChinhXac = gioiHanX(xChinhXac + dx / doDai * khoangCach, chieuRongSan);
        yChinhXac = gioiHanY(yChinhXac + dy / doDai * khoangCach, chieuCaoSan);

        dongBoToaDo();
        capNhatVungVaCham();
    }

    public void ve(Graphics g, boolean diChuyenBangChuot) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(xChinhXac - x, yChinhXac - y);
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int doNhapNho = diChuyenBangChuot ? 0 : (int) (2 * Math.sin(khung * .18));
        int lua = 18 + (int) (5 * Math.sin(khung * .45));
        g2.setColor(new Color(40, 220, 255, 70));
        g2.fillOval(x + 22, y + 48, 34, lua);
        g2.setColor(new Color(120, 250, 255, 210));
        g2.fillOval(x + 27, y + 51, 23, lua - 3);
        String anhChienCo = anhHienThi(khien);

        if (!chopNhay || (khung / 12) % 2 == 0)
            TaiNguyenAnh.ve(
                    g2, anhChienCo, x - 8, y - 10 + doNhapNho, CHIEU_RONG + 16, CHIEU_CAO + 20);
        if (vetCaoVang) {
            g2.setColor(new Color(255, 210, 35, 230));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(
                    new int[] {x + 62, x + 69, x + 75}, new int[] {y + 10, y + 16, y + 13}, 3);
            g2.drawPolyline(
                    new int[] {x + 66, x + 72, x + 78}, new int[] {y + 20, y + 25, y + 21}, 3);
        }
        g2.dispose();
    }

    // Chừa 8 px hai bên. Giảm cả hai số 8 còn 4 để sát mép hơn.
    private double gioiHanX(double giaTri, int chieuRongSan) {
        return Math.max(8, Math.min(chieuRongSan - CHIEU_RONG - 8, giaTri));
    }

    public static String anhHienThi(boolean khien) {
        return khien ? "player_khien.png" : "player.png";
    }

    // Chừa 11 px trên và dưới. Giảm còn 6 để đi xa hơn.
    private double gioiHanY(double giaTri, int chieuCaoSan) {
        return Math.max(11, Math.min(chieuCaoSan - CHIEU_CAO - 11, giaTri));
    }

    private void dongBoToaDoThuc() {
        xChinhXac = x;
        yChinhXac = y;
    }

    private void dongBoToaDo() {
        x = (int) Math.round(xChinhXac);
        y = (int) Math.round(yChinhXac);
    }

    // Vùng trúng đạn 58×44 px.
    private void capNhatVungVaCham() {
        vungVaCham.setBounds(x + 10, y + 9, CHIEU_RONG - 20, CHIEU_CAO - 16);
    }

    public Rectangle layVungVaCham() {
        return vungVaCham;
    }

    public void datTocDo(double tocDo) {
        this.tocDo = tocDo;
    }

    public void datKhien(boolean bat) {
        khien = bat;
    }

    public void datChopNhay(boolean bat) {
        chopNhay = bat;
    }

    public void datCaoVang(boolean dangBat) {
        vetCaoVang = dangBat;
    }

    public int layX() {
        return x;
    }

    public int layY() {
        return y;
    }

    public void capNhatAnh() {
        khung++;
    }

    public void datTam(double tamX, double tamY, int chieuRongSan, int chieuCaoSan) {
        xChinhXac = gioiHanX(tamX - CHIEU_RONG / 2.0, chieuRongSan);
        yChinhXac = gioiHanY(tamY - CHIEU_CAO / 2.0, chieuCaoSan);
        dongBoToaDo();
        capNhatVungVaCham();
    }

    // Hồi sinh giữa sân, cách đáy 92 px tính từ đầu chiến cơ.
    public void hoiSinh(int chieuRongSan, int chieuCaoSan) {
        x = chieuRongSan / 2 - CHIEU_RONG / 2;
        y = chieuCaoSan - 92;
        dongBoToaDoThuc();
        capNhatVungVaCham();
    }
}
