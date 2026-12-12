package vn.dachienkhonggian.mohinh;
import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;

/** Vật phẩm rơi, nằm lại dưới đáy, bị nam châm hút và được vẽ theo loại. */
public class VatPham {
    /** Các hiệu ứng vật phẩm mà presenter áp dụng khi người chơi nhặt. */
    public enum Loai {
        NANG_CAP("powerup_claw.png"), KHIEU("powerup_shield.png"), TANG_TOC("powerup_speed.png"),
        CAO("powerup_claw.png"), THEM_MANG("powerup_heart.png"), NGoi_SAO("star.png"), NAM_CHAM("magnet.png");
        private final String sprite;
        Loai(String sprite){this.sprite=sprite;}
        public String sprite(){return sprite;}
    }
    public static final HieuUng.Loai PICKUP_EFFECT=HieuUng.Loai.LOANG_NUOC;
    // landedAtMs âm nghĩa là vật phẩm vẫn đang rơi; thời điểm này bắt đầu hạn tồn tại.
    private double x,y; private long landedAtMs=-1; private Loai loai;
    private static final int SIZE=46;
    private static final int FLOOR_Y=WINDOW_HEIGHT-SIZE;
    private final Rectangle bounds=new Rectangle();
    /** Tạo vật phẩm tại vị trí của quái vừa bị tiêu diệt. */
    public VatPham(int x,int y,Loai loai){this.x=x;this.y=y;this.loai=loai;updateBounds();}
    /** Tái khởi tạo instance lấy từ pool mà giữ nguyên quy tắc rơi và chạm đáy. */
    public VatPham reset(int x,int y,Loai loai){this.x=x;this.y=y;this.loai=loai;landedAtMs=-1;updateBounds();return this;}
    private void updateBounds(){bounds.setBounds((int)x-2,(int)y-2,SIZE+4,SIZE+4);}
    /** Rơi với tốc độ đã cấu hình; ghi thời điểm chạm đáy để đếm hạn tồn tại. */
    public void move(long now){
        if(landedAtMs>=0) return;
        y=Math.min(FLOOR_Y,y+ITEM_FALL_SPEED_PX_PER_SECOND*SIMULATION_STEP_SECONDS);
        if(y>=FLOOR_Y) landedAtMs=now;
    }
    /** Hút vật phẩm trong phạm vi về phía chiến cơ theo tốc độ cấu hình. */
    public void magnetMove(NguoiChoi player,double radius){
        double cx=x+SIZE/2.0,cy=y+SIZE/2.0,px=player.getX()+39,py=player.getY()+30,dx=px-cx,dy=py-cy,d=Math.hypot(dx,dy);
        if(d<radius&&d>4){
            double step=MAGNET_PULL_SPEED_PX_PER_SECOND*SIMULATION_STEP_SECONDS;
            x+=dx/d*Math.min(step,d);
            y+=dy/d*Math.min(step,d);
            if(y>=FLOOR_Y) y=FLOOR_Y;
        }
    }
    /** Hết hạn sau khoảng thời gian cấu hình kể từ lúc chạm đáy. */
    public boolean hetManHinh(long now){return landedAtMs>=0&&now-landedAtMs>=ITEM_LIFETIME_MS;}
    /** Trả về vùng nhặt lớn hơn ảnh một chút để thao tác dễ hơn. */
    public Rectangle getBounds(){updateBounds();return bounds;}
    public Loai getLoai(){return loai;}
    /** Vẽ hiệu ứng nhận biết và icon PNG khớp với loại vật phẩm. */
    public void draw(Graphics g){Graphics2D g2=(Graphics2D)g;Stroke oldStroke=g2.getStroke();g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int pulse=2,cx=(int)x+SIZE/2,cy=(int)y+SIZE/2;Color c=glowColor();
        for(int r=34+pulse;r>=20;r-=7){int alpha=Math.max(8,Math.min(48,8+(34-r)*2));g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),alpha));g2.fillOval(cx-r,cy-r,r*2,r*2);}
        g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),95));g2.setStroke(new BasicStroke(1.4f));g2.drawOval(cx-27-pulse,cy-27-pulse,54+pulse*2,54+pulse*2);
        TaiNguyenAnh.draw(g2,loai.sprite(),(int)x-8-pulse/2,(int)y-8-pulse/2,SIZE+16+pulse,SIZE+16+pulse);g2.setStroke(oldStroke);}
    /** Chọn màu quầng sáng theo loại vật phẩm để dễ nhận diện khi rơi. */
    private Color glowColor(){switch(loai){case KHIEU:return new Color(70,205,255);case THEM_MANG:return new Color(255,70,170);case TANG_TOC:return new Color(60,235,255);case NGoi_SAO:return new Color(255,205,35);case NAM_CHAM:return new Color(255,80,150);default:return new Color(90,210,255);}}
}
