// Điều khiển quái vào sân, bơi, nhận sát thương và chờ lượt bắn.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.SAT_THUONG_DAN_THUONG;
import static vn.daichienbiensau.dieukhien.CauHinhUngDung.SO_BUOC_MOI_GIAY;
import static vn.daichienbiensau.dieukhien.CauHinhUngDung.THOI_GIAN_MOI_BUOC_GIAY;

import java.awt.*;

public class KeDich {
    // Cá thường hạ 10 px khi đổi hướng.
    private static final int QUANG_HA_CA_THUONG = 10;
    // Cá thường hạ 60 px/s.
    private static final int TOC_DO_HA = 60;
    // Trừ Cá nhanh, quái cách đáy ít nhất 170 px theo tọa độ y.
    private static final int CACH_DAY = 170;
    // Cá nhanh xét lao xuống mỗi 3 giây.
    private static final int CHU_KY_LAO_GIAY = 3;
    // Khi lao, tốc độ ngang nhân 1.55.
    private static final double HE_SO_LAO = 1.55;
    // Cá nhanh lao xuống 69 px/s.
    private static final int TOC_DO_LAO_DOC = 69;
    // Cá quay lên gần 64% chiều cao sân.
    private static final double NGUONG_LAO = 0.64;
    // Bơi lên gần mốc 23% chiều cao sân.
    private static final double NGUONG_BOI_LEN = 0.23;
    // Cá phun nước bù 1,2% khoảng cách ngang mỗi bước trước khi giới hạn tốc độ.
    private static final double HE_SO_BAM = 0.012;
    // Sứa lượn quanh mục tiêu với bán kính cơ sở 55 px.
    private static final int BAN_KINH_SUA = 55;
    // Tăng tốc dần trong 12 bước sau khi vào sân.
    private static final int SO_BUOC_CHUYEN_TIEP = 12;

    private enum CachBoiCaNhanh {
        TUAN_TRA,
        LAO_XUONG,
        BOI_LEN
    }

    private double x, y;
    private double tocDoChienDau;
    private int huongDiChuyen = 1;
    private final LoaiKeDich kieu;
    private int khungHinh = 0;
    private int khungBoi;
    private int soBuocConLaiKhiVao;
    private double doLechNhip;
    private int mau;
    private long lanTanCongCuoi = -1;
    private CachBoiCaNhanh cachBoi = CachBoiCaNhanh.TUAN_TRA;
    private double yBatDauBoiLen;
    private double thoiGianBoiLen;
    private boolean quaySangPhai = false;
    private final Rectangle vungVaCham = new Rectangle();
    private boolean dangVaoSan;

    private double xVao, yVao;
    private long lucVao;
    private double quangHaConLai;
    private static final Color NEN_MAU = new Color(5, 12, 35, 190);
    private static final Color MAU_THUONG = new Color(80, 220, 255);
    private static final Color MAU_GIAP = new Color(185, 125, 255);
    private static final Color MAU_SUA = new Color(90, 245, 255);

    public KeDich(int x, int y, LoaiKeDich kieu) {
        this.x = x;
        this.y = y;
        this.kieu = kieu;
        this.tocDoChienDau = kieu.layTocDoChienDau();

        this.doLechNhip = (x * 0.071) + (y * 0.033);
        this.mau = mauToiDaTheoLoai(kieu);
        capNhatVungVaCham();
    }

    private int mauToiDaTheoLoai(LoaiKeDich t) {
        return t.layGioiHanMau();
    }

    public void apDungTocDoTheoCap(double heSo) {
        tocDoChienDau = kieu.layTocDoChienDau() * heSo;
    }

    public boolean coTheTanCong(long hienTai, long thoiGianHoi) {
        return !dangVaoSan && (lanTanCongCuoi < 0 || hienTai - lanTanCongCuoi >= thoiGianHoi);
    }

    public void ghiNhanBan(long hienTai) {
        lanTanCongCuoi = hienTai;
    }

    public void batDauVaoSan(int tuX, int tuY, long lucBatDau) {
        xVao = x;
        yVao = y;
        x = tuX;
        y = tuY;
        lucVao = lucBatDau;
        dangVaoSan = true;
        quaySangPhai = x < xVao;
        capNhatVungVaCham();
    }

    public void diChuyen(NguoiChoi nguoiChoi, int chieuRongSan, int chieuCaoSan, long hienTai) {
        if (dangVaoSan) {
            if (hienTai < lucVao) return;
            khungBoi++;
            double dx = xVao - x, dy = yVao - y;
            double khoangCach = Math.hypot(dx, dy);
            // Trong 64 px cuối, quái chậm dần đến 65% tốc độ vào sân.
            double buoc =
                    kieu.layTocDoVaoSan()
                            * THOI_GIAN_MOI_BUOC_GIAY
                            * (0.65 + 0.35 * Math.min(1, khoangCach / 64));

            if (khoangCach <= buoc) {
                x = xVao;
                y = yVao;

                khungHinh = 0;
                soBuocConLaiKhiVao = SO_BUOC_CHUYEN_TIEP;
                dangVaoSan = false;
            } else {
                x += buoc * dx / khoangCach;
                y += buoc * dy / khoangCach;
            }
            capNhatVungVaCham();
            return;
        }
        khungHinh++;
        khungBoi++;

        double xCu = x;

        double nhip = 1.0 - 0.65 * soBuocConLaiKhiVao / SO_BUOC_CHUYEN_TIEP;
        if (soBuocConLaiKhiVao > 0) soBuocConLaiKhiVao--;
        double buoc = tocDoChienDau * THOI_GIAN_MOI_BUOC_GIAY * nhip;
        switch (kieu) {
            // Cá bơi ngang, đổi hướng tại x = 12 hoặc cách mép phải 66 px.
            case CA_THUONG:
                x += buoc * huongDiChuyen;
                if (x <= 12 || x >= chieuRongSan - 66) {
                    huongDiChuyen *= -1;

                    quangHaConLai = QUANG_HA_CA_THUONG;
                }

                double quangHa = Math.min(quangHaConLai, TOC_DO_HA * THOI_GIAN_MOI_BUOC_GIAY);
                y += quangHa;
                quangHaConLai -= quangHa;
                y += Math.sin(khungHinh * 0.10 + doLechNhip) * 0.18;
                break;

            case CA_NHANH:
                diChuyenCaNhanh(nguoiChoi, chieuRongSan, chieuCaoSan, buoc);
                break;

            // Cá bọc giáp quay đầu ở lề 18 và 88 px.
            case CA_BOC_GIAP:
                x += buoc * huongDiChuyen;
                y += Math.sin(khungHinh * 0.055 + doLechNhip) * 0.32;
                if (x <= 18 || x >= chieuRongSan - 88) huongDiChuyen *= -1;
                break;

            // Bám theo chiến cơ trong hai lề 30 và 90 px.
            case CA_PHUN_NUOC:
                double xMongMuon = nguoiChoi.layX() + 20;

                double gioiHanBuoc = kieu.layTocDoChienDau() * THOI_GIAN_MOI_BUOC_GIAY;

                x += Math.clamp((xMongMuon - x) * HE_SO_BAM, -gioiHanBuoc, gioiHanBuoc) * nhip;
                y += Math.sin(khungHinh * 0.08 + doLechNhip) * 0.45;
                if (x < 30) x = 30;
                if (x > chieuRongSan - 90) x = chieuRongSan - 90;
                break;

            // Sứa đuổi theo chiến cơ và lượn ngang.
            case SUA_DIEN:
                double banKinh = BAN_KINH_SUA + 8 * Math.sin(khungHinh * 0.025 + doLechNhip);
                double xMucTieu =
                        nguoiChoi.layX() + 25 + Math.cos(khungHinh * 0.035 + doLechNhip) * banKinh;

                double gioiHanSua = kieu.layTocDoChienDau() * THOI_GIAN_MOI_BUOC_GIAY;
                x += Math.clamp((xMucTieu - x) * 0.018, -gioiHanSua, gioiHanSua) * nhip;
                y += Math.sin(khungHinh * 0.075 + doLechNhip) * 1.0;
                break;

            default:
                break;
        }

        if (Math.abs(x - xCu) > 0.05) quaySangPhai = x > xCu;
        if (kieu != LoaiKeDich.CA_NHANH && y > chieuCaoSan - CACH_DAY) y = chieuCaoSan - CACH_DAY;
        capNhatVungVaCham();
    }

    private void diChuyenCaNhanh(
            NguoiChoi nguoiChoi, int chieuRongSan, int chieuCaoSan, double buoc) {
        double doLechPha = 0.02 * Math.sin(doLechNhip);

        double yDuoi = chieuCaoSan * (NGUONG_LAO + doLechPha);
        double yTren = chieuCaoSan * (NGUONG_BOI_LEN - doLechPha);
        int chuKyLao = CHU_KY_LAO_GIAY * SO_BUOC_MOI_GIAY;

        if (cachBoi == CachBoiCaNhanh.BOI_LEN) {
            thoiGianBoiLen += THOI_GIAN_MOI_BUOC_GIAY;

            // Cá bơi lên trong 2,4 đến 3,3 giây.
            double thoiLuong = Math.clamp(3.3 * kieu.layTocDoChienDau() / tocDoChienDau, 2.4, 3.3);
            double tienDo = Math.min(1, thoiGianBoiLen / thoiLuong);

            double tienDoBoi = tienDo * tienDo * (3 - 2 * tienDo);
            double dot =
                    0.018
                            * Math.sin(6 * Math.PI * tienDoBoi + doLechNhip)
                            * Math.sin(Math.PI * tienDoBoi);
            y = yBatDauBoiLen + (yTren - yBatDauBoiLen) * (tienDoBoi + dot);
            x += buoc * huongDiChuyen;
            if (tienDo == 1) cachBoi = CachBoiCaNhanh.TUAN_TRA;
        } else {
            if (cachBoi == CachBoiCaNhanh.TUAN_TRA
                    && y < yDuoi
                    && khungHinh % chuKyLao
                            == Math.floorMod((int) (doLechNhip * SO_BUOC_MOI_GIAY / 6), chuKyLao)) {
                cachBoi = CachBoiCaNhanh.LAO_XUONG;
            }
            double tocDoSong =
                    54 * Math.sin(khungHinh * THOI_GIAN_MOI_BUOC_GIAY * 9.6 + doLechNhip);
            y += tocDoSong * THOI_GIAN_MOI_BUOC_GIAY;
            double huongLao = 0;
            if (cachBoi == CachBoiCaNhanh.LAO_XUONG) {
                huongLao = Math.signum(nguoiChoi.layX() - x);

                x += huongLao * buoc * HE_SO_LAO;
                y += TOC_DO_LAO_DOC * THOI_GIAN_MOI_BUOC_GIAY;
                // Cách mục tiêu dưới 45 px theo chiều ngang thì ngừng lao.
                if (Math.abs(nguoiChoi.layX() - x) < 45) {
                    cachBoi = CachBoiCaNhanh.TUAN_TRA;
                }
            } else {
                x += buoc * huongDiChuyen;
            }

            if (y >= yDuoi) {
                if (huongLao != 0) huongDiChuyen = (int) huongLao;
                cachBoi = CachBoiCaNhanh.BOI_LEN;
                yBatDauBoiLen = y;
                thoiGianBoiLen = 0;
            }
        }

        if (x <= 12 || x >= chieuRongSan - 66) {
            x = Math.clamp(x, 12, chieuRongSan - 66);
            huongDiChuyen = x <= 12 ? 1 : -1;
            if (cachBoi == CachBoiCaNhanh.LAO_XUONG) cachBoi = CachBoiCaNhanh.TUAN_TRA;
        }
        // Giữ Cá nhanh dưới mép trên 17 px. Tăng lên 25 để bơi thấp hơn.
        y = Math.max(17, y);
    }

    private void capNhatVungVaCham() {
        // Khung gốc của cá giáp 62×50, sứa 50×58, cá khác 56×42.
        int w = kieu == LoaiKeDich.CA_BOC_GIAP ? 62 : (kieu == LoaiKeDich.SUA_DIEN ? 50 : 56);
        int h = kieu == LoaiKeDich.CA_BOC_GIAP ? 50 : (kieu == LoaiKeDich.SUA_DIEN ? 58 : 42);
        // Bỏ 5 px mỗi bên khi xét trúng đạn.
        vungVaCham.setBounds((int) x + 5, (int) y + 5, w - 10, h - 10);
    }

    public static long thoiGianHoiDon(LoaiKeDich kieu, int capDo) {
        long coBan;

        switch (kieu) {
            // Chờ 3600 ms ở cấp 1. Giảm xuống 3400 để bắn sớm hơn.
            case CA_NHANH:
                coBan = 3600L;
                break;
            // Chờ 2100 ms ở cấp 1.
            case CA_BOC_GIAP:
                coBan = 2100L;
                break;
            // Chờ 1750 ms ở cấp 1.
            case CA_PHUN_NUOC:
                coBan = 1750L;
                break;
            // Chờ 2400 ms ở cấp 1.
            case SUA_DIEN:
                coBan = 2400L;
                break;
            // Chờ 2500 ms ở cấp 1.
            default:
                coBan = 2500L;
        }

        // Mỗi cấp giảm 4,5% thời gian chờ, còn ít nhất 58% và 1250 ms.
        return Math.max(1250L, (long) (coBan * Math.max(0.58, 1.0 - (capDo - 1) * 0.045)));
    }

    public boolean nhanSatThuong() {
        return nhanSatThuong(SAT_THUONG_DAN_THUONG);
    }

    public boolean nhanSatThuong(int satThuong) {
        mau = Math.max(0, mau - satThuong);
        return mau <= 0;
    }

    public int layMau() {
        return mau;
    }

    public int layMauToiDa() {
        return kieu.layGioiHanMau();
    }

    public Rectangle layVungVaCham() {
        return vungVaCham;
    }

    public int layX() {
        return (int) x;
    }

    public int layY() {
        return (int) y;
    }

    public LoaiKeDich layLoai() {
        return kieu;
    }

    public void ve(Graphics g) {
        if (!g.hitClip((int) x - 10, (int) y - 17, 92, 78)) return;
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int doNhapNho = (int) (3 * Math.sin(khungBoi * 0.12 + doLechNhip));
        int w, h;
        switch (kieu) {
            // Ảnh 72×60 px. Tăng chiều rộng lên 76 để vẽ rộng hơn.
            case CA_BOC_GIAP:
                w = 72;
                h = 60;
                break;
            // Ảnh 68×62 px.
            case CA_NHANH:
                w = 68;
                h = 62;
                break;
            // Ảnh 82×66 px.
            case CA_PHUN_NUOC:
                w = 82;
                h = 66;
                break;
            // Ảnh 72×72 px.
            case SUA_DIEN:
                w = 72;
                h = 72;
                break;
            // Ảnh 66×60 px.
            default:
                w = 66;
                h = 60;
        }

        int xVe = (int) x - 10, yVe = (int) y - 14 + doNhapNho;
        TaiNguyenAnh.ve(g2, kieu.anhHienThi(quaySangPhai), xVe, yVe, w, h);

        int rongThanh = Math.min(66, w - 4),
                xThanh = (int) x + (w - rongThanh) / 2,
                yThanh = (int) y - 17;
        g2.setColor(NEN_MAU);
        g2.fillRoundRect(xThanh, yThanh, rongThanh, 5, 5, 5);
        g2.setColor(
                kieu == LoaiKeDich.CA_BOC_GIAP
                        ? MAU_GIAP
                        : kieu == LoaiKeDich.SUA_DIEN ? MAU_SUA : MAU_THUONG);
        g2.fillRoundRect(
                xThanh,
                yThanh,
                (int) (rongThanh * Math.max(0, mau / (double) layMauToiDa())),
                5,
                5,
                5);
    }
}
