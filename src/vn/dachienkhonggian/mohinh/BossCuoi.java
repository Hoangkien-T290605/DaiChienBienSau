package vn.dachienkhonggian.mohinh;

import java.awt.*;

/** Quản lý Boss Cá Vua Biển Sâu: HP, ba giai đoạn, chuyển động và chu kỳ tấn công. */
public class BossCuoi {
    // Vị trí và vận tốc ngang; dấu của vx đồng thời quyết định sprite nhìn trái/phải.
    private double x=560,y=55,vx=2.1;
    // HP tối đa của Boss Cá Vua Biển Sâu.
    private int mau=20000;
    private final int mauToiDa=20000;
    // frame điều khiển dao động/vẽ; lanBanCuoi giới hạn nhịp bắn theo thời gian thực.
    private int frame=0;
    private long lanBanCuoi=0;
    private int phase=1;
    private final Rectangle bounds=new Rectangle();
    public BossCuoi(){updateBounds();}

    /** Di chuyển ngang, dao động dọc và tăng tốc theo giai đoạn máu hiện tại. */
    public void move(int boardWidth){
        frame++;
        phase=getPhase();
        double phaseSpeed = phase==1 ? 1.5 : phase==2 ? 2.3 : 3.2; // 90/138/192 px/s
        vx = Math.copySign(phaseSpeed, vx);
        x+=vx;
        if(x<25||x>boardWidth-205)vx=-vx;
        y=55+Math.sin(frame*.035)*12;
        phase=getPhase();
        updateBounds();
    }
    /** Chọn giai đoạn theo các ngưỡng HP toàn phần của Boss. */
    public int getPhase(){
        if(mau>=13334) return 1;
        if(mau>=6667) return 2;
        return 3;
    }
    /** Trả về lượng HP hiện tại và tối đa để kiểm tra kết thúc/hiển thị thanh máu. */
    public int getMau(){return mau;}
    public int getMauToiDa(){return mauToiDa;}
    /** Trả về vùng va chạm thân Boss, nhỏ hơn sprite vẽ. */
    private void updateBounds(){bounds.setBounds((int)x,(int)y,180,110);}
    public Rectangle getBounds(){return bounds;}
    public int getTamX(){return (int)x+90;}
    public int getDay(){return (int)y+102;}
    /** Nhận sát thương mặc định từ đạn người chơi. */
    public boolean nhanSatThuong(){return nhanSatThuong(100);}
    public boolean nhanSatThuong(int damage){mau=Math.max(0,mau-damage);phase=getPhase();return mau==0;}

    /** Kiểm tra thời điểm bắn mà không tiêu thụ lượt nếu volley phải chờ chỗ. */
    public boolean canAttack(long now){
        return now-lanBanCuoi>=attackCooldown();
    }
    public void markAttack(long now){lanBanCuoi=now;}
    private long attackCooldown(){return phase==1?2200L:(phase==2?1900L:1700L);}

    /** Tương thích với các caller cũ cần kiểm tra và đánh dấu cùng lúc. */
    public boolean denLuotBan(long now){
        if(!canAttack(now))return false;
        markAttack(now);
        return true;
    }

    public int getAttackPhase(){return phase;}

    /** Vẽ sprite Boss trái/phải theo chiều di chuyển hiện tại. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int bob=(int)(5*Math.sin(frame*.09));
        // Không vẽ vòng aura/khung tròn bao quanh Boss.
        java.awt.image.BufferedImage image=TaiNguyenAnh.get(vx>0?"CaVuaBienSau_MatPhai.png":"CaVuaBienSau_MatTrai.png");
        int dx=(int)x-20,dy=(int)y-25+bob;
        g2.drawImage(image,dx,dy,220,165,null);
    }
}