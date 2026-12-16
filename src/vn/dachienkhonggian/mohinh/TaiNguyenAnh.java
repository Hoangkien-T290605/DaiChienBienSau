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
    // Tên ảnh dùng chung cho hai kiểu đạn đặc biệt của Cá Vua.
    public static final String BOSS_ORB = "Dan_VuaCaBienSau_Chiêu_1.png";
    public static final String BOSS_VORTEX = "boss_vortex.png";
    // Cache theo tên file để tránh giải mã lại PNG trong mỗi khung hình.
    // Tra ảnh theo tên và lưu riêng từng đường kính của quả cầu để khỏi đổi kích thước mỗi khung hình.
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<Integer, BufferedImage> BOSS_ORB_SIZES = new HashMap<>();
    // Chuẩn bị ảnh xoáy ở độ phân giải gấp ba trước khi thu nhỏ trong phép vẽ xoay.
    private static final int BOSS_VORTEX_WIDTH = 26;
    private static final int BOSS_VORTEX_SPRITE_SCALE = 3;
    private static final BufferedImage BOSS_VORTEX_SPRITE;
    // Khối tĩnh chạy khi khởi tạo lớp, nạp trước nhóm ảnh thường xuyên xuất hiện trong trận.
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
    /** Ngăn tạo đối tượng vì các hàm và bộ nhớ ảnh đều dùng chung ở cấp lớp. */
    private TaiNguyenAnh() {}

    /** Trả về ảnh PNG theo tên name, nạp một lần vào bộ nhớ và báo lỗi nếu thiếu tài nguyên. */
    public static BufferedImage get(String name) {
        // Nếu đã nạp name thì dùng ngay ảnh cũ. Lần đầu cần cắt viền quả cầu và kiểm tra cạnh dài nhất.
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

    /** Trả về bản đổi cỡ của source có cạnh dài bằng maxEdge và giữ tỷ lệ gốc. */
    private static BufferedImage resize(BufferedImage source,int maxEdge) {
        double scale=maxEdge/(double)Math.max(source.getWidth(),source.getHeight());
        // Dùng cùng hệ số cho hai chiều, ép tối thiểu một pixel để tạo được ảnh hợp lệ.
        int width=Math.max(1,(int)Math.round(source.getWidth()*scale));
        int height=Math.max(1,(int)Math.round(source.getHeight()*scale));
        BufferedImage sprite=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=sprite.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(source,0,0,width,height,null);
        g.dispose();
        return sprite;
    }

    /** Trả về phần ảnh source bao quanh quả cầu, có chừa viền nhưng không vượt kích thước gốc. */
    private static BufferedImage cropOrb(BufferedImage source) {
        int width=source.getWidth(), height=source.getHeight();
        int left=width, right=-1, top=height, bottom=-1;
        int[] row=new int[width];
        // Dùng alpha của thân quả cầu để bỏ nhiễu gần trong suốt ở mép PNG.
        // Đọc từng hàng một lần. Dịch phải 24 bit để lấy độ đục và bỏ điểm gần trong suốt.
        for(int y=0;y<height;y++){
            source.getRGB(0,y,width,1,row,0,width);
            for(int x=0;x<width;x++){
                if((row[x]>>>24)<16)continue;
                left=Math.min(left,x);right=Math.max(right,x);
                top=Math.min(top,y);bottom=Math.max(bottom,y);
            }
        }
        // Không có điểm đủ đục thì báo lỗi, ngược lại nới bốn cạnh và tính cả hai điểm đầu cuối.
        if(right<left)throw new IllegalStateException("Ảnh đạn Boss không có nội dung hiển thị");
        int padding=12;
        left=Math.max(0,left-padding);top=Math.max(0,top-padding);
        right=Math.min(width-1,right+padding);bottom=Math.min(height-1,bottom+padding);
        return source.getSubimage(left,top,right-left+1,bottom-top+1);
    }

    // Cache đủ mẫu cho sprite hiển thị tới khoảng ba lần kích thước thiết kế.
    /** Trả về giới hạn cạnh dài theo tên name. Ảnh nền mở đầu được giữ nguyên độ phân giải. */
    private static int spriteEdge(String name) {
        if (name.equals("Backgroud_Modau.png")) return Integer.MAX_VALUE;
        if (name.startsWith("CaVuaBienSau")) return 768;
        if (name.equals("Bieu_tuong_game.png")) return 256;
        return 384;
    }

    /** Trả về ảnh gốc có tên name với độ phân giải đầy đủ để xử lý trước khi vẽ. */
    public static BufferedImage readOriginal(String name) {
        String path = "/assets/" + name;
        // Đọc tài nguyên từ đường dẫn trong gói, phân biệt thiếu tệp với dữ liệu không giải mã được.
        try (InputStream in = TaiNguyenAnh.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Không tìm thấy asset: " + path);
            BufferedImage image = ImageIO.read(in);
            if (image == null) throw new IllegalStateException("Không giải mã được ảnh: " + path);
            return image;
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được asset: " + path, e);
        }
    }

    /** Vẽ ảnh name trên g ở x, y với kích thước w × h, không dùng ảnh thay thế khi thiếu tệp. */
    public static void draw(Graphics2D g, String name, int x, int y, int w, int h) {
        g.drawImage(get(name), x, y, w, h, null);
    }

    /** Vẽ ảnh name trên g vừa khung w × h tại x, y và căn giữa phần còn dư. */
    public static void drawFit(Graphics2D g,String name,int x,int y,int w,int h){
        BufferedImage image=get(name);
        // Chọn tỷ lệ nhỏ hơn để cả hai chiều đều lọt trong khung.
        double scale=Math.min(w/(double)image.getWidth(),h/(double)image.getHeight());
        int width=(int)Math.round(image.getWidth()*scale),height=(int)Math.round(image.getHeight()*scale);
        g.drawImage(image,x+(w-width)/2,y+(h-height)/2,width,height,null);
    }

    /** Vẽ quả cầu trên g tại tâm centerX, centerY, dùng lại ảnh theo đường kính diameter. */
    static void drawBossOrb(Graphics2D g,int centerX,int centerY,int diameter){
        BufferedImage image=BOSS_ORB_SIZES.computeIfAbsent(diameter,size->resize(get(BOSS_ORB),size));
        g.drawImage(image,centerX-image.getWidth()/2,centerY-image.getHeight()/2,null);
    }

    /** Vẽ xoáy trên g tại centerX, centerY với góc angle tính bằng radian. */
    static void drawBossVortex(Graphics2D g,double centerX,double centerY,double angle){
        Graphics2D vortex=(Graphics2D)g.create();
        vortex.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // Dời gốc tới tâm, xoay, thu nhỏ rồi bù nửa kích thước để ảnh quay quanh chính giữa.
        vortex.translate(centerX,centerY);
        vortex.rotate(angle);
        vortex.scale(1.0/BOSS_VORTEX_SPRITE_SCALE,1.0/BOSS_VORTEX_SPRITE_SCALE);
        vortex.translate(-BOSS_VORTEX_SPRITE.getWidth()/2.0,-BOSS_VORTEX_SPRITE.getHeight()/2.0);
        vortex.drawImage(BOSS_VORTEX_SPRITE,0,0,null);
        vortex.dispose();
    }
}
