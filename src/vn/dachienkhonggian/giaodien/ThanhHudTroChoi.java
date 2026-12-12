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
    static final Color BACKGROUND = new Color(5,21,36);
    private static final Color BORDER = new Color(70,157,177);
    private static final Color DIVIDER = new Color(34,69,86);
    private static final Color LABEL = new Color(157,202,216);
    private static final Color ACTIVE = new Color(119,236,222);
    private static final Color GOLD = new Color(255,217,112);
    private static final Color MUTED = new Color(129,149,164);
    private static final Color DANGER = new Color(255,122,155);
    private static final Font SMALL = new Font("Dialog", Font.PLAIN, 13);
    private static final Font LABEL_FONT = new Font("Dialog", Font.BOLD, 12);
    private static final Font VALUE = new Font("Dialog", Font.BOLD, 15);
    private static final Font LEVEL = new Font("Dialog", Font.BOLD, 19);
    private static final int SKILLS_X = 242;
    private static final int SKILL_WIDTH = 144;
    private static final int ITEMS_X = SKILLS_X + 3*SKILL_WIDTH;
    private static final int ITEM_WIDTH = 113;
    private static final int LEVEL_X = ITEMS_X + 3*ITEM_WIDTH;
    private static final String[] SKILL_NAMES = {"Khiên", "Tốc", "Cào"};
    private static final String[] SKILL_ICONS = {CauHinhUngDung.SHIELD_ICON, CauHinhUngDung.BOOST_ICON, CauHinhUngDung.CLAW_ICON};
    private final String[] keys = new String[3];
    private final int[] keyCodes = new int[3];

    int skillAt(int x, int y) {
        if (x < SKILLS_X || x >= ITEMS_X || y < 22 || y >= CauHinhUngDung.HUD_HEIGHT) return 0;
        return (x-SKILLS_X)/SKILL_WIDTH + 1;
    }

    void draw(Graphics2D g, TrinhDieuPhoiTroChoi game) {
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
        var config=CauHinhDieuKhien.getInstance();
        drawSkill(g,game,0,config.getShield());
        drawSkill(g,game,1,config.getSpeed());
        drawSkill(g,game,2,config.getClaw());
        drawEffect(g,0,"Nam châm",VatPham.Loai.NAM_CHAM.sprite(),game.getMagnetRemainingMs(),CauHinhUngDung.MAGNET_DURATION_MS);
        drawEffect(g,1,"Đạn vàng",DanNguoiChoi.sprite(true),game.getGoldClawEffectRemainingMs(),TrinhDieuPhoiTroChoi.GOLD_CLAW_EFFECT_MS);
        drawEffect(g,2,"Bất tử",NguoiChoi.sprite(true),game.getRespawnProtectionRemainingMs(),CauHinhUngDung.PLAYER_RESPAWN_INVULNERABILITY_MS);
        drawLevel(g,game);
    }

    private void heading(Graphics2D g, String title, int x) {
        g.setFont(LABEL_FONT);
        g.setColor(LABEL);
        g.drawString(title,x,17);
    }

    private void drawShip(Graphics2D g, TrinhDieuPhoiTroChoi game) {
        TaiNguyenAnh.draw(g,NguoiChoi.sprite(game.isShieldActive() || game.getRespawnProtectionRemainingMs()>0),14,26,50,40);
        g.setFont(VALUE);
        g.setColor(Color.WHITE);
        g.drawString(game.getLives()+" mạng",70,41);
        g.setColor(GOLD);
        String score=Integer.toString(game.getScore());
        g.drawString(score,228-g.getFontMetrics().stringWidth(score),41);
        g.setFont(SMALL);
        g.setColor(LABEL);
        g.drawString("Chịu đòn",70,63);
        for(int i=0;i<CauHinhUngDung.PLAYER_HITS_PER_LIFE;i++){
            g.setColor(i<CauHinhUngDung.PLAYER_HITS_PER_LIFE-game.getHitCount()?ACTIVE:DIVIDER);
            g.fillRoundRect(133+i*22,55,16,7,5,5);
        }
        g.setColor(LABEL);
        g.drawString("Điểm",228-g.getFontMetrics().stringWidth("Điểm"),63);
    }

    private void drawSkill(Graphics2D g, TrinhDieuPhoiTroChoi game, int index, int keyCode) {
        int x=SKILLS_X+13+index*SKILL_WIDTH;
        int skill=index+1;
        int charges=game.getSkillCharges(skill);
        long cooldown=game.getSkillCooldownRemaining(skill);
        boolean active=game.isSkillActive(skill);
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
        if (g.getFontMetrics().stringWidth(key)>98) {
            int length=key.length();
            while(length>0 && g.getFontMetrics().stringWidth(key.substring(0,length)+"…")>98) length--;
            key=key.substring(0,length)+"…";
        }
        g.drawString(key,x+39,57);
        g.setColor(active?ACTIVE:cooldown>0?GOLD:charges==0?MUTED:ACTIVE);
        String state=active?(cooldown>0?"Dùng · "+seconds(cooldown):"Đang dùng")
                :cooldown>0?"Hồi "+seconds(cooldown):charges==0?"Hết lượt":"Sẵn sàng";
        g.drawString(state,x+39,72);
    }

    private void drawEffect(Graphics2D g,int slot,String label,String icon,long remaining,long total) {
        if(remaining<=0) return;
        int x=ITEMS_X+13+slot*ITEM_WIDTH;
        TaiNguyenAnh.draw(g,icon,x,32,28,28);
        g.setFont(SMALL);
        g.setColor(Color.WHITE);
        g.drawString(label,x+32,43);
        g.setColor(LABEL);
        g.drawString(seconds(remaining),x+32,58);
        bar(g,x,66,ITEM_WIDTH-19,4,remaining/(double)total,ACTIVE);
    }

    private void drawLevel(Graphics2D g,TrinhDieuPhoiTroChoi game) {
        int x=LEVEL_X+15;
        var boss=game.getBossCuoi();
        g.setFont(LEVEL);
        g.setColor(Color.WHITE);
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

    private void bar(Graphics2D g,int x,int y,int w,int h,double fraction,Color color) {
        g.setColor(DIVIDER);
        g.fillRoundRect(x,y,w,h,h,h);
        g.setColor(color);
        int fill=(int)Math.round(w*Math.clamp(fraction,0,1));
        if(fill>0)g.fillRoundRect(x,y,fill,h,h,h);
    }

    private static String seconds(long millis) {
        return ((millis+999)/1000)+"s";
    }
}
