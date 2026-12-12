package vn.dachienkhonggian.mohinh;
import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.PLAYER_SPEED_PX_PER_SECOND;

/** Trạng thái chiến cơ, vị trí, di chuyển, vùng va chạm và vẽ sprite. */
public class NguoiChoi {
    // Kích thước logic dùng để chặn di chuyển; sprite vẽ lớn hơn một chút.
    private int x,y,frame=0;
    private double speed=PLAYER_SPEED_PX_PER_SECOND,preciseX,preciseY;
    private static final int WIDTH=78,HEIGHT=60;
    private final Rectangle bounds=new Rectangle();
    // Hai cờ do presenter cập nhật để vẽ khiên và chớp bất tử.
    private boolean shield=false,blink=false,goldScratch=false;
    /** Tạo chiến cơ tại tọa độ bắt đầu của ván chơi. */
    public NguoiChoi(int x,int y){this.x=x;this.y=y;syncPrecisePosition();updateBounds();}
    /** Di chuyển theo hai trục, chuẩn hóa đường chéo và chặn trong khung chơi. */
    public void moveDirection(int dx,int dy,int boardWidth,int boardHeight,double elapsedSeconds){
        if (dx == 0 && dy == 0) return;
        if(!Double.isFinite(elapsedSeconds)||elapsedSeconds<=0)return;
        double length = Math.hypot(dx, dy);
        double distance=speed*elapsedSeconds;
        preciseX=clampX(preciseX+dx/length*distance,boardWidth);
        preciseY=clampY(preciseY+dy/length*distance,boardHeight);
        syncPosition();
        updateBounds();
    }
    /** Vẽ động cơ, trạng thái khiên và chiến cơ theo hiệu ứng nhấp nháy. */
    public void draw(Graphics g,boolean mouseMovement){
        Graphics2D g2=(Graphics2D)g.create();
        g2.translate(preciseX-x,preciseY-y);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int bob=mouseMovement?0:(int)(2*Math.sin(frame*.18));
        int flame=18+(int)(5*Math.sin(frame*.45));
        g2.setColor(new Color(40,220,255,70));g2.fillOval(x+22,y+48,34,flame);
        g2.setColor(new Color(120,250,255,210));g2.fillOval(x+27,y+51,23,flame-3);
        String playerAsset=sprite(shield);
        if(!blink || (frame/12)%2==0) TaiNguyenAnh.draw(g2,playerAsset,x-8,y-10+bob,WIDTH+16,HEIGHT+20);
        if(goldScratch){
            // Vết cào vàng nhỏ chỉ tô nhẹ trên mép chiến cơ, không che khuất thân nhân vật.
            g2.setColor(new Color(255,210,35,230));
            g2.setStroke(new BasicStroke(3f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[]{x+62,x+69,x+75},new int[]{y+10,y+16,y+13},3);
            g2.drawPolyline(new int[]{x+66,x+72,x+78},new int[]{y+20,y+25,y+21},3);
        }
        g2.dispose();
    }
    private double clampX(double value,int boardWidth){return Math.max(8,Math.min(boardWidth-WIDTH-8,value));}
    public static String sprite(boolean shield){return shield?"player_khien.png":"player.png";}
    private double clampY(double value,int boardHeight){return Math.max(11,Math.min(boardHeight-HEIGHT-11,value));}
    private void syncPrecisePosition(){preciseX=x;preciseY=y;}
    private void syncPosition(){x=(int)Math.round(preciseX);y=(int)Math.round(preciseY);}
    /** Trả về vùng va chạm nhỏ hơn sprite để va chạm sát phần thân chiến cơ. */
    private void updateBounds(){bounds.setBounds(x+10,y+9,WIDTH-20,HEIGHT-16);}
    public Rectangle getBounds(){return bounds;}
    /** Cập nhật các trạng thái hiển thị do bộ điều phối gameplay quyết định. */
    public void setSpeed(double s){speed=s;} public void setShield(boolean s){shield=s;} public void setBlink(boolean b){blink=b;}
    public void setGoldScratch(boolean active){goldScratch=active;}
    /** Tọa độ hiện tại được dùng khi bắn, hút vật phẩm và xử lý va chạm. */
    public int getX(){return x;} public int getY(){return y;}
    public void updateAnimation(){frame++;}
    /** Đặt tâm chiến cơ tại tọa độ gameplay, giữ nguyên giới hạn vùng chơi. */
    public void setCenterPosition(double centerX,double centerY,int boardWidth,int boardHeight){
        preciseX=clampX(centerX-WIDTH/2.0,boardWidth);
        preciseY=clampY(centerY-HEIGHT/2.0,boardHeight);
        syncPosition();
        updateBounds();
    }
    /** Đặt chiến cơ tại vị trí hồi sinh gần giữa cạnh dưới màn hình. */
    public void respawn(int boardWidth,int boardHeight){x=boardWidth/2-WIDTH/2;y=boardHeight-92;syncPrecisePosition();updateBounds();}
}
