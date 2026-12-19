// Điều phối từng ván chơi, từ tạo quái đến tính điểm và xét thắng thua.
package vn.daichienbiensau.dieuphoi;

import static vn.daichienbiensau.dieukhien.CauHinhUngDung.*;

import vn.daichienbiensau.dieukhien.CauHinhDieuKhien;
import vn.daichienbiensau.dieukhien.CauHinhUngDung;
import vn.daichienbiensau.dieukhien.QuanLyAmThanh;
import vn.daichienbiensau.giaodien.*;
import vn.daichienbiensau.luutru.kho.*;
import vn.daichienbiensau.mohinh.*;

import java.awt.event.KeyEvent;
import java.util.*;

public class TrinhDieuPhoiTroChoi {
    // Cá thường từ 1 lên 3 viên ở cấp 5.
    private static final int CAP_CA_THUONG_BAN_TOA = 5;
    // Cá phun nước từ 1 lên 3 viên ở cấp 6.
    private static final int CAP_PHUN_NUOC_BAN_TOA = 6;
    // Cá bọc giáp bắn tỏa 5 viên.
    private static final int SO_DAN_CA_BOC_GIAP = 5;
    // Tốc độ tối đa bằng 150% ban đầu.
    private static final double HE_SO_TOI_DA = 1.50;
    // Mỗi cấp tăng 5,5% tốc độ gốc.
    private static final double TANG_TOC_MOI_CAP = 0.055;

    private GiaoDienTroChoi giaoDien;
    private NguoiChoi nguoiChoi;
    private ArrayList<DanNguoiChoi> danhSachDan;
    private ArrayList<KeDich> danhSachQuai;
    private ArrayList<DanKeDich> danhSachDanDich;
    private ArrayList<VatPham> danhSachVatPham;
    private ArrayList<HieuUng> danhSachHieuUng;
    private ArrayList<KyNangCao> cacXoayCao;
    private CaVuaBienSau caVua;

    private boolean daHienCaVua, chienThang, daKiemTraDiem, dangDungDanVang;
    private boolean truocCoKhien, truocTangToc;
    private int capVuKhi, diem, capDo, soMang, soLanTrungDon, soLanChet, soDonChanConLai;
    private int soQuaiChet, soLanGoiRoiVatPham, soVatPhamDuocTao;
    private int chiSoChieuVua;

    private final int[] luotKyNang = new int[3];

    private long hetNamChamLuc, hetDanVangLuc, hetBaoVeHoiSinhLuc, hetChopNhayHoiSinhLuc;
    private long hetKhienLuc, hetTangTocLuc, hetBatTuLuc, lanBanCuoiMs;

    private final long[] hoiXongLuc = new long[3];
    private Set<Integer> phimDangGiu;

    private boolean ketThucVan, veTrangChinh, dangTamDung;
    private long soBuoc, hanThongBaoCap;
    private boolean choBan;

    private int mucTieuTungCap, soDoDaNhat, soLanDungKyNang, soCapNguyenVen, kyLucCaNhan;
    private boolean daTrungDonTrongCap, daGhiThanhTuu;

    private long thoiGianChoiMs() {
        return soBuoc * 1000L / CauHinhUngDung.SO_BUOC_MOI_GIAY;
    }

    private long lanBanDichTiepTheo;
    private int chiSoQuaiKeTiep;
    private long thoiGianCapNhatNs;
    private long thoiGianVaChamNs;
    private long thoiGianHieuUngNs;
    private final Set<Integer> nutChuotDangGiu = new HashSet<>();
    private static final int KHOANG_BAN_MS = CauHinhUngDung.KHOANG_CACH_LUOT_BAN_MS;
    private static final int RONG_SAN = CauHinhUngDung.CHIEU_RONG_SAN,
            CAO_SAN = CauHinhUngDung.CHIEU_CAO_SAN;

    // Bỏ qua số 0 đầu dãy. Cấp 1 có 6 quái, cấp 10 có 13.
    private static final int[] SO_QUAI_TUNG_CAP = {0, 6, 7, 8, 9, 10, 10, 11, 11, 12, 13};
    // Sao cho đạn vàng trong 60 giây.
    public static final long THOI_GIAN_DAN_VANG_MS = 60 * 1000L;

    public static final HieuUng.Loai HIEU_UNG_KHIEN = HieuUng.Loai.DIEN;

    public static final HieuUng.Loai HIEU_UNG_TANG_TOC = HieuUng.Loai.LOANG_NUOC;

    public static final HieuUng.Loai HIEU_UNG_CAO = HieuUng.Loai.THU_HUT;
    // Báo trước 450 ms. Tăng lên 600 để có thêm thời gian né.
    public static final int CANH_BAO_VUA_MS = 450;
    // Cảnh báo từ 15 viên.
    public static final int SO_DAN_CAN_CANH_BAO = 15;
    // Chớp 2 giây khi hồi sinh.
    private static final long CHOP_HOI_SINH_MS = 2 * 1000L;
    private static final List<DiemBanLuoi> LUOI_DAN_VUA = taoLuoiDanVua();

    public record DiemBanLuoi(int x, int y) {}

    private static List<DiemBanLuoi> taoLuoiDanVua() {
        List<DiemBanLuoi> cacPhatBan = new ArrayList<>();

        // Lưới từ y = 190 đến 350, cách 80 px mỗi hàng.
        for (int y = 190; y <= 350; y += 80) {
            // Các cột cách 160 px, chừa khoảng giữa quanh x = 640.
            for (int x = 0; x < RONG_SAN; x += 160) {
                if (Math.abs(x - 640) >= 220) cacPhatBan.add(new DiemBanLuoi(x, y));
            }
        }
        return List.copyOf(cacPhatBan);
    }

    private static final int SO_DAN_DICH_TOI_DA = CauHinhUngDung.SO_DAN_DICH_TOI_DA;
    private final ArrayDeque<DanNguoiChoi> khoDanNguoiChoi = new ArrayDeque<>();
    private final ArrayDeque<DanKeDich> khoDanDich = new ArrayDeque<>();
    private final ArrayDeque<HieuUng> khoHieuUng = new ArrayDeque<>();
    private final ArrayDeque<VatPham> khoVatPham = new ArrayDeque<>();
    private KhoDiemCao khoDiemCao;

    public TrinhDieuPhoiTroChoi() {
        phimDangGiu = new HashSet<>();
        khoDiemCao = new KhoDiemCao();
        khoiTaoVan();
    }

    public void datGiaoDien(GiaoDienTroChoi giaoDien) {
        this.giaoDien = giaoDien;
    }

    public void khoiTaoVan() {
        thuHoiDoiTuong();
        soBuoc = 0;
        dangTamDung = false;

        nguoiChoi = new NguoiChoi(RONG_SAN / 2 - 44, CAO_SAN - 92);
        danhSachDan = new ArrayList<>();
        danhSachQuai = new ArrayList<>();
        danhSachDanDich = new ArrayList<>();
        danhSachVatPham = new ArrayList<>();
        danhSachHieuUng = new ArrayList<>();
        cacXoayCao = new ArrayList<>();

        caVua = null;
        daHienCaVua = false;
        chienThang = false;
        daKiemTraDiem = false;
        truocCoKhien = false;
        truocTangToc = false;
        capVuKhi = 1;
        chiSoChieuVua = 0;
        hetKhienLuc = 0;
        hetTangTocLuc = 0;
        hetBatTuLuc = 0;
        hetBaoVeHoiSinhLuc = 0;
        hetChopNhayHoiSinhLuc = 0;
        soLanTrungDon = 0;
        soLanChet = 0;
        soDonChanConLai = 0;
        hetNamChamLuc = 0;
        hetDanVangLuc = 0;
        dangDungDanVang = false;
        lanBanDichTiepTheo = 0;
        chiSoQuaiKeTiep = 0;

        Arrays.fill(hoiXongLuc, 0L);

        for (int i = 0; i < luotKyNang.length; i++) luotKyNang[i] = luotKyNangBanDau(i);

        diem = 0;
        capDo = 1;
        soMang = SO_MANG_BAN_DAU;
        ketThucVan = false;
        lanBanCuoiMs = -KHOANG_BAN_MS;
        veTrangChinh = false;
        hanThongBaoCap = 0;
        soDoDaNhat = 0;
        soLanDungKyNang = 0;
        soCapNguyenVen = 0;
        kyLucCaNhan = 0;
        daGhiThanhTuu = false;
        boGiuPhimVaChuot();
        soQuaiChet = 0;
        soLanGoiRoiVatPham = 0;
        soVatPhamDuocTao = 0;

        taoQuai();
        QuanLyAmThanh.layBanDungChung().phatNhac(QuanLyAmThanh.AmThanh.NHAC_TRONG_VAN);
        if (giaoDien != null) giaoDien.datLaiMoiTruong();
    }

    public void choiLai() {
        khoiTaoVan();
    }

    private DanNguoiChoi layDanNguoiChoi(int x, int y, int satThuong, boolean danVang) {
        DanNguoiChoi vienDan = khoDanNguoiChoi.pollFirst();
        return vienDan == null
                ? new DanNguoiChoi(x, y, satThuong, danVang)
                : vienDan.datLai(x, y, satThuong, danVang);
    }

    private DanKeDich layDanDich(int x, int y, double dx, double dy, DanKeDich.LoaiDan kieu) {
        DanKeDich vienDan = khoDanDich.pollFirst();
        return vienDan == null
                ? new DanKeDich(x, y, dx, dy, kieu)
                : vienDan.datLai(x, y, dx, dy, kieu);
    }

    private HieuUng layHieuUng(double x, double y, HieuUng.Loai loai) {
        HieuUng hieuUng = khoHieuUng.pollFirst();
        return hieuUng == null ? new HieuUng(x, y, loai) : hieuUng.datLai(x, y, loai);
    }

    private VatPham layVatPham(int x, int y, VatPham.Loai loai) {
        VatPham vatPham = khoVatPham.pollFirst();
        return vatPham == null ? new VatPham(x, y, loai) : vatPham.datLai(x, y, loai);
    }

    private void thuHoiDanDich() {
        if (danhSachDanDich != null) {
            for (DanKeDich vienDan : danhSachDanDich) thuHoiMotVien(vienDan);
            danhSachDanDich.clear();
        }
    }

    private void thuHoiMotVien(DanKeDich vienDan) {
        if (khoDanDich.size() < CauHinhUngDung.SO_DAN_DICH_DU_TRU) khoDanDich.addLast(vienDan);
    }

    private void thuHoiVatPham() {
        if (danhSachVatPham != null) {
            khoVatPham.addAll(danhSachVatPham);
            danhSachVatPham.clear();
        }
    }

    // Giữ lại đạn và hiệu ứng để dùng lại ở lượt sau.
    private void thuHoiDoiTuong() {
        if (danhSachDan != null) {
            khoDanNguoiChoi.addAll(danhSachDan);
            danhSachDan.clear();
        }
        thuHoiDanDich();
        thuHoiVatPham();
        if (danhSachHieuUng != null) {
            khoHieuUng.addAll(danhSachHieuUng);
            danhSachHieuUng.clear();
        }
    }

    private void taoQuai() {
        danhSachQuai.clear();
        thuHoiDanDich();
        lanBanDichTiepTheo = 0;
        chiSoQuaiKeTiep = 0;

        int tong = SO_QUAI_TUNG_CAP[capDo];
        mucTieuTungCap = tong;
        daTrungDonTrongCap = false;
        long hienTai = thoiGianChoiMs();

        // Mỗi hàng tối đa 6 quái.
        int soCot = Math.min(6, tong);
        // Cách ngang 92 px, dọc 72 px.
        int khoangNgang = 92, khoangDoc = 72;
        int xDau = (RONG_SAN - ((soCot - 1) * khoangNgang)) / 2;
        // Hàng đầu ở y = 92 px.
        int yDau = 92;

        for (int i = 0; i < tong; i++) {
            int hang = i / soCot, cot = i % soCot;
            LoaiKeDich kieu = loaiTheoCap(capDo, hang, cot);
            int x = xDau + cot * khoangNgang;
            int y = yDau + hang * khoangDoc;
            KeDich quai = new KeDich(x, y, kieu);

            double heSoTheoCap = Math.min(HE_SO_TOI_DA, 1.0 + (capDo - 1) * TANG_TOC_MOI_CAP);
            quai.apDungTocDoTheoCap(heSoTheoCap);

            int thuTuVaoSan = (tong - 1) / soCot - hang;
            int tuX = x + (hang == 0 ? -24 : hang == 2 ? 24 : 0);
            int tuY = -80 - 50 * thuTuVaoSan;

            if (kieu == LoaiKeDich.CA_NHANH && (cot == 0 || cot == soCot - 1)) {
                tuX = cot == 0 ? -92 : RONG_SAN + 14;
                tuY = y;
            }

            // Vào sân lệch 110 ms mỗi cột và 170 ms mỗi hàng.
            quai.batDauVaoSan(tuX, tuY, hienTai + 110L * cot + 170L * thuTuVaoSan);
            danhSachQuai.add(quai);
        }
    }

    private LoaiKeDich loaiTheoCap(int cap, int hang, int cot) {
        if (cap <= 1) return LoaiKeDich.CA_THUONG;

        // Cấp 1 chỉ có Cá thường. Cấp 2 thêm Cá nhanh mỗi 4 cột. Đổi 4 thành 3 để tăng số Cá nhanh.
        if (cap == 2) return (cot % 4 == 0) ? LoaiKeDich.CA_NHANH : LoaiKeDich.CA_THUONG;

        // Cấp 3 thêm Cá bọc giáp ở hàng đầu mỗi 2 cột. Đổi 2 thành 3 để giảm số cá giáp.
        if (cap == 3) {
            if (hang == 0 && cot % 2 == 0) return LoaiKeDich.CA_BOC_GIAP;
            return cot % 3 == 0 ? LoaiKeDich.CA_NHANH : LoaiKeDich.CA_THUONG;
        }

        // Cấp 4 thêm Cá phun nước ở hàng thứ hai mỗi 2 cột. Tăng 2 lên 3 để bớt cá.
        if (cap == 4) {
            if (hang == 0 && cot % 2 == 0) return LoaiKeDich.CA_BOC_GIAP;
            if (hang == 1 && cot % 2 == 0) return LoaiKeDich.CA_PHUN_NUOC;
            return cot % 3 == 0 ? LoaiKeDich.CA_NHANH : LoaiKeDich.CA_THUONG;
        }

        // Cấp 5 thêm Sứa điện mỗi 3 cột hàng đầu. Đổi 3 thành 2 để tăng số sứa.
        if (cap == 5) {
            if (hang == 0 && cot % 3 == 0) return LoaiKeDich.SUA_DIEN;
            if (hang == 0 || (hang == 1 && cot % 2 == 0)) return LoaiKeDich.CA_BOC_GIAP;
            if (cot % 3 == 0) return LoaiKeDich.CA_PHUN_NUOC;
            return cot % 2 == 0 ? LoaiKeDich.CA_NHANH : LoaiKeDich.CA_THUONG;
        }

        if (hang == 0 && cot % 2 == 0) return LoaiKeDich.SUA_DIEN;
        // Cấp 6–10 có sứa ở cột chẵn hàng đầu. Đổi 8 thành 7 để tăng cá giáp sớm hơn.
        if (hang == 0 || (cap >= 8 && cot % 4 == 0)) return LoaiKeDich.CA_BOC_GIAP;
        if (hang == 1 && cot % 2 == 0) return LoaiKeDich.CA_PHUN_NUOC;
        if (cot % 3 == 0) return LoaiKeDich.CA_NHANH;
        return LoaiKeDich.CA_THUONG;
    }

    private void xuLyPhimGiu(long hienTai) {
        CauHinhDieuKhien cauHinh = CauHinhDieuKhien.layBanDungChung();

        if (!cauHinh.dungChuot()) {
            int dx =
                    (phimDangGiu.contains(cauHinh.layPhimPhai()) ? 1 : 0)
                            - (phimDangGiu.contains(cauHinh.layPhimTrai()) ? 1 : 0);
            int dy =
                    (phimDangGiu.contains(cauHinh.layPhimXuong()) ? 1 : 0)
                            - (phimDangGiu.contains(cauHinh.layPhimLen()) ? 1 : 0);
            nguoiChoi.diChuyenTheoHuong(
                    dx, dy, RONG_SAN, CAO_SAN, CauHinhUngDung.THOI_GIAN_MOI_BUOC_GIAY);
        }

        boolean banBangPhim =
                cauHinh.layPhimBan() != 0 && phimDangGiu.contains(cauHinh.layPhimBan());
        boolean banBangChuot =
                cauHinh.layNutChuotBan() != 0 && nutChuotDangGiu.contains(cauHinh.layNutChuotBan());
        if (cauHinh.dangTuBan() || banBangPhim || banBangChuot || choBan) thuBanDan(hienTai);

        choBan = false;
    }

    private void thuBanDan(long hienTai) {
        if (hienTai - lanBanCuoiMs >= KHOANG_BAN_MS) {
            nguoiChoiBanDan(hienTai);
            lanBanCuoiMs = hienTai;
        }
    }

    private void nguoiChoiBanDan(long hienTai) {
        int px = nguoiChoi.layX(), py = nguoiChoi.layY() + 2;

        boolean danVang = dangDungDanVang && hienTai < hetDanVangLuc;
        int satThuong = danVang ? SAT_THUONG_DAN_VANG : SAT_THUONG_DAN_THUONG;
        // Mức 1 và 2 bắn 1 và 2 viên, mức 3 bắn 3 viên thẳng lên. Đổi 9 thành 6 để viên
        // trái xa tâm hơn.
        int soLanDan = Math.min(SO_LAN_DAN_TOI_DA, capVuKhi);
        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.NGUOI_CHOI_BAN);

        if (soLanDan == 1) danhSachDan.add(layDanNguoiChoi(px + 39, py, satThuong, danVang));
        else if (soLanDan == 2) {
            danhSachDan.add(layDanNguoiChoi(px + 18, py + 7, satThuong, danVang));
            danhSachDan.add(layDanNguoiChoi(px + 60, py + 7, satThuong, danVang));
        } else {
            danhSachDan.add(layDanNguoiChoi(px + 39, py, satThuong, danVang));
            danhSachDan.add(layDanNguoiChoi(px + 9, py + 12, satThuong, danVang));
            danhSachDan.add(layDanNguoiChoi(px + 69, py + 12, satThuong, danVang));
        }
        danhSachHieuUng.add(layHieuUng(px + 39, py, HieuUng.Loai.LOANG_NUOC));
    }

    public void capNhat() {
        if (ketThucVan || dangTamDung || veTrangChinh) return;
        soBuoc++;
        long hienTai = thoiGianChoiMs();
        nguoiChoi.capNhatAnh();
        capNhatHieuLuc(hienTai);
        xuLyPhimGiu(hienTai);

        long batDau = System.nanoTime();
        capNhatDoiTuong(hienTai);
        thoiGianCapNhatNs = System.nanoTime() - batDau;
        batDau = System.nanoTime();
        kiemTraVaCham();
        thoiGianVaChamNs = System.nanoTime() - batDau;
        batDau = System.nanoTime();
        capNhatHieuUng();
        thoiGianHieuUngNs = System.nanoTime() - batDau;
        if (ketThucVan) ghiThanhTuu();
    }

    // Dùng thời gian trong ván để các hiệu ứng dừng đếm khi tạm dừng.
    private void capNhatHieuLuc(long hienTai) {
        if (hienTai >= hetDanVangLuc) dangDungDanVang = false;
        if (hienTai >= hetKhienLuc) soDonChanConLai = 0;
        boolean duocBaoVeHoiSinh = hienTai < hetBaoVeHoiSinhLuc;
        boolean dangCoKhien = hienTai < hetKhienLuc;
        boolean dangTangToc = hienTai < hetTangTocLuc;

        if ((truocCoKhien && !dangCoKhien) || (truocTangToc && !dangTangToc)) {
            QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.HET_KY_NANG);
        }
        truocCoKhien = dangCoKhien;
        truocTangToc = dangTangToc;

        nguoiChoi.datKhien(duocBaoVeHoiSinh || (dangCoKhien && soDonChanConLai > 0));
        nguoiChoi.datChopNhay(duocBaoVeHoiSinh && hienTai < hetChopNhayHoiSinhLuc);
        nguoiChoi.datCaoVang(dangDungDanVang && hienTai < hetDanVangLuc);
        nguoiChoi.datTocDo(
                hienTai < hetTangTocLuc
                        ? CauHinhUngDung.TOC_DO_KHI_TANG_TOC
                        : CauHinhUngDung.TOC_DO_NGUOI_CHOI);
    }

    private void capNhatDoiTuong(long hienTai) {
        for (Iterator<VatPham> duyet = danhSachVatPham.iterator(); duyet.hasNext(); ) {
            VatPham v = duyet.next();
            v.diChuyen(hienTai);
            if (hienTai < hetNamChamLuc) v.hutVe(nguoiChoi, CauHinhUngDung.BAN_KINH_NAM_CHAM);
            if (v.hetManHinh(hienTai)) {
                duyet.remove();
                khoVatPham.addLast(v);
            }
        }

        for (Iterator<KyNangCao> duyet = cacXoayCao.iterator(); duyet.hasNext(); ) {
            KyNangCao k = duyet.next();
            k.diChuyen(nguoiChoi);
            if (k.daXong()) duyet.remove();
        }
        for (Iterator<DanNguoiChoi> duyet = danhSachDan.iterator(); duyet.hasNext(); ) {
            DanNguoiChoi b = duyet.next();
            b.diChuyen();
            if (b.layY() < 0) {
                duyet.remove();
                khoDanNguoiChoi.addLast(b);
            }
        }

        for (KeDich quai : danhSachQuai) quai.diChuyen(nguoiChoi, RONG_SAN, CAO_SAN, hienTai);
        capNhatTanCongQuai(hienTai);

        if (caVua != null) {
            caVua.diChuyen(RONG_SAN);

            if (caVua.coTheTanCong(hienTai) && caVuaTanCong()) caVua.ghiNhanBan(hienTai);
        }

        for (Iterator<KyNangCao> duyetCao = cacXoayCao.iterator(); duyetCao.hasNext(); ) {
            KyNangCao k = duyetCao.next();
            boolean daDungHet = false;
            for (Iterator<KeDich> duyetQuai = danhSachQuai.iterator(); duyetQuai.hasNext(); ) {
                KeDich quai = duyetQuai.next();

                if (trongSan(quai.layVungVaCham())
                        && k.layVungVaCham().intersects(quai.layVungVaCham())) {
                    if (quai.nhanSatThuong(k.laySatThuong())) {
                        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.HA_QUAI);
                        danhSachHieuUng.add(
                                layHieuUng(quai.layX() + 30, quai.layY() + 25, HieuUng.Loai.NO));

                        diem += quai.layLoai().layDiemCoBan() + (capDo - 1) * DIEM_THEM_CAO;
                        soQuaiChet++;
                        roiVatPham(quai);
                        duyetQuai.remove();
                    } else {
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.QUAI_TRUNG_DAN);
                    }
                    daDungHet = true;
                    break;
                }
            }

            if (!daDungHet
                    && coTheBanVua()
                    && k.layVungVaCham().intersects(caVua.layVungVaCham())) {
                danhSachHieuUng.add(layHieuUng(k.layX() + 17, k.layY() + 20, HieuUng.Loai.NO));
                caVua.nhanSatThuong(k.laySatThuong());
                if (caVua.layMau() <= 0) {
                    diem += DIEM_CA_VUA;
                    caVua = null;
                    ketThucChienThang();
                }
                daDungHet = true;
            }
            if (daDungHet) duyetCao.remove();
        }

        for (Iterator<DanKeDich> duyet = danhSachDanDich.iterator(); duyet.hasNext(); ) {
            DanKeDich b = duyet.next();
            b.diChuyen();
            if (b.layY() > CAO_SAN + 30 || b.layX() < -50 || b.layX() > RONG_SAN + 50) {
                duyet.remove();
                thuHoiMotVien(b);
            }
        }
    }

    // Mỗi lượt chọn một quái đã sẵn sàng và còn đủ chỗ cho cả loạt đạn.
    private void capNhatTanCongQuai(long hienTai) {
        if (danhSachQuai.isEmpty() || hienTai < lanBanDichTiepTheo) return;
        int soLuong = danhSachQuai.size();

        int batDau = Math.floorMod(chiSoQuaiKeTiep, soLuong);
        for (int doLech = 0; doLech < soLuong; doLech++) {
            int chiSo = (batDau + doLech) % soLuong;
            KeDich quai = danhSachQuai.get(chiSo);

            if (!quai.coTheTanCong(hienTai, KeDich.thoiGianHoiDon(quai.layLoai(), capDo))) continue;
            if (!quaiBanDan(quai)) continue;
            quai.ghiNhanBan(hienTai);
            chiSoQuaiKeTiep = (chiSo + 1) % soLuong;
            lanBanDichTiepTheo = hienTai + khoangBanQuaiMs(capDo);
            return;
        }
    }

    public static long khoangBanQuaiMs(int capDo) {
        int mucGiam = Math.max(0, capDo - 1) * CauHinhUngDung.MUC_GIAM_KHOANG_BAN_MS;
        return Math.max(
                CauHinhUngDung.KHOANG_BAN_DICH_TOI_THIEU_MS,
                CauHinhUngDung.KHOANG_BAN_DICH_DAU_MS - mucGiam);
    }

    public static int soDanMoiLuotQuai(LoaiKeDich kieu, int capDo) {
        switch (kieu) {
            case CA_THUONG:
                return capDo >= CAP_CA_THUONG_BAN_TOA ? 3 : 1;
            case CA_NHANH:
                return 3;
            case CA_BOC_GIAP:
                return SO_DAN_CA_BOC_GIAP;

            case CA_PHUN_NUOC:
                return capDo >= CAP_PHUN_NUOC_BAN_TOA ? 3 : 1;
            case SUA_DIEN:
                return 3;
            default:
                return 0;
        }
    }

    private boolean conChoChoDanDich(int soVien) {
        return soVien >= 0 && soVien <= SO_DAN_DICH_TOI_DA - danhSachDanDich.size();
    }

    private boolean quaiBanDan(KeDich quai) {
        if (!conChoChoDanDich(soDanMoiLuotQuai(quai.layLoai(), capDo))) return false;
        int x = quai.layX() + 30, y = quai.layY() + 35;
        DanKeDich.LoaiDan kieuDan = quai.layLoai().kieuDan();
        switch (quai.layLoai()) {
            case CA_THUONG:

                // Cá thường bắn thẳng với tốc độ 178 + 5,5 × cấp (px/s).
                danhSachDanDich.add(layDanDich(x, y, 0, 178 + capDo * 5.5, kieuDan));
                // Hai viên phụ lệch 20 px/s mỗi phía.
                if (capDo >= CAP_CA_THUONG_BAN_TOA) {
                    danhSachDanDich.add(layDanDich(x - 12, y, -20, 166 + capDo * 5, kieuDan));
                    danhSachDanDich.add(layDanDich(x + 12, y, 20, 166 + capDo * 5, kieuDan));
                }
                break;
            case CA_NHANH:
                // Cá nhanh bám 55% độ lệch ngang, tối đa 134 px/s.
                double huongNham = Math.clamp((nguoiChoi.layX() + 44 - x) * 0.55, -134, 134);
                // Cá nhanh nhắm 3 viên, viên giữa bay xuống 206 + 4,5 × cấp.
                danhSachDanDich.add(layDanDich(x, y, huongNham, 206 + capDo * 4.5, kieuDan));
                danhSachDanDich.add(layDanDich(x, y, huongNham - 36, 195 + capDo * 4, kieuDan));
                danhSachDanDich.add(layDanDich(x, y, huongNham + 36, 195 + capDo * 4, kieuDan));
                break;
            case CA_BOC_GIAP:

                // Đạn cá giáp bay xuống 180 + 5,4 × cấp.
                for (int i = -SO_DAN_CA_BOC_GIAP / 2; i <= SO_DAN_CA_BOC_GIAP / 2; i++)
                    danhSachDanDich.add(layDanDich(x, y, i * 28.8, 180 + capDo * 5.4, kieuDan));
                break;
            case CA_PHUN_NUOC:
                // Bám 63% độ lệch ngang, tối đa 135 px/s. G
                double huongPhun = Math.clamp((nguoiChoi.layX() + 44 - x) * 0.5, -135, 135);
                // Cá phun nước nhắm chiến cơ với tốc độ dọc 207 + 4,5 × cấp.
                danhSachDanDich.add(layDanDich(x, y, huongPhun, 207 + capDo * 4.5, kieuDan));
                // Hai tia phụ lệch 22 px/s mỗi phía.
                if (capDo >= CAP_PHUN_NUOC_BAN_TOA) {
                    danhSachDanDich.add(
                            layDanDich(x - 14, y, huongPhun - 22, 192 + capDo * 4, kieuDan));
                    danhSachDanDich.add(
                            layDanDich(x + 14, y, huongPhun + 22, 192 + capDo * 4, kieuDan));
                }
                break;
            case SUA_DIEN:
                for (int i = 0; i < 3; i++) {
                    // Sứa bắn 3 hướng cách nhau 2,094 radian.
                    double goc = i * 2.094 + quai.layX() * .01;
                    danhSachDanDich.add(
                            layDanDich(
                                    x,
                                    y,
                                    Math.cos(goc) * 100,
                                    164 + Math.sin(goc) * 42 + capDo * 3.4,
                                    kieuDan));
                }
                break;
            default:
                break;
        }
        return true;
    }

    public static int soDanLuoi() {
        return LUOI_DAN_VUA.size();
    }

    private CaVuaBienSau.DonTanCong chieuCaVua() {
        return CaVuaBienSau.chonDon(caVua.layGiaiDoanTanCong(), chiSoChieuVua);
    }

    private int soDanCaVua() {
        var chieu = chieuCaVua();
        return chieu == CaVuaBienSau.DonTanCong.LUOI ? soDanLuoi() : chieu.soVien;
    }

    private boolean caVuaTanCong() {
        if (!conChoChoDanDich(soDanCaVua())) return false;
        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.VUA_TAN_CONG);
        int x = caVua.layTamX(), y = caVua.layDay();
        var chieu = chieuCaVua();
        switch (chieu) {
            // Nhắm nửa khoảng cách ngang.
            case THANG, THANG_TOA -> {
                double huongNham =
                        Math.clamp(
                                (nguoiChoi.layX() + 44 - x) * 0.5,
                                -CaVuaBienSau.GIOI_HAN_NHAM_THANG,
                                CaVuaBienSau.GIOI_HAN_NHAM_THANG);
                danhSachDanDich.add(
                        layDanDich(x, y, huongNham, CaVuaBienSau.TOC_DO_THANG, chieu.kieuDan));
                if (chieu == CaVuaBienSau.DonTanCong.THANG_TOA) {
                    for (int i = -CaVuaBienSau.SO_DAN_TOA_MOI_BEN;
                            i <= CaVuaBienSau.SO_DAN_TOA_MOI_BEN;
                            i++) {
                        danhSachDanDich.add(
                                layDanDich(
                                        x + i * 10,
                                        y,
                                        i * CaVuaBienSau.TOC_DO_NGANG_TOA,
                                        CaVuaBienSau.TOC_DO_DOC_TOA,
                                        DanKeDich.LoaiDan.VUA_BAN_TOA));
                    }
                }
            }
            case XOAN_OC -> banBaoDanXoanOc(x, y, chieu.kieuDan);
            case MUA -> banMuaDan(x, y, chieu.kieuDan);
            case LUOI -> banLuoiDan(chieu.kieuDan);
        }

        chiSoChieuVua++;
        return true;
    }

    // Hai vòng ngược chiều cách 45 độ mỗi viên.
    private void banBaoDanXoanOc(int x, int y, DanKeDich.LoaiDan kieuDan) {
        for (int i = 0; i < CaVuaBienSau.SO_DAN_MOI_VONG; i++) {
            double gocBan = Math.toRadians(i * 45 + chiSoChieuVua * 12);
            double tocDo = CaVuaBienSau.TOC_DO_XOAN_NGOAI;
            danhSachDanDich.add(
                    layDanDich(x, y, Math.cos(gocBan) * tocDo, Math.sin(gocBan) * tocDo, kieuDan));
        }

        for (int i = 0; i < CaVuaBienSau.SO_DAN_MOI_VONG; i++) {
            double gocBan = -Math.toRadians(i * 45 + chiSoChieuVua * 12);
            double tocDo = CaVuaBienSau.TOC_DO_XOAN_TRONG;
            danhSachDanDich.add(
                    layDanDich(x, y, Math.cos(gocBan) * tocDo, Math.sin(gocBan) * tocDo, kieuDan));
        }
    }

    // Khóa vị trí chiến cơ lúc bắn.
    // Mỗi đợt có 3 viên.
    private void banMuaDan(int x, int y, DanKeDich.LoaiDan kieuDan) {
        int xMucTieu = nguoiChoi.layX() + 44;
        for (int dot = 0; dot < CaVuaBienSau.SO_DOT_MUA; dot++) {
            int lechX = (dot == 0 ? -28 : 28);
            double dx =
                    Math.clamp(
                            (xMucTieu + lechX - x) * 0.36,
                            -CaVuaBienSau.GIOI_HAN_NHAM_MUA,
                            CaVuaBienSau.GIOI_HAN_NHAM_MUA);
            danhSachDanDich.add(
                    layDanDich(xMucTieu + lechX, y, dx, CaVuaBienSau.TOC_DO_MUA, kieuDan));
            danhSachDanDich.add(
                    layDanDich(
                            xMucTieu - 58 + lechX,
                            y,
                            dx * CaVuaBienSau.HE_SO_MUA_BEN,
                            CaVuaBienSau.TOC_DO_MUA_BEN,
                            kieuDan));
            danhSachDanDich.add(
                    layDanDich(
                            xMucTieu + 58 + lechX,
                            y,
                            dx * CaVuaBienSau.HE_SO_MUA_BEN,
                            CaVuaBienSau.TOC_DO_MUA_BEN,
                            kieuDan));
        }
    }

    // Bắn thẳng xuống từng điểm trên lưới, chừa lối tránh ở giữa.
    private void banLuoiDan(DanKeDich.LoaiDan kieuDan) {
        for (DiemBanLuoi diemBan : LUOI_DAN_VUA) {
            danhSachDanDich.add(
                    layDanDich(diemBan.x(), diemBan.y(), 0, kieuDan.tocDoToiDa(), kieuDan));
        }
    }

    // Mỗi viên chỉ gây sát thương cho mục tiêu đầu tiên nó chạm.
    private void kiemTraVaCham() {
        for (Iterator<DanNguoiChoi> duyetDan = danhSachDan.iterator(); duyetDan.hasNext(); ) {
            DanNguoiChoi b = duyetDan.next();
            boolean trung = false;
            for (Iterator<KeDich> duyetQuai = danhSachQuai.iterator(); duyetQuai.hasNext(); ) {
                KeDich quai = duyetQuai.next();

                if (trongSan(quai.layVungVaCham())
                        && b.layVungVaCham().intersects(quai.layVungVaCham())) {
                    duyetDan.remove();
                    khoDanNguoiChoi.addLast(b);
                    trung = true;
                    boolean daChet = quai.nhanSatThuong(b.laySatThuong());
                    danhSachHieuUng.add(
                            layHieuUng(
                                    quai.layX() + 30,
                                    quai.layY() + 25,
                                    daChet ? HieuUng.Loai.NO : HieuUng.Loai.LOANG_NUOC));

                    if (daChet) {
                        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.HA_QUAI);
                        soQuaiChet++;
                        duyetQuai.remove();
                        roiVatPham(quai);

                        diem += quai.layLoai().layDiemCoBan() + (capDo - 1) * DIEM_THEM_DAN;
                    } else {
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.QUAI_TRUNG_DAN);
                    }
                    break;
                }
            }

            if (!trung && coTheBanVua() && b.layVungVaCham().intersects(caVua.layVungVaCham())) {
                duyetDan.remove();
                khoDanNguoiChoi.addLast(b);
                danhSachHieuUng.add(
                        layHieuUng(caVua.layTamX(), caVua.layDay() - 20, HieuUng.Loai.NO));
                if (caVua.nhanSatThuong(b.laySatThuong())) {
                    danhSachHieuUng.add(
                            layHieuUng(caVua.layTamX(), caVua.layDay() - 20, HieuUng.Loai.NO));
                    diem += DIEM_CA_VUA;
                    caVua = null;
                    ketThucChienThang();
                }
            }
        }

        for (Iterator<DanKeDich> duyet = danhSachDanDich.iterator(); duyet.hasNext(); ) {
            DanKeDich b = duyet.next();

            if (b.layVungVaCham().intersects(nguoiChoi.layVungVaCham())) {
                duyet.remove();
                thuHoiMotVien(b);
                if (thoiGianChoiMs() < hetBatTuLuc) {
                    continue;
                }
                if (soDonChanConLai > 0) {
                    soDonChanConLai--;
                    capNhatHieuLuc(thoiGianChoiMs());
                    danhSachHieuUng.add(
                            layHieuUng(
                                    nguoiChoi.layX() + 44,
                                    nguoiChoi.layY() + 30,
                                    HieuUng.Loai.DIEN));
                    continue;
                }
                danhSachHieuUng.add(
                        layHieuUng(nguoiChoi.layX() + 44, nguoiChoi.layY() + 30, HieuUng.Loai.NO));
                matMang();
                break;
            }
        }

        if (coTheBanVua()
                && caVua.layVungVaCham().intersects(nguoiChoi.layVungVaCham())
                && thoiGianChoiMs() >= hetBatTuLuc) {
            if (soDonChanConLai > 0) {
                soDonChanConLai--;
                capNhatHieuLuc(thoiGianChoiMs());
                danhSachHieuUng.add(
                        layHieuUng(
                                nguoiChoi.layX() + 44, nguoiChoi.layY() + 30, HieuUng.Loai.DIEN));
            } else matMang();
        }

        for (Iterator<VatPham> duyet = danhSachVatPham.iterator(); duyet.hasNext(); ) {
            VatPham v = duyet.next();
            if (v.layVungVaCham().intersects(nguoiChoi.layVungVaCham())) {
                soDoDaNhat++;
                switch (v.layLoai()) {
                    // Nhặt nâng đạn tăng 1 mức.
                    case NANG_CAP:
                        capVuKhi = Math.min(SO_LAN_DAN_TOI_DA, capVuKhi + 1);
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_NANG_CAP);
                        break;

                    // Khiên, Tăng tốc, Cào và Tim đều cộng 1 lượt hoặc mạng.
                    case KHIEN:
                        luotKyNang[0]++;
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_NANG_CAP);
                        break;

                    case TANG_TOC:
                        luotKyNang[1]++;
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_NANG_CAP);
                        break;

                    case CAO:
                        luotKyNang[2]++;
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_NANG_CAP);
                        break;

                    case THEM_MANG:
                        soMang++;
                        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_TIM);
                        break;
                    // Sao tăng 1 mức đạn và bật đạn vàng.
                    case NGOI_SAO:
                        capVuKhi = Math.min(SO_LAN_DAN_TOI_DA, capVuKhi + 1);
                        kichHoatDanVang(thoiGianChoiMs());
                        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_SAO);
                        break;

                    // Nhặt lại Nam châm tính lại 60 giây từ đầu.
                    case NAM_CHAM:
                        hetNamChamLuc = thoiGianChoiMs() + CauHinhUngDung.THOI_GIAN_NAM_CHAM_MS;
                        QuanLyAmThanh.layBanDungChung()
                                .phatHieuUng(QuanLyAmThanh.AmThanh.NHAT_NAM_CHAM);
                        break;
                }
                danhSachHieuUng.add(
                        layHieuUng(
                                nguoiChoi.layX() + 44,
                                nguoiChoi.layY() + 30,
                                VatPham.HIEU_UNG_NHAT));
                duyet.remove();
                khoVatPham.addLast(v);
            }
        }

        if (!ketThucVan && danhSachQuai.isEmpty() && caVua == null) {
            if (capDo < CauHinhUngDung.TONG_SO_CAP) {
                if (!daTrungDonTrongCap) soCapNguyenVen++;

                // Báo qua cấp trong 1600 ms.
                hanThongBaoCap = thoiGianChoiMs() + 1600;

                capDo++;
                diem += capDo * DIEM_QUA_CAP;
                taoQuai();
            } else if (!daHienCaVua) {
                daHienCaVua = true;
                thuHoiVatPham();
                thuHoiDanDich();
                caVua = new CaVuaBienSau();
                QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.VUA_XUAT_HIEN);
                QuanLyAmThanh.layBanDungChung().phatNhac(QuanLyAmThanh.AmThanh.NHAC_CA_VUA);
            }
        }
    }

    private static boolean trongSan(java.awt.Rectangle vungVaCham) {
        return vungVaCham.intersects(0, 0, RONG_SAN, CAO_SAN);
    }

    private boolean coTheBanVua() {
        return caVua != null && !caVua.dangVaoSan();
    }

    private void capNhatHieuUng() {
        for (Iterator<HieuUng> duyet = danhSachHieuUng.iterator(); duyet.hasNext(); ) {
            HieuUng hieuUng = duyet.next();
            hieuUng.capNhat();
            if (hieuUng.daXong()) {
                duyet.remove();
                khoHieuUng.addLast(hieuUng);
            }
        }
    }

    private void matMang() {
        daTrungDonTrongCap = true;
        long hienTai = thoiGianChoiMs();
        if (hienTai < hetBatTuLuc || ketThucVan) return;

        // Mỗi đòn vượt qua khiên và bảo vệ tính một lần trúng.
        soLanTrungDon++;
        if (soLanTrungDon >= SO_DON_MAT_MANG) {
            soMang--;
            soLanTrungDon = 0;

            soLanChet++;

            // Cứ mất 2 mạng thì giảm 1 mức đạn.
            if (soLanChet % 2 == 0) {
                capVuKhi = Math.max(1, capVuKhi - 1);
            }

            hetBatTuLuc = hienTai + CauHinhUngDung.THOI_GIAN_BAO_VE_HOI_SINH_MS;
            hetBaoVeHoiSinhLuc = hienTai + CauHinhUngDung.THOI_GIAN_BAO_VE_HOI_SINH_MS;
            hetChopNhayHoiSinhLuc = hienTai + CHOP_HOI_SINH_MS;
            nguoiChoi.hoiSinh(RONG_SAN, CAO_SAN);

            if (giaoDien != null && soMang > 0) giaoDien.dongBoChuotSauHoiSinh();
            capNhatHieuLuc(hienTai);

            if (soMang <= 0) ketThucVan(false);
        } else {
            hetBatTuLuc = hienTai + CauHinhUngDung.THOI_GIAN_BAT_TU_MS;
        }
    }

    private void kichHoatDanVang(long hienTai) {
        dangDungDanVang = true;
        hetDanVangLuc = hienTai + THOI_GIAN_DAN_VANG_MS;
    }

    private void ketThucChienThang() {
        ketThucVan(true);
    }

    private void ketThucVan(boolean thang) {
        if (ketThucVan) return;
        ketThucVan = true;
        chienThang = thang;
        if (thang) {
            QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.HA_VUA);
            QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.CHIEN_THANG);
            QuanLyAmThanh.layBanDungChung().dungNhac();
        } else {
            QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.HET_VAN);
            QuanLyAmThanh.layBanDungChung().dungNhac();
        }

        if (!daKiemTraDiem) {
            daKiemTraDiem = true;
            kiemTraDiemCao();
        }
    }

    // Mỗi quái bị hạ chỉ được xét rơi đồ một lần.
    private void roiVatPham(KeDich quai) {
        soLanGoiRoiVatPham++;

        double r = Math.random();
        VatPham.Loai loai = chonLoaiVatPham(r, capDo);
        if (loai != null) {
            danhSachVatPham.add(layVatPham(quai.layX(), quai.layY(), loai));
            soVatPhamDuocTao++;
        }
        CauHinhUngDung.ghiNhatKy(
                "Rơi đồ, số ngẫu nhiên="
                        + r
                        + ", cấp="
                        + capDo
                        + ", vật phẩm="
                        + loai
                        + ", đang có="
                        + danhSachVatPham.size());
    }

    // Tính một lần theo số thập phân để giữ đúng cả các mốc 0.202 và 0.242.
    private static final double[] NGUONG_ROI = tinhNguongRoi();

    private static double[] tinhNguongRoi() {
        double[] tyLe = {
            TY_LE_ROI_TIM,
            TY_LE_ROI_KHIEN,
            TY_LE_ROI_TANG_TOC,
            TY_LE_ROI_CAO,
            TY_LE_ROI_SAO,
            TY_LE_ROI_NAM_CHAM,
            TY_LE_ROI_NANG_DAN
        };
        double[] nguong = new double[tyLe.length];
        java.math.BigDecimal tong = java.math.BigDecimal.ZERO;
        for (int i = 0; i < tyLe.length; i++) {
            if (!Double.isFinite(tyLe[i]) || tyLe[i] < 0) {
                throw new IllegalArgumentException("Tỷ lệ rơi phải là số hữu hạn không âm.");
            }
            tong = tong.add(java.math.BigDecimal.valueOf(tyLe[i]));
            if (tong.compareTo(java.math.BigDecimal.valueOf(100)) > 0) {
                throw new IllegalArgumentException("Tổng tỷ lệ rơi vượt quá 100%.");
            }
            nguong[i] = tong.movePointLeft(2).doubleValue();
        }
        return nguong;
    }

    public static VatPham.Loai chonLoaiVatPham(double r, int capDo) {
        if (r < NGUONG_ROI[0]) return VatPham.Loai.THEM_MANG;
        if (r < NGUONG_ROI[1]) return VatPham.Loai.KHIEN;
        if (r < NGUONG_ROI[2]) return VatPham.Loai.TANG_TOC;
        if (r < NGUONG_ROI[3]) return VatPham.Loai.CAO;
        // Trước cấp 5, trúng khoảng của Sao thì không rơi gì.
        if (r < NGUONG_ROI[4]) {
            return capDo >= CAP_BAT_DAU_ROI_SAO && capDo <= TONG_SO_CAP
                    ? VatPham.Loai.NGOI_SAO
                    : null;
        }
        if (r < NGUONG_ROI[5]) return VatPham.Loai.NAM_CHAM;
        if (r < NGUONG_ROI[6]) return VatPham.Loai.NANG_CAP;
        return null;
    }

    private void kiemTraDiemCao() {
        if (giaoDien != null && khoDiemCao.duDieuKien(diem)) giaoDien.hienNhapDiemCao(diem, capDo);
    }

    public void khiGuiDiemCao(String tenNguoiChoi, int diem, int capDo) {
        if (khoDiemCao.luuDiemCao(tenNguoiChoi, diem, capDo)) giaoDien.baoLuuThanhCong();
        else giaoDien.baoLoiLuuDiem();
    }

    public void kichHoatKyNang(int kyNang) {
        if (dangTamDung || ketThucVan || kyNang < 1 || kyNang > 3) return;

        long hienTai = thoiGianChoiMs();
        int i = kyNang - 1;
        if (luotKyNang[i] <= 0 || hienTai < hoiXongLuc[i]) return;
        luotKyNang[i]--;
        soLanDungKyNang++;
        switch (kyNang) {
            case 1:
                soDonChanConLai = SO_DON_KHIEN_CHAN;
                hetKhienLuc = hienTai + THOI_GIAN_KHIEN_MS;

                hoiXongLuc[i] = hienTai + HOI_CHIEU_KHIEN_MS;
                danhSachHieuUng.add(
                        layHieuUng(nguoiChoi.layX() + 39, nguoiChoi.layY() + 30, HIEU_UNG_KHIEN));
                QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.BAT_KHIEN);
                break;

            case 2:
                hetTangTocLuc = hienTai + CauHinhUngDung.THOI_GIAN_TANG_TOC_MS;
                hoiXongLuc[i] =
                        hienTai + CauHinhUngDung.THOI_GIAN_TANG_TOC_MS + HOI_CHIEU_TANG_TOC_MS;
                danhSachHieuUng.add(
                        layHieuUng(
                                nguoiChoi.layX() + 39, nguoiChoi.layY() + 30, HIEU_UNG_TANG_TOC));
                QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.BAT_TANG_TOC);
                break;

            case 3:
                hoiXongLuc[i] = hienTai + HOI_CHIEU_CAO_MS;
                cacXoayCao.add(
                        new KyNangCao(nguoiChoi.layX() + 3, nguoiChoi.layY() - 8, 0, nguoiChoi));
                danhSachHieuUng.add(
                        layHieuUng(nguoiChoi.layX() + 39, nguoiChoi.layY() + 18, HIEU_UNG_CAO));
                QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.DUNG_CAO);
                break;
        }
        capNhatHieuLuc(hienTai);
    }

    public int layLuotKyNang(int kyNang) {
        return kyNang < 1 || kyNang > 3 ? 0 : luotKyNang[kyNang - 1];
    }

    public long layThoiGianHoiConLai(int kyNang) {
        if (kyNang < 1 || kyNang > 3) return 0;
        long hienTai = thoiGianChoiMs();

        if (kyNang == 2 && hienTai < hetTangTocLuc) return 0;
        return Math.max(0, hoiXongLuc[kyNang - 1] - hienTai);
    }

    public boolean sanSang(int kyNang) {
        return kyNang >= 1
                && kyNang <= 3
                && luotKyNang[kyNang - 1] > 0
                && !(kyNang == 2 && conTangToc())
                && layThoiGianHoiConLai(kyNang) == 0;
    }

    public void khiNhanPhim(int maPhim) {
        boolean lanNhanDau = phimDangGiu.add(maPhim);
        if (ketThucVan) {
            if (maPhim == KeyEvent.VK_R) choiLai();
            else if (maPhim == KeyEvent.VK_M) khiVeTrangChinh();
        } else {
            CauHinhDieuKhien cauHinh = CauHinhDieuKhien.layBanDungChung();
            if (maPhim == cauHinh.layPhimKhien()) kichHoatKyNang(1);
            else if (maPhim == cauHinh.layPhimTangToc()) kichHoatKyNang(2);
            else if (maPhim == cauHinh.layPhimCao()) kichHoatKyNang(3);
            else if (lanNhanDau && (maPhim == KeyEvent.VK_P || maPhim == KeyEvent.VK_ESCAPE))
                chuyenTamDung();
        }
    }

    public void khiThaPhim(int maPhim) {
        phimDangGiu.remove(maPhim);
    }

    public void khiNhanChuot(int nut) {
        nutChuotDangGiu.add(nut);
        CauHinhDieuKhien cauHinh = CauHinhDieuKhien.layBanDungChung();
        if (!dangTamDung && !ketThucVan && cauHinh.layNutChuotBan() == nut) choBan = true;
    }

    public void khiThaChuot(int nut) {
        nutChuotDangGiu.remove(nut);
    }

    public boolean datViTriChuot(double x, double y) {
        if (dangTamDung
                || ketThucVan
                || veTrangChinh
                || !CauHinhDieuKhien.layBanDungChung().dungChuot()) return false;
        nguoiChoi.datTam(x, y, RONG_SAN, CAO_SAN);
        return true;
    }

    public void chuyenTamDung() {
        if (ketThucVan || veTrangChinh) return;

        dangTamDung = !dangTamDung;
        choBan = false;
    }

    public boolean dangCanhBaoVua() {
        return coTheBanVua()
                && !ketThucVan
                && soDanCaVua() >= SO_DAN_CAN_CANH_BAO
                && caVua.thoiGianChoBanMs(thoiGianChoiMs()) <= CANH_BAO_VUA_MS;
    }

    public List<DiemBanLuoi> layCanhBaoLuoi() {
        return dangCanhBaoVua()
                        && chieuCaVua() == CaVuaBienSau.DonTanCong.LUOI
                        && conChoChoDanDich(LUOI_DAN_VUA.size())
                ? LUOI_DAN_VUA
                : List.of();
    }

    public boolean hienThongBaoCap() {
        return thoiGianChoiMs() < hanThongBaoCap;
    }

    public int layMucTieuCap() {
        return mucTieuTungCap;
    }

    public int laySoMucTieuDaHa() {
        return mucTieuTungCap - danhSachQuai.size();
    }

    public int laySoDoDaNhat() {
        return soDoDaNhat;
    }

    public int laySoLanDungKyNang() {
        return soLanDungKyNang;
    }

    public int layKyLucCaNhan() {
        return kyLucCaNhan;
    }

    public long laySoGiayChoi() {
        return soBuoc / CauHinhUngDung.SO_BUOC_MOI_GIAY;
    }

    public long thoiGianHutConLaiMs() {
        return Math.max(0, hetNamChamLuc - thoiGianChoiMs());
    }

    public boolean dangDungKyNang(int kyNang) {
        return switch (kyNang) {
            case 1 -> conKhien();
            case 2 -> conTangToc();
            case 3 -> !cacXoayCao.isEmpty();
            default -> false;
        };
    }

    public void khiVeTrangChinh() {
        ghiThanhTuu();
        veTrangChinh = true;
        dangTamDung = false;
        boGiuPhimVaChuot();
    }

    public void boGiuPhimVaChuot() {
        phimDangGiu.clear();
        nutChuotDangGiu.clear();
        choBan = false;
    }

    public void ghiThanhTuu() {
        if (daGhiThanhTuu || (!ketThucVan && soQuaiChet == 0 && soDoDaNhat == 0)) return;
        try {
            int soCapKhongTrungDon = soCapNguyenVen + (chienThang && !daTrungDonTrongCap ? 1 : 0);
            kyLucCaNhan =
                    KhoThanhTuu.ghiVan(
                            soQuaiChet,
                            soDoDaNhat,
                            chienThang,
                            soCapKhongTrungDon,
                            chienThang && soMang == 1,
                            diem);
            daGhiThanhTuu = true;

        } catch (java.sql.SQLException loi) {
            System.err.println("Không thể lưu thành tựu: " + loi.getMessage());
        }
    }

    public boolean dangTamDung() {
        return dangTamDung;
    }

    public boolean canVeTrangChinh() {
        return veTrangChinh;
    }

    public void huyVeTrangChinh() {
        veTrangChinh = false;
    }

    public NguoiChoi layNguoiChoi() {
        return nguoiChoi;
    }

    public ArrayList<DanNguoiChoi> layDanhSachDan() {
        return danhSachDan;
    }

    public ArrayList<KeDich> layDanhSachQuai() {
        return danhSachQuai;
    }

    public ArrayList<DanKeDich> layDanDichDangBay() {
        return danhSachDanDich;
    }

    public ArrayList<VatPham> layDanhSachVatPham() {
        return danhSachVatPham;
    }

    public ArrayList<HieuUng> layDanhSachHieuUng() {
        return danhSachHieuUng;
    }

    public ArrayList<KyNangCao> layCacXoayCao() {
        return cacXoayCao;
    }

    public List<DiemCao> layBangDiem() {
        return khoDiemCao.layDiemCao();
    }

    public int laySoQuaiChet() {
        return soQuaiChet;
    }

    public int laySoLanXetRoiDo() {
        return soLanGoiRoiVatPham;
    }

    public int laySoVatPhamDaTao() {
        return soVatPhamDuocTao;
    }

    public int layCapVuKhi() {
        return capVuKhi;
    }

    public int layDiem() {
        return diem;
    }

    public int layCapDo() {
        return capDo;
    }

    public int laySoMang() {
        return soMang;
    }

    public int laySoLanTrungDon() {
        return soLanTrungDon;
    }

    public long thoiGianBaoVeConLaiMs() {
        return ketThucVan ? 0 : Math.max(0L, hetBaoVeHoiSinhLuc - thoiGianChoiMs());
    }

    public boolean daKetThuc() {
        return ketThucVan;
    }

    public boolean daChienThang() {
        return chienThang;
    }

    public boolean conKhien() {
        return soDonChanConLai > 0 && thoiGianChoiMs() < hetKhienLuc;
    }

    public boolean conTangToc() {
        return thoiGianChoiMs() < hetTangTocLuc;
    }

    public boolean conDanVang() {
        return dangDungDanVang && thoiGianChoiMs() < hetDanVangLuc;
    }

    public long thoiGianDanVangConLaiMs() {
        return conDanVang() ? Math.max(0L, hetDanVangLuc - thoiGianChoiMs()) : 0L;
    }

    public int laySoLanChet() {
        return soLanChet;
    }

    public CaVuaBienSau layCaVua() {
        return caVua;
    }

    public long layThoiGianCapNhatNs() {
        return thoiGianCapNhatNs;
    }

    public long layThoiGianVaChamNs() {
        return thoiGianVaChamNs;
    }

    public long layThoiGianHieuUngNs() {
        return thoiGianHieuUngNs;
    }
}
