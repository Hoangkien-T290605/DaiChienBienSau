// Hiển thị điểm, mạng, kỹ năng và tiến độ của cấp hiện tại.
package vn.daichienbiensau.giaodien;

import vn.daichienbiensau.dieukhien.CauHinhDieuKhien;
import vn.daichienbiensau.dieukhien.CauHinhUngDung;
import vn.daichienbiensau.dieuphoi.TrinhDieuPhoiTroChoi;
import vn.daichienbiensau.mohinh.DanNguoiChoi;
import vn.daichienbiensau.mohinh.NguoiChoi;
import vn.daichienbiensau.mohinh.TaiNguyenAnh;
import vn.daichienbiensau.mohinh.VatPham;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

final class ThanhTrangThai {
    static final Color NEN = new Color(5, 21, 36);
    private static final Color VIEN = new Color(70, 157, 177);
    private static final Color VACH_NGAN = new Color(34, 69, 86);
    private static final Color NHAN = new Color(157, 202, 216);
    private static final Color DANG_BAT = new Color(119, 236, 222);
    private static final Color VANG = new Color(255, 217, 112);
    private static final Color MO = new Color(129, 149, 164);
    private static final Color NGUY_HIEM = new Color(255, 122, 155);
    private static final Font NHO = new Font("Dialog", Font.PLAIN, 13);
    private static final Font PHONG_NHAN = new Font("Dialog", Font.BOLD, 12);
    private static final Font GIA_TRI = new Font("Dialog", Font.BOLD, 15);
    private static final Font CAP_DO = new Font("Dialog", Font.BOLD, 19);
    private static final int X_KY_NANG = 242;
    private static final int RONG_KY_NANG = 144;
    private static final int X_VAT_PHAM = X_KY_NANG + 3 * RONG_KY_NANG;
    private static final int RONG_VAT_PHAM = 113;
    private static final int X_CAP = X_VAT_PHAM + 3 * RONG_VAT_PHAM;

    private static final String[] TEN_KY_NANG = {"Khiên", "Tốc", "Cào"};

    private static final String[] ANH_KY_NANG = {
        CauHinhUngDung.ANH_KHIEN, CauHinhUngDung.ANH_TANG_TOC, CauHinhUngDung.ANH_CAO
    };

    private final String[] cacPhim = new String[3];

    private final int[] cacMaPhim = new int[3];

    int kyNangTai(int x, int y) {
        if (x < X_KY_NANG
                || x >= X_VAT_PHAM
                || y < 22
                || y >= CauHinhUngDung.CHIEU_CAO_THANH_TRANG_THAI) return 0;

        return (x - X_KY_NANG) / RONG_KY_NANG + 1;
    }

    void ve(Graphics2D g, TrinhDieuPhoiTroChoi troChoi) {
        g.setColor(VIEN);
        g.drawLine(0, 0, CauHinhUngDung.CHIEU_RONG_SAN, 0);
        g.drawLine(
                0,
                CauHinhUngDung.CHIEU_CAO_THANH_TRANG_THAI - 1,
                CauHinhUngDung.CHIEU_RONG_SAN,
                CauHinhUngDung.CHIEU_CAO_THANH_TRANG_THAI - 1);
        g.setColor(VACH_NGAN);
        g.drawLine(X_KY_NANG, 10, X_KY_NANG, 70);
        g.drawLine(X_VAT_PHAM, 10, X_VAT_PHAM, 70);
        g.drawLine(X_CAP, 10, X_CAP, 70);
        tieuDeChinh(g, "CHIẾN CƠ", 14);
        tieuDeChinh(g, "KỸ NĂNG", X_KY_NANG + 13);
        tieuDeChinh(g, "VẬT PHẨM HIỆU LỰC", X_VAT_PHAM + 13);
        tieuDeChinh(g, "CẤP ĐỘ", X_CAP + 15);
        veChienCo(g, troChoi);

        var cauHinh = CauHinhDieuKhien.layBanDungChung();
        veKyNang(g, troChoi, 0, cauHinh.layPhimKhien());
        veKyNang(g, troChoi, 1, cauHinh.layPhimTangToc());
        veKyNang(g, troChoi, 2, cauHinh.layPhimCao());
        veHieuUng(
                g,
                0,
                "Nam châm",
                VatPham.Loai.NAM_CHAM.anhHienThi(),
                troChoi.thoiGianHutConLaiMs(),
                CauHinhUngDung.THOI_GIAN_NAM_CHAM_MS);
        veHieuUng(
                g,
                1,
                "Đạn vàng",
                DanNguoiChoi.anhHienThi(true),
                troChoi.thoiGianDanVangConLaiMs(),
                TrinhDieuPhoiTroChoi.THOI_GIAN_DAN_VANG_MS);
        veHieuUng(
                g,
                2,
                "Bất tử",
                NguoiChoi.anhHienThi(true),
                troChoi.thoiGianBaoVeConLaiMs(),
                CauHinhUngDung.THOI_GIAN_BAO_VE_HOI_SINH_MS);
        veCap(g, troChoi);
    }

    private void tieuDeChinh(Graphics2D g, String tieuDe, int x) {
        g.setFont(PHONG_NHAN);
        g.setColor(NHAN);
        g.drawString(tieuDe, x, 17);
    }

    private void veChienCo(Graphics2D g, TrinhDieuPhoiTroChoi troChoi) {
        TaiNguyenAnh.ve(
                g,
                NguoiChoi.anhHienThi(troChoi.conKhien() || troChoi.thoiGianBaoVeConLaiMs() > 0),
                14,
                26,
                50,
                40);
        g.setFont(GIA_TRI);
        g.setColor(Color.WHITE);
        g.drawString(troChoi.laySoMang() + " mạng", 70, 41);
        g.setColor(VANG);
        String diem = Integer.toString(troChoi.layDiem());

        g.drawString(diem, 228 - g.getFontMetrics().stringWidth(diem), 41);
        g.setFont(NHO);
        g.setColor(NHAN);
        g.drawString("Chịu đòn", 70, 63);

        for (int i = 0; i < CauHinhUngDung.SO_DON_MAT_MANG; i++) {
            g.setColor(
                    i < CauHinhUngDung.SO_DON_MAT_MANG - troChoi.laySoLanTrungDon()
                            ? DANG_BAT
                            : VACH_NGAN);
            g.fillRoundRect(133 + i * 22, 55, 16, 7, 5, 5);
        }
        g.setColor(NHAN);
        g.drawString("Điểm", 228 - g.getFontMetrics().stringWidth("Điểm"), 63);
    }

    private void veKyNang(Graphics2D g, TrinhDieuPhoiTroChoi troChoi, int chiSo, int maPhim) {
        int x = X_KY_NANG + 13 + chiSo * RONG_KY_NANG;
        int kyNang = chiSo + 1;
        int soLuot = troChoi.layLuotKyNang(kyNang);
        long thoiGianHoi = troChoi.layThoiGianHoiConLai(kyNang);
        boolean dangBat = troChoi.dangDungKyNang(kyNang);

        if (cacPhim[chiSo] == null || cacMaPhim[chiSo] != maPhim) {
            cacPhim[chiSo] = KeyEvent.getKeyText(maPhim);
            cacMaPhim[chiSo] = maPhim;
        }
        TaiNguyenAnh.ve(g, ANH_KY_NANG[chiSo], x, 31, 32, 32);
        g.setColor(dangBat ? DANG_BAT : soLuot == 0 ? MO : Color.WHITE);
        g.setFont(GIA_TRI);
        g.drawString(TEN_KY_NANG[chiSo] + " ×" + soLuot, x + 39, 42);
        g.setFont(NHO);
        g.setColor(NHAN);
        String phim = cacPhim[chiSo];

        if (g.getFontMetrics().stringWidth(phim) > 98) {
            int doDai = phim.length();
            while (doDai > 0 && g.getFontMetrics().stringWidth(phim.substring(0, doDai) + "…") > 98)
                doDai--;
            phim = phim.substring(0, doDai) + "…";
        }
        g.drawString(phim, x + 39, 57);

        g.setColor(dangBat ? DANG_BAT : thoiGianHoi > 0 ? VANG : soLuot == 0 ? MO : DANG_BAT);
        String trangThai =
                dangBat
                        ? (thoiGianHoi > 0 ? "Dùng · " + giay(thoiGianHoi) : "Đang dùng")
                        : thoiGianHoi > 0
                                ? "Hồi " + giay(thoiGianHoi)
                                : soLuot == 0 ? "Hết lượt" : "Sẵn sàng";
        g.drawString(trangThai, x + 39, 72);
    }

    private void veHieuUng(
            Graphics2D g, int o, String nhan, String bieuTuong, long conLai, long tong) {
        if (conLai <= 0) return;
        int x = X_VAT_PHAM + 13 + o * RONG_VAT_PHAM;
        TaiNguyenAnh.ve(g, bieuTuong, x, 32, 28, 28);
        g.setFont(NHO);
        g.setColor(Color.WHITE);
        g.drawString(nhan, x + 32, 43);
        g.setColor(NHAN);
        g.drawString(giay(conLai), x + 32, 58);

        thanh(g, x, 66, RONG_VAT_PHAM - 19, 4, conLai / (double) tong, DANG_BAT);
    }

    private void veCap(Graphics2D g, TrinhDieuPhoiTroChoi troChoi) {
        int x = X_CAP + 15;
        var vua = troChoi.layCaVua();
        g.setFont(CAP_DO);
        g.setColor(Color.WHITE);

        if (vua == null) {
            g.drawString(troChoi.layCapDo() + " / " + CauHinhUngDung.TONG_SO_CAP, x, 43);
            g.setFont(NHO);
            g.setColor(troChoi.hienThongBaoCap() ? DANG_BAT : NHAN);
            g.drawString(
                    troChoi.hienThongBaoCap()
                            ? "Hoàn thành cấp " + (troChoi.layCapDo() - 1)
                            : troChoi.laySoMucTieuDaHa()
                                    + " / "
                                    + troChoi.layMucTieuCap()
                                    + " mục tiêu",
                    x + 68,
                    43);
            thanh(
                    g,
                    x,
                    57,
                    220,
                    7,
                    troChoi.laySoMucTieuDaHa() / (double) troChoi.layMucTieuCap(),
                    DANG_BAT);
        } else {
            g.setFont(GIA_TRI);
            g.drawString("Cá Vua Biển Sâu", x, 37);

            double mauConLai = vua.layMau() / (double) vua.layMauToiDa();
            thanh(g, x, 45, 220, 6, mauConLai, NGUY_HIEM);
            g.setFont(NHO);
            g.setColor(troChoi.dangCanhBaoVua() ? VANG : NHAN);
            String tinhTrang =
                    vua.dangVaoSan()
                            ? "Đang tiến vào"
                            : troChoi.dangCanhBaoVua()
                                    ? "Pha " + vua.layGiaiDoanTanCong() + " · Sắp tấn công"
                                    : "Giai đoạn " + vua.layGiaiDoanTanCong() + " / 3";
            g.drawString(tinhTrang, x, 69);
            g.drawString(Math.round(mauConLai * 100) + "% HP", x + 161, 69);
        }
    }

    private void thanh(Graphics2D g, int x, int y, int w, int h, double tiLeConLai, Color mauVe) {
        g.setColor(VACH_NGAN);
        g.fillRoundRect(x, y, w, h, h, h);
        g.setColor(mauVe);
        int phanTo = (int) Math.round(w * Math.clamp(tiLeConLai, 0, 1));
        if (phanTo > 0) g.fillRoundRect(x, y, phanTo, h, h, h);
    }

    private static String giay(long miliGiay) {
        return ((miliGiay + 999) / 1000) + "s";
    }
}
