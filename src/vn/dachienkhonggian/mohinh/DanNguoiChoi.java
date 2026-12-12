package vn.dachienkhonggian.mohinh;
import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;

/** Đạn của chiến cơ; lưu sát thương và trạng thái sprite cào vàng. */
public class DanNguoiChoi {
    // Tọa độ góc trên trái; damage/gold được cố định khi viên đạn được tạo.
    private int x; private double y; private int damage; private boolean gold;
    private final Rectangle bounds=new Rectangle();
    // Kích thước vùng va chạm và quãng đường đi lên mỗi nhịp cập nhật.
    private static final int WIDTH=12,HEIGHT=30;
    /** Tạo đạn thường với sát thương cơ bản. */
    public DanNguoiChoi(int x,int y){this(x,y,PLAYER_NORMAL_DAMAGE,false);}
    public static String sprite(boolean gold){return gold?"claw_gold.png":"claw.png";}
    /** Tạo đạn với sát thương và biến thể hình ảnh được xác định từ trạng thái vũ khí. */
    public DanNguoiChoi(int x,int y,int damage,boolean gold){this.x=x;this.y=y;this.damage=damage;this.gold=gold;updateBounds();}
    /** Tái khởi tạo instance lấy từ pool mà không thay đổi cơ chế đạn. */
    public DanNguoiChoi reset(int x,int y,int damage,boolean gold){
        this.x=x;this.y=y;this.damage=damage;this.gold=gold;
        updateBounds();
        return this;
    }
    /** Di chuyển đạn thẳng lên trên theo tốc độ cố định. */
    public void move(){y-=PLAYER_BULLET_PX_PER_SECOND*SIMULATION_STEP_SECONDS;updateBounds();}
    /** Lấy sát thương để presenter áp dụng khi viên đạn trúng mục tiêu. */
    public int getDamage(){return damage;}
    /** Vẽ sprite cào xanh hoặc vàng mà không đổi hình dáng. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        // Đạn vàng là bản recolor chính xác của claw.png: giữ nguyên hình dáng,
        // kích thước và chi tiết; tuyệt đối không phủ một hình oval vàng lên đạn.
        TaiNguyenAnh.draw(g2,sprite(gold),x-14,getY()-4,36,38);
    }
    /** Tạo hình chữ nhật va chạm và cung cấp tọa độ dọc để loại đạn khỏi màn hình. */
    private void updateBounds(){bounds.setBounds(x-5,getY(),WIDTH,HEIGHT);}
    public Rectangle getBounds(){return bounds;} public int getY(){return (int)Math.floor(y);}
}
