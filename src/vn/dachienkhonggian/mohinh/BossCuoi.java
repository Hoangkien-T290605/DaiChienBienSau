package vn.dachienkhonggian.mohinh;

import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;

/** Quản lý Boss Cá Vua Biển Sâu: HP, ba giai đoạn, chuyển động và chu kỳ tấn công. */
public class BossCuoi {
    // Vị trí và vận tốc ngang; dấu của vx đồng thời quyết định sprite nhìn trái/phải.
    // Cá Vua xuất phát phía trên màn hình, đi xuống mốc COMBAT_Y rồi mới di chuyển ngang.
    private static final int COMBAT_Y = 55;
    private double x=560,y=-152,vx=BOSS_PHASE_ONE_PX_PER_SECOND;
    private boolean entering = true;
    // HP tối đa của Boss Cá Vua Biển Sâu.
    // Chia thanh máu thành ba khoảng, làm tròn lên để so sánh trực tiếp với số máu nguyên.
    public static final int MAX_HEALTH = 50_000;
    public static final int PHASE_TWO_MIN_HEALTH = Math.ceilDiv(MAX_HEALTH, 3);
    public static final int PHASE_ONE_MIN_HEALTH = Math.ceilDiv(2 * MAX_HEALTH, 3);
    public static final String SPRITE_LEFT="CaVuaBienSau_MatTrai.png";
    // Vận tốc tính theo pixel/giây. Đòn đầu giới hạn độ lệch ngang, hai vòng xoắn có tốc độ riêng.
    public static final double FIRST_AIM_LIMIT=114,FIRST_FORWARD=188,FIRST_FAN_FORWARD=180,FIRST_FAN_LATERAL=13.2;
    public static final double SPIRAL_OUTER=146,SPIRAL_INNER=132;
    // Mưa có giới hạn ngắm và hệ số vận tốc riêng cho hai viên bên. Dòng sau quy định số tia và số đợt.
    public static final double RAIN_AIM_LIMIT=94,RAIN_FORWARD=178,RAIN_SIDE_FORWARD=164,RAIN_SIDE_FACTOR=.55;
    public static final int FIRST_FAN_EACH_SIDE=2,SPIRAL_STREAM_SIZE=8,RAIN_WAVES=2,RAIN_SHOTS_PER_WAVE=3;

    /** Mỗi đòn mang loại đạn và số viên để bộ điều phối kiểm tra giới hạn trước khi bắn. */
    public enum DonTanCong {
        THANG(DanKeDich.LoaiDan.BOSS_CHIEU_1,1),
        // Đếm cả viên nhắm chính và viên giữa quạt. Lưới dùng số tọa độ thực tế nên đặt 0 ở đây.
        THANG_TOA(DanKeDich.LoaiDan.BOSS_CHIEU_1,2*FIRST_FAN_EACH_SIDE+2),
        XOAN_OC(DanKeDich.LoaiDan.SPIRAL_STORM,2*SPIRAL_STREAM_SIZE),
        MUA(DanKeDich.LoaiDan.TARGET_RAIN,RAIN_WAVES*RAIN_SHOTS_PER_WAVE),
        LUOI(DanKeDich.LoaiDan.DEADLY_GRID,0);
        public final DanKeDich.LoaiDan projectile;
        public final int shots;
        /** Ghép loại đạn projectile với số viên định trước shots của đòn. */
        DonTanCong(DanKeDich.LoaiDan projectile,int shots){this.projectile=projectile;this.shots=shots;}
    }

    /** Trả về đòn theo giai đoạn phase và tính chẵn lẻ của chỉ số loạt index, bắt đầu từ 0. */
    public static DonTanCong attackFor(int phase,int index){
        boolean even=index%2==0;
        // Giai đoạn đầu xen kẽ tỏa và thẳng, tiếp theo xoắn và mưa, cuối cùng lưới và xoắn.
        return switch(phase){
            case 1 -> even?DonTanCong.THANG_TOA:DonTanCong.THANG;
            case 2 -> even?DonTanCong.XOAN_OC:DonTanCong.MUA;
            default -> even?DonTanCong.LUOI:DonTanCong.XOAN_OC;
        };
    }
    private int mau=MAX_HEALTH;
    // Đếm nhịp dao động, nhớ lần bắn gần nhất (−1 khi chưa bắn) và giai đoạn hiện tại.
    private int frame=0;
    private long lanBanCuoi=-1;
    private int phase=1;
    private final Rectangle bounds=new Rectangle();
    /** Đặt vùng va chạm tại vị trí xuất phát ngoài mép trên. */
    public BossCuoi(){updateBounds();}

    /** Di chuyển ngang, dao động dọc và tăng tốc theo giai đoạn máu hiện tại. */
    public void move(int boardWidth){
        // Chặn tại độ cao chiến đấu và bỏ qua chuyển động ngang trong bước vào sân.
        if (entering) {
            y = Math.min(COMBAT_Y, y + BOSS_ENTRY_PX_PER_SECOND * SIMULATION_STEP_SECONDS);
            entering = y < COMBAT_Y;
            updateBounds();
            return;
        }
        frame++;
        phase=getPhase();
        double phaseSpeed = phaseSpeed(phase);
        // Giữ dấu vận tốc cũ khi đổi tốc độ để chuyển giai đoạn không làm đảo hướng.
        vx = Math.copySign(phaseSpeed, vx);
        x+=vx*SIMULATION_STEP_SECONDS;
        // Giới hạn theo chiều rộng boardWidth rồi đổi hướng vào trong khi chạm biên.
        if(x<=25||x>=boardWidth-205){
            x=Math.clamp(x,25,boardWidth-205);
            vx=x<=25 ? phaseSpeed : -phaseSpeed;
        }
        // Dao động 12 pixel quanh độ cao chiến đấu theo số bước đã chạy.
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
    /** Trả về lượng máu hiện tại của Cá Vua. */
    public int getMau(){return mau;}
    /** Trả về máu ban đầu làm mẫu số khi tính tỷ lệ thanh máu. */
    public int getMauToiDa(){return MAX_HEALTH;}
    /** Cập nhật vùng va chạm 180 × 110 pixel, nhỏ hơn ảnh hiển thị. */
    private void updateBounds(){bounds.setBounds((int)x,(int)y,180,110);}
    /** Trả về hình chữ nhật kiểm tra va chạm đã cập nhật theo vị trí. */
    public Rectangle getBounds(){return bounds;}
    /** Trả về hoành độ giữa vùng va chạm rộng 180 pixel. */
    public int getTamX(){return (int)x+90;}
    /** Trả về tung độ phát đạn gần mép dưới của Cá Vua. */
    public int getDay(){return (int)y+102;}
    /** Nhận sát thương mặc định từ đạn người chơi. */
    public boolean nhanSatThuong(){return nhanSatThuong(PLAYER_NORMAL_DAMAGE);}
    /** Trừ damage, chặn máu ở 0 và cập nhật giai đoạn. Trả true khi đã hết máu. */
    public boolean nhanSatThuong(int damage){mau=Math.max(0,mau-damage);phase=getPhase();return mau==0;}

    /** Trả true nếu đã vào sân và hết hồi đòn tại thời điểm now (ms). Việc kiểm tra chưa ghi nhận lượt bắn. */
    public boolean canAttack(long now){
        return !entering && millisUntilAttack(now)==0;
    }
    /** Cho biết Cá Vua còn đang đi từ ngoài màn hình vào sân hay không. */
    public boolean isEntering(){return entering;}
    /** Trả số mili giây còn phải chờ tính từ thời điểm now của ván để giao diện báo trước đòn. */
    public long millisUntilAttack(long now){
        // Chưa bắn lần nào thì không phải chờ. Các lần sau trừ thời gian đã trôi khỏi khoảng hồi.
        if(lanBanCuoi<0)return 0;
        return Math.max(0,attackCooldown(phase)-(now-lanBanCuoi));
    }
    /** Ghi thời điểm now theo mili giây sau khi bắn thành công. */
    public void markAttack(long now){lanBanCuoi=now;}
    /** Trả về thời gian hồi tính bằng mili giây, giảm dần khi phase tăng từ 1 đến 3. */
    public static long attackCooldown(int phase){return phase==1?2200L:(phase==2?1900L:1700L);}
    /** Tra tốc độ ngang theo giai đoạn phase, tính bằng pixel/giây. */
    public static double phaseSpeed(int phase){
        return phase==1?BOSS_PHASE_ONE_PX_PER_SECOND:phase==2?BOSS_PHASE_TWO_PX_PER_SECOND:BOSS_PHASE_THREE_PX_PER_SECOND;
    }

    /** Trả về giai đoạn đã cập nhật để bộ điều phối chọn đòn. */
    public int getAttackPhase(){return phase;}

    /** Vẽ sprite Boss trái/phải theo chiều di chuyển hiện tại. */
    public void draw(Graphics g){
        // Bỏ qua ảnh nằm ngoài vùng cần vẽ của g. Độ nhấp nhô chỉ áp dụng cho ảnh.
        if (!g.hitClip((int)x-20,(int)y-30,220,175)) return;
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int bob=(int)(5*Math.sin(frame*.09));
        // Không vẽ vòng aura/khung tròn bao quanh Boss.
        int dx=(int)x-20,dy=(int)y-25+bob;
        // Dấu của vận tốc ngang quyết định dùng ảnh quay mặt phải hay trái.
        TaiNguyenAnh.draw(g2,vx>0?"CaVuaBienSau_MatPhai.png":SPRITE_LEFT,dx,dy,220,165);
    }
}
