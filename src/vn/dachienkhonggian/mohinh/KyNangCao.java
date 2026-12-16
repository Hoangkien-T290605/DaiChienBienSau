package vn.dachienkhonggian.mohinh;
import java.awt.*;
import java.awt.geom.AffineTransform;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;

/** Đạn xoáy nước của kỹ năng E; hướng phần lõm về phía chiến cơ. */
public class KyNangCao {
    // Vị trí, tuổi và góc xoay; kích thước/tốc độ giữ nguyên trong suốt projectile.
    // Tọa độ góc trên trái và số bước đã bay. Vệt cào tồn tại tối đa 100 bước và gây 350 sát thương.
    private double x,y; private int age;
    public static final int MAX_AGE=100,SIZE=72,DAMAGE=350;
    public static final String SPRITE="vortex.png";
    // Góc xoay của ảnh tính theo radian. Vùng va chạm vẫn là hình vuông song song với trục sân.
    private double angle;
    private final Rectangle bounds=new Rectangle();
    /** Tạo vệt cào tại x, y, hướng ảnh về tàu player. Tham số ignoredLane hiện không được dùng. */
    public KyNangCao(int x,int y,int ignoredLane,NguoiChoi player){this.x=x;this.y=y;aimAt(player);}
    /** Tiến projectile lên trên và cập nhật góc nhìn theo vị trí chiến cơ. */
    public void move(NguoiChoi player){y-=CLAW_PX_PER_SECOND*SIMULATION_STEP_SECONDS;age++;aimAt(player);}
    /** Tính góc từ tâm sprite tới tâm chiến cơ. */
    private void aimAt(NguoiChoi player){
        // Tính hai tâm rồi lấy góc từ vệt cào về tàu bằng atan2. Góc chỉ đổi hướng ảnh, vệt vẫn bay lên.
        double centerX=x+SIZE/2.0,centerY=y+SIZE/2.0;
        double playerX=player.getX()+39,playerY=player.getY()+30;
        angle=Math.atan2(playerY-centerY,playerX-centerX);
    }
    /** Kiểm tra giới hạn thời gian tồn tại hoặc khi projectile đã ra khỏi màn. */
    public boolean done(){return age>=MAX_AGE||y<-SIZE;}
    /** Trả về hoành độ nguyên của vệt cào. */
    public int getX(){return (int)x;}
    /** Trả về tung độ theo pixel nguyên. */
    public int getY(){return (int)y;}
    /** Trả về vùng va chạm hình vuông giữ nguyên kích thước gameplay. */
    public Rectangle getBounds(){bounds.setBounds((int)x,(int)y,SIZE,SIZE);return bounds;}
    /** Sát thương cố định của một lượt kỹ năng Cào. */
    public int getDamage(){return DAMAGE;}
    /** Vẽ hào quang và sprite đã xoay mà không thay đổi ảnh gốc. */
    public void draw(Graphics g){Graphics2D g2=(Graphics2D)g;Composite oldComposite=g2.getComposite();AffineTransform oldTransform=g2.getTransform();g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        // Tăng độ đục trong 5 bước đầu và giảm dần ở 10 bước cuối.
        float alpha=Math.min(1f,Math.min(age/5f,(MAX_AGE-age)/10f));g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,Math.max(0,alpha)));
        g2.setColor(new Color(35,205,255,75));g2.fillOval((int)x-8,(int)y-5,SIZE+16,SIZE+16);
        // Xoay quanh tâm, vẽ ảnh rồi phục hồi độ trong suốt và hệ tọa độ của g.
        g2.rotate(angle,x+SIZE/2.0,y+SIZE/2.0);
        TaiNguyenAnh.draw(g2,SPRITE,(int)x,(int)y,SIZE,SIZE);g2.setComposite(oldComposite);g2.setTransform(oldTransform);}
}
