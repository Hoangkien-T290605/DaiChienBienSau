package vn.dachienkhonggian.mohinh;
import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.PLAYER_SPEED_PX_PER_SECOND;

/** Trạng thái chiến cơ, vị trí, di chuyển, vùng va chạm và vẽ sprite. */
public class NguoiChoi {
    // Kích thước logic dùng để chặn di chuyển; sprite vẽ lớn hơn một chút.
    // Tọa độ nguyên dùng cho va chạm. preciseX và preciseY giữ phần lẻ để không mất quãng đường khi làm tròn.
    private int x,y,frame=0;
    private double speed=PLAYER_SPEED_PX_PER_SECOND,preciseX,preciseY;
    // Kích thước thân tàu dùng để căn tâm, chặn biên và tính vùng trúng đòn.
    private static final int WIDTH=78,HEIGHT=60;
    private final Rectangle bounds=new Rectangle();
    // Ba cờ điều khiển ảnh khiên, chớp hồi sinh và dấu cào vàng trên thân tàu.
    private boolean shield=false,blink=false,goldScratch=false;
    /** Đặt góc trái trên của tàu tại x, y và đồng bộ vị trí chính xác cùng vùng va chạm. */
    public NguoiChoi(int x,int y){this.x=x;this.y=y;syncPrecisePosition();updateBounds();}
    /** Đi theo hướng dx, dy trong elapsedSeconds giây, chuẩn hóa đường chéo và chặn trong sân boardWidth × boardHeight. */
    public void moveDirection(int dx,int dy,int boardWidth,int boardHeight,double elapsedSeconds){
        // Bỏ qua khi đứng yên hoặc thời gian không hợp lệ, tránh chia cho độ dài 0.
        if (dx == 0 && dy == 0) return;
        if(!Double.isFinite(elapsedSeconds)||elapsedSeconds<=0)return;
        // Chuẩn hóa hướng dx, dy để đi chéo không nhanh hơn đi thẳng. Quãng đường bằng vận tốc nhân số giây.
        double length = Math.hypot(dx, dy);
        double distance=speed*elapsedSeconds;
        preciseX=clampX(preciseX+dx/length*distance,boardWidth);
        preciseY=clampY(preciseY+dy/length*distance,boardHeight);
        // Đồng bộ tọa độ nguyên và vùng va chạm sau khi giới hạn vị trí trong sân.
        syncPosition();
        updateBounds();
    }
    /** Vẽ động cơ, khiên và tàu trên g. Cờ mouseMovement quyết định có bỏ nhịp nhấp nhô khi dùng chuột hay không. */
    public void draw(Graphics g,boolean mouseMovement){
        // Vẽ trên bản sao của g và bù lại phần lẻ để hình ảnh di chuyển mượt.
        Graphics2D g2=(Graphics2D)g.create();
        g2.translate(preciseX-x,preciseY-y);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // Khi điều khiển bằng chuột, bỏ dao động thân tàu. Luồng sáng phía sau vẫn thay đổi chiều dài.
        int bob=mouseMovement?0:(int)(2*Math.sin(frame*.18));
        int flame=18+(int)(5*Math.sin(frame*.45));
        g2.setColor(new Color(40,220,255,70));g2.fillOval(x+22,y+48,34,flame);
        g2.setColor(new Color(120,250,255,210));g2.fillOval(x+27,y+51,23,flame-3);
        String playerAsset=sprite(shield);
        // Nếu đang chớp thì đổi giữa hiện và ẩn ảnh sau mỗi nhóm 12 bước.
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
    /** Giới hạn hoành độ value trong sân rộng boardWidth, chừa 8 pixel ở mỗi bên. */
    private double clampX(double value,int boardWidth){return Math.max(8,Math.min(boardWidth-WIDTH-8,value));}
    /** Trả về tên ảnh tàu theo trạng thái bảo vệ shield. */
    public static String sprite(boolean shield){return shield?"player_khien.png":"player.png";}
    /** Giới hạn tung độ value trong sân cao boardHeight, chừa 11 pixel trên và dưới. */
    private double clampY(double value,int boardHeight){return Math.max(11,Math.min(boardHeight-HEIGHT-11,value));}
    /** Đặt lại vị trí chính xác từ tọa độ nguyên khi tạo hoặc hồi sinh tàu. */
    private void syncPrecisePosition(){preciseX=x;preciseY=y;}
    /** Làm tròn vị trí để lấy tọa độ pixel mà vẫn giữ phần lẻ cho lần di chuyển sau. */
    private void syncPosition(){x=(int)Math.round(preciseX);y=(int)Math.round(preciseY);}
    /** Cập nhật vùng trúng nhỏ hơn thân tàu để các mép ảnh không bị tính là trúng đòn. */
    private void updateBounds(){bounds.setBounds(x+10,y+9,WIDTH-20,HEIGHT-16);}
    /** Trả về vùng thân tàu dùng khi xét trúng đòn và nhặt đồ. */
    public Rectangle getBounds(){return bounds;}
    /** Đặt vận tốc di chuyển s theo pixel/giây. */
    public void setSpeed(double s){speed=s;}
    /** Bật hoặc tắt hình khiên theo cờ s. */
    public void setShield(boolean s){shield=s;}
    /** Bật hoặc tắt nhấp nháy khi hồi sinh theo cờ b. */
    public void setBlink(boolean b){blink=b;}
    /** Hiện hai vệt vàng trên tàu khi active bật. */
    public void setGoldScratch(boolean active){goldScratch=active;}
    /** Trả về hoành độ tàu dùng khi bắn, hút vật phẩm và xét va chạm. */
    public int getX(){return x;}
    /** Trả về tung độ theo pixel nguyên. */
    public int getY(){return y;}
    /** Tăng bộ đếm dùng cho nhịp chớp, dao động và luồng sáng đuôi tàu. */
    public void updateAnimation(){frame++;}
    /** Đặt tâm chiến cơ tại tọa độ gameplay, giữ nguyên giới hạn vùng chơi. */
    public void setCenterPosition(double centerX,double centerY,int boardWidth,int boardHeight){
        // Trừ nửa kích thước để đổi tâm chuột centerX, centerY thành góc trái trên rồi chặn theo biên.
        preciseX=clampX(centerX-WIDTH/2.0,boardWidth);
        preciseY=clampY(centerY-HEIGHT/2.0,boardHeight);
        syncPosition();
        updateBounds();
    }
    /** Đưa tàu về giữa gần đáy sân boardWidth × boardHeight rồi đồng bộ tọa độ và vùng trúng. */
    public void respawn(int boardWidth,int boardHeight){x=boardWidth/2-WIDTH/2;y=boardHeight-92;syncPrecisePosition();updateBounds();}
}
