// Điều khiển Cá Vua Biển Sâu và chọn chiêu theo lượng máu còn lại.
package vn.daichienbiensau.mohinh;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.*;

import java.awt.*;

public class CaVuaBienSau {
    // Giai đoạn một chờ 2200 ms.
    private static final long HOI_DOAN_MOT_MS = 2200L;
    // Giai đoạn hai chờ 1900 ms.
    private static final long HOI_DOAN_HAI_MS = 1900L;
    // Giai đoạn ba chờ 1700 ms.
    private static final long HOI_DOAN_BA_MS = 1700L;

    // Bơi quanh y = 55 px.
    private static final int Y_CHIEN_DAU = 55;
    private double x = 560, y = -152, tocDoNgang = TOC_DO_VUA_GIAI_DOAN_MOT;
    private boolean dangVaoSan = true;
    // Cá Vua có 50 000 máu.
    public static final int MAU_TOI_DA = 50_000;
    // Chuyển giai đoạn dưới 2/3 và 1/3 máu.
    public static final int MAU_TOI_THIEU_DOAN_HAI = Math.ceilDiv(MAU_TOI_DA, 3);
    public static final int MAU_TOI_THIEU_DOAN_MOT = Math.ceilDiv(2 * MAU_TOI_DA, 3);
    public static final String ANH_TRAI = "CaVuaBienSau_MatTrai.png";
    // Bắn thẳng 188 px/s, tỏa 180 px/s, mỗi nấc ngang 13,2 px/s.
    public static final double GIOI_HAN_NHAM_THANG = 114,
            TOC_DO_THANG = 188,
            TOC_DO_DOC_TOA = 180,
            TOC_DO_NGANG_TOA = 13.2;
    // Hai vòng bay 146 và 132 px/s.
    public static final double TOC_DO_XOAN_NGOAI = 146, TOC_DO_XOAN_TRONG = 132;
    // Mưa đạn giữa bay 178 px/s, hai bên 164 px/s.
    public static final double GIOI_HAN_NHAM_MUA = 94,
            TOC_DO_MUA = 178,
            TOC_DO_MUA_BEN = 164,
            HE_SO_MUA_BEN = .55;
    // Tỏa 2 viên mỗi bên, xoắn 8 viên mỗi vòng, mưa 2 đợt × 3 viên.
    public static final int SO_DAN_TOA_MOI_BEN = 2,
            SO_DAN_MOI_VONG = 8,
            SO_DOT_MUA = 2,
            SO_DAN_MOI_DOT = 3;

    public enum DonTanCong {
        THANG(DanKeDich.LoaiDan.VUA_BAN_THANG, 1),

        THANG_TOA(DanKeDich.LoaiDan.VUA_BAN_THANG, 2 * SO_DAN_TOA_MOI_BEN + 2),

        XOAN_OC(DanKeDich.LoaiDan.BAO_DAN_XOAN_OC, 2 * SO_DAN_MOI_VONG),

        MUA(DanKeDich.LoaiDan.MUA_DAN, SO_DOT_MUA * SO_DAN_MOI_DOT),

        LUOI(DanKeDich.LoaiDan.LUOI_DAN, 0);

        public final DanKeDich.LoaiDan kieuDan;
        public final int soVien;

        DonTanCong(DanKeDich.LoaiDan kieuDan, int soVien) {
            this.kieuDan = kieuDan;
            this.soVien = soVien;
        }
    }

    public static DonTanCong chonDon(int giaiDoan, int chiSo) {
        // Luân phiên hai chiêu theo lượt chẵn và lẻ ở từng giai đoạn.
        boolean chan = chiSo % 2 == 0;

        return switch (giaiDoan) {
            case 1 -> chan ? DonTanCong.THANG_TOA : DonTanCong.THANG;
            case 2 -> chan ? DonTanCong.XOAN_OC : DonTanCong.MUA;
            default -> chan ? DonTanCong.LUOI : DonTanCong.XOAN_OC;
        };
    }

    private int mau = MAU_TOI_DA;
    private int khung = 0;
    private long lanBanCuoi = -1;
    private int giaiDoan = 1;
    private final Rectangle vungVaCham = new Rectangle();

    public CaVuaBienSau() {
        capNhatVungVaCham();
    }

    public void diChuyen(int chieuRongSan) {
        if (dangVaoSan) {
            y = Math.min(Y_CHIEN_DAU, y + TOC_DO_VUA_VAO_SAN * THOI_GIAN_MOI_BUOC_GIAY);
            dangVaoSan = y < Y_CHIEN_DAU;
            capNhatVungVaCham();
            return;
        }
        khung++;
        giaiDoan = layGiaiDoan();
        double tocDoTheoGiaiDoan = tocDoTheoGiaiDoan(giaiDoan);

        tocDoNgang = Math.copySign(tocDoTheoGiaiDoan, tocDoNgang);
        x += tocDoNgang * THOI_GIAN_MOI_BUOC_GIAY;

        // Quay đầu tại x = 25 và cách mép phải 205 px.
        if (x <= 25 || x >= chieuRongSan - 205) {
            x = Math.clamp(x, 25, chieuRongSan - 205);
            tocDoNgang = x <= 25 ? tocDoTheoGiaiDoan : -tocDoTheoGiaiDoan;
        }

        // Nhấp nhô 12 px.
        y = Y_CHIEN_DAU + Math.sin(khung * .035) * 12;
        giaiDoan = layGiaiDoan();
        capNhatVungVaCham();
    }

    public int layGiaiDoan() {
        if (mau >= MAU_TOI_THIEU_DOAN_MOT) return 1;
        if (mau >= MAU_TOI_THIEU_DOAN_HAI) return 2;
        return 3;
    }

    public int layMau() {
        return mau;
    }

    public int layMauToiDa() {
        return MAU_TOI_DA;
    }

    // Vùng trúng đạn rộng 180 và cao 110 px.
    private void capNhatVungVaCham() {
        vungVaCham.setBounds((int) x, (int) y, 180, 110);
    }

    public Rectangle layVungVaCham() {
        return vungVaCham;
    }

    public int layTamX() {
        return (int) x + 90;
    }

    public int layDay() {
        return (int) y + 102;
    }

    public boolean nhanSatThuong() {
        return nhanSatThuong(SAT_THUONG_DAN_THUONG);
    }

    public boolean nhanSatThuong(int satThuong) {
        mau = Math.max(0, mau - satThuong);
        giaiDoan = layGiaiDoan();
        return mau == 0;
    }

    public boolean coTheTanCong(long hienTai) {
        return !dangVaoSan && thoiGianChoBanMs(hienTai) == 0;
    }

    public boolean dangVaoSan() {
        return dangVaoSan;
    }

    public long thoiGianChoBanMs(long hienTai) {
        if (lanBanCuoi < 0) return 0;
        return Math.max(0, thoiGianHoiDon(giaiDoan) - (hienTai - lanBanCuoi));
    }

    public void ghiNhanBan(long hienTai) {
        lanBanCuoi = hienTai;
    }

    public static long thoiGianHoiDon(int giaiDoan) {
        return giaiDoan == 1 ? HOI_DOAN_MOT_MS : (giaiDoan == 2 ? HOI_DOAN_HAI_MS : HOI_DOAN_BA_MS);
    }

    public static double tocDoTheoGiaiDoan(int giaiDoan) {
        return giaiDoan == 1
                ? TOC_DO_VUA_GIAI_DOAN_MOT
                : giaiDoan == 2 ? TOC_DO_VUA_GIAI_DOAN_HAI : TOC_DO_VUA_GIAI_DOAN_BA;
    }

    public int layGiaiDoanTanCong() {
        return giaiDoan;
    }

    public void ve(Graphics g) {
        if (!g.hitClip((int) x - 20, (int) y - 30, 220, 175)) return;
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int doNhapNho = (int) (5 * Math.sin(khung * .09));

        int dx = (int) x - 20, dy = (int) y - 25 + doNhapNho;

        TaiNguyenAnh.ve(
                g2, tocDoNgang > 0 ? "CaVuaBienSau_MatPhai.png" : ANH_TRAI, dx, dy, 220, 165);
    }
}
