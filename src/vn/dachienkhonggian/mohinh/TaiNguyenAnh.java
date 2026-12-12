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
    public static final String BOSS_ORB = "Dan_VuaCaBienSau_Chiêu_1.png";
    public static final String BOSS_VORTEX = "boss_vortex.png";
    // Cache theo tên file để tránh giải mã lại PNG trong mỗi khung hình.
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<Integer, BufferedImage> BOSS_ORB_SIZES = new HashMap<>();
    private static final int BOSS_VORTEX_WIDTH = 26;
    private static final int BOSS_VORTEX_SPRITE_SCALE = 3;
    private static final BufferedImage BOSS_VORTEX_SPRITE;
    static {
        String[] assets={
            "player.png","player_khien.png","hieu_ung_ket_lieu.png",
            "claw.png","claw_gold.png","vortex.png","skill_shield.png","skill_speed.png","skill_claw.png",
            "CaThuong_MatPhai.png","CaThuong_MatTrai.png","CaNhanh_MatPhai.png","CaNhanh_MatTrai.png",
            "CaBocGiap_MatPhai.png","CaBocGiap_MatTrai.png","CaPhunNuoc_MatPhai.png","CaPhunNuoc_MatTrai.png",
            "CaVuaBienSau_MatPhai.png","CaVuaBienSau_MatTrai.png","SuaDien.png",
            "Dan_ca_thuong.png","Dan_ca_nhanh.png","Dan_CaPhunNuoc.png","Dan_sua_dien.png",
            "Dan_ca_boc_giap.png",BOSS_ORB,"Dan_VuaCaBienSau_Chiêu_2.png","Dan_VuaCaBienSau_Chiêu_3.png",BOSS_VORTEX,
            "powerup_claw.png","powerup_heart.png","powerup_shield.png","powerup_speed.png","star.png","magnet.png"
        };
        for(String asset:assets) get(asset);
        BOSS_VORTEX_SPRITE=resize(get(BOSS_VORTEX),BOSS_VORTEX_WIDTH*BOSS_VORTEX_SPRITE_SCALE);
    }
    private TaiNguyenAnh() {}

    /** Đọc PNG từ classpath một lần, lưu cache và báo lỗi rõ nếu thiếu asset. */
    public static BufferedImage get(String name) {
        if (CACHE.containsKey(name)) return CACHE.get(name);
        BufferedImage source = readOriginal(name);
        if (BOSS_ORB.equals(name)) source = cropOrb(source);
        int maxEdge = spriteEdge(name);
        int edge = Math.max(source.getWidth(), source.getHeight());
        if (edge > maxEdge) {
            source = resize(source,maxEdge);
        }
        CACHE.put(name,source);
        return source;
    }

    private static BufferedImage resize(BufferedImage source,int maxEdge) {
        double scale=maxEdge/(double)Math.max(source.getWidth(),source.getHeight());
        int width=Math.max(1,(int)Math.round(source.getWidth()*scale));
        int height=Math.max(1,(int)Math.round(source.getHeight()*scale));
        BufferedImage sprite=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=sprite.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source,0,0,width,height,null);
        g.dispose();
        return sprite;
    }

    private static BufferedImage cropOrb(BufferedImage source) {
        int width=source.getWidth(), height=source.getHeight();
        int left=width, right=-1, top=height, bottom=-1;
        int[] row=new int[width];
        // Dùng alpha của thân quả cầu để bỏ nhiễu gần trong suốt ở mép PNG.
        for(int y=0;y<height;y++){
            source.getRGB(0,y,width,1,row,0,width);
            for(int x=0;x<width;x++){
                if((row[x]>>>24)<16)continue;
                left=Math.min(left,x);right=Math.max(right,x);
                top=Math.min(top,y);bottom=Math.max(bottom,y);
            }
        }
        if(right<left)throw new IllegalStateException("Ảnh đạn Boss không có nội dung hiển thị");
        int padding=12;
        left=Math.max(0,left-padding);top=Math.max(0,top-padding);
        right=Math.min(width-1,right+padding);bottom=Math.min(height-1,bottom+padding);
        return source.getSubimage(left,top,right-left+1,bottom-top+1);
    }

    // Cache đủ mẫu cho sprite hiển thị tới khoảng ba lần kích thước thiết kế.
    private static int spriteEdge(String name) {
        if (name.equals("Backgroud_Modau.png")) return Integer.MAX_VALUE;
        if (name.startsWith("CaVuaBienSau")) return 768;
        if (name.equals("Bieu_tuong_game.png")) return 256;
        return 384;
    }

    /** Giải mã ảnh gốc cho tác vụ cần toàn độ phân giải. */
    public static BufferedImage readOriginal(String name) {
        String path = "/assets/" + name;
        try (InputStream in = TaiNguyenAnh.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Không tìm thấy asset: " + path);
            BufferedImage image = ImageIO.read(in);
            if (image == null) throw new IllegalStateException("Không giải mã được ảnh: " + path);
            return image;
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được asset: " + path, e);
        }
    }

    /** Vẽ ảnh đã tải theo kích thước đích; không tự thay thế ảnh bị thiếu. */
    public static void draw(Graphics2D g, String name, int x, int y, int w, int h) {
        g.drawImage(get(name), x, y, w, h, null);
    }

    public static void drawFit(Graphics2D g,String name,int x,int y,int w,int h){
        BufferedImage image=get(name);
        double scale=Math.min(w/(double)image.getWidth(),h/(double)image.getHeight());
        int width=(int)Math.round(image.getWidth()*scale),height=(int)Math.round(image.getHeight()*scale);
        g.drawImage(image,x+(w-width)/2,y+(h-height)/2,width,height,null);
    }

    static void drawBossOrb(Graphics2D g,int centerX,int centerY,int diameter){
        BufferedImage image=BOSS_ORB_SIZES.computeIfAbsent(diameter,size->resize(get(BOSS_ORB),size));
        g.drawImage(image,centerX-image.getWidth()/2,centerY-image.getHeight()/2,null);
    }

    /** Vẽ sprite đã tải sẵn, quay quanh đúng tâm hitbox. */
    static void drawBossVortex(Graphics2D g,double centerX,double centerY,double angle){
        Graphics2D vortex=(Graphics2D)g.create();
        vortex.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        vortex.translate(centerX,centerY);
        vortex.rotate(angle);
        vortex.scale(1.0/BOSS_VORTEX_SPRITE_SCALE,1.0/BOSS_VORTEX_SPRITE_SCALE);
        vortex.translate(-BOSS_VORTEX_SPRITE.getWidth()/2.0,-BOSS_VORTEX_SPRITE.getHeight()/2.0);
        vortex.drawImage(BOSS_VORTEX_SPRITE,0,0,null);
        vortex.dispose();
    }
}
