package vn.dachienkhonggian.mohinh;
import java.awt.*;

/** Vật phẩm rơi, nằm lại dưới đáy, bị nam châm hút và được vẽ theo loại. */
public class VatPham {
    /** Các hiệu ứng vật phẩm mà presenter áp dụng khi người chơi nhặt. */
    public enum Loai { NANG_CAP, KHIEU, TANG_TOC, CAO, THEM_MANG, NGoi_SAO, NAM_CHAM }
    // landedAtMs âm nghĩa là vật phẩm vẫn đang rơi; thời điểm này bắt đầu hạn tồn tại.
    private double x,y; private long landedAtMs=-1; private Loai loai;
    private static final int SIZE=46;
    private static final int FLOOR_Y=720-SIZE;
    private final Rectangle bounds=new Rectangle();
    /** Tạo vật phẩm tại vị trí của quái vừa bị tiêu diệt. */
    public VatPham(int x,int y,Loai loai){this.x=x;this.y=y;this.loai=loai;updateBounds();}
    /** Tái khởi tạo instance lấy từ pool mà giữ nguyên quy tắc rơi và chạm đáy. */
    public VatPham reset(int x,int y,Loai loai){this.x=x;this.y=y;this.loai=loai;landedAtMs=-1;updateBounds();return this;}
    private void updateBounds(){bounds.setBounds((int)x-2,(int)y-2,SIZE+4,SIZE+4);}
    /** Rơi với tốc độ đã cấu hình; ghi thời điểm chạm đáy để đếm hạn tồn tại. */
    public void move(NguoiChoi player,long now){
        if(landedAtMs>=0) return;
        y=Math.min(FLOOR_Y,y+vn.dachienkhonggian.dieukhien.CauHinhUngDung.ITEM_FALL_SPEED_PX_PER_SECOND/60.0);
        if(y>=FLOOR_Y) landedAtMs=now;
    }
    /** Cập nhật bằng đồng hồ hiện tại khi không cần truyền thời gian từ bên gọi. */
    public void move(NguoiChoi player){move(player,System.currentTimeMillis());}
    public void move(){move(new NguoiChoi(0,0));}
    /** Hút vật phẩm trong phạm vi về phía chiến cơ theo tốc độ cấu hình. */
    public void magnetMove(NguoiChoi player,double radius){
        double cx=x+SIZE/2.0,cy=y+SIZE/2.0,px=player.getX()+39,py=player.getY()+30,dx=px-cx,dy=py-cy,d=Math.hypot(dx,dy);
        if(d<radius&&d>4){
            double step=350.0/60.0;
            x+=dx/d*Math.min(step,d);
            y+=dy/d*Math.min(step,d);
            if(y>=FLOOR_Y) y=FLOOR_Y;
        }
    }
    /** Hết hạn sau khoảng thời gian cấu hình kể từ lúc chạm đáy. */
    public boolean hetManHinh(long now){return landedAtMs>=0&&now-landedAtMs>=vn.dachienkhonggian.dieukhien.CauHinhUngDung.ITEM_LIFETIME_MS;}
    public boolean hetManHinh(){return hetManHinh(System.currentTimeMillis());}
    /** Trả về vùng nhặt lớn hơn ảnh một chút để thao tác dễ hơn. */
    public Rectangle getBounds(){updateBounds();return bounds;}
    public Loai getLoai(){return loai;}
    /** Vẽ hiệu ứng nhận biết và icon PNG khớp với loại vật phẩm. */
    public void draw(Graphics g){Graphics2D g2=(Graphics2D)g;Stroke oldStroke=g2.getStroke();g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int pulse=2,cx=(int)x+SIZE/2,cy=(int)y+SIZE/2;Color c=glowColor();
        for(int r=34+pulse;r>=20;r-=7){int alpha=Math.max(8,Math.min(48,8+(34-r)*2));g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),alpha));g2.fillOval(cx-r,cy-r,r*2,r*2);}
        g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),95));g2.setStroke(new BasicStroke(1.4f));g2.drawOval(cx-27-pulse,cy-27-pulse,54+pulse*2,54+pulse*2);
        String asset;switch(loai){
            case KHIEU:asset="powerup_shield.png";break;case THEM_MANG:asset="powerup_heart.png";break;
            case TANG_TOC:asset="powerup_speed.png";break;case CAO:asset="powerup_claw.png";break;
            case NANG_CAP:asset="powerup_claw.png";break;
            case NGoi_SAO:asset="star.png";break;case NAM_CHAM:asset="magnet.png";break;
            default:asset="powerup_claw.png";break;
        }
        TaiNguyenAnh.draw(g2,asset,(int)x-8-pulse/2,(int)y-8-pulse/2,SIZE+16+pulse,SIZE+16+pulse);g2.setStroke(oldStroke);}
    /** Chọn màu quầng sáng theo loại vật phẩm để dễ nhận diện khi rơi. */
    private Color glowColor(){switch(loai){case KHIEU:return new Color(70,205,255);case THEM_MANG:return new Color(255,70,170);case TANG_TOC:return new Color(60,235,255);case NGoi_SAO:return new Color(255,205,35);case NAM_CHAM:return new Color(255,80,150);default:return new Color(90,210,255);}}
}
