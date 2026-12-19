// Hiển thị cách chơi, thông số quái và mẹo chiến đấu.
package vn.daichienbiensau.giaodien;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.*;
import static vn.daichienbiensau.mohinh.CaVuaBienSau.DonTanCong.*;

import vn.daichienbiensau.dieukhien.CauHinhDieuKhien;
import vn.daichienbiensau.dieuphoi.TrinhDieuPhoiTroChoi;
import vn.daichienbiensau.mohinh.*;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.List;

final class BachKhoaBienSau {
    static final List<String> CAC_THE = List.of("CHIẾN CƠ", "KẺ ĐỊCH", "KỸ NĂNG", "VẬT PHẨM");
    private static final Rectangle VUNG_XEM = new Rectangle(91, 157, 1097, 424);
    private static final Rectangle RANH_CUON = new Rectangle(1195, 157, 10, 424);
    private static final int KHOANG_CACH = 12, CAO_THE = 196, CAO_THE_RONG = 133, CAO_THE_VUA = 176;
    private static final Color NEN_THE = new Color(11, 36, 53);
    private static final Color DUONG_KE = new Color(39, 86, 102);
    private static final Color XANH_NGOC = new Color(118, 232, 221);
    private static final Color MAU_CHU = new Color(221, 236, 243);
    private static final Color CHU_MO = new Color(152, 193, 209);
    private static final Font TIEU_DE_THE = new Font("Dialog", Font.BOLD, 21);
    private static final Font CHI_TIET = new Font("Dialog", Font.PLAIN, 16);
    private static final Font THONG_SO = new Font("Dialog", Font.BOLD, 15);
    private static final Font CHU_THICH = new Font("Dialog", Font.PLAIN, 12);

    private record HinhMinhHoa(String chuThich, String anhHienThi, HieuUng hieuUng) {}

    private record The(
            String ten, String thongTin, List<HinhMinhHoa> cacAnh, List<String> vanBan) {}

    private record Hang(int chieuCao, List<The> cacThe) {}

    private final HieuUng khien = dungYen(TrinhDieuPhoiTroChoi.HIEU_UNG_KHIEN);
    private final HieuUng tangToc = dungYen(TrinhDieuPhoiTroChoi.HIEU_UNG_TANG_TOC);
    private final HieuUng cao = dungYen(TrinhDieuPhoiTroChoi.HIEU_UNG_CAO);
    private final HieuUng nhat = dungYen(VatPham.HIEU_UNG_NHAT);
    private final HieuUng ha = dungYen(HieuUng.Loai.NO);

    private int the, viTriCuon, mucCuonToiDa;
    private List<Hang> cacHang = List.of();

    int the() {
        return the;
    }

    void chon(int chiSo) {
        the = Math.floorMod(chiSo, CAC_THE.size());
        viTriCuon = 0;
        cacHang =
                switch (the) {
                    case 1 -> danhSachQuai();
                    case 2 -> cacKyNang();
                    case 3 -> cacVatPham();
                    default -> chienCo();
                };

        mucCuonToiDa =
                Math.max(
                        0,
                        cacHang.stream().mapToInt(hang -> hang.chieuCao() + KHOANG_CACH).sum()
                                - KHOANG_CACH
                                - VUNG_XEM.height);
    }

    boolean chua(int x, int y) {
        return VUNG_XEM.contains(x, y) || RANH_CUON.contains(x, y);
    }

    boolean thuocThanhCuon(int x, int y) {
        return mucCuonToiDa > 0 && RANH_CUON.contains(x, y);
    }

    void cuonThem(int mucThayDoi) {
        viTriCuon = Math.clamp(viTriCuon + mucThayDoi, 0, mucCuonToiDa);
    }

    void cuonCuoi(boolean cuoi) {
        viTriCuon = cuoi ? mucCuonToiDa : 0;
    }

    void datThanhCuon(int y) {
        viTriCuon =
                Math.clamp(
                        (int)
                                Math.round(
                                        mucCuonToiDa
                                                * (y - RANH_CUON.y)
                                                / (double) RANH_CUON.height),
                        0,
                        mucCuonToiDa);
    }

    void ve(Graphics2D g) {
        Graphics2D than = (Graphics2D) g.create();

        than.clip(VUNG_XEM);
        int y = VUNG_XEM.y - viTriCuon;
        for (Hang hang : cacHang) {
            if (y + hang.chieuCao() > VUNG_XEM.y && y < VUNG_XEM.y + VUNG_XEM.height) {
                int chieuRong =
                        hang.cacThe().size() == 1
                                ? VUNG_XEM.width
                                : (VUNG_XEM.width - KHOANG_CACH) / 2;
                for (int i = 0; i < hang.cacThe().size(); i++) {
                    veThe(
                            than,
                            hang.cacThe().get(i),
                            VUNG_XEM.x + i * (chieuRong + KHOANG_CACH),
                            y,
                            chieuRong,
                            hang.chieuCao());
                }
            }
            y += hang.chieuCao() + KHOANG_CACH;
        }
        than.dispose();
        if (mucCuonToiDa > 0) {
            int nutCuon =
                    Math.max(
                            34,
                            RANH_CUON.height
                                    * RANH_CUON.height
                                    / (RANH_CUON.height + mucCuonToiDa));
            int dinh = RANH_CUON.y + (RANH_CUON.height - nutCuon) * viTriCuon / mucCuonToiDa;
            g.setColor(DUONG_KE);
            g.fillRoundRect(RANH_CUON.x, RANH_CUON.y, RANH_CUON.width, RANH_CUON.height, 8, 8);
            g.setColor(XANH_NGOC);
            g.fillRoundRect(RANH_CUON.x, dinh, RANH_CUON.width, nutCuon, 8, 8);
        }
    }

    private static void veThe(
            Graphics2D g, The theHienThi, int x, int y, int chieuRong, int chieuCao) {
        g.setColor(NEN_THE);
        g.fillRoundRect(x, y, chieuRong, chieuCao, 14, 14);
        g.setColor(DUONG_KE);
        g.drawRoundRect(x, y, chieuRong - 1, chieuCao - 1, 14, 14);
        g.setColor(Color.WHITE);
        g.setFont(TIEU_DE_THE);
        g.drawString(theHienThi.ten(), x + 17, y + 31);

        boolean rong = chieuRong > 800;
        int kichThuoc = rong && chieuCao == CAO_THE_RONG ? 68 : rong ? 110 : 82;
        int xAnh = x + 16, yAnh = y + 43;
        for (HinhMinhHoa minhHoa : theHienThi.cacAnh()) {
            g.setColor(new Color(6, 23, 34));
            g.fillRoundRect(xAnh, yAnh, kichThuoc, kichThuoc, 12, 12);

            if (minhHoa.anhHienThi() != null) {
                TaiNguyenAnh.veVuaKhung(
                        g, minhHoa.anhHienThi(), xAnh + 4, yAnh + 4, kichThuoc - 8, kichThuoc - 8);
            } else {
                Graphics2D xemTruoc = (Graphics2D) g.create(xAnh, yAnh, kichThuoc, kichThuoc);
                xemTruoc.translate(kichThuoc / 2.0, kichThuoc / 2.0);
                minhHoa.hieuUng().ve(xemTruoc);
                xemTruoc.dispose();
            }
            g.setFont(CHU_THICH);
            g.setColor(CHU_MO);
            g.drawString(
                    minhHoa.chuThich(),
                    xAnh + (kichThuoc - g.getFontMetrics().stringWidth(minhHoa.chuThich())) / 2,
                    yAnh + kichThuoc + 16);
            xAnh += kichThuoc + 10;
        }

        int xChu = theHienThi.cacAnh().isEmpty() ? x + 17 : xAnh + 4;
        int rongChu = x + chieuRong - xChu - 18;
        g.setFont(THONG_SO);
        g.setColor(XANH_NGOC);
        int yDong = veNhieuDong(g, theHienThi.thongTin(), xChu, y + 57, rongChu, 18) + 5;
        g.setFont(CHI_TIET);
        g.setColor(MAU_CHU);
        for (String doan : theHienThi.vanBan()) {
            yDong = veNhieuDong(g, doan, xChu, yDong, rongChu, 20) + 4;
        }
    }

    private static int veNhieuDong(
            Graphics2D g, String vanBan, int x, int y, int chieuRong, int cachDong) {
        var kichThuocChu = g.getFontMetrics();

        java.text.BreakIterator cacTu =
                java.text.BreakIterator.getLineInstance(java.util.Locale.forLanguageTag("vi"));
        cacTu.setText(vanBan);
        int batDau = cacTu.first(), cuoiCung = batDau;
        for (int cuoi = cacTu.next(); cuoi != java.text.BreakIterator.DONE; cuoi = cacTu.next()) {
            if (cuoiCung > batDau
                    && kichThuocChu.stringWidth(vanBan.substring(batDau, cuoi).stripTrailing())
                            > chieuRong) {
                g.drawString(vanBan.substring(batDau, cuoiCung).strip(), x, y);
                y += cachDong;
                batDau = cuoiCung;
            }
            cuoiCung = cuoi;
        }

        if (cuoiCung > batDau) {
            g.drawString(vanBan.substring(batDau, cuoiCung).strip(), x, y);
            y += cachDong;
        }
        return y;
    }

    private List<Hang> chienCo() {
        var c = CauHinhDieuKhien.layBanDungChung();
        The thuong =
                theHienThi(
                        "Chiến cơ mèo",
                        SO_MANG_BAN_DAU + " mạng • " + TOC_DO_NGUOI_CHOI + " px/giây",
                        List.of(anhHienThi("Bình thường", NguoiChoi.anhHienThi(false))),
                        "Mất một mạng sau " + SO_DON_MAT_MANG + " đòn lọt qua bảo vệ.",
                        "Bắn tối đa " + SO_LAN_DAN_TOI_DA + " làn. Hồi sinh ở gần đáy vùng đấu.");
        The coKhien =
                theHienThi(
                        "Khiên bảo vệ",
                        SO_DON_KHIEN_CHAN + " đòn • tối đa " + giay(THOI_GIAN_KHIEN_MS),
                        List.of(
                                anhHienThi("Bật khiên", NguoiChoi.anhHienThi(true)),
                                hieuUng("Kích hoạt", khien)),
                        "Hết hiệu lực khi chặn đủ số đòn hoặc hết thời gian.");
        The daTangToc =
                theHienThi(
                        "Chiến cơ tăng tốc",
                        "×" + HE_SO_TANG_TOC + " • " + TOC_DO_KHI_TANG_TOC + " px/giây",
                        List.of(
                                anhHienThi("Chiến cơ", NguoiChoi.anhHienThi(false)),
                                hieuUng("Loang nước", tangToc)),
                        "Loang nước khi kích hoạt. Tốc độ trở về cơ bản sau "
                                + giay(THOI_GIAN_TANG_TOC_MS)
                                + ".");

        The thongThuong =
                theHienThi(
                        "Đạn thường",
                        SAT_THUONG_DAN_THUONG + " sát thương/làn • " + tocDo(TOC_DO_DAN_NGUOI_CHOI),
                        List.of(
                                anhHienThi("Đạn thường", DanNguoiChoi.anhHienThi(false)),
                                hieuUng("Trúng đạn", nhat)),
                        "Bay thẳng lên. Bắn mỗi "
                                + giay(KHOANG_CACH_LUOT_BAN_MS)
                                + " khi giữ phím bắn hoặc bật tự động.");
        The danVang =
                theHienThi(
                        "Đạn vàng",
                        SAT_THUONG_DAN_VANG + " sát thương/làn • " + tocDo(TOC_DO_DAN_NGUOI_CHOI),
                        List.of(
                                anhHienThi("Đạn vàng", DanNguoiChoi.anhHienThi(true)),
                                anhHienThi("Nguồn kích hoạt", VatPham.Loai.NGOI_SAO.anhHienThi())),
                        "Nhặt Sao để bật trong "
                                + giay(TrinhDieuPhoiTroChoi.THOI_GIAN_DAN_VANG_MS)
                                + ". Nhặt lại Sao làm mới thời gian.");
        The hoiSinh =
                theHienThi(
                        "Bất tử hồi sinh",
                        giay(THOI_GIAN_BAO_VE_HOI_SINH_MS) + " bảo vệ",
                        List.of(anhHienThi("Sprite bảo vệ", NguoiChoi.anhHienThi(true))),
                        "Sau khi mất mạng và còn lượt hồi sinh, chiến cơ được bảo vệ và nhấp nháy lúc đầu.");

        The dieuKhien =
                theHienThi(
                        "Điều khiển hiện tại",
                        c.dungChuot()
                                ? "Đang di chuyển bằng chuột"
                                : "Đang di chuyển bằng bàn phím",
                        List.of(),
                        "Bàn phím: "
                                + phim(c.layPhimLen())
                                + " / "
                                + phim(c.layPhimXuong())
                                + " / "
                                + phim(c.layPhimTrai())
                                + " / "
                                + phim(c.layPhimPhai())
                                + "  •  Bắn: "
                                + c.layTenNutBan()
                                + "  •  Tự động bắn: "
                                + (c.dangTuBan() ? "Bật" : "Tắt"),
                        "Khiên: "
                                + phim(c.layPhimKhien())
                                + "  •  Tốc: "
                                + phim(c.layPhimTangToc())
                                + "  •  Cào: "
                                + phim(c.layPhimCao())
                                + "  •  Có thể nhấp các ô kỹ năng trên HUD.",
                        "P hoặc Esc để tạm dừng  •  F11 để chuyển toàn màn hình.");
        return List.of(
                hang(thuong, coKhien),
                hang(daTangToc, thongThuong),
                hang(danVang, hoiSinh),
                new Hang(CAO_THE_VUA, List.of(dieuKhien)));
    }

    private List<Hang> danhSachQuai() {
        The vua =
                theHienThi(
                        "Cá Vua Biển Sâu",
                        CaVuaBienSau.MAU_TOI_DA + " HP • tiến vào ở " + tocDo(TOC_DO_VUA_VAO_SAN),
                        List.of(anhHienThi("Cá Vua", CaVuaBienSau.ANH_TRAI)),
                        giaiDoan(
                                1,
                                "≥ " + CaVuaBienSau.MAU_TOI_THIEU_DOAN_MOT + " HP",
                                "đạn thẳng và đạn tỏa"),
                        giaiDoan(
                                2,
                                CaVuaBienSau.MAU_TOI_THIEU_DOAN_HAI
                                        + "–"
                                        + (CaVuaBienSau.MAU_TOI_THIEU_DOAN_MOT - 1)
                                        + " HP",
                                "bão đạn và mưa đạn"),
                        giaiDoan(
                                3,
                                "< " + CaVuaBienSau.MAU_TOI_THIEU_DOAN_HAI + " HP",
                                "lưới và bão đạn"),
                        "HUD báo trước "
                                + TrinhDieuPhoiTroChoi.CANH_BAO_VUA_MS
                                + " ms với loạt từ "
                                + TrinhDieuPhoiTroChoi.SO_DAN_CAN_CANH_BAO
                                + " viên. Cột sáng chỉ đường đạn lưới.");

        The dauTien =
                tanCong(
                        "Chiêu 1 · Đạn thẳng và tỏa",
                        THANG,
                        Math.round(CaVuaBienSau.TOC_DO_DOC_TOA)
                                + "–"
                                + Math.round(
                                        Math.hypot(
                                                CaVuaBienSau.TOC_DO_THANG,
                                                CaVuaBienSau.GIOI_HAN_NHAM_THANG))
                                + " px/giây",
                        "Pha 1 luân phiên "
                                + THANG.soVien
                                + " viên ngắm và "
                                + THANG_TOA.soVien
                                + " viên gồm đạn ngắm cùng dải tỏa.",
                        "Nhìn nòng Boss, đổi làn sau khi đạn rời miệng.");
        The xoan =
                tanCong(
                        "Chiêu 2 · Bão đạn xoắn ốc",
                        XOAN_OC,
                        Math.round(CaVuaBienSau.TOC_DO_XOAN_TRONG)
                                + "–"
                                + Math.round(CaVuaBienSau.TOC_DO_XOAN_NGOAI)
                                + " px/giây",
                        XOAN_OC.soVien + " viên tỏa theo hai luồng ngược chiều ở pha 2 và 3.",
                        "Lùi xa rồi đi qua khe giữa các tia.");
        The mua =
                tanCong(
                        "Chiêu 3 · Mưa đạn khóa vị trí",
                        MUA,
                        Math.round(CaVuaBienSau.TOC_DO_MUA_BEN)
                                + "–"
                                + Math.round(
                                        Math.hypot(
                                                CaVuaBienSau.TOC_DO_MUA,
                                                CaVuaBienSau.GIOI_HAN_NHAM_MUA))
                                + " px/giây",
                        "Pha 2, "
                                + MUA.soVien
                                + " viên thành hai cụm quanh vị trí chiến cơ lúc bắn.",
                        "Rời làn cũ ngay khi cụm đạn xuất hiện.");
        The luoi =
                tanCong(
                        "Chiêu 4 · Lưới đạn",
                        LUOI,
                        tocDo(LUOI.kieuDan.tocDoToiDa()),
                        "Pha 3, "
                                + TrinhDieuPhoiTroChoi.soDanLuoi()
                                + " viên rơi thẳng dọc các cột cảnh báo.",
                        "Đi vào hành lang giữa các cột sáng trước khi đạn rơi.");

        return List.of(
                hang(
                        quai(
                                "Cá thường",
                                LoaiKeDich.CA_THUONG,
                                "Tuần tra ngang, hạ thấp khi đổi hướng.",
                                "Đạn rơi xuống, tỏa thêm hai viên ở cấp cao. Canh lúc cá quay đầu."),
                        quai(
                                "Cá nhanh",
                                LoaiKeDich.CA_NHANH,
                                "Lượn ngang và có lúc lao về phía chiến cơ.",
                                "Ba viên ngắm lệch nhau. Đổi làn sớm để né cả cá lẫn đạn.")),
                hang(
                        quai(
                                "Cá bọc giáp",
                                LoaiKeDich.CA_BOC_GIAP,
                                "Chậm, HP cao, bắn tỏa năm hướng.",
                                "Giữ khoảng cách, bắn liên tục và tránh đi ngang qua quạt đạn."),
                        quai(
                                "Cá phun nước",
                                LoaiKeDich.CA_PHUN_NUOC,
                                "Bám ngang và phun đạn nước chéo theo vị trí chiến cơ.",
                                "Đổi làn sau khi đạn ra. Cấp cao có thêm đạn hai bên.")),
                hang(
                        quai(
                                "Sứa điện",
                                LoaiKeDich.SUA_DIEN,
                                "Lượn theo chiến cơ, bắn đạn điện có dao động ngang.",
                                "Chừa khoảng trống sang bên và đợi đạn đi qua rồi áp sát."),
                        theHienThi(
                                "Hiệu ứng kết liễu",
                                "Khi đòn bắn hạ quái hoặc trúng Boss",
                                List.of(hieuUng("Kết liễu", ha)),
                                "Quái bị hạ có thể rơi vật phẩm. Các loạt bắn của quái luân phiên cách "
                                        + TrinhDieuPhoiTroChoi.khoangBanQuaiMs(TONG_SO_CAP)
                                        + "–"
                                        + TrinhDieuPhoiTroChoi.khoangBanQuaiMs(1)
                                        + " ms tùy cấp.")),
                new Hang(CAO_THE_VUA, List.of(vua)),
                hang(dauTien, xoan),
                hang(mua, luoi));
    }

    private List<Hang> cacKyNang() {
        var c = CauHinhDieuKhien.layBanDungChung();
        return List.of(
                new Hang(
                        CAO_THE_RONG,
                        List.of(
                                theHienThi(
                                        "Khiên bảo vệ",
                                        thongTinKyNang(c.layPhimKhien(), 0, HOI_CHIEU_KHIEN_MS),
                                        List.of(
                                                anhHienThi("Biểu tượng", ANH_KHIEN),
                                                anhHienThi("Bật khiên", NguoiChoi.anhHienThi(true)),
                                                hieuUng("Kích hoạt", khien)),
                                        "Chặn "
                                                + SO_DON_KHIEN_CHAN
                                                + " đòn trong tối đa "
                                                + giay(THOI_GIAN_KHIEN_MS)
                                                + ". Nhặt vật phẩm lượt khiên để dùng thêm."))),
                new Hang(
                        CAO_THE_RONG,
                        List.of(
                                theHienThi(
                                        "Tăng tốc",
                                        thongTinKyNang(
                                                c.layPhimTangToc(), 1, HOI_CHIEU_TANG_TOC_MS),
                                        List.of(
                                                anhHienThi("Biểu tượng", ANH_TANG_TOC),
                                                anhHienThi("Chiến cơ", NguoiChoi.anhHienThi(false)),
                                                hieuUng("Loang nước", tangToc)),
                                        "×"
                                                + HE_SO_TANG_TOC
                                                + " tốc độ trong "
                                                + giay(THOI_GIAN_TANG_TOC_MS)
                                                + ". Hồi chiêu sau khi hết hiệu lực. Nhặt vật phẩm lượt tốc."))),
                new Hang(
                        CAO_THE_RONG,
                        List.of(
                                theHienThi(
                                        "Cào",
                                        thongTinKyNang(c.layPhimCao(), 2, HOI_CHIEU_CAO_MS),
                                        List.of(
                                                anhHienThi("Biểu tượng", ANH_CAO),
                                                anhHienThi("Xoáy nước", KyNangCao.ANH),
                                                hieuUng("Kích hoạt", cao)),
                                        KyNangCao.SAT_THUONG
                                                + " sát thương • vùng "
                                                + KyNangCao.KICH_THUOC
                                                + "×"
                                                + KyNangCao.KICH_THUOC
                                                + " px • bay lên "
                                                + tocDo(TOC_DO_CAO)
                                                + ", đến khi trúng, ra khỏi vùng đấu hoặc hết "
                                                + giay(
                                                        KyNangCao.TUOI_TOI_DA
                                                                * 1000L
                                                                / SO_BUOC_MOI_GIAY)
                                                + ". Nhặt vật phẩm lượt cào."))));
    }

    private List<Hang> cacVatPham() {
        return List.of(
                hang(
                        vatPham("Tim", VatPham.Loai.THEM_MANG, "Tức thời", "+1 mạng."),
                        vatPham(
                                "Nâng đạn",
                                VatPham.Loai.NANG_CAP,
                                "Tức thời",
                                "+1 làn, tối đa " + SO_LAN_DAN_TOI_DA + ".",
                                "Dùng chung icon với lượt cào trong gameplay.")),
                hang(
                        vatPham("Lượt khiên", VatPham.Loai.KHIEN, "Tức thời", "+1 lượt khiên."),
                        vatPham(
                                "Lượt tăng tốc",
                                VatPham.Loai.TANG_TOC,
                                "Tức thời",
                                "+1 lượt tăng tốc.")),
                hang(
                        vatPham("Lượt Cào", VatPham.Loai.CAO, "Tức thời", "+1 lượt Cào."),
                        theHienThi(
                                "Sao",
                                "Có thời hạn • " + giay(TrinhDieuPhoiTroChoi.THOI_GIAN_DAN_VANG_MS),
                                List.of(
                                        anhHienThi("Vật phẩm", VatPham.Loai.NGOI_SAO.anhHienThi()),
                                        anhHienThi("Đạn vàng", DanNguoiChoi.anhHienThi(true))),
                                "+1 làn trong giới hạn "
                                        + SO_LAN_DAN_TOI_DA
                                        + " và kích hoạt đạn vàng.",
                                "Rơi từ cấp "
                                        + CAP_BAT_DAU_ROI_SAO
                                        + " đến cấp "
                                        + TONG_SO_CAP
                                        + ".")),
                hang(
                        vatPham(
                                "Nam châm",
                                VatPham.Loai.NAM_CHAM,
                                "Có thời hạn • " + giay(THOI_GIAN_NAM_CHAM_MS),
                                "Hút vật phẩm trong "
                                        + BAN_KINH_NAM_CHAM
                                        + " px với tốc độ "
                                        + tocDo(TOC_DO_HUT)
                                        + "."),
                        theHienThi(
                                "Nhặt vật phẩm",
                                "Rơi từ quái bị tiêu diệt",
                                List.of(hieuUng("Loang nước", nhat)),
                                "Chạm vào vật phẩm để nhặt. Vật phẩm nằm ở đáy tối đa "
                                        + giay(THOI_GIAN_CHO_NHAT_MS)
                                        + ". Vòng nước hiện khi nhặt.")));
    }

    private static The quai(String ten, LoaiKeDich kieu, String cachDiChuyen, String meo) {
        var kieuDan = kieu.kieuDan();

        int dauTien = TrinhDieuPhoiTroChoi.soDanMoiLuotQuai(kieu, 1);
        int cuoiCung = TrinhDieuPhoiTroChoi.soDanMoiLuotQuai(kieu, TONG_SO_CAP);
        String cacPhatBan =
                dauTien == cuoiCung ? Integer.toString(dauTien) : dauTien + "–" + cuoiCung;
        return theHienThi(
                ten,
                kieu.layGioiHanMau() + " HP • " + tocDo(kieu.layTocDoChienDau()) + " ngang",
                List.of(
                        anhHienThi("Quái", kieu.anhHienThi(false)),
                        anhHienThi("Đạn", kieuDan.anhHienThi())),
                cachDiChuyen,
                cacPhatBan
                        + " viên/loạt • trần "
                        + tocDo(kieuDan.tocDoToiDa())
                        + " • mỗi viên tính một đòn.",
                meo);
    }

    private static The tanCong(
            String ten, CaVuaBienSau.DonTanCong tanCong, String vanToc, String chieu, String meo) {
        return theHienThi(
                ten,
                vanToc + " • một đòn mỗi viên",
                List.of(
                        anhHienThi(
                                tanCong == LUOI ? "Ảnh nước" : "Đạn thực tế",
                                tanCong.kieuDan.anhHienThi())),
                chieu,
                meo);
    }

    private static The vatPham(String ten, VatPham.Loai kieu, String thongTin, String... vanBan) {
        return theHienThi(
                ten, thongTin, List.of(anhHienThi("Vật phẩm", kieu.anhHienThi())), vanBan);
    }

    private static String giaiDoan(int giaiDoan, String mauHienTai, String chieu) {
        return "Pha "
                + giaiDoan
                + " • "
                + mauHienTai
                + " • "
                + tocDo(CaVuaBienSau.tocDoTheoGiaiDoan(giaiDoan))
                + " • "
                + giay(CaVuaBienSau.thoiGianHoiDon(giaiDoan))
                + "/loạt • "
                + chieu
                + ".";
    }

    private static String thongTinKyNang(int phim, int chiSo, long thoiGianHoi) {
        return phim(phim)
                + " • "
                + luotKyNangBanDau(chiSo)
                + " lượt lúc đầu • hồi "
                + giay(thoiGianHoi);
    }

    private static String phim(int ma) {
        return KeyEvent.getKeyText(ma);
    }

    private static String giay(long miliGiay) {
        return java.math.BigDecimal.valueOf(miliGiay, 3)
                        .setScale(2, java.math.RoundingMode.HALF_UP)
                        .stripTrailingZeros()
                        .toPlainString()
                        .replace('.', ',')
                + " giây";
    }

    private static String tocDo(double giaTri) {
        return Math.round(giaTri) + " px/giây";
    }

    private static Hang hang(The trai, The phai) {
        return new Hang(CAO_THE, List.of(trai, phai));
    }

    private static The theHienThi(
            String ten, String thongTin, List<HinhMinhHoa> cacAnh, String... vanBan) {
        return new The(ten, thongTin, cacAnh, List.of(vanBan));
    }

    private static HinhMinhHoa anhHienThi(String chuThich, String anhHienThi) {
        return new HinhMinhHoa(chuThich, anhHienThi, null);
    }

    private static HinhMinhHoa hieuUng(String chuThich, HieuUng hieuUng) {
        return new HinhMinhHoa(chuThich, null, hieuUng);
    }

    private static HieuUng dungYen(HieuUng.Loai kieu) {
        HieuUng hieuUng = new HieuUng(0, 0, kieu);
        for (int i = 0; i < 10; i++) hieuUng.capNhat();
        return hieuUng;
    }
}
