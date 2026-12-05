package vn.dachienkhonggian.mohinh;
import java.awt.*;

/** Trạng thái chiến cơ, vị trí, di chuyển, vùng va chạm và vẽ sprite. */
public class NguoiChoi {
    // Kích thước logic dùng để chặn di chuyển; sprite vẽ lớn hơn một chút.
    private int x,y,frame=0;
    private double speed=300,preciseX,preciseY;
    private static final int WIDTH=78,HEIGHT=60;
    private final Rectangle bounds=new Rectangle();
    // Hai cờ do presenter cập nhật để vẽ khiên và chớp bất tử.
    private boolean shield=false,blink=false,goldScratch=false;
    /** Tạo chiến cơ tại tọa độ bắt đầu của ván chơi. */
    public NguoiChoi(int x,int y){this.x=x;this.y=y;syncPrecisePosition();updateBounds();}
    public void moveLeft(){preciseX=Math.max(8,preciseX-speed/60.0);syncPosition();updateBounds();}
    public void moveRight(int boardWidth){preciseX=clampX(preciseX+speed/60.0,boardWidth);syncPosition();updateBounds();}
    public void moveUp(){preciseY=Math.max(11,preciseY-speed/60.0);syncPosition();updateBounds();}
    public void moveDown(int boardHeight){preciseY=clampY(preciseY+speed/60.0,boardHeight);syncPosition();updateBounds();}
    /** Di chuyển theo hai trục, chuẩn hóa đường chéo và chặn trong khung chơi. */
    public void moveDirection(int dx, int dy, int boardWidth, int boardHeight) {
        moveDirection(dx,dy,boardWidth,boardHeight,1.0/60.0);
    }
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
    /** Di chuyển thẳng tới mục tiêu chuột theo tốc độ tối đa, không nội suy. */
    public void moveTowards(double mouseX,double mouseY,int boardWidth,int boardHeight,double elapsedSeconds){
        if(!Double.isFinite(elapsedSeconds)||elapsedSeconds<=0)return;
        double targetX=clampX(mouseX-39,boardWidth);
        double targetY=clampY(mouseY-30,boardHeight);
        double deltaX=targetX-preciseX;
        double deltaY=targetY-preciseY;
        double distance = Math.hypot(deltaX, deltaY);
        if (distance == 0) return;

        double maxDistance=speed*elapsedSeconds;
        if (distance <= maxDistance) {
            preciseX=targetX;
            preciseY=targetY;
        } else {
            preciseX+=deltaX/distance*maxDistance;
            preciseY+=deltaY/distance*maxDistance;
        }
        preciseX=clampX(preciseX,boardWidth);
        preciseY=clampY(preciseY,boardHeight);
        syncPosition();
        updateBounds();
    }
    /** Vẽ động cơ, trạng thái khiên và chiến cơ theo hiệu ứng nhấp nháy. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g.create();
        g2.translate(preciseX-x,preciseY-y);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        frame++; int bob=(int)(2*Math.sin(frame*.18)),flame=18+(int)(5*Math.sin(frame*.45));
        g2.setColor(new Color(40,220,255,70));g2.fillOval(x+22,y+48,34,flame);
        g2.setColor(new Color(120,250,255,210));g2.fillOval(x+27,y+51,23,flame-3);
        String playerAsset=shield?"player_khien.png":"player.png";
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
    /** Move directly to a point in mouse-movement mode. */
    public void setPosition(int x,int y,int boardWidth,int boardHeight){
        this.x=(int)Math.round(clampX(x,boardWidth));
        this.y=(int)Math.round(clampY(y,boardHeight));
        syncPrecisePosition();
        updateBounds();
    }
    /** Đặt chiến cơ tại vị trí hồi sinh gần giữa cạnh dưới màn hình. */
    public void respawn(int boardWidth,int boardHeight){x=boardWidth/2-WIDTH/2;y=boardHeight-92;syncPrecisePosition();updateBounds();}
}
