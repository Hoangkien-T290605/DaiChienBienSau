package vn.dachienkhonggian.giaodien;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.List;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;
import vn.dachienkhonggian.dieuphoi.TrinhDieuPhoiTroChoi;
import vn.dachienkhonggian.mohinh.*;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;
import static vn.dachienkhonggian.mohinh.BossCuoi.DonTanCong.*;

/** Danh mục cuộn của menu, lấy hình và thông số từ các đối tượng chiến đấu. */
final class BachKhoaBienSau {
    static final List<String> TABS=List.of("CHIẾN CƠ","KẺ ĐỊCH","KỸ NĂNG","VẬT PHẨM");
    private static final Rectangle VIEWPORT=new Rectangle(91,157,1097,424);
    private static final Rectangle TRACK=new Rectangle(1195,157,10,424);
    private static final int GAP=12, CARD_HEIGHT=196, WIDE_HEIGHT=133, BOSS_HEIGHT=176;
    private static final Color CARD=new Color(11,36,53);
    private static final Color LINE=new Color(39,86,102);
    private static final Color CYAN=new Color(118,232,221);
    private static final Color TEXT=new Color(221,236,243);
    private static final Color SUBTLE=new Color(152,193,209);
    private static final Font TITLE=new Font("Dialog",Font.BOLD,21);
    private static final Font DETAIL=new Font("Dialog",Font.PLAIN,16);
    private static final Font STATS=new Font("Dialog",Font.BOLD,15);
    private static final Font CAPTION=new Font("Dialog",Font.PLAIN,12);
    private record Visual(String caption,String sprite,HieuUng effect) {}
    private record Card(String name,String facts,List<Visual> images,List<String> text) {}
    private record Row(int height,List<Card> cards) {}

    private final HieuUng shield=still(TrinhDieuPhoiTroChoi.SHIELD_EFFECT);
    private final HieuUng boost=still(TrinhDieuPhoiTroChoi.BOOST_EFFECT);
    private final HieuUng claw=still(TrinhDieuPhoiTroChoi.CLAW_EFFECT);
    private final HieuUng pickup=still(VatPham.PICKUP_EFFECT);
    private final HieuUng defeat=still(HieuUng.Loai.NO);
    private int tab,scroll,maxScroll;
    private List<Row> rows=List.of();

    int tab(){return tab;}

    void select(int index){
        tab=Math.floorMod(index,TABS.size());
        scroll=0;
        rows=switch(tab){
            case 1 -> enemies();
            case 2 -> skills();
            case 3 -> items();
            default -> ship();
        };
        maxScroll=Math.max(0,rows.stream().mapToInt(row->row.height()+GAP).sum()-GAP-VIEWPORT.height);
    }

    boolean contains(int x,int y){return VIEWPORT.contains(x,y) || TRACK.contains(x,y);}
    boolean scrollbarContains(int x,int y){return maxScroll>0 && TRACK.contains(x,y);}
    void scrollBy(int delta){scroll=Math.clamp(scroll+delta,0,maxScroll);}
    void scrollToEnd(boolean end){scroll=end?maxScroll:0;}
    void positionScrollbar(int y){
        scroll=Math.clamp((int)Math.round(maxScroll*(y-TRACK.y)/(double)TRACK.height),0,maxScroll);
    }

    void draw(Graphics2D g){
        Graphics2D body=(Graphics2D)g.create();
        body.clip(VIEWPORT);
        int y=VIEWPORT.y-scroll;
        for(Row row:rows){
            if(y+row.height()>VIEWPORT.y && y<VIEWPORT.y+VIEWPORT.height){
                int width=row.cards().size()==1?VIEWPORT.width:(VIEWPORT.width-GAP)/2;
                for(int i=0;i<row.cards().size();i++){
                    drawCard(body,row.cards().get(i),VIEWPORT.x+i*(width+GAP),y,width,row.height());
                }
            }
            y+=row.height()+GAP;
        }
        body.dispose();
        if(maxScroll>0){
            int thumb=Math.max(34,TRACK.height*TRACK.height/(TRACK.height+maxScroll));
            int top=TRACK.y+(TRACK.height-thumb)*scroll/maxScroll;
            g.setColor(LINE);
            g.fillRoundRect(TRACK.x,TRACK.y,TRACK.width,TRACK.height,8,8);
            g.setColor(CYAN);
            g.fillRoundRect(TRACK.x,top,TRACK.width,thumb,8,8);
        }
    }

    private static void drawCard(Graphics2D g,Card card,int x,int y,int width,int height){
        g.setColor(CARD);
        g.fillRoundRect(x,y,width,height,14,14);
        g.setColor(LINE);
        g.drawRoundRect(x,y,width-1,height-1,14,14);
        g.setColor(Color.WHITE);
        g.setFont(TITLE);
        g.drawString(card.name(),x+17,y+31);

        boolean wide=width>800;
        int size=wide && height==WIDE_HEIGHT?68:wide?110:82;
        int visualX=x+16, visualY=y+43;
        for(Visual visual:card.images()){
            g.setColor(new Color(6,23,34));
            g.fillRoundRect(visualX,visualY,size,size,12,12);
            if(visual.sprite()!=null){
                TaiNguyenAnh.drawFit(g,visual.sprite(),visualX+4,visualY+4,size-8,size-8);
            }else{
                Graphics2D preview=(Graphics2D)g.create(visualX,visualY,size,size);
                preview.translate(size/2.0,size/2.0);
                visual.effect().draw(preview);
                preview.dispose();
            }
            g.setFont(CAPTION);
            g.setColor(SUBTLE);
            g.drawString(visual.caption(),visualX+(size-g.getFontMetrics().stringWidth(visual.caption()))/2,visualY+size+16);
            visualX+=size+10;
        }
        int textX=card.images().isEmpty()?x+17:visualX+4;
        int textWidth=x+width-textX-18;
        g.setFont(STATS);
        g.setColor(CYAN);
        int lineY=drawWrapped(g,card.facts(),textX,y+57,textWidth,18)+5;
        g.setFont(DETAIL);
        g.setColor(TEXT);
        for(String paragraph:card.text()){
            lineY=drawWrapped(g,paragraph,textX,lineY,textWidth,20)+4;
        }
    }

    private static int drawWrapped(Graphics2D g,String text,int x,int y,int width,int leading){
        var metrics=g.getFontMetrics();
        java.text.BreakIterator words=java.text.BreakIterator.getLineInstance(java.util.Locale.forLanguageTag("vi"));
        words.setText(text);
        int start=words.first(),last=start;
        for(int end=words.next();end!=java.text.BreakIterator.DONE;end=words.next()){
            if(last>start && metrics.stringWidth(text.substring(start,end).stripTrailing())>width){
                g.drawString(text.substring(start,last).strip(),x,y);
                y+=leading;
                start=last;
            }
            last=end;
        }
        if(last>start){
            g.drawString(text.substring(start,last).strip(),x,y);
            y+=leading;
        }
        return y;
    }

    private List<Row> ship(){
        var c=CauHinhDieuKhien.getInstance();
        Card normal=card("Chiến cơ mèo",PLAYER_STARTING_LIVES+" mạng • "+PLAYER_SPEED_PX_PER_SECOND+" px/giây",
                List.of(sprite("Bình thường",NguoiChoi.sprite(false))),
                "Mất một mạng sau "+PLAYER_HITS_PER_LIFE+" đòn lọt qua bảo vệ.",
                "Bắn tối đa "+PLAYER_MAX_LANES+" làn. Hồi sinh ở gần đáy vùng đấu.");
        Card shielded=card("Khiên bảo vệ",PLAYER_SHIELD_HITS+" đòn • tối đa "+seconds(PLAYER_SHIELD_DURATION_MS),
                List.of(sprite("Bật khiên",NguoiChoi.sprite(true)),effect("Kích hoạt",shield)),
                "Hết hiệu lực khi chặn đủ số đòn hoặc hết thời gian.");
        Card boosted=card("Chiến cơ tăng tốc","×"+PLAYER_BOOST_MULTIPLIER+" • "+PLAYER_BOOST_SPEED_PX_PER_SECOND+" px/giây",
                List.of(sprite("Chiến cơ",NguoiChoi.sprite(false)),effect("Loang nước",boost)),
                "Loang nước khi kích hoạt. Tốc độ trở về cơ bản sau "+seconds(PLAYER_BOOST_DURATION_MS)+".");
        Card regular=card("Đạn thường",PLAYER_NORMAL_DAMAGE+" sát thương/làn • "+speed(PLAYER_BULLET_PX_PER_SECOND),
                List.of(sprite("Đạn thường",DanNguoiChoi.sprite(false)),effect("Trúng đạn",pickup)),
                "Bay thẳng lên. Bắn mỗi "+seconds(PLAYER_SHOOT_INTERVAL_MS)+" khi giữ phím bắn hoặc bật tự động.");
        Card gold=card("Đạn vàng",PLAYER_GOLD_DAMAGE+" sát thương/làn • "+speed(PLAYER_BULLET_PX_PER_SECOND),
                List.of(sprite("Đạn vàng",DanNguoiChoi.sprite(true)),sprite("Nguồn kích hoạt",VatPham.Loai.NGoi_SAO.sprite())),
                "Nhặt Sao để bật trong "+seconds(TrinhDieuPhoiTroChoi.GOLD_CLAW_EFFECT_MS)+". Nhặt lại Sao làm mới thời gian.");
        Card respawn=card("Bất tử hồi sinh",seconds(PLAYER_RESPAWN_INVULNERABILITY_MS)+" bảo vệ",
                List.of(sprite("Sprite bảo vệ",NguoiChoi.sprite(true))),
                "Sau khi mất mạng và còn lượt hồi sinh, chiến cơ được bảo vệ và nhấp nháy lúc đầu.");
        Card controls=card("Điều khiển hiện tại",c.isMouseMovement()?"Đang di chuyển bằng chuột":"Đang di chuyển bằng bàn phím",
                List.of(),
                "Bàn phím: "+key(c.getUp())+" / "+key(c.getDown())+" / "+key(c.getLeft())+" / "+key(c.getRight())
                        +"  •  Bắn: "+c.getShootBindingText()+"  •  Tự động bắn: "+(c.isAutoShoot()?"Bật":"Tắt"),
                "Khiên: "+key(c.getShield())+"  •  Tốc: "+key(c.getSpeed())+"  •  Cào: "+key(c.getClaw())
                        +"  •  Có thể nhấp các ô kỹ năng trên HUD.",
                "P hoặc Esc để tạm dừng  •  F11 để chuyển toàn màn hình.");
        return List.of(row(normal,shielded),row(boosted,regular),row(gold,respawn),new Row(BOSS_HEIGHT,List.of(controls)));
    }

    private List<Row> enemies(){
        Card boss=card("Cá Vua Biển Sâu",BossCuoi.MAX_HEALTH+" HP • tiến vào ở "+speed(BOSS_ENTRY_PX_PER_SECOND),
                List.of(sprite("Cá Vua",BossCuoi.SPRITE_LEFT)),
                phase(1,"≥ "+BossCuoi.PHASE_ONE_MIN_HEALTH+" HP","đạn thẳng và đạn tỏa"),
                phase(2,BossCuoi.PHASE_TWO_MIN_HEALTH+"–"+(BossCuoi.PHASE_ONE_MIN_HEALTH-1)+" HP","bão đạn và mưa đạn"),
                phase(3,"< "+BossCuoi.PHASE_TWO_MIN_HEALTH+" HP","lưới và bão đạn"),
                "HUD báo trước "+TrinhDieuPhoiTroChoi.BOSS_WARNING_MS+" ms với loạt từ "
                        +TrinhDieuPhoiTroChoi.BOSS_WARNING_MIN_SHOTS+" viên. Cột sáng chỉ đường đạn lưới.");
        Card first=attack("Chiêu 1 · Đạn thẳng và tỏa",THANG,
                Math.round(BossCuoi.FIRST_FAN_FORWARD)+"–"+Math.round(Math.hypot(BossCuoi.FIRST_FORWARD,BossCuoi.FIRST_AIM_LIMIT))+" px/giây",
                "Pha 1 luân phiên "+THANG.shots+" viên ngắm và "+THANG_TOA.shots+" viên gồm đạn ngắm cùng dải tỏa.",
                "Nhìn nòng Boss, đổi làn sau khi đạn rời miệng.");
        Card spiral=attack("Chiêu 2 · Bão đạn xoắn ốc",XOAN_OC,
                Math.round(BossCuoi.SPIRAL_INNER)+"–"+Math.round(BossCuoi.SPIRAL_OUTER)+" px/giây",
                XOAN_OC.shots+" viên tỏa theo hai luồng ngược chiều ở pha 2 và 3.",
                "Lùi xa rồi đi qua khe giữa các tia.");
        Card rain=attack("Chiêu 3 · Mưa đạn khóa vị trí",MUA,
                Math.round(BossCuoi.RAIN_SIDE_FORWARD)+"–"+Math.round(Math.hypot(BossCuoi.RAIN_FORWARD,BossCuoi.RAIN_AIM_LIMIT))+" px/giây",
                "Pha 2, "+MUA.shots+" viên thành hai cụm quanh vị trí chiến cơ lúc bắn.",
                "Rời làn cũ ngay khi cụm đạn xuất hiện.");
        Card grid=attack("Chiêu 4 · Lưới đạn",LUOI,speed(LUOI.projectile.maxPixelsPerSecond()),
                "Pha 3, "+TrinhDieuPhoiTroChoi.bossGridShotCount()+" viên rơi thẳng dọc các cột cảnh báo.",
                "Đi vào hành lang giữa các cột sáng trước khi đạn rơi.");
        return List.of(
                row(enemy("Cá thường",LoaiKeDich.BEE,"Tuần tra ngang, hạ thấp khi đổi hướng.",
                        "Đạn rơi xuống, tỏa thêm hai viên ở cấp cao. Canh lúc cá quay đầu."),
                    enemy("Cá nhanh",LoaiKeDich.RED,"Lượn ngang và có lúc lao về phía chiến cơ.",
                        "Ba viên ngắm lệch nhau. Đổi làn sớm để né cả cá lẫn đạn.")),
                row(enemy("Cá bọc giáp",LoaiKeDich.GIAP,"Chậm, HP cao, bắn tỏa năm hướng.",
                        "Giữ khoảng cách, bắn liên tục và tránh đi ngang qua quạt đạn."),
                    enemy("Cá phun nước",LoaiKeDich.PHUN_NUOC,"Bám ngang và phun đạn nước chéo theo vị trí chiến cơ.",
                        "Đổi làn sau khi đạn ra. Cấp cao có thêm đạn hai bên.")),
                row(enemy("Sứa điện",LoaiKeDich.SUA_DIEN,"Lượn theo chiến cơ, bắn đạn điện có dao động ngang.",
                        "Chừa khoảng trống sang bên và đợi đạn đi qua rồi áp sát."),
                    card("Hiệu ứng kết liễu","Khi đòn bắn hạ quái hoặc trúng Boss",
                            List.of(effect("Kết liễu",defeat)),
                            "Quái bị hạ có thể rơi vật phẩm. Các loạt bắn của quái luân phiên cách "
                                    +TrinhDieuPhoiTroChoi.enemyAttackGapMs(TOTAL_LEVELS)+"–"
                                    +TrinhDieuPhoiTroChoi.enemyAttackGapMs(1)+" ms tùy cấp.")),
                new Row(BOSS_HEIGHT,List.of(boss)),row(first,spiral),row(rain,grid));
    }

    private List<Row> skills(){
        var c=CauHinhDieuKhien.getInstance();
        return List.of(
                new Row(WIDE_HEIGHT,List.of(card("Khiên bảo vệ",skillFacts(c.getShield(),0,PLAYER_SHIELD_COOLDOWN_MS),
                        List.of(sprite("Biểu tượng",SHIELD_ICON),sprite("Bật khiên",NguoiChoi.sprite(true)),effect("Kích hoạt",shield)),
                        "Chặn "+PLAYER_SHIELD_HITS+" đòn trong tối đa "+seconds(PLAYER_SHIELD_DURATION_MS)+". Nhặt vật phẩm lượt khiên để dùng thêm."))),
                new Row(WIDE_HEIGHT,List.of(card("Tăng tốc",skillFacts(c.getSpeed(),1,PLAYER_BOOST_COOLDOWN_MS),
                        List.of(sprite("Biểu tượng",BOOST_ICON),sprite("Chiến cơ",NguoiChoi.sprite(false)),effect("Loang nước",boost)),
                        "×"+PLAYER_BOOST_MULTIPLIER+" tốc độ trong "+seconds(PLAYER_BOOST_DURATION_MS)
                                +". Hồi chiêu sau khi hết hiệu lực. Nhặt vật phẩm lượt tốc."))),
                new Row(WIDE_HEIGHT,List.of(card("Cào",skillFacts(c.getClaw(),2,PLAYER_CLAW_COOLDOWN_MS),
                        List.of(sprite("Biểu tượng",CLAW_ICON),sprite("Xoáy nước",KyNangCao.SPRITE),effect("Kích hoạt",claw)),
                        KyNangCao.DAMAGE+" sát thương • vùng "+KyNangCao.SIZE+"×"+KyNangCao.SIZE
                                +" px • bay lên "+speed(CLAW_PX_PER_SECOND)+", đến khi trúng, ra khỏi vùng đấu hoặc hết "
                                +seconds(KyNangCao.MAX_AGE*1000L/SIMULATION_HZ)+". Nhặt vật phẩm lượt cào."))));
    }

    private List<Row> items(){
        return List.of(
                row(item("Tim",VatPham.Loai.THEM_MANG,"Tức thời","+1 mạng."),
                    item("Nâng đạn",VatPham.Loai.NANG_CAP,"Tức thời","+1 làn, tối đa "+PLAYER_MAX_LANES+".",
                            "Dùng chung icon với lượt cào trong gameplay.")),
                row(item("Lượt khiên",VatPham.Loai.KHIEU,"Tức thời","+1 lượt khiên."),
                    item("Lượt tăng tốc",VatPham.Loai.TANG_TOC,"Tức thời","+1 lượt tăng tốc.")),
                row(item("Lượt Cào",VatPham.Loai.CAO,"Tức thời","+1 lượt Cào."),
                    card("Sao","Có thời hạn • "+seconds(TrinhDieuPhoiTroChoi.GOLD_CLAW_EFFECT_MS),
                            List.of(sprite("Vật phẩm",VatPham.Loai.NGoi_SAO.sprite()),sprite("Đạn vàng",DanNguoiChoi.sprite(true))),
                            "+1 làn trong giới hạn "+PLAYER_MAX_LANES+" và kích hoạt đạn vàng.",
                            "Rơi từ cấp "+GOLD_STAR_FIRST_LEVEL+" đến cấp "+TOTAL_LEVELS+".")),
                row(item("Nam châm",VatPham.Loai.NAM_CHAM,"Có thời hạn • "+seconds(MAGNET_DURATION_MS),
                            "Hút vật phẩm trong "+MAGNET_RADIUS_PX+" px với tốc độ "+speed(MAGNET_PULL_SPEED_PX_PER_SECOND)+"."),
                    card("Nhặt vật phẩm", "Rơi từ quái bị tiêu diệt",
                            List.of(effect("Loang nước",pickup)),
                            "Chạm vào vật phẩm để nhặt. Vật phẩm nằm ở đáy tối đa "+seconds(ITEM_LIFETIME_MS)
                                    +". Vòng nước hiện khi nhặt.")));
    }

    private static Card enemy(String name,LoaiKeDich type,String behavior,String tip){
        var projectile=type.projectile();
        int first=TrinhDieuPhoiTroChoi.enemyAttackBulletCount(type,1);
        int last=TrinhDieuPhoiTroChoi.enemyAttackBulletCount(type,TOTAL_LEVELS);
        String shots=first==last?Integer.toString(first):first+"–"+last;
        return card(name,type.getMaxHp()+" HP • "+speed(type.getCombatPixelsPerSecond())+" ngang",
                List.of(sprite("Quái",type.sprite(false)),sprite("Đạn",projectile.sprite())),
                behavior,shots+" viên/loạt • trần "+speed(projectile.maxPixelsPerSecond())+" • mỗi viên tính một đòn.",
                tip);
    }

    private static Card attack(String name,BossCuoi.DonTanCong attack,String velocity,String pattern,String tip){
        return card(name,velocity+" • một đòn mỗi viên",
                List.of(sprite(attack==LUOI?"Ảnh nước":"Đạn thực tế",attack.projectile.sprite())),pattern,tip);
    }

    private static Card item(String name,VatPham.Loai type,String facts,String... text){
        return card(name,facts,List.of(sprite("Vật phẩm",type.sprite())),text);
    }

    private static String phase(int phase,String hp,String pattern){
        return "Pha "+phase+" • "+hp+" • "+speed(BossCuoi.phaseSpeed(phase))+" • "+seconds(BossCuoi.attackCooldown(phase))
                +"/loạt • "+pattern+".";
    }
    private static String skillFacts(int key,int index,long cooldown){
        return key(key)+" • "+startingSkillCharges(index)+" lượt lúc đầu • hồi "+seconds(cooldown);
    }
    private static String key(int code){return KeyEvent.getKeyText(code);}
    private static String seconds(long millis){
        return java.math.BigDecimal.valueOf(millis,3).setScale(2,java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString().replace('.',',')+" giây";
    }
    private static String speed(double value){return Math.round(value)+" px/giây";}
    private static Row row(Card left,Card right){return new Row(CARD_HEIGHT,List.of(left,right));}
    private static Card card(String name,String facts,List<Visual> images,String... text){
        return new Card(name,facts,images,List.of(text));
    }
    private static Visual sprite(String caption,String sprite){return new Visual(caption,sprite,null);}
    private static Visual effect(String caption,HieuUng effect){return new Visual(caption,null,effect);}
    private static HieuUng still(HieuUng.Loai type){
        HieuUng effect=new HieuUng(0,0,type);
        for(int i=0;i<10;i++)effect.update();
        return effect;
    }
}
