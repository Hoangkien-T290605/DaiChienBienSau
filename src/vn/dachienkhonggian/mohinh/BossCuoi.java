package vn.dachienkhonggian.mohinh;

import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;

/** Quản lý Boss Cá Vua Biển Sâu: HP, ba giai đoạn, chuyển động và chu kỳ tấn công. */
public class BossCuoi {
    // Vị trí và vận tốc ngang; dấu của vx đồng thời quyết định sprite nhìn trái/phải.
    private static final int COMBAT_Y = 55;
    private double x=560,y=-152,vx=BOSS_PHASE_ONE_PX_PER_SECOND;
    private boolean entering = true;
    // HP tối đa của Boss Cá Vua Biển Sâu.
    public static final int MAX_HEALTH = 50_000;
    public static final int PHASE_TWO_MIN_HEALTH = Math.ceilDiv(MAX_HEALTH, 3);
    public static final int PHASE_ONE_MIN_HEALTH = Math.ceilDiv(2 * MAX_HEALTH, 3);
    public static final String SPRITE_LEFT="CaVuaBienSau_MatTrai.png";
    public static final double FIRST_AIM_LIMIT=114,FIRST_FORWARD=188,FIRST_FAN_FORWARD=180,FIRST_FAN_LATERAL=13.2;
    public static final double SPIRAL_OUTER=146,SPIRAL_INNER=132;
    public static final double RAIN_AIM_LIMIT=94,RAIN_FORWARD=178,RAIN_SIDE_FORWARD=164,RAIN_SIDE_FACTOR=.55;
    public static final int FIRST_FAN_EACH_SIDE=2,SPIRAL_STREAM_SIZE=8,RAIN_WAVES=2,RAIN_SHOTS_PER_WAVE=3;

    public enum DonTanCong {
        THANG(DanKeDich.LoaiDan.BOSS_CHIEU_1,1),
        THANG_TOA(DanKeDich.LoaiDan.BOSS_CHIEU_1,2*FIRST_FAN_EACH_SIDE+2),
        XOAN_OC(DanKeDich.LoaiDan.SPIRAL_STORM,2*SPIRAL_STREAM_SIZE),
        MUA(DanKeDich.LoaiDan.TARGET_RAIN,RAIN_WAVES*RAIN_SHOTS_PER_WAVE),
        LUOI(DanKeDich.LoaiDan.DEADLY_GRID,0);
        public final DanKeDich.LoaiDan projectile;
        public final int shots;
        DonTanCong(DanKeDich.LoaiDan projectile,int shots){this.projectile=projectile;this.shots=shots;}
    }

    public static DonTanCong attackFor(int phase,int index){
        boolean even=index%2==0;
        return switch(phase){
            case 1 -> even?DonTanCong.THANG_TOA:DonTanCong.THANG;
            case 2 -> even?DonTanCong.XOAN_OC:DonTanCong.MUA;
            default -> even?DonTanCong.LUOI:DonTanCong.XOAN_OC;
        };
    }
    private int mau=MAX_HEALTH;
    // frame điều khiển dao động/vẽ; lanBanCuoi giới hạn nhịp bắn theo thời gian thực.
    private int frame=0;
    private long lanBanCuoi=-1;
    private int phase=1;
    private final Rectangle bounds=new Rectangle();
    public BossCuoi(){updateBounds();}

    /** Di chuyển ngang, dao động dọc và tăng tốc theo giai đoạn máu hiện tại. */
    public void move(int boardWidth){
        if (entering) {
            y = Math.min(COMBAT_Y, y + BOSS_ENTRY_PX_PER_SECOND * SIMULATION_STEP_SECONDS);
            entering = y < COMBAT_Y;
            updateBounds();
            return;
        }
        frame++;
        phase=getPhase();
        double phaseSpeed = phaseSpeed(phase);
        vx = Math.copySign(phaseSpeed, vx);
        x+=vx*SIMULATION_STEP_SECONDS;
        if(x<=25||x>=boardWidth-205){
            x=Math.clamp(x,25,boardWidth-205);
            vx=x<=25 ? phaseSpeed : -phaseSpeed;
        }
        y=COMBAT_Y+Math.sin(frame*.035)*12;
        phase=getPhase();
        updateBounds();
    }
    /** Chọn giai đoạn theo các ngưỡng HP toàn phần của Boss. */
    public int getPhase(){
        if(mau>=PHASE_ONE_MIN_HEALTH) return 1;
        if(mau>=PHASE_TWO_MIN_HEALTH) return 2;
        return 3;
    }
    /** Trả về lượng HP hiện tại và tối đa để kiểm tra kết thúc/hiển thị thanh máu. */
    public int getMau(){return mau;}
    public int getMauToiDa(){return MAX_HEALTH;}
    /** Trả về vùng va chạm thân Boss, nhỏ hơn sprite vẽ. */
    private void updateBounds(){bounds.setBounds((int)x,(int)y,180,110);}
    public Rectangle getBounds(){return bounds;}
    public int getTamX(){return (int)x+90;}
    public int getDay(){return (int)y+102;}
    /** Nhận sát thương mặc định từ đạn người chơi. */
    public boolean nhanSatThuong(){return nhanSatThuong(PLAYER_NORMAL_DAMAGE);}
    public boolean nhanSatThuong(int damage){mau=Math.max(0,mau-damage);phase=getPhase();return mau==0;}

    /** Kiểm tra thời điểm bắn mà không tiêu thụ lượt nếu volley phải chờ chỗ. */
    public boolean canAttack(long now){
        return !entering && millisUntilAttack(now)==0;
    }
    public boolean isEntering(){return entering;}
    /** Số mili giây còn lại theo đồng hồ của ván, dùng để vẽ cảnh báo. */
    public long millisUntilAttack(long now){
        if(lanBanCuoi<0)return 0;
        return Math.max(0,attackCooldown(phase)-(now-lanBanCuoi));
    }
    public void markAttack(long now){lanBanCuoi=now;}
    public static long attackCooldown(int phase){return phase==1?2200L:(phase==2?1900L:1700L);}
    public static double phaseSpeed(int phase){
        return phase==1?BOSS_PHASE_ONE_PX_PER_SECOND:phase==2?BOSS_PHASE_TWO_PX_PER_SECOND:BOSS_PHASE_THREE_PX_PER_SECOND;
    }

    public int getAttackPhase(){return phase;}

    /** Vẽ sprite Boss trái/phải theo chiều di chuyển hiện tại. */
    public void draw(Graphics g){
        if (!g.hitClip((int)x-20,(int)y-30,220,175)) return;
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int bob=(int)(5*Math.sin(frame*.09));
        // Không vẽ vòng aura/khung tròn bao quanh Boss.
        int dx=(int)x-20,dy=(int)y-25+bob;
        TaiNguyenAnh.draw(g2,vx>0?"CaVuaBienSau_MatPhai.png":SPRITE_LEFT,dx,dy,220,165);
    }
}
