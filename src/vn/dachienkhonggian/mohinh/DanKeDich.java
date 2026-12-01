package vn.dachienkhonggian.mohinh;

import java.awt.*;

/** Quản lý vị trí, vận tốc, va chạm và sprite của từng loại đạn địch/Boss. */
public class DanKeDich {
    /** Các kiểu đạn dùng để chọn hình ảnh và vùng va chạm. */
    public enum LoaiDan {
        GIOT, CUA, NUOC, DIEN, RADIAL, BOSS_CHIEU_2, BOSS_CHIEU_3,
        SPIRAL_STORM, TARGET_RAIN, DEADLY_GRID
    }

    // Tọa độ tâm và vector vận tốc; loại đạn giữ nguyên trong suốt vòng đời.
    private double x,y,dx,dy;
    private LoaiDan type;
    private int life=0;
    private final Rectangle bounds=new Rectangle();

    /** Tạo giọt đạn cơ bản hướng xuống. */
    public DanKeDich(int x,int y){ this(x,y,0,3.2,LoaiDan.GIOT); }
    /** Tạo đạn theo vector vận tốc với hình ảnh giọt mặc định. */
    public DanKeDich(int x,int y,double dx,double dy){ this(x,y,dx,dy,LoaiDan.GIOT); }
    /** Tạo đạn theo vector vận tốc và kiểu hình ảnh/va chạm chỉ định. */
    public DanKeDich(int x,int y,double dx,double dy,LoaiDan type){
        this.x=x;this.y=y;this.dx=dx;this.dy=dy;this.type=type;
        updateBounds();
    }

    /** Tái khởi tạo instance lấy từ pool theo đúng kiểu và vector tạo đợt đạn. */
    public DanKeDich reset(int x,int y,double dx,double dy,LoaiDan type){
        this.x=x;this.y=y;this.dx=dx;this.dy=dy;
        this.type=type;
        life=0;
        updateBounds();
        return this;
    }

    /** Cập nhật vị trí theo vector vận tốc; đạn điện có dao động ngang nhẹ. */
    public void move(){
        x+=dx; y+=dy; life++;
        if(type==LoaiDan.DIEN) dx += Math.sin(life*.18)*0.015;
        updateBounds();
    }

    /** Vẽ đúng ảnh theo loại đạn, xoay sprite dài theo vector bay. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        switch(type){
            case GIOT:
                veAnhDan(g2,"Dan_ca_thuong.png",24,24); break;
            case CUA:
                veAnhDan(g2,"Dan_ca_nhanh.png",30,32); break;
            case NUOC:
                veAnhDanXoay(g2, "Dan_CaPhunNuoc.png", 42, 28);
                break;
            case BOSS_CHIEU_2:
                veAnhDanXoay(g2, "Dan_VuaCaBienSau_Chiêu_2.png", 34, 34);
                break;
            case BOSS_CHIEU_3:
                veAnhDanXoay(g2, "Dan_VuaCaBienSau_Chiêu_3.png", 58, 30);
                break;
            case DIEN:
                veAnhDan(g2,"Dan_sua_dien.png",28,28);
                break;
            case RADIAL:
                veAnhDan(g2,"Dan_ca_boc_giap.png",28,28);
                break;
            case SPIRAL_STORM:
                veAnhDan(g2,"Dan_VuaCaBienSau_Chiêu_2.png",30,30); break;
            case TARGET_RAIN:
                veAnhDan(g2,"Dan_VuaCaBienSau_Chiêu_3.png",46,24); break;
            case DEADLY_GRID:
                veAnhDan(g2,"Dan_CaPhunNuoc.png",38,22); break;
            default: break;
        }
    }

    /** Vẽ đạn không cần xoay tại tâm hiện tại. */
    private void veAnhDan(Graphics2D g2,String asset,int w,int h){
        TaiNguyenAnh.draw(g2,asset,(int)x-w/2,(int)y-h/2,w,h);
    }

    /** Xoay sprite theo hướng vector bay để đạn dài luôn chỉ đúng hướng. */
    private void veAnhDanXoay(Graphics2D g2, String asset, int w, int h) {
        try {
            java.awt.image.BufferedImage img=TaiNguyenAnh.get(asset);
            java.awt.geom.AffineTransform old=g2.getTransform();
            g2.translate(x,y);
            g2.rotate(Math.atan2(dy,dx));
            g2.drawImage(img,-w/2,-h/2,w,h,null);
            g2.setTransform(old);
        } catch (IllegalStateException missingAsset) {
            // Tài nguyên đạn bắt buộc phải có trong src/assets.
        }
    }

    /** Trả về hộp va chạm của đạn theo kích thước loại đạn. */
    public Rectangle getBounds(){
        return bounds;
    }
    private void updateBounds(){
        int s=(type==LoaiDan.NUOC?22:((type==LoaiDan.BOSS_CHIEU_2||type==LoaiDan.BOSS_CHIEU_3)?26:10));
        bounds.setBounds((int)x-s/2,(int)y-s/2,s,s+8);
    }
    public int getY(){return (int)y;}
    public int getX(){return (int)x;}
}