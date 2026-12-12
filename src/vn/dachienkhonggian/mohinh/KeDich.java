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
    private static final int ENTRY_BLEND_STEPS = 12;
    private enum RedMovement { PATROL, DIVE, ASCEND }
    // Trạng thái mô phỏng; phase làm lệch thời điểm lượn để đội hình bớt đồng bộ.
    private double x, y;
    private double combatPixelsPerSecond;
    private int direction = 1;
    private final LoaiKeDich type;
    private int animationFrame = 0;
    private int swimFrame;
    private int entryBlendRemaining;
    private double phase;
    private int mau;
    // lastAttack điều khiển hồi chiêu.
    private long lastAttack = -1;
    // Pha di chuyển của Cá nhanh và tọa độ/thời gian tính từ lúc bắt đầu bơi lên.
    private RedMovement redMovement = RedMovement.PATROL;
    private double redAscentStartY;
    private double redAscentElapsed;
    private boolean facingRight = false; // Ảnh gốc quay mặt trái
    private final Rectangle bounds = new Rectangle();
    private boolean entering;
    private double entryX, entryY;
    private long entryTime;
    private double pendingDescent;
    private static final Color HEALTH_BACKGROUND = new Color(5,12,35,190);
    private static final Color HEALTH_NORMAL = new Color(80,220,255);
    private static final Color HEALTH_ARMORED = new Color(185,125,255);
    private static final Color HEALTH_JELLY = new Color(90,245,255);

    /** Tạo quái tại tọa độ chỉ định và gán HP theo loại. */
    public KeDich(int x, int y, LoaiKeDich type) {
        this.x = x; this.y = y; this.type = type;
        this.combatPixelsPerSecond = type.getCombatPixelsPerSecond();
        this.phase = (x * 0.071) + (y * 0.033);
        this.mau = maxHpFor(type);
        updateBounds();
    }

    /** Lấy HP gốc từ bảng thông số của loại quái. */
    private int maxHpFor(LoaiKeDich t) { return t.getMaxHp(); }

    /** Gán tốc độ nền do bộ điều phối tính theo cấp hiện tại. */
    public void applyLevelSpeed(double multiplier){
        combatPixelsPerSecond = type.getCombatPixelsPerSecond() * multiplier;
    }
    /** Kiểm tra hồi chiêu và ghi nhận thời điểm tấn công mới. */
    public boolean canAttack(long now, long cooldown){
        return !entering && (lastAttack<0 || now-lastAttack>=cooldown);
    }
    public void markAttack(long now){ lastAttack = now; }

    /** Cập nhật hành vi di chuyển riêng, hướng sprite và giới hạn khu vực chơi. */
    public void startEntry(int fromX, int fromY, long startsAt) {
        entryX = x;
        entryY = y;
        x = fromX;
        y = fromY;
        entryTime = startsAt;
        entering = true;
        facingRight = x < entryX;
        updateBounds();
    }

    public void move(NguoiChoi player, int boardWidth, int boardHeight, long now) {
        if (entering) {
            if (now < entryTime) return;
            swimFrame++;
            double dx = entryX - x, dy = entryY - y;
            double distance = Math.hypot(dx, dy);
            double step = type.getEntryPixelsPerSecond() * SIMULATION_STEP_SECONDS
                    * (0.65 + 0.35 * Math.min(1, distance / 64));
            if (distance <= step) {
                x = entryX;
                y = entryY;
                // Bắt đầu quỹ đạo và chu kỳ hoạt ảnh chiến đấu tại vị trí đội hình cũ.
                animationFrame = 0;
                entryBlendRemaining = ENTRY_BLEND_STEPS;
                entering = false;
            } else {
                x += step * dx / distance;
                y += step * dy / distance;
            }
            updateBounds();
            return;
        }
        animationFrame++;
        swimFrame++;

        double oldX = x;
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
                x += Math.clamp((desiredX - x) * 0.012, -cap, cap) * pace;
                y += Math.sin(animationFrame * 0.08 + phase) * 0.45;
                if (x < 30) x = 30;
                if (x > boardWidth - 90) x = boardWidth - 90;
                break;

            case SUA_DIEN:
                // Sứa điện: lượn hình sin + vòng tròn, tạo cảm giác "bay" trong nước.
                double radius = 55 + 8 * Math.sin(animationFrame * 0.025 + phase);
                double targetX = player.getX() + 25 + Math.cos(animationFrame * 0.035 + phase) * radius;
                double jellyCap = type.getCombatPixelsPerSecond() * SIMULATION_STEP_SECONDS;
                x += Math.clamp((targetX - x) * 0.018, -jellyCap, jellyCap) * pace;
                y += Math.sin(animationFrame * 0.075 + phase) * 1.0;
                break;

            default: break;
        }

        // Cập nhật hướng mặt theo hướng di chuyển thực tế.
        if (Math.abs(x - oldX) > 0.05) facingRight = x > oldX;
        if (type != LoaiKeDich.RED && y > boardHeight - 170) y = boardHeight - 170;
        updateBounds();
    }

    private void moveRed(NguoiChoi player, int boardWidth, int boardHeight, double step) {
        // Hai mốc theo chiều cao vùng chơi, lệch nhẹ theo pha của từng cá.
        double phaseOffset = 0.02 * Math.sin(phase);
        double lowerY = boardHeight * (0.64 + phaseOffset);
        double upperY = boardHeight * (0.23 - phaseOffset);
        int dashPeriod = 3 * SIMULATION_HZ;

        if (redMovement == RedMovement.ASCEND) {
            redAscentElapsed += SIMULATION_STEP_SECONDS;
            double duration = Math.clamp(3.3 * type.getCombatPixelsPerSecond() / combatPixelsPerSecond,
                    2.4, 3.3);
            double progress = Math.min(1, redAscentElapsed / duration);
            // Vuốt cong hai đầu và thêm nhịp lượn nhẹ. Tỷ lệ quãng đường luôn
            // tăng, nên nhịp lượn chỉ đổi tốc độ bơi lên, không kéo cá xuống.
            double eased = progress * progress * (3 - 2 * progress);
            double wave = 0.018 * Math.sin(6 * Math.PI * eased + phase) * Math.sin(Math.PI * eased);
            y = redAscentStartY + (upperY - redAscentStartY) * (eased + wave);
            x += step * direction;
            if (progress == 1) redMovement = RedMovement.PATROL;
        } else {
            // Giữ nhịp lao 3 giây và lệch pha giữa các vị trí trong đội hình.
            if (redMovement == RedMovement.PATROL && y < lowerY && animationFrame % dashPeriod ==
                    Math.floorMod((int)(phase * SIMULATION_HZ / 6), dashPeriod)) {
                redMovement = RedMovement.DIVE;
            }
            double waveSpeed = 54 * Math.sin(animationFrame * SIMULATION_STEP_SECONDS * 9.6 + phase);
            y += waveSpeed * SIMULATION_STEP_SECONDS;
            double dashDirection = 0;
            if (redMovement == RedMovement.DIVE) {
                dashDirection = Math.signum(player.getX() - x);
                x += dashDirection * step * 1.55;
                y += 69 * SIMULATION_STEP_SECONDS;
                if (Math.abs(player.getX() - x) < 45) {
                    redMovement = RedMovement.PATROL;
                }
            } else {
                x += step * direction;
            }
            if (y >= lowerY) {
                // Giữ hướng ngang của cú lao khi chuyển sang bơi lên.
                if (dashDirection != 0) direction = (int) dashDirection;
                redMovement = RedMovement.ASCEND;
                redAscentStartY = y;
                redAscentElapsed = 0;
            }
        }

        // Chạm biên chỉ đổi hướng ngang, kể cả trong lúc đang bơi lên.
        if (x <= 12 || x >= boardWidth - 66) {
            x = Math.clamp(x, 12, boardWidth - 66);
            direction = x <= 12 ? 1 : -1;
            if (redMovement == RedMovement.DIVE) redMovement = RedMovement.PATROL;
        }
        y = Math.max(17, y);
    }

    private void updateBounds(){
        int w=type==LoaiKeDich.GIAP?62:(type==LoaiKeDich.SUA_DIEN?50:56);
        int h=type==LoaiKeDich.GIAP?50:(type==LoaiKeDich.SUA_DIEN?58:42);
        bounds.setBounds((int)x+5,(int)y+5,w-10,h-10);
    }

    /** Cooldown tấn công riêng cho từng quái. */
    public static long attackCooldown(LoaiKeDich type,int level) {
        long base;
        switch(type) {
            case RED: base = 3600L; break;
            case GIAP: base = 2100L; break;
            case PHUN_NUOC: base = 1750L; break;
            case SUA_DIEN: base = 2400L; break;
            default: base = 2500L;
        }
        return Math.max(1250L, (long)(base * Math.max(0.58, 1.0 - (level - 1) * 0.045)));
    }

    /** Áp dụng sát thương mặc định 100 điểm. */
    public boolean nhanSatThuong(){ return nhanSatThuong(PLAYER_NORMAL_DAMAGE); }
    /** Trừ HP và trả về true khi quái bị tiêu diệt. */
    public boolean nhanSatThuong(int damage){ mau=Math.max(0,mau-damage); return mau<=0; }
    /** Trả về HP hiện tại và HP tối đa để cập nhật logic/vẽ thanh máu. */
    public int getMau(){ return mau; }
    public int getMauToiDa(){ return type.getMaxHp(); }

    /** Tạo vùng va chạm tương ứng với kích thước từng loại quái. */
    public Rectangle getBounds(){
        return bounds;
    }
    /** Cung cấp vị trí góc trái cho va chạm, điểm rơi và vẽ sprite. */
    public int getX(){ return (int)x; }
    public int getY(){ return (int)y; }
    public LoaiKeDich getType(){ return type; }

    /** Vẽ sprite theo hướng di chuyển và thanh máu phía trên quái. */
    public void draw(Graphics g) {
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
        int barW=Math.min(66,w-4),barX=(int)x+(w-barW)/2,barY=(int)y-17;
        g2.setColor(HEALTH_BACKGROUND); g2.fillRoundRect(barX,barY,barW,5,5,5);
        g2.setColor(type==LoaiKeDich.GIAP?HEALTH_ARMORED:type==LoaiKeDich.SUA_DIEN?HEALTH_JELLY:HEALTH_NORMAL);
        g2.fillRoundRect(barX,barY,(int)(barW*Math.max(0,mau/(double)getMauToiDa())),5,5,5);
    }
}
