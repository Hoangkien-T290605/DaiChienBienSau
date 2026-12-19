// Vẽ nền biển chuyển động, tia sáng và bong bóng.
package vn.daichienbiensau.giaodien;

import vn.daichienbiensau.dieukhien.CauHinhDieuKhien.ChatLuong;
import vn.daichienbiensau.dieukhien.CauHinhUngDung;
import vn.daichienbiensau.mohinh.TaiNguyenAnh;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

final class QuanLyNen {
    private static final int CHONG_MEP = 192;
    private static final long CHO_DOI_CO_NS = 150_000_000L;
    // Chia việc đổi kích thước nền qua nhiều khung hình để tránh giật.
    private static final int SO_DIEM_ANH_MOI_KHUNG = 220_000;
    private static final BufferedImage MANH_NEN =
            taoManhNen(TaiNguyenAnh.docAnhGoc("Backgroud_cuon.png"));
    private static final BufferedImage ANH_SANG = taoAnhSang();
    private static final Color BONG_BONG = new Color(178, 230, 244, 52);
    private static final Color PHU_DU = new Color(152, 215, 224, 36);
    private static final int RONG_TIA_SANG = 276;
    private static final int CAO_TIA_SANG = 128;
    private static final int LE_HAT = 16;

    private record Hat(double x, double y, double tocDo, double giaiDoan, int kichThuoc) {}

    private final int chieuRongKhung;
    private final int chieuCaoKhung;

    private final Hat[] bongBong = new Hat[16];

    private final Hat[] sinhVatPhuDu = new Hat[24];
    private double doLech;
    private double soGiayDaQua;
    private BufferedImage nenDaCoGian;
    private int soDongDaVe;
    private int rongDangCho;
    private long lucDoiCoNs;

    QuanLyNen(int chieuRongKhung, int chieuCaoKhung) {
        this.chieuRongKhung = chieuRongKhung;
        this.chieuCaoKhung = chieuCaoKhung;

        Random ngauNhien = new Random(136);
        for (int i = 0; i < bongBong.length; i++) {
            bongBong[i] =
                    taoHat(ngauNhien, -ngauNhien.nextDouble(12, 28), ngauNhien.nextInt(4, 12));
        }
        for (int i = 0; i < sinhVatPhuDu.length; i++) {
            sinhVatPhuDu[i] =
                    taoHat(ngauNhien, ngauNhien.nextDouble(4, 11), ngauNhien.nextInt(1, 3));
        }
    }

    private Hat taoHat(Random ngauNhien, double tocDo, int kichThuoc) {
        return new Hat(
                ngauNhien.nextDouble(24, chieuRongKhung - 24),
                ngauNhien.nextDouble(chieuCaoKhung),
                tocDo,
                ngauNhien.nextDouble(2 * Math.PI),
                kichThuoc);
    }

    void datLai() {
        doLech = 0;
        soGiayDaQua = 0;
    }

    void capNhat(double khoangGiay) {
        double tyLeAnhGoc = MANH_NEN.getWidth() / (double) chieuRongKhung;
        doLech =
                (doLech + khoangGiay * CauHinhUngDung.TOC_DO_TROI_NEN * tyLeAnhGoc)
                        % MANH_NEN.getHeight();
        soGiayDaQua += khoangGiay;
    }

    void veNen(Graphics2D g, int chieuRong, int chieuCao) {
        if (chieuRong <= 0 || chieuCao <= 0) return;
        BufferedImage manhNen = nenTheoChieuRong(chieuRong);
        int chuKy = caoManhNen(chieuRong);

        int y = (int) Math.round(doLech * chuKy / MANH_NEN.getHeight()) % chuKy;
        if (y > 0) y -= chuKy;

        if (manhNen.getWidth() == chieuRong) {
            for (; y < chieuCao; y += chuKy) {
                g.drawImage(manhNen, 0, y, null);
            }
        } else {
            Graphics2D daDoiCo = (Graphics2D) g.create();
            daDoiCo.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (; y < chieuCao; y += chuKy) {
                daDoiCo.drawImage(manhNen, 0, y, chieuRong, chuKy, null);
            }
            daDoiCo.dispose();
        }
    }

    private static int caoManhNen(int chieuRong) {
        return Math.max(
                1,
                (int)
                        Math.round(
                                chieuRong * (MANH_NEN.getHeight() / (double) MANH_NEN.getWidth())));
    }

    private BufferedImage nenTheoChieuRong(int chieuRong) {
        if (chieuRong == MANH_NEN.getWidth()) return MANH_NEN;
        boolean cungChieuRong = nenDaCoGian != null && nenDaCoGian.getWidth() == chieuRong;
        if (cungChieuRong && soDongDaVe == nenDaCoGian.getHeight()) return nenDaCoGian;
        long hienTai = System.nanoTime();

        if (rongDangCho != chieuRong) {
            rongDangCho = chieuRong;
            lucDoiCoNs = hienTai;
        }
        if (hienTai - lucDoiCoNs < CHO_DOI_CO_NS) return MANH_NEN;

        int chieuCao = caoManhNen(chieuRong);

        if (!cungChieuRong) {
            nenDaCoGian = new BufferedImage(chieuRong, chieuCao, BufferedImage.TYPE_INT_RGB);
            soDongDaVe = 0;
        }

        int cacHang =
                Math.min(chieuCao - soDongDaVe, Math.max(1, SO_DIEM_ANH_MOI_KHUNG / chieuRong));
        Graphics2D g = nenDaCoGian.createGraphics();
        g.clipRect(0, soDongDaVe, chieuRong, cacHang);
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(MANH_NEN, 0, 0, chieuRong, chieuCao, null);
        g.dispose();
        soDongDaVe += cacHang;

        return soDongDaVe == chieuCao ? nenDaCoGian : MANH_NEN;
    }

    private static BufferedImage taoManhNen(BufferedImage nguon) {
        int chieuRong = nguon.getWidth();
        int chuKy = nguon.getHeight() - CHONG_MEP;
        BufferedImage manhNen = new BufferedImage(chieuRong, chuKy, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = manhNen.createGraphics();
        g.drawImage(nguon, 0, 0, null);
        g.dispose();

        int[] dinh = new int[chieuRong];
        int[] day = new int[chieuRong];
        for (int y = 0; y < CHONG_MEP; y++) {
            nguon.getRGB(0, y, chieuRong, 1, dinh, 0, chieuRong);
            nguon.getRGB(0, chuKy + y, chieuRong, 1, day, 0, chieuRong);

            double t = y / (double) (CHONG_MEP - 1);
            double doTrong = t * t * (3 - 2 * t);
            for (int x = 0; x < chieuRong; x++) {
                dinh[x] = tron(day[x], dinh[x], doTrong);
            }
            manhNen.setRGB(0, y, chieuRong, 1, dinh, 0, chieuRong);
        }
        return manhNen;
    }

    private static int tron(int day, int dinh, double doTrong) {
        int maMau = 0;

        for (int doDich = 0; doDich <= 16; doDich += 8) {
            int batDau = (day >> doDich) & 255;
            int cuoi = (dinh >> doDich) & 255;
            maMau |= ((int) Math.round(batDau + (cuoi - batDau) * doTrong)) << doDich;
        }
        return maMau;
    }

    private static BufferedImage taoAnhSang() {
        int kichThuoc = CAO_TIA_SANG;
        BufferedImage tiaSang =
                new BufferedImage(RONG_TIA_SANG, CAO_TIA_SANG, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = tiaSang.createGraphics();

        g.scale(RONG_TIA_SANG / (double) kichThuoc, 1);
        g.setPaint(
                new RadialGradientPaint(
                        kichThuoc / 2f,
                        kichThuoc / 2f,
                        kichThuoc / 2f,
                        new float[] {0f, .45f, 1f},
                        new Color[] {
                            new Color(132, 234, 249, 19),
                            new Color(96, 210, 240, 9),
                            new Color(96, 210, 240, 0)
                        }));
        g.fillRect(0, 0, kichThuoc, kichThuoc);
        g.dispose();
        return tiaSang;
    }

    void veNuoc(Graphics2D g, ChatLuong chatLuongAnh) {
        for (int i = 0; i < chatLuongAnh.tiaSang; i++) {
            double giaiDoan = soGiayDaQua * (.14 + i * .035) + i * 2.3;
            int x = (int) (chieuRongKhung * (.18 + i * .27) + 72 * Math.sin(giaiDoan));
            int y = (int) (chieuCaoKhung * (.2 + i * .24) + 55 * Math.cos(giaiDoan));
            g.drawImage(ANH_SANG, x - RONG_TIA_SANG / 2, y - CAO_TIA_SANG / 2, null);
        }
        g.setColor(PHU_DU);
        veCacHat(g, sinhVatPhuDu, chatLuongAnh.sinhVatPhuDu, false);
        g.setColor(BONG_BONG);
        veCacHat(g, bongBong, chatLuongAnh.bongBong, true);
    }

    private void veCacHat(Graphics2D g, Hat[] cacHat, int soLuong, boolean dangNoi) {
        int quangDuong = chieuCaoKhung + 2 * LE_HAT;
        for (int i = 0; i < soLuong; i++) {
            Hat p = cacHat[i];

            double doTroi = Math.sin(soGiayDaQua * (dangNoi ? 1.1 : .45) + p.giaiDoan());
            int x = (int) Math.round(p.x() + doTroi * (dangNoi ? 9 : 18));
            double viTri = p.y() + soGiayDaQua * p.tocDo() + LE_HAT;

            int y = (int) Math.floor(viTri - quangDuong * Math.floor(viTri / quangDuong)) - LE_HAT;
            if (dangNoi) g.drawOval(x, y, p.kichThuoc(), p.kichThuoc());
            else g.fillOval(x, y, p.kichThuoc(), p.kichThuoc());
        }
    }
}
