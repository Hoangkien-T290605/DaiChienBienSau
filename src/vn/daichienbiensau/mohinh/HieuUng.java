// Vẽ hiệu ứng nổ, loang nước và thu hút vật phẩm.
package vn.daichienbiensau.mohinh;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

public class HieuUng {
    public enum Loai {
        NO,
        LOANG_NUOC,
        DIEN,
        THU_HUT
    }

    private double x, y;
    private Loai loai;
    private int tuoiHieuUng = 0, tuoiToiDa;
    private double[] dx, dy;

    private int[] kichThuoc;

    public HieuUng(double x, double y, Loai loai) {
        this.x = x;
        this.y = y;
        this.loai = loai;
        tuoiToiDa = loai == Loai.NO ? 22 : 30;
        int n = loai == Loai.NO ? 14 : 8;
        dx = new double[n];
        dy = new double[n];
        kichThuoc = new int[n];
        taoCacHat(n);
    }

    public HieuUng datLai(double x, double y, Loai loai) {
        this.x = x;
        this.y = y;
        this.loai = loai;
        tuoiHieuUng = 0;
        tuoiToiDa = loai == Loai.NO ? 22 : 30;
        int n = loai == Loai.NO ? 14 : 8;

        if (dx.length != n) {
            dx = new double[n];
            dy = new double[n];
            kichThuoc = new int[n];
        }
        taoCacHat(n);
        return this;
    }

    private void taoCacHat(int n) {
        for (int i = 0; i < n; i++) {
            double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            double s = ThreadLocalRandom.current().nextDouble(.5, 2.8);
            dx[i] = Math.cos(a) * s;
            dy[i] = Math.sin(a) * s;
            kichThuoc[i] = 2 + ThreadLocalRandom.current().nextInt(5);
        }
    }

    public boolean daXong() {
        return tuoiHieuUng >= tuoiToiDa;
    }

    public void capNhat() {
        x += Math.sin(tuoiHieuUng * .12) * .3;
        y += loai == Loai.NO ? 0 : -.15;
        tuoiHieuUng++;
    }

    public void ve(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        Composite cachTronCu = g2.getComposite();
        Stroke netCu = g2.getStroke();

        float a = 1f - tuoiHieuUng / (float) tuoiToiDa;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
        Color c =
                loai == Loai.NO
                        ? new Color(255, 210, 80)
                        : loai == Loai.DIEN ? new Color(100, 240, 255) : new Color(70, 210, 255);

        if (loai == Loai.NO) {
            int coHienTai = 42 + tuoiHieuUng * 3;
            TaiNguyenAnh.ve(
                    g2,
                    "hieu_ung_ket_lieu.png",
                    (int) x - coHienTai / 2,
                    (int) y - coHienTai / 2,
                    coHienTai,
                    coHienTai);
        }

        for (int i = 0; i < dx.length; i++) {
            double xx = x + dx[i] * tuoiHieuUng, yy = y + dy[i] * tuoiHieuUng;
            g2.setColor(c);
            g2.fillOval(
                    (int) xx - kichThuoc[i] / 2,
                    (int) yy - kichThuoc[i] / 2,
                    kichThuoc[i],
                    kichThuoc[i]);
        }

        if (loai == Loai.LOANG_NUOC || loai == Loai.THU_HUT) {
            int r = 4 + tuoiHieuUng * 2;
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 100));
            g2.setStroke(new BasicStroke(2));
            g2.drawOval((int) x - r, (int) y - r, r * 2, r * 2);
        }

        g2.setComposite(cachTronCu);
        g2.setStroke(netCu);
    }
}
