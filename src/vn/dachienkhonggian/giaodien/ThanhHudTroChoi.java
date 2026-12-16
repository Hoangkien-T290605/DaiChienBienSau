package vn.dachienkhonggian.giaodien;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;
import vn.dachienkhonggian.dieukhien.CauHinhUngDung;
import vn.dachienkhonggian.dieuphoi.TrinhDieuPhoiTroChoi;
import vn.dachienkhonggian.mohinh.TaiNguyenAnh;
import vn.dachienkhonggian.mohinh.NguoiChoi;
import vn.dachienkhonggian.mohinh.DanNguoiChoi;
import vn.dachienkhonggian.mohinh.VatPham;

/** Thanh thông tin chung và vùng nhận click kỹ năng. */
final class ThanhHudTroChoi {
    // Màu nền, viền và nhãn dùng chung. Màu sáng, vàng, xám và hồng phân biệt trạng thái và cảnh báo.
    static final Color BACKGROUND = new Color(5,21,36);
    private static final Color BORDER = new Color(70,157,177);
    private static final Color DIVIDER = new Color(34,69,86);
    private static final Color LABEL = new Color(157,202,216);
    private static final Color ACTIVE = new Color(119,236,222);
    private static final Color GOLD = new Color(255,217,112);
    private static final Color MUTED = new Color(129,149,164);
    private static final Color DANGER = new Color(255,122,155);
    // Các cỡ chữ riêng cho mô tả, nhãn, giá trị và số cấp.
    private static final Font SMALL = new Font("Dialog", Font.PLAIN, 13);
    private static final Font LABEL_FONT = new Font("Dialog", Font.BOLD, 12);
    private static final Font VALUE = new Font("Dialog", Font.BOLD, 15);
    private static final Font LEVEL = new Font("Dialog", Font.BOLD, 19);
    // Tính vị trí mỗi nhóm từ chiều rộng nhóm trước để ba kỹ năng và ba ô hiệu lực không chồng nhau.
    private static final int SKILLS_X = 242;
    private static final int SKILL_WIDTH = 144;
    private static final int ITEMS_X = SKILLS_X + 3*SKILL_WIDTH;
    private static final int ITEM_WIDTH = 113;
    private static final int LEVEL_X = ITEMS_X + 3*ITEM_WIDTH;
    // Tên, ảnh, nhãn phím và mã phím dùng cùng chỉ số theo thứ tự khiên, tốc độ, cào.
    private static final String[] SKILL_NAMES = {"Khiên", "Tốc", "Cào"};
    private static final String[] SKILL_ICONS = {CauHinhUngDung.SHIELD_ICON, CauHinhUngDung.BOOST_ICON, CauHinhUngDung.CLAW_ICON};
    private final String[] keys = new String[3];
    private final int[] keyCodes = new int[3];

    /** Tra điểm x, y trên HUD, trả mã kỹ năng 1–3 hoặc 0 nếu nằm ngoài các ô. */
    int skillAt(int x, int y) {
        if (x < SKILLS_X || x >= ITEMS_X || y < 22 || y >= CauHinhUngDung.HUD_HEIGHT) return 0;
        // Trừ lề trái, chia nguyên cho chiều rộng ô và cộng 1 để đổi chỉ số mảng sang mã kỹ năng.
        return (x-SKILLS_X)/SKILL_WIDTH + 1;
    }

    /** Đọc trạng thái từ game để vẽ bốn nhóm thông tin lên g. */
    void draw(Graphics2D g, TrinhDieuPhoiTroChoi game) {
        // Vẽ hai viền ngang và ba đường chia cột trước khi đặt tiêu đề.
        g.setColor(BORDER);
        g.drawLine(0,0,CauHinhUngDung.WINDOW_WIDTH,0);
        g.drawLine(0,CauHinhUngDung.HUD_HEIGHT-1,CauHinhUngDung.WINDOW_WIDTH,CauHinhUngDung.HUD_HEIGHT-1);
        g.setColor(DIVIDER);
        g.drawLine(SKILLS_X,10,SKILLS_X,70);
        g.drawLine(ITEMS_X,10,ITEMS_X,70);
        g.drawLine(LEVEL_X,10,LEVEL_X,70);
        heading(g,"CHIẾN CƠ",14);
        heading(g,"KỸ NĂNG",SKILLS_X+13);
        heading(g,"VẬT PHẨM HIỆU LỰC",ITEMS_X+13);
        heading(g,"CẤP ĐỘ",LEVEL_X+15);
        drawShip(g,game);
        // Dùng phím đã gán trong cấu hình và đọc riêng hạn dùng của mỗi hiệu ứng từ ván hiện tại.
        var config=CauHinhDieuKhien.getInstance();
        drawSkill(g,game,0,config.getShield());
        drawSkill(g,game,1,config.getSpeed());
        drawSkill(g,game,2,config.getClaw());
        drawEffect(g,0,"Nam châm",VatPham.Loai.NAM_CHAM.sprite(),game.getMagnetRemainingMs(),CauHinhUngDung.MAGNET_DURATION_MS);
        drawEffect(g,1,"Đạn vàng",DanNguoiChoi.sprite(true),game.getGoldClawEffectRemainingMs(),TrinhDieuPhoiTroChoi.GOLD_CLAW_EFFECT_MS);
        drawEffect(g,2,"Bất tử",NguoiChoi.sprite(true),game.getRespawnProtectionRemainingMs(),CauHinhUngDung.PLAYER_RESPAWN_INVULNERABILITY_MS);
        drawLevel(g,game);
    }

    /** Đặt tiêu đề title tại hoành độ x trên g, cùng đường cơ sở với các cột khác. */
    private void heading(Graphics2D g, String title, int x) {
        g.setFont(LABEL_FONT);
        g.setColor(LABEL);
        g.drawString(title,x,17);
    }

    /** Vẽ trên g hình tàu, mạng, điểm và số đòn còn chịu được theo trạng thái game. */
    private void drawShip(Graphics2D g, TrinhDieuPhoiTroChoi game) {
        TaiNguyenAnh.draw(g,NguoiChoi.sprite(game.isShieldActive() || game.getRespawnProtectionRemainingMs()>0),14,26,50,40);
        g.setFont(VALUE);
        g.setColor(Color.WHITE);
        g.drawString(game.getLives()+" mạng",70,41);
        g.setColor(GOLD);
        String score=Integer.toString(game.getScore());
        // Trừ chiều rộng chuỗi để mép phải của điểm luôn cố định dù số chữ số thay đổi.
        g.drawString(score,228-g.getFontMetrics().stringWidth(score),41);
        g.setFont(SMALL);
        g.setColor(LABEL);
        g.drawString("Chịu đòn",70,63);
        // Mỗi ô sáng ứng với một đòn còn chịu được trước khi mất mạng.
        for(int i=0;i<CauHinhUngDung.PLAYER_HITS_PER_LIFE;i++){
            g.setColor(i<CauHinhUngDung.PLAYER_HITS_PER_LIFE-game.getHitCount()?ACTIVE:DIVIDER);
            g.fillRoundRect(133+i*22,55,16,7,5,5);
        }
        g.setColor(LABEL);
        g.drawString("Điểm",228-g.getFontMetrics().stringWidth("Điểm"),63);
    }

    /** Vẽ kỹ năng ở ô index trên g theo mã phím keyCode và số lượt, thời gian hồi đọc từ game. */
    private void drawSkill(Graphics2D g, TrinhDieuPhoiTroChoi game, int index, int keyCode) {
        int x=SKILLS_X+13+index*SKILL_WIDTH;
        int skill=index+1;
        int charges=game.getSkillCharges(skill);
        long cooldown=game.getSkillCooldownRemaining(skill);
        boolean active=game.isSkillActive(skill);
        // Chỉ đổi mã thành tên phím khi chưa có tên hoặc người chơi đã gán lại.
        if (keys[index]==null || keyCodes[index]!=keyCode) {
            keys[index]=KeyEvent.getKeyText(keyCode);
            keyCodes[index]=keyCode;
        }
        TaiNguyenAnh.draw(g,SKILL_ICONS[index],x,31,32,32);
        g.setColor(active?ACTIVE:charges==0?MUTED:Color.WHITE);
        g.setFont(VALUE);
        g.drawString(SKILL_NAMES[index]+" ×"+charges,x+39,42);
        g.setFont(SMALL);
        g.setColor(LABEL);
        String key = keys[index];
        // Rút ngắn dần đến khi chuỗi kèm dấu ba chấm vừa chiều rộng 98 pixel.
        if (g.getFontMetrics().stringWidth(key)>98) {
            int length=key.length();
            while(length>0 && g.getFontMetrics().stringWidth(key.substring(0,length)+"…")>98) length--;
            key=key.substring(0,length)+"…";
        }
        g.drawString(key,x+39,57);
        // Ưu tiên trạng thái đang dùng, sau đó xét hồi chiêu, hết lượt và sẵn sàng.
        g.setColor(active?ACTIVE:cooldown>0?GOLD:charges==0?MUTED:ACTIVE);
        String state=active?(cooldown>0?"Dùng · "+seconds(cooldown):"Đang dùng")
                :cooldown>0?"Hồi "+seconds(cooldown):charges==0?"Hết lượt":"Sẵn sàng";
        g.drawString(state,x+39,72);
    }

    /** Vẽ nhãn label và ảnh icon tại ô slot trên g nếu thời gian còn lại remaining dương. total là tổng thời lượng tính bằng ms. */
    private void drawEffect(Graphics2D g,int slot,String label,String icon,long remaining,long total) {
        if(remaining<=0) return;
        int x=ITEMS_X+13+slot*ITEM_WIDTH;
        TaiNguyenAnh.draw(g,icon,x,32,28,28);
        g.setFont(SMALL);
        g.setColor(Color.WHITE);
        g.drawString(label,x+32,43);
        g.setColor(LABEL);
        g.drawString(seconds(remaining),x+32,58);
        // Chia số thực để chiều dài thanh giảm dần theo phần thời gian còn lại.
        bar(g,x,66,ITEM_WIDTH-19,4,remaining/(double)total,ACTIVE);
    }

    /** Vẽ trên g tiến độ diệt quái hoặc máu và giai đoạn Cá Vua theo trạng thái game. */
    private void drawLevel(Graphics2D g,TrinhDieuPhoiTroChoi game) {
        int x=LEVEL_X+15;
        var boss=game.getBossCuoi();
        g.setFont(LEVEL);
        g.setColor(Color.WHITE);
        // Khi chưa có Cá Vua, thay tạm số mục tiêu bằng thông báo hoàn thành cấp trước.
        if(boss==null) {
            g.drawString(game.getLevel()+" / "+CauHinhUngDung.TOTAL_LEVELS,x,43);
            g.setFont(SMALL);
            g.setColor(game.showLevelNotice()?ACTIVE:LABEL);
            g.drawString(game.showLevelNotice()?"Hoàn thành cấp "+(game.getLevel()-1):
                    game.getCompletedTargets()+" / "+game.getLevelTargets()+" mục tiêu",x+68,43);
            bar(g,x,57,220,7,game.getCompletedTargets()/(double)game.getLevelTargets(),ACTIVE);
        } else {
            g.setFont(VALUE);
            g.drawString("Cá Vua Biển Sâu",x,37);
            // Dùng tỷ lệ máu cho cả chiều dài thanh và phần trăm. Ưu tiên báo tiến vào rồi báo sắp tấn công.
            double health=boss.getMau()/(double)boss.getMauToiDa();
            bar(g,x,45,220,6,health,DANGER);
            g.setFont(SMALL);
            g.setColor(game.isBossAttackWarning()?GOLD:LABEL);
            String status=boss.isEntering()?"Đang tiến vào":game.isBossAttackWarning()?"Pha "+boss.getAttackPhase()+" · Sắp tấn công"
                    :"Giai đoạn "+boss.getAttackPhase()+" / 3";
            g.drawString(status,x,69);
            g.drawString(Math.round(health*100)+"% HP",x+161,69);
        }
    }

    /** Vẽ thanh tại x, y kích thước w × h trên g. Tô phần fraction bằng màu color, giới hạn từ 0 đến 1. */
    private void bar(Graphics2D g,int x,int y,int w,int h,double fraction,Color color) {
        g.setColor(DIVIDER);
        g.fillRoundRect(x,y,w,h,h,h);
        g.setColor(color);
        int fill=(int)Math.round(w*Math.clamp(fraction,0,1));
        if(fill>0)g.fillRoundRect(x,y,fill,h,h,h);
    }

    /** Đổi millis thành chuỗi giây làm tròn lên để thời gian dương dưới một giây vẫn hiện 1s. */
    private static String seconds(long millis) {
        return ((millis+999)/1000)+"s";
    }
}
