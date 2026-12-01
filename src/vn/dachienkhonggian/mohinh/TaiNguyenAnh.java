package vn.dachienkhonggian.mohinh;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Tải, kiểm tra và cache ảnh PNG của game từ classpath. */
public final class TaiNguyenAnh {
    // Cache theo tên file để tránh giải mã lại PNG trong mỗi khung hình.
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    static {
        String[] assets={
            "Background.png","player.png","player_khien.png","hieu_ung_ket_lieu.png",
            "claw.png","claw_gold.png","vortex.png","skill_shield.png","skill_speed.png","skill_claw.png",
            "CaThuong_MatPhai.png","CaThuong_MatTrai.png","CaNhanh_MatPhai.png","CaNhanh_MatTrai.png",
            "CaBocGiap_MatPhai.png","CaBocGiap_MatTrai.png","CaPhunNuoc_MatPhai.png","CaPhunNuoc_MatTrai.png",
            "CaVuaBienSau_MatPhai.png","CaVuaBienSau_MatTrai.png","SuaDien.png",
            "Dan_ca_thuong.png","Dan_ca_nhanh.png","Dan_CaPhunNuoc.png","Dan_sua_dien.png",
            "Dan_ca_boc_giap.png","Dan_VuaCaBienSau_Chiêu_2.png","Dan_VuaCaBienSau_Chiêu_3.png",
            "powerup_claw.png","powerup_heart.png","powerup_shield.png","powerup_speed.png","star.png","magnet.png"
        };
        for(String asset:assets) get(asset);
    }
    private TaiNguyenAnh() {}

    /** Đọc PNG từ classpath một lần, lưu cache và báo lỗi rõ nếu thiếu asset. */
    public static BufferedImage get(String name) {
        if ("kill_effect.png".equals(name)) name = "hieu_ung_ket_lieu.png";
        if (CACHE.containsKey(name)) return CACHE.get(name);
        String path = "/assets/" + name;
        try (InputStream in = TaiNguyenAnh.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Không tìm thấy asset: " + path);
            BufferedImage image = ImageIO.read(in);
            if (image == null) throw new IllegalStateException("Không giải mã được ảnh: " + path);
            CACHE.put(name, image);
            return image;
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được asset: " + path, e);
        }
    }

    /** Vẽ ảnh đã tải theo kích thước đích; không tự thay thế ảnh bị thiếu. */
    public static void draw(Graphics2D g, String name, int x, int y, int w, int h) {
        g.drawImage(get(name), x, y, w, h, null);
    }
}
