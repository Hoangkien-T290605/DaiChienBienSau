// Phát nhạc nền và âm thanh cho từng hoạt động trong trò chơi.
package vn.daichienbiensau.dieukhien;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

public final class QuanLyAmThanh {
    public enum AmThanh {
        NGUOI_CHOI_BAN,
        QUAI_TRUNG_DAN,
        HA_QUAI,
        VUA_XUAT_HIEN,
        VUA_TAN_CONG,
        HA_VUA,
        BAT_KHIEN,
        BAT_TANG_TOC,
        DUNG_CAO,
        NHAT_SAO,
        NHAT_NANG_CAP,
        NHAT_NAM_CHAM,
        NHAT_TIM,
        HET_KY_NANG,
        NHAN_NUT,
        BAT_DAU_VAN,
        HET_VAN,
        CHIEN_THANG,
        NHAC_CHINH,
        NHAC_TRONG_VAN,
        NHAC_CA_VUA
    }

    private static final String THU_MUC_AM_THANH = "/assets/DaiChienBienSau_Hybrid_Audio/";
    private static final int SO_BAN_PHAT_TOI_DA = 2;
    private static final long KHOANG_TIENG_BAN_NS = TimeUnit.MILLISECONDS.toNanos(80);
    private static final QuanLyAmThanh BAN_DUNG_CHUNG = new QuanLyAmThanh();
    // Phát âm thanh ở luồng riêng để không làm khựng hình.
    private final ExecutorService boPhatAmThanh =
            Executors.newSingleThreadExecutor(
                    congViec -> {
                        Thread luong = new Thread(congViec, "dai-chien-bien-sau-audio");
                        luong.setDaemon(true);
                        return luong;
                    });
    private final Map<AmThanh, byte[]> mauAm = new EnumMap<>(AmThanh.class);

    private final Map<AmThanh, List<Clip>> khoHieuUng = new EnumMap<>(AmThanh.class);
    private final Map<AmThanh, Integer> chiSoKeTiep = new EnumMap<>(AmThanh.class);
    private final Set<AmThanh> canhBaoAmLuong = new HashSet<>();
    private final AtomicLong lanPhatTiengBanNs = new AtomicLong();

    private volatile boolean daDong;
    private Clip banNhac;
    private AmThanh nhacHienTai;

    private QuanLyAmThanh() {
        gui(this::taiTruoc);
    }

    public static QuanLyAmThanh layBanDungChung() {
        return BAN_DUNG_CHUNG;
    }

    private void gui(Runnable hanhDong) {
        if (daDong) return;
        try {
            boPhatAmThanh.execute(
                    () -> {
                        if (!daDong) hanhDong.run();
                    });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            if (!daDong) {
                System.err.println("Không thể đưa tác vụ âm thanh vào hàng đợi: " + e.getMessage());
            }
        }
    }

    private void taiTruoc() {
        for (AmThanh am : AmThanh.values()) {
            if (daDong) return;
            String tep = tenTep(am);
            String taiNguyen = THU_MUC_AM_THANH + tep;
            try (InputStream duLieuGoc = QuanLyAmThanh.class.getResourceAsStream(taiNguyen)) {
                if (duLieuGoc == null) {
                    System.err.println(
                            "Không tìm thấy tài nguyên âm thanh "
                                    + taiNguyen
                                    + " (tệp: "
                                    + tep
                                    + ").");
                    continue;
                }
                byte[] dayByte = duLieuGoc.readAllBytes();

                try (AudioInputStream luongAmThanh =
                        AudioSystem.getAudioInputStream(new ByteArrayInputStream(dayByte))) {
                    luongAmThanh.getFormat();
                    mauAm.put(am, dayByte);
                }
            } catch (UnsupportedAudioFileException | IOException e) {
                ghiLoiAmThanh("Không tải hoặc giải mã được " + taiNguyen, e);
            }
        }
    }

    public void apDungCauHinh() {
        gui(this::apDungTrenLuongAmThanh);
    }

    private void apDungTrenLuongAmThanh() {
        CauHinhDieuKhien cauHinh = CauHinhDieuKhien.layBanDungChung();
        if (!cauHinh.daBatAmThanh()) {
            dungNhacNoiBo();
            dungHieuUng(false);
            return;
        }
        datAmLuong(banNhac, cauHinh.layAmLuongNhac(), nhacHienTai);

        for (Map.Entry<AmThanh, List<Clip>> muc : khoHieuUng.entrySet()) {
            for (Clip banPhat : muc.getValue()) {
                datAmLuong(banPhat, cauHinh.layAmLuongHieuUng(), muc.getKey());
            }
        }
    }

    public void phatHieuUng(AmThanh am) {
        if (am == null || laNhac(am)) return;
        if (am == AmThanh.NGUOI_CHOI_BAN) {
            long hienTai = System.nanoTime();
            long truocDo = lanPhatTiengBanNs.get();

            if ((truocDo != 0 && hienTai - truocDo < KHOANG_TIENG_BAN_NS)
                    || !lanPhatTiengBanNs.compareAndSet(truocDo, hienTai)) {
                return;
            }
        }
        gui(() -> phatTrenLuongAmThanh(am));
    }

    private void phatTrenLuongAmThanh(AmThanh am) {
        CauHinhDieuKhien cauHinh = CauHinhDieuKhien.layBanDungChung();
        if (!cauHinh.daBatAmThanh()) return;

        List<Clip> kho = khoHieuUng.computeIfAbsent(am, boQua -> new ArrayList<>());
        Clip sanSang = null;
        for (Clip banPhat : kho) {
            if (!banPhat.isRunning()) {
                sanSang = banPhat;
                break;
            }
        }
        if (sanSang == null && kho.size() < SO_BAN_PHAT_TOI_DA) {
            sanSang = taoBanPhat(am);
            if (sanSang != null) kho.add(sanSang);
        }

        if (sanSang == null && !kho.isEmpty()) {
            int keTiep = chiSoKeTiep.getOrDefault(am, 0) % kho.size();
            sanSang = kho.get(keTiep);
            chiSoKeTiep.put(am, (keTiep + 1) % kho.size());
        }
        if (sanSang == null) return;

        sanSang.stop();
        sanSang.flush();
        sanSang.setFramePosition(0);
        datAmLuong(sanSang, cauHinh.layAmLuongHieuUng(), am);
        if (!daDong) sanSang.start();
    }

    public void phatNhac(AmThanh nhac) {
        if (!laNhac(nhac)) {
            throw new IllegalArgumentException("Được yêu cầu phát nhạc nền");
        }
        gui(() -> phatNhacTrenLuong(nhac));
    }

    private void phatNhacTrenLuong(AmThanh nhac) {
        CauHinhDieuKhien cauHinh = CauHinhDieuKhien.layBanDungChung();
        if (!cauHinh.daBatAmThanh()) {
            dungNhacNoiBo();
            return;
        }

        if (banNhac != null && nhacHienTai == nhac) {
            datAmLuong(banNhac, cauHinh.layAmLuongNhac(), nhac);
            if (!banNhac.isRunning()) {
                banNhac.setFramePosition(0);
                if (!daDong) banNhac.loop(Clip.LOOP_CONTINUOUSLY);
            }
            return;
        }

        dungNhacNoiBo();
        banNhac = taoBanPhat(nhac);
        if (banNhac == null) return;
        datAmLuong(banNhac, cauHinh.layAmLuongNhac(), nhac);
        banNhac.setFramePosition(0);
        if (!daDong) banNhac.loop(Clip.LOOP_CONTINUOUSLY);
        nhacHienTai = nhac;
    }

    public void dungNhac() {
        gui(this::dungNhacNoiBo);
    }

    private void dungNhacNoiBo() {
        if (banNhac != null) {
            banNhac.stop();
            banNhac.flush();
            banNhac.close();
            banNhac = null;
        }
        nhacHienTai = null;
    }

    public synchronized void dungTatCa() {
        if (daDong) return;

        daDong = true;
        boPhatAmThanh.execute(
                () -> {
                    List<Clip> cacBanPhat = new ArrayList<>();
                    if (banNhac != null) cacBanPhat.add(banNhac);
                    for (List<Clip> kho : khoHieuUng.values()) cacBanPhat.addAll(kho);
                    for (Clip banPhat : cacBanPhat) {
                        try {
                            banPhat.stop();
                            banPhat.flush();
                        } catch (RuntimeException e) {
                            ghiLoiAmThanh("Không thể dừng kênh âm thanh", e);
                        }
                    }
                    for (Clip banPhat : cacBanPhat) {
                        try {
                            banPhat.close();
                        } catch (RuntimeException e) {
                            ghiLoiAmThanh("Không thể đóng kênh âm thanh", e);
                        }
                    }
                    banNhac = null;
                    nhacHienTai = null;
                    khoHieuUng.clear();
                    mauAm.clear();
                });

        boPhatAmThanh.shutdown();
    }

    void choDong() {
        try {
            if (!boPhatAmThanh.awaitTermination(60, TimeUnit.MILLISECONDS)) {
                boPhatAmThanh.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            boPhatAmThanh.shutdownNow();
        }
    }

    private void dungHieuUng(boolean dongCacBanPhat) {
        for (List<Clip> kho : khoHieuUng.values()) {
            for (Clip banPhat : kho) {
                banPhat.stop();
                banPhat.flush();
                if (dongCacBanPhat) banPhat.close();
            }
        }
        if (dongCacBanPhat) {
            khoHieuUng.clear();
            canhBaoAmLuong.clear();
        }
    }

    private Clip taoBanPhat(AmThanh am) {
        byte[] dayByte = mauAm.get(am);
        if (dayByte == null) return null;

        Clip banPhat = null;
        try (AudioInputStream luongDoc =
                AudioSystem.getAudioInputStream(new ByteArrayInputStream(dayByte))) {
            banPhat = AudioSystem.getClip();
            banPhat.open(luongDoc);
            return banPhat;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            if (banPhat != null) banPhat.close();
            ghiLoiAmThanh("Không thể mở âm thanh " + THU_MUC_AM_THANH + tenTep(am), e);
            return null;
        }
    }

    private void datAmLuong(Clip banPhat, int phanTram, AmThanh am) {
        if (banPhat == null) return;
        if (!banPhat.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            if (canhBaoAmLuong.add(am)) {
                System.err.println(
                        "Mixer không hỗ trợ điều chỉnh âm lượng cho " + tenTep(am) + ".");
            }
            return;
        }
        FloatControl dieuChinh = (FloatControl) banPhat.getControl(FloatControl.Type.MASTER_GAIN);

        float daChuanHoa = Math.max(0, Math.min(100, phanTram)) / 100f;

        float mucAm =
                daChuanHoa == 0 ? dieuChinh.getMinimum() : (float) (20 * Math.log10(daChuanHoa));

        dieuChinh.setValue(
                Math.max(dieuChinh.getMinimum(), Math.min(dieuChinh.getMaximum(), mucAm)));
    }

    private static boolean laNhac(AmThanh am) {
        return am == AmThanh.NHAC_CHINH
                || am == AmThanh.NHAC_TRONG_VAN
                || am == AmThanh.NHAC_CA_VUA;
    }

    private static String tenTep(AmThanh am) {
        switch (am) {
            case NGUOI_CHOI_BAN:
                return "01_Player_Shoot.wav";
            case QUAI_TRUNG_DAN:
                return "02_Enemy_Hit.wav";
            case HA_QUAI:
                return "03_Enemy_Destroy.wav";
            case VUA_XUAT_HIEN:
                return "04_Boss_Appear.wav";
            case VUA_TAN_CONG:
                return "05_Boss_Attack.wav";
            case HA_VUA:
                return "06_Boss_Defeated.wav";
            case BAT_KHIEN:
                return "07_Shield_Activate.wav";
            case BAT_TANG_TOC:
                return "08_Speed_Activate.wav";
            case DUNG_CAO:
                return "09_Claw_Skill.wav";
            case NHAT_SAO:
                return "10_Star_Pickup.wav";
            case NHAT_NANG_CAP:
                return "11_Powerup_Pickup.wav";
            case NHAT_NAM_CHAM:
                return "12_Magnet_Pickup.wav";
            case NHAT_TIM:
                return "13_Heart_Pickup.wav";
            case HET_KY_NANG:
                return "14_Skill_Expire.wav";
            case NHAN_NUT:
                return "15_UI_Click.wav";
            case BAT_DAU_VAN:
                return "16_Game_Start.wav";
            case HET_VAN:
                return "17_Game_Over.wav";
            case CHIEN_THANG:
                return "18_Victory.wav";
            case NHAC_CHINH:
                return "19_Music_Menu_Loop.wav";
            case NHAC_TRONG_VAN:
                return "20_Music_Gameplay_Loop.wav";
            case NHAC_CA_VUA:
                return "21_Music_Boss_Loop.wav";
            default:
                throw new IllegalArgumentException("Âm thanh không hợp lệ");
        }
    }

    private static void ghiLoiAmThanh(String hanhDong, Throwable loi) {
        System.err.println(
                hanhDong + ": " + loi.getClass().getSimpleName() + ": " + loi.getMessage());
    }
}
