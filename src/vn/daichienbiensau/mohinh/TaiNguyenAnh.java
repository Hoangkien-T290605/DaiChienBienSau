// Đọc, lưu sẵn và vẽ hình ảnh trong trò chơi.
package vn.daichienbiensau.mohinh;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

public final class TaiNguyenAnh {
    public static final String DAN_TRON_VUA = "Dan_VuaCaBienSau_Chiêu_1.png";
    public static final String XOAY_VUA = "boss_vortex.png";
    private static final Map<String, BufferedImage> BO_NHO_ANH = new HashMap<>();
    private static final Map<Integer, BufferedImage> CAC_CO_DAN_TRON = new HashMap<>();
    private static final int RONG_XOAY_VUA = 26;
    private static final int TY_LE_ANH_XOAY = 3;
    private static final BufferedImage ANH_XOAY_VUA;

    static {
        String[] cacTaiNguyen = {
            "player.png",
            "player_khien.png",
            "hieu_ung_ket_lieu.png",
            "claw.png",
            "claw_gold.png",
            "vortex.png",
            "skill_shield.png",
            "skill_speed.png",
            "skill_claw.png",
            "CaThuong_MatPhai.png",
            "CaThuong_MatTrai.png",
            "CaNhanh_MatPhai.png",
            "CaNhanh_MatTrai.png",
            "CaBocGiap_MatPhai.png",
            "CaBocGiap_MatTrai.png",
            "CaPhunNuoc_MatPhai.png",
            "CaPhunNuoc_MatTrai.png",
            "CaVuaBienSau_MatPhai.png",
            "CaVuaBienSau_MatTrai.png",
            "SuaDien.png",
            "Dan_ca_thuong.png",
            "Dan_ca_nhanh.png",
            "Dan_CaPhunNuoc.png",
            "Dan_sua_dien.png",
            "Dan_ca_boc_giap.png",
            DAN_TRON_VUA,
            "Dan_VuaCaBienSau_Chiêu_2.png",
            "Dan_VuaCaBienSau_Chiêu_3.png",
            XOAY_VUA,
            "powerup_claw.png",
            "powerup_heart.png",
            "powerup_shield.png",
            "powerup_speed.png",
            "star.png",
            "magnet.png"
        };
        for (String taiNguyenAnh : cacTaiNguyen) lay(taiNguyenAnh);
        ANH_XOAY_VUA = doiCo(lay(XOAY_VUA), RONG_XOAY_VUA * TY_LE_ANH_XOAY);
    }

    private TaiNguyenAnh() {}

    // Dùng lại ảnh đã đọc để tránh mở tệp mỗi lần vẽ.
    public static BufferedImage lay(String ten) {
        if (BO_NHO_ANH.containsKey(ten)) return BO_NHO_ANH.get(ten);
        BufferedImage nguon = docAnhGoc(ten);
        if (DAN_TRON_VUA.equals(ten)) nguon = catDanTron(nguon);
        int canhToiDa = canhAnh(ten);
        int canh = Math.max(nguon.getWidth(), nguon.getHeight());
        if (canh > canhToiDa) {
            nguon = doiCo(nguon, canhToiDa);
        }
        BO_NHO_ANH.put(ten, nguon);
        return nguon;
    }

    private static BufferedImage doiCo(BufferedImage nguon, int canhToiDa) {
        double tyLe = canhToiDa / (double) Math.max(nguon.getWidth(), nguon.getHeight());

        int chieuRong = Math.max(1, (int) Math.round(nguon.getWidth() * tyLe));
        int chieuCao = Math.max(1, (int) Math.round(nguon.getHeight() * tyLe));
        BufferedImage anhHienThi =
                new BufferedImage(chieuRong, chieuCao, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = anhHienThi.createGraphics();
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(nguon, 0, 0, chieuRong, chieuCao, null);
        g.dispose();
        return anhHienThi;
    }

    private static BufferedImage catDanTron(BufferedImage nguon) {
        int chieuRong = nguon.getWidth(), chieuCao = nguon.getHeight();
        int trai = chieuRong, phai = -1, dinh = chieuCao, day = -1;
        int[] hang = new int[chieuRong];

        for (int y = 0; y < chieuCao; y++) {
            nguon.getRGB(0, y, chieuRong, 1, hang, 0, chieuRong);
            for (int x = 0; x < chieuRong; x++) {
                if ((hang[x] >>> 24) < 16) continue;
                trai = Math.min(trai, x);
                phai = Math.max(phai, x);
                dinh = Math.min(dinh, y);
                day = Math.max(day, y);
            }
        }

        if (phai < trai) throw new IllegalStateException("Ảnh đạn Boss không có nội dung hiển thị");
        int le = 12;
        trai = Math.max(0, trai - le);
        dinh = Math.max(0, dinh - le);
        phai = Math.min(chieuRong - 1, phai + le);
        day = Math.min(chieuCao - 1, day + le);
        return nguon.getSubimage(trai, dinh, phai - trai + 1, day - dinh + 1);
    }

    private static int canhAnh(String ten) {
        if (ten.equals("Backgroud_Modau.png")) return Integer.MAX_VALUE;
        if (ten.startsWith("CaVuaBienSau")) return 768;
        if (ten.equals("Bieu_tuong_game.png")) return 256;
        return 384;
    }

    public static BufferedImage docAnhGoc(String ten) {
        String duongDan = "/assets/" + ten;

        try (InputStream dauDoc = TaiNguyenAnh.class.getResourceAsStream(duongDan)) {
            if (dauDoc == null)
                throw new IllegalStateException("Không tìm thấy asset: " + duongDan);
            BufferedImage anh = ImageIO.read(dauDoc);
            if (anh == null) throw new IllegalStateException("Không giải mã được ảnh: " + duongDan);
            return anh;
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được asset: " + duongDan, e);
        }
    }

    public static void ve(Graphics2D g, String ten, int x, int y, int w, int h) {
        g.drawImage(lay(ten), x, y, w, h, null);
    }

    public static void veVuaKhung(Graphics2D g, String ten, int x, int y, int w, int h) {
        BufferedImage anh = lay(ten);

        double tyLe = Math.min(w / (double) anh.getWidth(), h / (double) anh.getHeight());
        int chieuRong = (int) Math.round(anh.getWidth() * tyLe),
                chieuCao = (int) Math.round(anh.getHeight() * tyLe);
        g.drawImage(
                anh, x + (w - chieuRong) / 2, y + (h - chieuCao) / 2, chieuRong, chieuCao, null);
    }

    static void veDanTronVua(Graphics2D g, int tamX, int tamY, int duongKinh) {
        BufferedImage anh =
                CAC_CO_DAN_TRON.computeIfAbsent(
                        duongKinh, kichThuoc -> doiCo(lay(DAN_TRON_VUA), kichThuoc));
        g.drawImage(anh, tamX - anh.getWidth() / 2, tamY - anh.getHeight() / 2, null);
    }

    static void veXoayVua(Graphics2D g, double tamX, double tamY, double gocBan) {
        Graphics2D xoay = (Graphics2D) g.create();
        xoay.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        xoay.translate(tamX, tamY);
        xoay.rotate(gocBan);
        xoay.scale(1.0 / TY_LE_ANH_XOAY, 1.0 / TY_LE_ANH_XOAY);
        xoay.translate(-ANH_XOAY_VUA.getWidth() / 2.0, -ANH_XOAY_VUA.getHeight() / 2.0);
        xoay.drawImage(ANH_XOAY_VUA, 0, 0, null);
        xoay.dispose();
    }
}
