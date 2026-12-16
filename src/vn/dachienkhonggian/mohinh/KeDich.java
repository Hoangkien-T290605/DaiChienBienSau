package vn.dachienkhonggian.mohinh;

import java.awt.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.SIMULATION_HZ;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.SIMULATION_STEP_SECONDS;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.PLAYER_NORMAL_DAMAGE;

/**
 * Quái có hành vi riêng theo từng loại.
 * Mỗi loại vừa có chuyển động, nhịp tấn công và hiệu ứng hình ảnh khác nhau.
 */
public class KeDich {
    // Số bước chuyển dần từ tốc độ vào sân sang nhịp bơi chiến đấu.
    private static final int ENTRY_BLEND_STEPS = 12;
    /** Ba trạng thái của cá nhanh gồm tuần tra, lao về phía tàu và bơi trở lên. */
    private enum RedMovement { PATROL, DIVE, ASCEND }
    // Trạng thái mô phỏng; phase làm lệch thời điểm lượn để đội hình bớt đồng bộ.
    // Vị trí giữ phần lẻ, tốc độ tính theo pixel/giây, dấu direction cho biết chiều bơi ngang.
    private double x, y;
    private double combatPixelsPerSecond;
    private int direction = 1;
    private final LoaiKeDich type;
    // Tách nhịp hành vi và nhịp vẽ để ảnh vẫn bơi trong lúc vào sân. phase giúp các cá lệch nhịp.
    private int animationFrame = 0;
    private int swimFrame;
    private int entryBlendRemaining;
    private double phase;
    private int mau;
    // lastAttack điều khiển hồi chiêu.
    // Mốc −1 cho phép bắn ngay khi vào sân nếu đến lượt chung.
    private long lastAttack = -1;
    // Pha di chuyển của Cá nhanh và tọa độ/thời gian tính từ lúc bắt đầu bơi lên.
    // Cá nhanh nhớ độ cao và thời gian đã trôi kể từ khi bắt đầu bơi lên.
    private RedMovement redMovement = RedMovement.PATROL;
    private double redAscentStartY;
    private double redAscentElapsed;
    private boolean facingRight = false; // Ảnh gốc quay mặt trái
    private final Rectangle bounds = new Rectangle();
    // Đích đội hình và thời điểm bắt đầu vào sân. pendingDescent giữ quãng hạ còn lại khi cá thường chạm biên.
    private boolean entering;
    private double entryX, entryY;
    private long entryTime;
    private double pendingDescent;
    // Phân biệt thanh máu thường, giáp và sứa bằng màu trên cùng nền tối.
    private static final Color HEALTH_BACKGROUND = new Color(5,12,35,190);
    private static final Color HEALTH_NORMAL = new Color(80,220,255);
    private static final Color HEALTH_ARMORED = new Color(185,125,255);
    private static final Color HEALTH_JELLY = new Color(90,245,255);

    /** Tạo quái tại tọa độ chỉ định và gán HP theo loại. */
    public KeDich(int x, int y, LoaiKeDich type) {
        this.x = x; this.y = y; this.type = type;
        this.combatPixelsPerSecond = type.getCombatPixelsPerSecond();
        // Dùng vị trí ban đầu x, y để tạo độ lệch pha riêng cho từng cá của loại type.
        this.phase = (x * 0.071) + (y * 0.033);
        this.mau = maxHpFor(type);
        updateBounds();
    }

    /** Trả về máu ban đầu theo thông số của loài t. */
    private int maxHpFor(LoaiKeDich t) { return t.getMaxHp(); }

    /** Nhân tốc độ chiến đấu gốc với hệ số multiplier của cấp hiện tại. */
    public void applyLevelSpeed(double multiplier){
        combatPixelsPerSecond = type.getCombatPixelsPerSecond() * multiplier;
    }
    /** Trả true nếu cá đã vào sân và chưa bắn hoặc đã chờ đủ cooldown mili giây tính đến now. */
    public boolean canAttack(long now, long cooldown){
        return !entering && (lastAttack<0 || now-lastAttack>=cooldown);
    }
    /** Ghi thời điểm bắn now (ms) làm mốc tính hồi đòn riêng của cá. */
    public void markAttack(long now){ lastAttack = now; }

    /** Đặt điểm xuất phát fromX, fromY và mốc startsAt (ms) để cá bơi tới vị trí đội hình. */
    public void startEntry(int fromX, int fromY, long startsAt) {
        // Giữ vị trí đội hình làm đích rồi đưa cá về fromX, fromY để chờ đến mốc startsAt.
        entryX = x;
        entryY = y;
        x = fromX;
        y = fromY;
        entryTime = startsAt;
        entering = true;
        facingRight = x < entryX;
        updateBounds();
    }

    /** Ở thời điểm now (ms), đưa cá vào sân hoặc bơi theo loại, vị trí player và giới hạn boardWidth, boardHeight. */
    public void move(NguoiChoi player, int boardWidth, int boardHeight, long now) {
        if (entering) {
            // Đợi đúng lượt vào sân rồi tính khoảng cách thẳng đến đích bằng định lý Pythagore.
            if (now < entryTime) return;
            swimFrame++;
            double dx = entryX - x, dy = entryY - y;
            double distance = Math.hypot(dx, dy);
            double step = type.getEntryPixelsPerSecond() * SIMULATION_STEP_SECONDS
                    * (0.65 + 0.35 * Math.min(1, distance / 64));
            // Nếu một bước đủ tới đích thì đặt đúng tọa độ để tránh bơi quá vị trí.
            if (distance <= step) {
                x = entryX;
                y = entryY;
                // Bắt đầu quỹ đạo và chu kỳ hoạt ảnh chiến đấu tại vị trí đội hình cũ.
                animationFrame = 0;
                entryBlendRemaining = ENTRY_BLEND_STEPS;
                entering = false;
            } else {
                // Chia từng thành phần cho khoảng cách để lấy hướng đơn vị, sau đó nhân độ dài bước.
                x += step * dx / distance;
                y += step * dy / distance;
            }
            updateBounds();
            return;
        }
        animationFrame++;
        swimFrame++;

        double oldX = x;
        // Hệ số ban đầu là 0,35 và tăng lên 1 trong 12 bước để cá không đột ngột đổi tốc độ.
        double pace = 1.0 - 0.65 * entryBlendRemaining / ENTRY_BLEND_STEPS;
        if(entryBlendRemaining>0)entryBlendRemaining--;
        double step = combatPixelsPerSecond * SIMULATION_STEP_SECONDS * pace;
        switch(type) {
            case BEE:
                // Cá thường: tuần tra ngang, đổi hướng và hạ thấp đội hình.
                x += step * direction;
                if (x <= 12 || x >= boardWidth - 66) {
                    direction *= -1;
                    pendingDescent = 10;
                }
                // Chia quãng hạ 10 pixel thành nhiều bước nhỏ và cộng dao động theo pha.
                double descent = Math.min(pendingDescent, 60 * SIMULATION_STEP_SECONDS);
                y += descent;
                pendingDescent -= descent;
                y += Math.sin(animationFrame * 0.10 + phase) * 0.18;
                break;

            case RED:
                moveRed(player, boardWidth, boardHeight, step);
                break;

            case GIAP:
                // Cá giáp: trôi chậm theo vòng cung, gần như không né.
                x += step * direction;
                y += Math.sin(animationFrame * 0.055 + phase) * 0.32;
                if (x <= 18 || x >= boardWidth - 88) direction *= -1;
                break;

            case PHUN_NUOC:
                // Cá phun nước: tiến/lùi theo trục dọc, giữ khoảng cách với chiến cơ.
                double desiredX = player.getX() + 20;
                double cap = type.getCombatPixelsPerSecond() * SIMULATION_STEP_SECONDS;
                // Dịch theo một phần khoảng cách đến tàu, giới hạn từng bước để cá không nhảy tới đích.
                x += Math.clamp((desiredX - x) * 0.012, -cap, cap) * pace;
                y += Math.sin(animationFrame * 0.08 + phase) * 0.45;
                if (x < 30) x = 30;
                if (x > boardWidth - 90) x = boardWidth - 90;
                break;

            case SUA_DIEN:
                // Sứa điện: lượn hình sin + vòng tròn, tạo cảm giác "bay" trong nước.
                // Bán kính biến thiên và cos tạo mục tiêu ngang dao động quanh tàu. Sứa tiến dần về mục tiêu đó.
                double radius = 55 + 8 * Math.sin(animationFrame * 0.025 + phase);
                double targetX = player.getX() + 25 + Math.cos(animationFrame * 0.035 + phase) * radius;
                double jellyCap = type.getCombatPixelsPerSecond() * SIMULATION_STEP_SECONDS;
                x += Math.clamp((targetX - x) * 0.018, -jellyCap, jellyCap) * pace;
                y += Math.sin(animationFrame * 0.075 + phase) * 1.0;
                break;

            default: break;
        }

        // Cập nhật hướng mặt theo hướng di chuyển thực tế.
        // Bỏ qua dịch chuyển rất nhỏ khi chọn hướng ảnh. Cá nhanh có giới hạn độ sâu riêng.
        if (Math.abs(x - oldX) > 0.05) facingRight = x > oldX;
        if (type != LoaiKeDich.RED && y > boardHeight - 170) y = boardHeight - 170;
        updateBounds();
    }

    /** Điều khiển cá nhanh theo player trong sân boardWidth × boardHeight, với step là bước ngang cơ sở. */
    private void moveRed(NguoiChoi player, int boardWidth, int boardHeight, double step) {
        // Hai mốc theo chiều cao vùng chơi, lệch nhẹ theo pha của từng cá.
        // Lệch hai ngưỡng độ sâu theo từng cá và đặt chu kỳ xét lao là ba giây.
        double phaseOffset = 0.02 * Math.sin(phase);
        double lowerY = boardHeight * (0.64 + phaseOffset);
        double upperY = boardHeight * (0.23 - phaseOffset);
        int dashPeriod = 3 * SIMULATION_HZ;

        if (redMovement == RedMovement.ASCEND) {
            redAscentElapsed += SIMULATION_STEP_SECONDS;
            // Cá ở cấp cao bơi lên nhanh hơn, nhưng thời gian vẫn nằm trong 2,4 đến 3,3 giây.
            double duration = Math.clamp(3.3 * type.getCombatPixelsPerSecond() / combatPixelsPerSecond,
                    2.4, 3.3);
            double progress = Math.min(1, redAscentElapsed / duration);
            // Vuốt cong hai đầu và thêm nhịp lượn nhẹ. Tỷ lệ quãng đường luôn
            // tăng, nên nhịp lượn chỉ đổi tốc độ bơi lên, không kéo cá xuống.
            // Đường cong bậc ba làm êm hai đầu. Nhân dao động với sin để độ lệch về 0 ở đích.
            double eased = progress * progress * (3 - 2 * progress);
            double wave = 0.018 * Math.sin(6 * Math.PI * eased + phase) * Math.sin(Math.PI * eased);
            y = redAscentStartY + (upperY - redAscentStartY) * (eased + wave);
            x += step * direction;
            if (progress == 1) redMovement = RedMovement.PATROL;
        } else {
            // Giữ nhịp lao 3 giây và lệch pha giữa các vị trí trong đội hình.
            // Dùng phần dư và pha riêng để các cá không đồng loạt lao xuống cùng lúc.
            if (redMovement == RedMovement.PATROL && y < lowerY && animationFrame % dashPeriod ==
                    Math.floorMod((int)(phase * SIMULATION_HZ / 6), dashPeriod)) {
                redMovement = RedMovement.DIVE;
            }
            double waveSpeed = 54 * Math.sin(animationFrame * SIMULATION_STEP_SECONDS * 9.6 + phase);
            y += waveSpeed * SIMULATION_STEP_SECONDS;
            double dashDirection = 0;
            if (redMovement == RedMovement.DIVE) {
                // Dấu của khoảng cách ngang xác định hướng đuổi. Khi cách dưới 45 pixel thì trở lại tuần tra.
                dashDirection = Math.signum(player.getX() - x);
                x += dashDirection * step * 1.55;
                y += 69 * SIMULATION_STEP_SECONDS;
                if (Math.abs(player.getX() - x) < 45) {
                    redMovement = RedMovement.PATROL;
                }
            } else {
                x += step * direction;
            }
            // Khi chạm ngưỡng dưới, ghi lại độ cao và đặt lại đồng hồ của quãng bơi lên.
            if (y >= lowerY) {
                // Giữ hướng ngang của cú lao khi chuyển sang bơi lên.
                if (dashDirection != 0) direction = (int) dashDirection;
                redMovement = RedMovement.ASCEND;
                redAscentStartY = y;
                redAscentElapsed = 0;
            }
        }

        // Chạm biên chỉ đổi hướng ngang, kể cả trong lúc đang bơi lên.
        // Chặn tại biên rồi quay vào trong, hủy cú lao nếu đang lao ngang.
        if (x <= 12 || x >= boardWidth - 66) {
            x = Math.clamp(x, 12, boardWidth - 66);
            direction = x <= 12 ? 1 : -1;
            if (redMovement == RedMovement.DIVE) redMovement = RedMovement.PATROL;
        }
        y = Math.max(17, y);
    }

    /** Chọn kích thước theo loài và thu mỗi cạnh vào 5 pixel để giảm va chạm ở viền ảnh. */
    private void updateBounds(){
        int w=type==LoaiKeDich.GIAP?62:(type==LoaiKeDich.SUA_DIEN?50:56);
        int h=type==LoaiKeDich.GIAP?50:(type==LoaiKeDich.SUA_DIEN?58:42);
        bounds.setBounds((int)x+5,(int)y+5,w-10,h-10);
    }

    /** Trả về thời gian chờ giữa hai lần bắn của một cá theo loài type và cấp level, tính bằng mili giây. */
    public static long attackCooldown(LoaiKeDich type,int level) {
        long base;
        // Mỗi loại có thời gian chờ cơ sở riêng, tính theo mili giây.
        switch(type) {
            case RED: base = 3600L; break;
            case GIAP: base = 2100L; break;
            case PHUN_NUOC: base = 1750L; break;
            case SUA_DIEN: base = 2400L; break;
            default: base = 2500L;
        }
        // Mỗi cấp giảm 4,5% thời gian gốc. Hệ số tối thiểu là 0,58 và thời gian cuối ít nhất 1.250 ms.
        return Math.max(1250L, (long)(base * Math.max(0.58, 1.0 - (level - 1) * 0.045)));
    }

    /** Trừ 100 máu và trả true nếu đòn này hạ quái. */
    public boolean nhanSatThuong(){ return nhanSatThuong(PLAYER_NORMAL_DAMAGE); }
    /** Trừ damage, giữ máu không âm và trả true khi quái bị tiêu diệt. */
    public boolean nhanSatThuong(int damage){ mau=Math.max(0,mau-damage); return mau<=0; }
    /** Trả về lượng máu hiện tại sau các lần trúng đòn. */
    public int getMau(){ return mau; }
    /** Trả về máu tối đa của loài để tính phần thanh máu còn đầy. */
    public int getMauToiDa(){ return type.getMaxHp(); }

    /** Trả về vùng va chạm đã cập nhật theo vị trí và loài cá. */
    public Rectangle getBounds(){
        return bounds;
    }
    /** Cung cấp vị trí góc trái cho va chạm, điểm rơi và vẽ sprite. */
    public int getX(){ return (int)x; }
    /** Trả về tọa độ dọc theo pixel nguyên. */
    public int getY(){ return (int)y; }
    /** Trả về loài cá để tra kiểu đạn, điểm gốc và thời gian hồi. */
    public LoaiKeDich getType(){ return type; }

    /** Vẽ sprite theo hướng di chuyển và thanh máu phía trên quái. */
    public void draw(Graphics g) {
        // Bỏ qua cá ngoài vùng vẽ. Kích thước ảnh được chọn riêng cho từng loài.
        if (!g.hitClip((int)x-10,(int)y-17,92,78)) return;
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int bob = (int)(3 * Math.sin(swimFrame * 0.12 + phase));
        int w, h;
        switch(type){
            case GIAP: w=72; h=60; break;
            case RED: w=68; h=62; break;
            case PHUN_NUOC: w=82; h=66; break;
            case SUA_DIEN: w=72; h=72; break;
            default: w=66; h=60;
        }
        // Chỉ hiển thị sprite và thanh máu; bỏ vòng tròn/aura/khung viền quanh quái.
        // Ảnh gốc hướng trái, lật ngang khi quái di chuyển sang phải.
        int drawX=(int)x-10, drawY=(int)y-14+bob;
        TaiNguyenAnh.draw(g2,type.sprite(facingRight),drawX,drawY,w,h);
        // Đặt thanh phía trên cá và tô chiều dài tỷ lệ với máu hiện tại chia máu tối đa.
        int barW=Math.min(66,w-4),barX=(int)x+(w-barW)/2,barY=(int)y-17;
        g2.setColor(HEALTH_BACKGROUND); g2.fillRoundRect(barX,barY,barW,5,5,5);
        g2.setColor(type==LoaiKeDich.GIAP?HEALTH_ARMORED:type==LoaiKeDich.SUA_DIEN?HEALTH_JELLY:HEALTH_NORMAL);
        g2.fillRoundRect(barX,barY,(int)(barW*Math.max(0,mau/(double)getMauToiDa())),5,5,5);
    }
}
