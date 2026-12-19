// Đọc và lưu phím điều khiển, âm lượng và chất lượng hình ảnh.
package vn.daichienbiensau.dieukhien;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

public final class CauHinhDieuKhien {
    public enum ChatLuong {
        THAP("THẤP", 6, 8, 1),
        TRUNG_BINH("TRUNG BÌNH", 11, 16, 2),
        CAO("CAO", 16, 24, 3);
        public final String nhan;

        public final int bongBong, sinhVatPhuDu, tiaSang;

        ChatLuong(String nhan, int bongBong, int sinhVatPhuDu, int tiaSang) {
            this.nhan = nhan;
            this.bongBong = bongBong;
            this.sinhVatPhuDu = sinhVatPhuDu;
            this.tiaSang = tiaSang;
        }
    }

    public enum ThaoTac {
        LEN,
        XUONG,
        TRAI,
        PHAI,
        BAN,
        KHIEN,
        TANG_TOC,
        CAO
    }

    private static final CauHinhDieuKhien BAN_DUNG_CHUNG = new CauHinhDieuKhien();
    private int len = KeyEvent.VK_UP;
    private int xuong = KeyEvent.VK_DOWN;
    private int trai = KeyEvent.VK_LEFT;
    private int phai = KeyEvent.VK_RIGHT;
    private int ban = KeyEvent.VK_SPACE;
    private int nutChuotBan;
    private int khien = KeyEvent.VK_Q;
    private int phimTangToc = KeyEvent.VK_W;
    private int cao = KeyEvent.VK_E;
    private boolean tuBan;
    private boolean diChuyenBangChuot;

    private volatile boolean batAmThanh = true;

    private volatile int amLuongNhac = 50;

    private volatile int amLuongHieuUng = 80;
    private boolean cauHinhLoi;
    private ChatLuong chatLuong = ChatLuong.CAO;

    private CauHinhDieuKhien() {
        doc();
    }

    public static CauHinhDieuKhien layBanDungChung() {
        return BAN_DUNG_CHUNG;
    }

    private Path tepCauHinh() {
        String duLieuUngDung = System.getenv("APPDATA");

        Path thuMuc =
                duLieuUngDung == null || duLieuUngDung.isBlank()
                        ? Path.of(System.getProperty("user.home"), ".dai-chien-bien-sau")
                        : Path.of(duLieuUngDung, "DaiChienBienSau");
        try {
            Files.createDirectories(thuMuc);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        return thuMuc.resolve("controls.properties");
    }

    private void doc() {
        Properties thuocTinh = new Properties();
        cauHinhLoi = false;

        try (InputStream dauVao = Files.newInputStream(tepCauHinh())) {
            thuocTinh.load(dauVao);
        } catch (NoSuchFileException e) {
            return;
        } catch (IOException e) {
            System.err.println("Không thể đọc cấu hình điều khiển: " + e.getMessage());
            return;
        }

        len = docPhim(thuocTinh, "up", len);
        xuong = docPhim(thuocTinh, "down", xuong);
        trai = docPhim(thuocTinh, "left", trai);
        phai = docPhim(thuocTinh, "right", phai);
        int nutChuotDaLuu = docSoNguyen(thuocTinh, "shootMouseButton", nutChuotBan);

        if (nutChuotDaLuu == 0 || nutChuotDaLuu == 1 || nutChuotDaLuu == 3) {
            nutChuotBan = nutChuotDaLuu;
        } else {
            System.err.println("Bỏ qua nút chuột điều khiển không hợp lệ: " + nutChuotDaLuu);
            cauHinhLoi = true;
            nutChuotBan = 0;
        }

        ban = nutChuotBan != 0 ? 0 : docPhim(thuocTinh, "shoot", ban);
        khien = docPhim(thuocTinh, "shield", khien);
        phimTangToc = docPhim(thuocTinh, "speed", phimTangToc);
        cao = docPhim(thuocTinh, "claw", cao);
        if (ban == 0 && nutChuotBan == 0) ban = KeyEvent.VK_SPACE;

        tuBan = docBatTat(thuocTinh, "autoShoot", tuBan);
        diChuyenBangChuot = docBatTat(thuocTinh, "mouseMovement", diChuyenBangChuot);
        batAmThanh = docBatTat(thuocTinh, "audioEnabled", batAmThanh);
        amLuongNhac = docAmLuong(thuocTinh, "musicVolume", amLuongNhac);
        amLuongHieuUng = docAmLuong(thuocTinh, "effectsVolume", amLuongHieuUng);
        try {
            chatLuong =
                    ChatLuong.valueOf(
                            thuocTinh.getProperty("graphicsQuality", ChatLuong.CAO.name()));
        } catch (IllegalArgumentException e) {
            cauHinhLoi = true;
        }

        if (chuanHoaPhim()) cauHinhLoi = true;
        if (cauHinhLoi) {
            System.err.println(
                    "Cấu hình điều khiển có dữ liệu không hợp lệ; đã khôi phục các giá trị hợp lệ.");
            luu();
        }
    }

    private int docPhim(Properties thuocTinh, String ten, int macDinh) {
        int giaTri = docSoNguyen(thuocTinh, ten, macDinh);
        if (!phimHopLe(giaTri)) {
            cauHinhLoi = true;
            return macDinh;
        }
        return giaTri;
    }

    private boolean phimHopLe(int maPhim) {
        return maPhim > 0 && maPhim <= KeyEvent.KEY_LAST && maPhim != KeyEvent.VK_ESCAPE;
    }

    private boolean docBatTat(Properties thuocTinh, String ten, boolean macDinh) {
        String giaTri = thuocTinh.getProperty(ten);
        if (giaTri == null) return macDinh;
        if ("true".equalsIgnoreCase(giaTri)) return true;
        if ("false".equalsIgnoreCase(giaTri)) return false;
        System.err.println(
                "Bỏ qua giá trị cấu hình điều khiển không hợp lệ (" + ten + "): " + giaTri);
        cauHinhLoi = true;
        return macDinh;
    }

    private int docSoNguyen(Properties thuocTinh, String ten, int macDinh) {
        String giaTri = thuocTinh.getProperty(ten);
        if (giaTri == null) return macDinh;
        try {
            return Integer.parseInt(giaTri);

        } catch (NumberFormatException e) {
            System.err.println(
                    "Bỏ qua giá trị cấu hình điều khiển không hợp lệ (" + ten + "): " + giaTri);
            cauHinhLoi = true;
            return macDinh;
        }
    }

    private int docAmLuong(Properties thuocTinh, String ten, int macDinh) {
        int giaTri = docSoNguyen(thuocTinh, ten, macDinh);
        if (giaTri < 0 || giaTri > 100) {
            cauHinhLoi = true;
            System.err.println("Bỏ qua âm lượng cấu hình không hợp lệ (" + ten + "): " + giaTri);
            return macDinh;
        }
        return giaTri;
    }

    private boolean chuanHoaPhim() {
        ThaoTac[] cacThaoTac = {
            ThaoTac.LEN,
            ThaoTac.XUONG,
            ThaoTac.TRAI,
            ThaoTac.PHAI,
            ThaoTac.BAN,
            ThaoTac.KHIEN,
            ThaoTac.TANG_TOC,
            ThaoTac.CAO
        };
        int[] phimMacDinh = {
            KeyEvent.VK_UP,
            KeyEvent.VK_DOWN,
            KeyEvent.VK_LEFT,
            KeyEvent.VK_RIGHT,
            KeyEvent.VK_SPACE,
            KeyEvent.VK_Q,
            KeyEvent.VK_W,
            KeyEvent.VK_E
        };
        Set<Integer> daDung = new HashSet<>();
        boolean daDoi = false;

        for (int i = 0; i < cacThaoTac.length; i++) {
            int phim = layPhim(cacThaoTac[i]);
            if (phim == 0) continue;
            if (daDung.contains(phim) || !phimHopLe(phim)) {
                int phimThayThe =
                        phimHopLe(phimMacDinh[i]) && !daDung.contains(phimMacDinh[i])
                                ? phimMacDinh[i]
                                : timPhimTrong(daDung);
                String tenThaoTacTrung = tenThaoTac(cacThaoTac[i]);
                System.err.println(
                        "Phát hiện phím điều khiển trùng/xấu ở "
                                + tenThaoTacTrung
                                + "; đã thay bằng "
                                + KeyEvent.getKeyText(phimThayThe)
                                + ".");
                ganPhimTrucTiep(cacThaoTac[i], phimThayThe);
                phim = phimThayThe;
                daDoi = true;
            }
            daDung.add(phim);
        }
        return daDoi;
    }

    private int timPhimTrong(Set<Integer> daDung) {
        int[] cacPhimDuPhong = {
            KeyEvent.VK_F1,
            KeyEvent.VK_F2,
            KeyEvent.VK_F3,
            KeyEvent.VK_F4,
            KeyEvent.VK_F5,
            KeyEvent.VK_F6,
            KeyEvent.VK_F7,
            KeyEvent.VK_F8
        };
        for (int phimDuPhong : cacPhimDuPhong) {
            if (!daDung.contains(phimDuPhong)) return phimDuPhong;
        }
        throw new IllegalStateException("Không còn phím hợp lệ để khôi phục cấu hình điều khiển");
    }

    private void ganPhimTrucTiep(ThaoTac thaoTac, int maPhim) {
        switch (thaoTac) {
            case LEN:
                len = maPhim;
                break;
            case XUONG:
                xuong = maPhim;
                break;
            case TRAI:
                trai = maPhim;
                break;
            case PHAI:
                phai = maPhim;
                break;
            case BAN:
                ban = maPhim;
                nutChuotBan = 0;
                break;
            case KHIEN:
                khien = maPhim;
                break;
            case TANG_TOC:
                phimTangToc = maPhim;
                break;
            case CAO:
                cao = maPhim;
                break;
        }
    }

    public void luu() {
        Properties thuocTinh = new Properties();
        thuocTinh.setProperty("up", String.valueOf(len));
        thuocTinh.setProperty("down", String.valueOf(xuong));
        thuocTinh.setProperty("left", String.valueOf(trai));
        thuocTinh.setProperty("right", String.valueOf(phai));
        thuocTinh.setProperty("shoot", String.valueOf(ban));
        thuocTinh.setProperty("shootMouseButton", String.valueOf(nutChuotBan));
        thuocTinh.setProperty("shield", String.valueOf(khien));
        thuocTinh.setProperty("speed", String.valueOf(phimTangToc));
        thuocTinh.setProperty("claw", String.valueOf(cao));
        thuocTinh.setProperty("autoShoot", String.valueOf(tuBan));
        thuocTinh.setProperty("mouseMovement", String.valueOf(diChuyenBangChuot));
        thuocTinh.setProperty("audioEnabled", String.valueOf(batAmThanh));
        thuocTinh.setProperty("musicVolume", String.valueOf(amLuongNhac));
        thuocTinh.setProperty("effectsVolume", String.valueOf(amLuongHieuUng));
        thuocTinh.setProperty("graphicsQuality", chatLuong.name());
        Path tep = tepCauHinh();

        // Ghi xong tệp tạm rồi mới thay thế tệp cài đặt cũ.
        Path tepTam = tep.resolveSibling(tep.getFileName() + ".tmp");
        try (OutputStream dauRa = Files.newOutputStream(tepTam)) {
            thuocTinh.store(dauRa, "Dai Chien Bien Sau controls");
        } catch (IOException e) {
            System.err.println("Không thể lưu cấu hình điều khiển: " + e.getMessage());
            return;
        }

        try {
            Files.move(
                    tepTam,
                    tep,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException loiThayTep) {
            try {
                Files.move(tepTam, tep, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                System.err.println("Không thể lưu cấu hình điều khiển: " + e.getMessage());
            }
        }
    }

    public ChatLuong layChatLuong() {
        return chatLuong;
    }

    public void datChatLuong(ChatLuong chatLuong) {
        this.chatLuong = java.util.Objects.requireNonNull(chatLuong);
    }

    public void khoiPhucMacDinh() {
        len = KeyEvent.VK_UP;
        xuong = KeyEvent.VK_DOWN;
        trai = KeyEvent.VK_LEFT;
        phai = KeyEvent.VK_RIGHT;
        ban = KeyEvent.VK_SPACE;
        nutChuotBan = 0;
        khien = KeyEvent.VK_Q;
        phimTangToc = KeyEvent.VK_W;
        cao = KeyEvent.VK_E;
        tuBan = false;
        diChuyenBangChuot = false;
        batAmThanh = true;
        amLuongNhac = 50;
        amLuongHieuUng = 80;
        luu();
    }

    public int layPhim(ThaoTac thaoTac) {
        switch (thaoTac) {
            case LEN:
                return len;
            case XUONG:
                return xuong;
            case TRAI:
                return trai;
            case PHAI:
                return phai;
            case BAN:
                return ban;
            case KHIEN:
                return khien;
            case TANG_TOC:
                return phimTangToc;
            case CAO:
                return cao;
            default:
                throw new IllegalArgumentException("Phím điều khiển không hợp lệ: " + thaoTac);
        }
    }

    public String ganPhim(ThaoTac thaoTac, int maPhim) {
        if (!phimHopLe(maPhim)) {
            return "Phím này không thể gán";
        }

        for (ThaoTac khac : ThaoTac.values()) {
            if (khac != thaoTac && layPhim(khac) == maPhim) {
                return tenThaoTac(khac);
            }
        }

        switch (thaoTac) {
            case LEN:
                len = maPhim;
                break;
            case XUONG:
                xuong = maPhim;
                break;
            case TRAI:
                trai = maPhim;
                break;
            case PHAI:
                phai = maPhim;
                break;
            case BAN:
                ban = maPhim;
                nutChuotBan = 0;
                break;
            case KHIEN:
                khien = maPhim;
                break;
            case TANG_TOC:
                phimTangToc = maPhim;
                break;
            case CAO:
                cao = maPhim;
                break;
            default:
                throw new IllegalArgumentException("Phím điều khiển không hợp lệ: " + thaoTac);
        }
        return null;
    }

    public String ganNutChuotBan(int nut) {
        if (nut != 1 && nut != 3) return "Chỉ hỗ trợ chuột trái hoặc chuột phải";
        ban = 0;
        nutChuotBan = nut;
        return null;
    }

    public String tenThaoTac(ThaoTac thaoTac) {
        switch (thaoTac) {
            case LEN:
                return "DI CHUYỂN LÊN";
            case XUONG:
                return "DI CHUYỂN XUỐNG";
            case TRAI:
                return "DI CHUYỂN TRÁI";
            case PHAI:
                return "DI CHUYỂN PHẢI";
            case BAN:
                return "BẮN";
            case KHIEN:
                return "KHIÊN";
            case TANG_TOC:
                return "TỐC";
            case CAO:
                return "CÀO";
            default:
                throw new IllegalArgumentException("Phím điều khiển không hợp lệ: " + thaoTac);
        }
    }

    public int layPhimLen() {
        return len;
    }

    public int layPhimXuong() {
        return xuong;
    }

    public int layPhimTrai() {
        return trai;
    }

    public int layPhimPhai() {
        return phai;
    }

    public int layPhimBan() {
        return ban;
    }

    public int layNutChuotBan() {
        return nutChuotBan;
    }

    public String layTenNutBan() {
        if (nutChuotBan == 1) return "chuột trái";
        if (nutChuotBan == 3) return "chuột phải";
        return KeyEvent.getKeyText(ban);
    }

    public int layPhimKhien() {
        return khien;
    }

    public int layPhimTangToc() {
        return phimTangToc;
    }

    public int layPhimCao() {
        return cao;
    }

    public boolean dangTuBan() {
        return tuBan;
    }

    public boolean dungChuot() {
        return diChuyenBangChuot;
    }

    public boolean daBatAmThanh() {
        return batAmThanh;
    }

    public int layAmLuongNhac() {
        return amLuongNhac;
    }

    public int layAmLuongHieuUng() {
        return amLuongHieuUng;
    }

    public void datTuBan(boolean giaTri) {
        tuBan = giaTri;
    }

    public void datDiChuyenBangChuot(boolean giaTri) {
        diChuyenBangChuot = giaTri;
    }

    public void datBatAmThanh(boolean giaTri) {
        batAmThanh = giaTri;
    }

    public void datAmLuongNhac(int giaTri) {
        amLuongNhac = Math.max(0, Math.min(100, giaTri));
    }

    public void datAmLuongHieuUng(int giaTri) {
        amLuongHieuUng = Math.max(0, Math.min(100, giaTri));
    }
}
