package vn.dachienkhonggian.mohinh;

import java.awt.*;

/**
 * Quái có hành vi riêng theo từng loại.
 * Mỗi loại vừa có chuyển động, nhịp tấn công và hiệu ứng hình ảnh khác nhau.
 */
public class KeDich {
    // Trạng thái mô phỏng; phase làm lệch thời điểm lượn để đội hình bớt đồng bộ.
    private double x, y;
    private double speed = 1;
    private int direction = 1;
    private final LoaiKeDich type;
    private int animationFrame = 0;
    private double phase;
    private int mau;
    // lastAttack điều khiển hồi chiêu; attackPulse là nhịp nhấn hình ảnh khi bắn.
    private long lastAttack = 0;
    private int attackPulse = 0;
    private boolean dash = false;
    private boolean facingRight = false; // Ảnh gốc quay mặt trái
    private final Rectangle bounds = new Rectangle();

    /** Tạo quái tại tọa độ chỉ định và gán HP theo loại. */
    public KeDich(int x, int y, LoaiKeDich type) {
        this.x = x; this.y = y; this.type = type;
        this.phase = (x * 0.071) + (y * 0.033);
        this.mau = maxHpFor(type);
        updateBounds();
    }

    /** Lấy HP gốc từ bảng thông số của loại quái. */
    private int maxHpFor(LoaiKeDich t) { return t.getMaxHp(); }

    /** Gán tốc độ nền do bộ điều phối tính theo cấp hiện tại. */
    public void setSpeed(double speed){ this.speed = speed; }
    /** Kiểm tra hồi chiêu và ghi nhận thời điểm tấn công mới. */
    public boolean canAttack(long now, long cooldown){ return now - lastAttack >= cooldown; }
    public void markAttack(long now){ lastAttack = now; attackPulse = 8; }

    /** Trả về số nhịp hiệu ứng tấn công còn lại. */
    public int getAttackPulse(){ return attackPulse; }

    /** Cập nhật hành vi di chuyển riêng, hướng sprite và giới hạn khu vực chơi. */
    public void move(NguoiChoi player, int boardWidth, int boardHeight) {
        animationFrame++;
        if (attackPulse > 0) attackPulse--;

        double oldX = x;
        switch(type) {
            case BEE:
                // Cá thường: tuần tra ngang, đổi hướng và hạ thấp đội hình.
                x += speed * direction;
                if (x <= 12 || x >= boardWidth - 66) {
                    direction *= -1;
                    y += 10;
                }
                y += Math.sin(animationFrame * 0.10 + phase) * 0.18;
                break;

            case RED:
                // Cá nhanh: zig-zag rộng, thỉnh thoảng lao về phía vị trí người chơi.
                x += speed * 1.0 * direction;
                y += Math.sin(animationFrame * 0.16 + phase) * 0.9;
                if (!dash && animationFrame % 180 == (int)(phase * 10) % 180) dash = true;
                if (dash) {
                    x += Math.signum(player.getX() - x) * Math.max(1.8, speed * 1.8);
                    y += 1.15;
                    if (Math.abs(player.getX() - x) < 45) dash = false;
                }
                if (x <= 12 || x >= boardWidth - 66) direction *= -1;
                break;

            case GIAP:
                // Cá giáp: trôi chậm theo vòng cung, gần như không né.
                x += speed * direction;
                y += Math.sin(animationFrame * 0.055 + phase) * 0.32;
                if (x <= 18 || x >= boardWidth - 88) direction *= -1;
                break;

            case PHUN_NUOC:
                // Cá phun nước: tiến/lùi theo trục dọc, giữ khoảng cách với chiến cơ.
                double desiredX = player.getX() + 20;
                x += Math.max(-1.5, Math.min(1.5, (desiredX - x) * 0.012));
                y += Math.sin(animationFrame * 0.08 + phase) * 0.45;
                if (x < 30) x = 30;
                if (x > boardWidth - 90) x = boardWidth - 90;
                break;

            case SUA_DIEN:
                // Sứa điện: lượn hình sin + vòng tròn, tạo cảm giác "bay" trong nước.
                double radius = 55 + 8 * Math.sin(animationFrame * 0.025 + phase);
                double targetX = player.getX() + 25 + Math.cos(animationFrame * 0.035 + phase) * radius;
                x += (targetX - x) * 0.018;
                y += Math.sin(animationFrame * 0.075 + phase) * 1.0;
                break;

            default: break;
        }

        // Cập nhật hướng mặt theo hướng di chuyển thực tế.
        if (Math.abs(x - oldX) > 0.05) facingRight = x > oldX;
        if (y > boardHeight - 170) y = boardHeight - 170;
        updateBounds();
    }

    private void updateBounds(){
        int w=type==LoaiKeDich.GIAP?62:(type==LoaiKeDich.SUA_DIEN?50:56);
        int h=type==LoaiKeDich.GIAP?50:(type==LoaiKeDich.SUA_DIEN?58:42);
        bounds.setBounds((int)x+5,(int)y+5,w-10,h-10);
    }

    /** Cooldown tấn công riêng cho từng quái. */
    public long attackCooldown(int level) {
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

    /** Trả về độ lệch ngắm dùng bởi các kiểu tấn công của quái. */
    public double getAimOffset(){ return type == LoaiKeDich.RED ? 0.75 : 0.35; }

    public void tangMauTheoCap(int level) { /* Máu cố định theo bảng sáu loại quái. */ }

    /** Áp dụng sát thương mặc định 100 điểm. */
    public boolean nhanSatThuong(){ return nhanSatThuong(100); }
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
        Graphics2D g2=(Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int bob = (int)(3 * Math.sin(animationFrame * 0.12 + phase));
        int w, h; String asset;
        switch(type){
            case GIAP: w=72; h=60; asset=facingRight?"CaBocGiap_MatPhai.png":"CaBocGiap_MatTrai.png"; break;
            case RED: w=68; h=62; asset=facingRight?"CaNhanh_MatPhai.png":"CaNhanh_MatTrai.png"; break;
            case PHUN_NUOC: w=82; h=66; asset=facingRight?"CaPhunNuoc_MatPhai.png":"CaPhunNuoc_MatTrai.png"; break;
            case SUA_DIEN: w=72; h=72; asset="SuaDien.png"; break;
            default: w=66; h=60; asset=facingRight?"CaThuong_MatPhai.png":"CaThuong_MatTrai.png";
        }
        // Chỉ hiển thị sprite và thanh máu; bỏ vòng tròn/aura/khung viền quanh quái.
        // Ảnh gốc hướng trái, lật ngang khi quái di chuyển sang phải.
        java.awt.image.BufferedImage image = TaiNguyenAnh.get(asset);
        int drawX=(int)x-10, drawY=(int)y-14+bob;
        g2.drawImage(image, drawX, drawY, w, h, null);
        int barW=Math.min(66,w-4),barX=(int)x+(w-barW)/2,barY=(int)y-17;
        g2.setColor(new Color(5,12,35,190)); g2.fillRoundRect(barX,barY,barW,5,5,5);
        g2.setColor(type==LoaiKeDich.GIAP?new Color(185,125,255):type==LoaiKeDich.SUA_DIEN?new Color(90,245,255):new Color(80,220,255));
        g2.fillRoundRect(barX,barY,(int)(barW*Math.max(0,mau/(double)getMauToiDa())),5,5,5);
    }
}
