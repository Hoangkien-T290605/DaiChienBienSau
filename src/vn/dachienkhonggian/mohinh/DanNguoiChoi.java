package vn.dachienkhonggian.mohinh;
import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;

/** Đạn của chiến cơ; lưu sát thương và trạng thái sprite cào vàng. */
public class DanNguoiChoi {
    // Tọa độ góc trên trái; damage/gold được cố định khi viên đạn được tạo.
    private int x; private double y; private int damage; private boolean gold;
    // Dùng lại một hình chữ nhật cho mỗi viên để tránh cấp phát ở từng lần xét va chạm.
    private final Rectangle bounds=new Rectangle();
    // Vùng va chạm rộng 12, cao 30 pixel. Tốc độ lấy từ cấu hình chung.
    private static final int WIDTH=12,HEIGHT=30;
    /** Tạo đạn thường tại điểm bắn x, y với sát thương cơ bản. */
    public DanNguoiChoi(int x,int y){this(x,y,PLAYER_NORMAL_DAMAGE,false);}
    /** Trả về tên ảnh cào vàng khi gold bật, ngược lại dùng ảnh cào thường. */
    public static String sprite(boolean gold){return gold?"claw_gold.png":"claw.png";}
    /** Tạo viên đạn tại x, y với sát thương damage và cờ gold để chọn ảnh vàng hay thường. */
    public DanNguoiChoi(int x,int y,int damage,boolean gold){this.x=x;this.y=y;this.damage=damage;this.gold=gold;updateBounds();}
    /** Tái sử dụng viên đạn cũ và trả về đối tượng đã đặt lại vị trí, sát thương và hình ảnh. */
    public DanNguoiChoi reset(int x,int y,int damage,boolean gold){
        // Ghi đè cả tọa độ x, y, sát thương damage và cờ gold trước khi trả lại chính viên đạn này.
        this.x=x;this.y=y;this.damage=damage;this.gold=gold;
        updateBounds();
        return this;
    }
    /** Trừ vận tốc nhân thời lượng một bước khỏi y để đạn đi lên, rồi dời vùng va chạm theo. */
    public void move(){y-=PLAYER_BULLET_PX_PER_SECOND*SIMULATION_STEP_SECONDS;updateBounds();}
    /** Lấy sát thương để presenter áp dụng khi viên đạn trúng mục tiêu. */
    public int getDamage(){return damage;}
    /** Vẽ sprite cào xanh hoặc vàng mà không đổi hình dáng. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g;
        // Nội suy theo các điểm ảnh lân cận để thu phóng ảnh cào mượt hơn.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        // Đạn vàng là bản recolor chính xác của claw.png: giữ nguyên hình dáng,
        // kích thước và chi tiết; tuyệt đối không phủ một hình oval vàng lên đạn.
        // Bù vị trí ảnh so với điểm bắn. Kích thước vẽ lớn hơn vùng tính va chạm.
        TaiNguyenAnh.draw(g2,sprite(gold),x-14,getY()-4,36,38);
    }
    /** Cập nhật vùng trúng lệch 5 pixel về trái so với điểm bắn, dùng tung độ đã làm tròn xuống. */
    private void updateBounds(){bounds.setBounds(x-5,getY(),WIDTH,HEIGHT);}
    /** Trả về vùng va chạm được dùng lại sau mỗi bước bay. */
    public Rectangle getBounds(){return bounds;}
    /** Làm tròn y xuống để phát hiện đạn vừa qua mép trên, kể cả khi y nằm giữa −1 và 0. */
    public int getY(){return (int)Math.floor(y);}
}
