package vn.dachienkhonggian.mohinh;

import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.SIMULATION_STEP_SECONDS;

/** Quản lý vị trí, vận tốc, va chạm và sprite của từng loại đạn địch/Boss. */
public class DanKeDich {
    private static final double VORTEX_TURN_SECONDS = 1.5;
    /** Các kiểu đạn dùng để chọn hình ảnh và vùng va chạm. */
    public enum LoaiDan {
        GIOT(235,"Dan_ca_thuong.png",24,24,10,false),
        CUA(265,"Dan_ca_nhanh.png",30,32,10,false),
        NUOC(260,"Dan_CaPhunNuoc.png",42,28,22,true),
        DIEN(225,"Dan_sua_dien.png",28,28,10,false),
        RADIAL(245,"Dan_ca_boc_giap.png",28,28,10,false),
        BOSS_CHIEU_1(260,TaiNguyenAnh.BOSS_ORB,24,24,22,false),
        BOSS_CHIEU_1_TOA(245,TaiNguyenAnh.BOSS_ORB,16,16,10,false),
        SPIRAL_STORM(146,"Dan_VuaCaBienSau_Chiêu_2.png",30,30,10,false),
        TARGET_RAIN(210,"Dan_VuaCaBienSau_Chiêu_3.png",46,24,10,false),
        DEADLY_GRID(114,TaiNguyenAnh.BOSS_VORTEX,38,22,10,false);

        private final double maxPixelsPerSecond;
        private final String sprite;
        private final int width,height,hitWidth;
        private final boolean rotates;
        LoaiDan(double maxPixelsPerSecond,String sprite,int width,int height,int hitWidth,boolean rotates){
            this.maxPixelsPerSecond=maxPixelsPerSecond;
            this.sprite=sprite;
            this.width=width;
            this.height=height;
            this.hitWidth=hitWidth;
            this.rotates=rotates;
        }
        public String sprite(){return sprite;}
        public double maxPixelsPerSecond(){return maxPixelsPerSecond;}
    }

    // Tọa độ tâm và vận tốc theo pixel thiết kế/giây.
    private double x,y,dx,dy;
    private LoaiDan type;
    private int life=0;
    private final Rectangle bounds=new Rectangle();

    /** Tạo giọt đạn cơ bản hướng xuống. */
    public DanKeDich(int x,int y){ this(x,y,0,192,LoaiDan.GIOT); }
    /** Tạo đạn theo vector vận tốc với hình ảnh giọt mặc định. */
    public DanKeDich(int x,int y,double dx,double dy){ this(x,y,dx,dy,LoaiDan.GIOT); }
    /** Tạo đạn theo vector vận tốc và kiểu hình ảnh/va chạm chỉ định. */
    public DanKeDich(int x,int y,double dx,double dy,LoaiDan type){
        reset(x,y,dx,dy,type);
    }

    /** Tái khởi tạo instance lấy từ pool theo đúng kiểu và vector tạo đợt đạn. */
    public DanKeDich reset(int x,int y,double dx,double dy,LoaiDan type){
        this.x=x;this.y=y;this.dx=dx;this.dy=dy;
        this.type=type;
        limitVelocity();
        life=0;
        updateBounds();
        return this;
    }

    /** Cập nhật vị trí theo vector vận tốc; đạn điện có dao động ngang nhẹ. */
    public void move(){
        x+=dx*SIMULATION_STEP_SECONDS;
        y+=dy*SIMULATION_STEP_SECONDS;
        life++;
        if(type==LoaiDan.DIEN){
            dx+=Math.sin(life*.18)*0.9;
            limitVelocity();
        }
        updateBounds();
    }

    private void limitVelocity(){
        double magnitude=Math.hypot(dx,dy);
        if(magnitude>type.maxPixelsPerSecond){
            double scale=type.maxPixelsPerSecond/magnitude;
            dx*=scale;
            dy*=scale;
        }
    }

    /** Vẽ đúng ảnh theo loại đạn, xoay sprite dài theo vector bay. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        if(type==LoaiDan.BOSS_CHIEU_1 || type==LoaiDan.BOSS_CHIEU_1_TOA){
            TaiNguyenAnh.drawBossOrb(g2,(int)bounds.getCenterX(),(int)bounds.getCenterY(),type.width);
        }else if(type==LoaiDan.DEADLY_GRID){
            double turns=life*SIMULATION_STEP_SECONDS/VORTEX_TURN_SECONDS;
            TaiNguyenAnh.drawBossVortex(g2,bounds.getCenterX(),bounds.getCenterY(),turns*2*Math.PI);
        }else if(type.rotates){
            java.awt.geom.AffineTransform old=g2.getTransform();
            g2.translate(x,y);
            g2.rotate(Math.atan2(dy,dx));
            TaiNguyenAnh.draw(g2,type.sprite,-type.width/2,-type.height/2,type.width,type.height);
            g2.setTransform(old);
        }else{
            TaiNguyenAnh.draw(g2,type.sprite,(int)x-type.width/2,(int)y-type.height/2,type.width,type.height);
        }
    }

    /** Trả về hộp va chạm của đạn theo kích thước loại đạn. */
    public Rectangle getBounds(){
        return bounds;
    }
    private void updateBounds(){
        int s=type.hitWidth;
        bounds.setBounds((int)x-s/2,(int)y-s/2,s,s+8);
    }
    public int getY(){return (int)y;}
    public int getX(){return (int)x;}
}
