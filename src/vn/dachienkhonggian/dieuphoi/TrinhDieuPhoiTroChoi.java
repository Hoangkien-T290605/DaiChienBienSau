package vn.dachienkhonggian.dieuphoi;

import vn.dachienkhonggian.giaodien.*;
import vn.dachienkhonggian.dieukhien.CauHinhUngDung;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;
import vn.dachienkhonggian.mohinh.*;
import vn.dachienkhonggian.luutru.kho.*;
import java.awt.event.KeyEvent;
import java.util.*;

/**
 * Điều phối toàn bộ trạng thái một ván chơi: tạo đội hình theo cấp, cập nhật
 * vật thể, xử lý va chạm/kỹ năng, tính điểm và lưu kết quả khi ván kết thúc.
 */
public class TrinhDieuPhoiTroChoi {
    // View chỉ nhận yêu cầu trình bày; presenter giữ và cập nhật trạng thái game.
    private GiaoDienTroChoi view;
    private NguoiChoi player;
    private ArrayList<DanNguoiChoi> bullets;
    private ArrayList<KeDich> enemies;
    private ArrayList<DanKeDich> enemyBullets;
    private ArrayList<VatPham> vatPhams;
    private ArrayList<HieuUng> effects;
    private ArrayList<KyNangCao> clawSkills;
    private BossCuoi bossCuoi;

    // Các cờ kết thúc/trạng thái và thông số được tích lũy trong một ván.
    private boolean daHienThiBossCuoi, chienThang, daKiemTraDiem, danVangActive;
    private int capVuKhi, score, level, lives, hitCount, soLanChet, shieldHits;
    private int soQuaiChet, soLanGoiRoiVatPham, soVatPhamDuocTao;
    // Chỉ số luân phiên kiểu bắn đặc biệt của Boss, không ảnh hưởng cờ hồi sinh.
    private int bossPatternIndex;
    // Ba ô lượt dùng tương ứng Q/W/E; cooldown được lưu theo mili giây tuyệt đối.
    private final int[] skillCharges = new int[3];
    private long hetNamChamLuc, hetDanVangLuc, hetBaoVeHoiSinhLuc, hetChopNhayHoiSinhLuc;
    private long hetKhienLuc, hetTangTocLuc, hetBatTuLuc, lastShootTime;
    private final long[] skillCooldownUntil = new long[3];
    // Phím giữ liên tục được lấy mẫu mỗi nhịp để di chuyển và bắn liên tục.
    private Set<Integer> pressedKeys;
    private boolean gameOver, returnToMenu, isPaused;
    private long nextEnemyAttackTime;
    private int nextEnemyAttackIndex;
    private long lastMouseMovementNanos;
    private long lastObjectsUpdateNanos;
    private long lastCollisionUpdateNanos;
    private long lastEffectsUpdateNanos;
    private int mouseX=-1,mouseY=-1;
    private final Set<Integer> pressedMouseButtons=new HashSet<>();

    private static final int SHOOT_DELAY=CauHinhUngDung.PLAYER_SHOOT_INTERVAL_MS;
    private static final int BOARD_WIDTH=1280, BOARD_HEIGHT=720;
    private static final long GOLD_CLAW_EFFECT_MS=60000L;
    private static final long SHIELD_EFFECT_MS=20000L;
    private static final long RESPAWN_BLINK_MS=2000L;
    private static final int MAX_ACTIVE_ENEMY_BULLETS=CauHinhUngDung.MAX_ACTIVE_ENEMY_BULLETS;
    // Số đường đạn tối đa giữ nguyên giới hạn hiện có của game.
    private static final int MAX_PLAYER_LANES=3;
    private final ArrayDeque<DanNguoiChoi> playerBulletPool=new ArrayDeque<>();
    private final ArrayDeque<DanKeDich> enemyBulletPool=new ArrayDeque<>();
    private final ArrayDeque<HieuUng> effectPool=new ArrayDeque<>();
    private final ArrayDeque<VatPham> itemPool=new ArrayDeque<>();
    private KhoDiemCao highScoreRepository;

    public TrinhDieuPhoiTroChoi(){
        pressedKeys=new HashSet<>();highScoreRepository=new KhoDiemCao();initGame();
    }
    /** Gắn giao diện để presenter có thể yêu cầu hiển thị thông báo/kết quả. */
    public void setView(GiaoDienTroChoi view){this.view=view;}

    /** Khởi tạo người chơi, danh sách vật thể và trạng thái cấp đầu. */
    public void initGame(){
        recycleActiveObjects();
        player=new NguoiChoi(BOARD_WIDTH/2-44,BOARD_HEIGHT-92);
        bullets=new ArrayList<>();enemies=new ArrayList<>();enemyBullets=new ArrayList<>();
        vatPhams=new ArrayList<>();effects=new ArrayList<>();clawSkills=new ArrayList<>();
        bossCuoi=null;daHienThiBossCuoi=false;chienThang=false;daKiemTraDiem=false;
        capVuKhi=1;bossPatternIndex=0;hetKhienLuc=0;hetTangTocLuc=0;hetBatTuLuc=0;hetBaoVeHoiSinhLuc=0;hetChopNhayHoiSinhLuc=0;hitCount=0;soLanChet=0;shieldHits=0;hetNamChamLuc=0;hetDanVangLuc=0;danVangActive=false;Arrays.fill(skillCharges,0);
        nextEnemyAttackTime=0;nextEnemyAttackIndex=0;lastMouseMovementNanos=0;
        Arrays.fill(skillCooldownUntil, 0L);
        score=0;level=1;lives=3;gameOver=false;lastShootTime=0;returnToMenu=false;
        soQuaiChet=0;soLanGoiRoiVatPham=0;soVatPhamDuocTao=0;
        createEnemies();
    }
    /** Đặt lại trạng thái và khởi động lại ván chơi. */
    public void restartGame(){pressedKeys.clear();pressedMouseButtons.clear();isPaused=false;initGame();}

    private DanNguoiChoi acquirePlayerBullet(int x,int y,int damage,boolean gold){
        DanNguoiChoi bullet=playerBulletPool.pollFirst();
        return bullet==null?new DanNguoiChoi(x,y,damage,gold):bullet.reset(x,y,damage,gold);
    }
    private DanKeDich acquireEnemyBullet(int x,int y,double dx,double dy,DanKeDich.LoaiDan type){
        DanKeDich bullet=enemyBulletPool.pollFirst();
        return bullet==null?new DanKeDich(x,y,dx,dy,type):bullet.reset(x,y,dx,dy,type);
    }
    private HieuUng acquireEffect(double x,double y,HieuUng.Loai loai){
        HieuUng effect=effectPool.pollFirst();
        return effect==null?new HieuUng(x,y,loai):effect.reset(x,y,loai);
    }
    private VatPham acquireItem(int x,int y,VatPham.Loai loai){
        VatPham item=itemPool.pollFirst();
        return item==null?new VatPham(x,y,loai):item.reset(x,y,loai);
    }
    private void recycleEnemyBullets(){
        if(enemyBullets!=null){
            for(DanKeDich bullet:enemyBullets)recycleEnemyBullet(bullet);
            enemyBullets.clear();
        }
    }
    private void recycleEnemyBullet(DanKeDich bullet){
        if(enemyBulletPool.size()<CauHinhUngDung.MAX_ENEMY_BULLET_POOL_SIZE)enemyBulletPool.addLast(bullet);
    }
    private void recycleItems(){
        if(vatPhams!=null){itemPool.addAll(vatPhams);vatPhams.clear();}
    }
    private void recycleActiveObjects(){
        if(bullets!=null){playerBulletPool.addAll(bullets);bullets.clear();}
        recycleEnemyBullets();
        recycleItems();
        if(effects!=null){effectPool.addAll(effects);effects.clear();}
    }

    /**
     * Tạo số lượng và vị trí quái theo cấp; vật phẩm/kỹ năng đang tồn tại
     * được giữ nguyên khi chuyển cấp.
     */
    private void createEnemies(){
        enemies.clear();
        recycleEnemyBullets();
        nextEnemyAttackTime=0;
        nextEnemyAttackIndex=0;
        // Không xóa vật phẩm khi sang cấp: vật phẩm đang rơi/lơ lửng
        // phải tiếp tục tồn tại để người chơi có cơ hội nhặt ở cấp kế tiếp.
        // capVuKhi, thời gian kỹ năng và đạn chiến cơ cũng không bị reset.

        int[] counts = {0,6,7,8,9,10,10,11,11,12,13};
        int total=counts[Math.min(level,10)];
        int cols=Math.min(6, total);
        int gapX=92, gapY=72;
        int startX=(BOARD_WIDTH-((cols-1)*gapX))/2;
        int startY=92;

        for(int i=0;i<total;i++){
            int row=i/cols, col=i%cols;
            LoaiKeDich type=typeForLevel(level,row,col);
            int x=startX+col*gapX;
            int y=startY+row*gapY;
            KeDich e=new KeDich(x,y,type);
            double speed;
            switch(type) {
                case BEE: speed=120.0/60.0; break;
                case RED: speed=230.0/60.0; break;
                case GIAP: speed=75.0/60.0; break;
                case PHUN_NUOC: speed=90.0/60.0; break;
                case SUA_DIEN: speed=100.0/60.0; break;
                default: speed=120.0/60.0;
            }
            double levelMultiplier = Math.min(1.50, 1.0 + (level - 1) * 0.055);
            e.setSpeed(speed * levelMultiplier);
            e.tangMauTheoCap(level);
            enemies.add(e);
        }
    }

    /** Chọn đội hình quái theo cấp, hàng và cột đang tạo. */
    private LoaiKeDich typeForLevel(int lv,int row,int col){
        // Tiến trình quái theo cấp: cấp 1 chỉ cá thường; mỗi cấp sau mở
        // thêm một loại mới rồi phối hợp đội hình cũ + mới.
        if(lv<=1) return LoaiKeDich.BEE;
        if(lv==2) return (col%4==0) ? LoaiKeDich.RED : LoaiKeDich.BEE;
        if(lv==3){
            if(row==0 && col%2==0) return LoaiKeDich.GIAP;
            return col%3==0 ? LoaiKeDich.RED : LoaiKeDich.BEE;
        }
        if(lv==4){
            if(row==0 && col%2==0) return LoaiKeDich.GIAP;
            if(row==1 && col%2==0) return LoaiKeDich.PHUN_NUOC;
            return col%3==0 ? LoaiKeDich.RED : LoaiKeDich.BEE;
        }
        if(lv==5){
            if(row==0 && col%3==0) return LoaiKeDich.SUA_DIEN;
            if(row==0 || (row==1 && col%2==0)) return LoaiKeDich.GIAP;
            if(col%3==0) return LoaiKeDich.PHUN_NUOC;
            return col%2==0 ? LoaiKeDich.RED : LoaiKeDich.BEE;
        }
        // Từ cấp 6: phối hợp đủ năm loại quái thường, tăng dần mật độ
        // cá giáp, cá phun nước và sứa điện ở các cấp cao.
        if(row==0 && col%2==0) return LoaiKeDich.SUA_DIEN;
        if(row==0 || (lv>=8 && col%4==0)) return LoaiKeDich.GIAP;
        if(row==1 && col%2==0) return LoaiKeDich.PHUN_NUOC;
        if(col%3==0) return LoaiKeDich.RED;
        return LoaiKeDich.BEE;
    }

    /** Áp dụng phím đang giữ cho di chuyển và nhịp bắn liên tục. */
    private void handleContinuousInput(long now){
        if(isPaused)return;
        CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
        if(config.isMouseMovement()){
            if(mouseX>=0&&mouseY>=0){
                long movementNanos=System.nanoTime();
                double elapsedSeconds=lastMouseMovementNanos==0?0:(movementNanos-lastMouseMovementNanos)/1_000_000_000.0;
                lastMouseMovementNanos=movementNanos;
                player.moveTowards(mouseX,mouseY,BOARD_WIDTH,BOARD_HEIGHT,elapsedSeconds);
            }else{
                lastMouseMovementNanos=0;
            }
        }else{
            lastMouseMovementNanos=0;
            int dx=(pressedKeys.contains(config.getRight())?1:0)-(pressedKeys.contains(config.getLeft())?1:0);
            int dy=(pressedKeys.contains(config.getDown())?1:0)-(pressedKeys.contains(config.getUp())?1:0);
            player.moveDirection(dx,dy,BOARD_WIDTH,BOARD_HEIGHT);
        }
        boolean shootKey=config.getShoot()!=0&&pressedKeys.contains(config.getShoot());
        boolean shootMouse=config.getShootMouseButton()!=0&&pressedMouseButtons.contains(config.getShootMouseButton());
        if(config.isAutoShoot()||shootKey||shootMouse)tryFirePlayerWeapon(now);
    }

    private void tryFirePlayerWeapon(long now){
        if(now-lastShootTime>=SHOOT_DELAY){
            firePlayerWeapon(now);
            lastShootTime=now;
        }
    }

    /** Tạo một, hai hoặc ba làn đạn với sát thương theo trạng thái đạn vàng. */
    private void firePlayerWeapon(long now){
        int px=player.getX(),py=player.getY()+2;
        boolean gold=danVangActive&&now<hetDanVangLuc;
        int damage=gold?200:100;
        int lanes=Math.min(3,capVuKhi);
        if(lanes==1) bullets.add(acquirePlayerBullet(px+39,py,damage,gold));
        else if(lanes==2){bullets.add(acquirePlayerBullet(px+18,py+7,damage,gold));bullets.add(acquirePlayerBullet(px+60,py+7,damage,gold));}
        else {bullets.add(acquirePlayerBullet(px+39,py,damage,gold));bullets.add(acquirePlayerBullet(px+9,py+12,damage,gold));bullets.add(acquirePlayerBullet(px+69,py+12,damage,gold));}
        effects.add(acquireEffect(px+39,py,HieuUng.Loai.LOANG_NUOC));
    }

    /** Không cập nhật mô phỏng khi tạm dừng, kết thúc hoặc đang rời màn chơi. */
    public void update(){
        long now=System.currentTimeMillis();
        updateTimedEffects(now);
        if(gameOver||isPaused||returnToMenu){lastMouseMovementNanos=0;return;}
        handleContinuousInput(now);
        long start=System.nanoTime();
        updateObjects(now);
        lastObjectsUpdateNanos=System.nanoTime()-start;
        start=System.nanoTime();
        checkCollisions();
        lastCollisionUpdateNanos=System.nanoTime()-start;
        start=System.nanoTime();
        updateEffects();
        lastEffectsUpdateNanos=System.nanoTime()-start;
    }

    /** Đồng bộ hiệu ứng có thời hạn và trạng thái hình ảnh ở mỗi nhịp cập nhật. */
    private void updateTimedEffects(long now){
        if(now>=hetDanVangLuc)danVangActive=false;
        if(now>=hetKhienLuc)shieldHits=0;
        boolean respawnProtected=now<hetBaoVeHoiSinhLuc;
        boolean shieldActive=now<hetKhienLuc&&shieldHits>0;
        player.setShield(respawnProtected||shieldActive);
        player.setBlink(respawnProtected&&now<hetChopNhayHoiSinhLuc);
        player.setGoldScratch(danVangActive&&now<hetDanVangLuc);
        player.setSpeed(now<hetTangTocLuc?CauHinhUngDung.PLAYER_BOOST_SPEED_PX_PER_SECOND:CauHinhUngDung.PLAYER_SPEED_PX_PER_SECOND);
    }

    /**
     * Cập nhật các danh sách vật thể và loại phần tử đã dùng/hết hạn; iterator
     * cho phép xóa an toàn trong khi duyệt.
     */
    private void updateObjects(long now){
        for(Iterator<VatPham> it=vatPhams.iterator();it.hasNext();){
            VatPham v=it.next();v.move(player,now);if(now<hetNamChamLuc)v.magnetMove(player,CauHinhUngDung.MAGNET_RADIUS_PX);if(v.hetManHinh(now)){it.remove();itemPool.addLast(v);}
        }
        for(Iterator<KyNangCao> it=clawSkills.iterator();it.hasNext();){
            KyNangCao k=it.next(); k.move(player); if(k.done()) it.remove();
        }
        for(Iterator<DanNguoiChoi> it=bullets.iterator();it.hasNext();){
            DanNguoiChoi b=it.next();b.move();if(b.getY()<0){it.remove();playerBulletPool.addLast(b);}
        }

        for(KeDich e:enemies)e.move(player,BOARD_WIDTH,BOARD_HEIGHT);
        updateEnemyAttacks(now);

        if(bossCuoi!=null){
            bossCuoi.move(BOARD_WIDTH);
            if(bossCuoi.canAttack(now)&&fireBossAttack())bossCuoi.markAttack(now);
        }

        // Kỹ năng Cào: projectile bay thẳng phía trước, xuyên qua nhiều quái.
        for(Iterator<KyNangCao> ki=clawSkills.iterator();ki.hasNext();) {
            KyNangCao k=ki.next();
            boolean consumed=false;
            for(Iterator<KeDich> ei=enemies.iterator();ei.hasNext();) {
                KeDich e=ei.next();
                if(k.getBounds().intersects(e.getBounds())) {
                    if(e.nhanSatThuong(k.getDamage())) {
                        effects.add(acquireEffect(e.getX()+30,e.getY()+25,HieuUng.Loai.NO));
                        score += e.getType().getBaseScore() + (level-1)*35;
                        soQuaiChet++;
                        roiVatPham(e); ei.remove();
                    }
                    consumed=true; break;
                }
            }
            if(!consumed && bossCuoi!=null && k.getBounds().intersects(bossCuoi.getBounds())) {
                effects.add(acquireEffect(k.getX()+17,k.getY()+20,HieuUng.Loai.NO));
                bossCuoi.nhanSatThuong(k.getDamage());
                if(bossCuoi.getMau()<=0) { score += 18000; bossCuoi=null; ketThucChienThang(); }
                consumed=true;
            }
            if(consumed) ki.remove();
        }

        for(Iterator<DanKeDich> it=enemyBullets.iterator();it.hasNext();){
            DanKeDich b=it.next();b.move();
            if(b.getY()>BOARD_HEIGHT+30||b.getX()<-50||b.getX()>BOARD_WIDTH+50){it.remove();recycleEnemyBullet(b);}
        }
    }

    private void updateEnemyAttacks(long now){
        if(enemies.isEmpty()||now<nextEnemyAttackTime)return;
        int count=enemies.size();
        int start=Math.floorMod(nextEnemyAttackIndex,count);
        for(int offset=0;offset<count;offset++){
            int index=(start+offset)%count;
            KeDich enemy=enemies.get(index);
            if(!enemy.canAttack(now,enemy.attackCooldown(level)))continue;
            if(!fireEnemyAttack(enemy))continue;
            enemy.markAttack(now);
            nextEnemyAttackIndex=(index+1)%count;
            nextEnemyAttackTime=now+enemyAttackGapMs();
            return;
        }
    }

    private long enemyAttackGapMs(){
        int reduction=Math.max(0,level-1)*CauHinhUngDung.ENEMY_SHOT_TURN_LEVEL_REDUCTION_MS;
        return Math.max(CauHinhUngDung.ENEMY_SHOT_TURN_MIN_DELAY_MS,CauHinhUngDung.ENEMY_SHOT_TURN_INITIAL_DELAY_MS-reduction);
    }

    private int enemyAttackBulletCount(KeDich enemy){
        switch(enemy.getType()){
            case BEE:return level>=5?3:1;
            case RED:return 3;
            case GIAP:return 5;
            case PHUN_NUOC:return level>=6?3:1;
            case SUA_DIEN:return 3;
            default:return 0;
        }
    }

    private boolean hasEnemyBulletCapacity(int bulletCount){
        return bulletCount>=0&&bulletCount<=MAX_ACTIVE_ENEMY_BULLETS-enemyBullets.size();
    }

    /** Chỉ tạo volley khi toàn bộ số đạn của đợt còn nằm trong giới hạn. */
    private boolean fireEnemyAttack(KeDich e){
        if(!hasEnemyBulletCapacity(enemyAttackBulletCount(e)))return false;
        int x=e.getX()+30,y=e.getY()+35;
        switch(e.getType()){
            case BEE:
                enemyBullets.add(acquireEnemyBullet(x,y,0,3.6+level*.16,DanKeDich.LoaiDan.GIOT));
                if(level>=5) { enemyBullets.add(acquireEnemyBullet(x-12,y,-.35,3.4+level*.12,DanKeDich.LoaiDan.GIOT)); enemyBullets.add(acquireEnemyBullet(x+12,y,.35,3.4+level*.12,DanKeDich.LoaiDan.GIOT)); }
                break;
            case RED:
                double aim=(player.getX()+44-x)*0.015;
                enemyBullets.add(acquireEnemyBullet(x,y,aim,4.0+level*.12,DanKeDich.LoaiDan.CUA));
                enemyBullets.add(acquireEnemyBullet(x,y,aim-.72,3.8+level*.10,DanKeDich.LoaiDan.CUA));
                enemyBullets.add(acquireEnemyBullet(x,y,aim+.72,3.8+level*.10,DanKeDich.LoaiDan.CUA));break;
            case GIAP:
                for(int i=-2;i<=2;i++)enemyBullets.add(acquireEnemyBullet(x,y,i*.48,3.0+level*.09,DanKeDich.LoaiDan.RADIAL));break;
            case PHUN_NUOC:
                double a=(player.getX()+44-x)*0.022;
                enemyBullets.add(acquireEnemyBullet(x,y,a,4.1+level*.12,DanKeDich.LoaiDan.NUOC));
                if(level>=6){enemyBullets.add(acquireEnemyBullet(x-14,y,a-.38,3.8+level*.1,DanKeDich.LoaiDan.NUOC));enemyBullets.add(acquireEnemyBullet(x+14,y,a+.38,3.8+level*.1,DanKeDich.LoaiDan.NUOC));}
                break;
            case SUA_DIEN:
                for(int i=0;i<3;i++){
                    double ang= i*2.094+e.getX()*.01;
                    enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(ang)*2.1,2.9+Math.sin(ang)*.8+level*.07,DanKeDich.LoaiDan.DIEN));
                }
                break;
            default: break;
        }
        return true;
    }

    private int bossAttackBulletCount(){
        int phase=bossCuoi.getAttackPhase();
        if(phase==1)return bossPatternIndex%2==0?6:1;
        if(phase==2)return bossPatternIndex%2==0?16:6;
        return bossPatternIndex%2==0?15:16;
    }

    /** Bắn đội hình theo một giai đoạn Boss đang được xác định từ HP. */
    private boolean fireBossAttack(){
        if(!hasEnemyBulletCapacity(bossAttackBulletCount()))return false;
        int x=bossCuoi.getTamX(),y=bossCuoi.getDay(),p=bossCuoi.getAttackPhase();
        if(p==1){
            // Giai đoạn 1: chỉ đạn thẳng và tỏa 5 hướng ở tốc độ vừa phải.
            double aim=(player.getX()+44-x)*0.010;
            enemyBullets.add(acquireEnemyBullet(x,y,aim,3.3,DanKeDich.LoaiDan.NUOC));
            if(bossPatternIndex%2==0){
                for(int i=-2;i<=2;i++) enemyBullets.add(acquireEnemyBullet(x+i*10,y,i*.22,3.1,DanKeDich.LoaiDan.RADIAL));
            }
        }else if(p==2){
            // Giai đoạn 2 luân phiên Bão đạn và Mưa đạn, luôn có khoảng nghỉ theo cooldown.
            if(bossPatternIndex%2==0) fireSpiralStorm(x,y);
            else fireTargetRain(x,y);
        }else{
            // Giai đoạn 3 luân phiên lưới an toàn và xoắn ốc; không kích hoạt hai kiểu cùng lúc.
            if(bossPatternIndex%2==0) fireDeadlyGrid();
            else fireSpiralStorm(x,y);
        }
        bossPatternIndex++;
        return true;
    }

    /** Bão đạn xoắn ốc: hai luồng ngược chiều, ít viên và tốc độ quay chậm. */
    private void fireSpiralStorm(int x,int y){
        for(int i=0;i<8;i++){
            double angle=Math.toRadians(i*45+bossPatternIndex*12);
            double speed=2.6;
            enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(angle)*speed,Math.sin(angle)*speed,DanKeDich.LoaiDan.SPIRAL_STORM));
        }
        for(int i=0;i<8;i++){
            double angle=-Math.toRadians(i*45+bossPatternIndex*12);
            double speed=2.3;
            enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(angle)*speed,Math.sin(angle)*speed,DanKeDich.LoaiDan.SPIRAL_STORM));
        }
    }

    /** Mưa khóa mục tiêu: hai đợt, mỗi đợt chỉ khóa vị trí tại thời điểm bắn. */
    private void fireTargetRain(int x,int y){
        int targetX=player.getX()+44;
        for(int wave=0;wave<2;wave++){
            int offsetX=(wave==0?-28:28);
            double dx=(targetX+offsetX-x)*0.007;
            enemyBullets.add(acquireEnemyBullet(targetX+offsetX,y,dx,3.1,DanKeDich.LoaiDan.TARGET_RAIN));
            enemyBullets.add(acquireEnemyBullet(targetX-58+offsetX,y,dx*.55,2.8,DanKeDich.LoaiDan.TARGET_RAIN));
            enemyBullets.add(acquireEnemyBullet(targetX+58+offsetX,y,dx*.55,2.8,DanKeDich.LoaiDan.TARGET_RAIN));
        }
    }

    /** Lưới hai đến ba hàng: vẫn để lại hành lang trung tâm hoặc lệch ít để né. */
    private void fireDeadlyGrid(){
        int safeLane=(bossPatternIndex%2==0)?640:520;
        for(int row=0;row<3;row++){
            int gy=190+row*80;
            for(int lane=0;lane<1280;lane+=160){
                if(Math.abs(lane-safeLane)<220)continue;
                enemyBullets.add(acquireEnemyBullet(lane,gy,0,1.9,DanKeDich.LoaiDan.DEADLY_GRID));
            }
        }
    }

    /**
     * Xử lý lần lượt đạn người chơi, đạn/quái đối phương, vật phẩm và điều kiện
     * sang cấp/Boss để mỗi va chạm chỉ được tiêu thụ một lần.
     */
    private void checkCollisions(){
        for(Iterator<DanNguoiChoi> bi=bullets.iterator();bi.hasNext();){
            DanNguoiChoi b=bi.next();boolean hit=false;
            for(Iterator<KeDich> ei=enemies.iterator();ei.hasNext();){
                KeDich e=ei.next();
                if(b.getBounds().intersects(e.getBounds())){
                    bi.remove();playerBulletPool.addLast(b);hit=true;
                    boolean dead=e.nhanSatThuong(b.getDamage());
                    effects.add(acquireEffect(e.getX()+30,e.getY()+25,dead?HieuUng.Loai.NO:HieuUng.Loai.LOANG_NUOC));
                    if(dead){
                        soQuaiChet++;
                        ei.remove();roiVatPham(e);
                        score+=e.getType().getBaseScore()+(level-1)*55;
                    }
                    break;
                }
            }
            if(!hit&&bossCuoi!=null&&b.getBounds().intersects(bossCuoi.getBounds())){
                bi.remove();playerBulletPool.addLast(b);effects.add(acquireEffect(bossCuoi.getTamX(),bossCuoi.getDay()-20,HieuUng.Loai.NO));
                if(bossCuoi.nhanSatThuong(b.getDamage())){
                    effects.add(acquireEffect(bossCuoi.getTamX(),bossCuoi.getDay()-20,HieuUng.Loai.NO));
                    score+=18000;bossCuoi=null;ketThucChienThang();
                }
            }
        }

        for(Iterator<DanKeDich> it=enemyBullets.iterator();it.hasNext();){
            DanKeDich b=it.next();
            if(b.getBounds().intersects(player.getBounds())){
                it.remove();
                recycleEnemyBullet(b);
                if(System.currentTimeMillis()<hetBatTuLuc){continue;}
                if(shieldHits>0){shieldHits--;updateTimedEffects(System.currentTimeMillis());effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.DIEN));continue;}
                effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.NO));
                matMang();break;
            }
        }
        if(bossCuoi!=null&&bossCuoi.getBounds().intersects(player.getBounds())&&System.currentTimeMillis()>=hetBatTuLuc){
            if(shieldHits>0){shieldHits--;updateTimedEffects(System.currentTimeMillis());effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.DIEN));}
            else matMang();
        }

        for(Iterator<VatPham> it=vatPhams.iterator();it.hasNext();){
            VatPham v=it.next();
            if(v.getBounds().intersects(player.getBounds())){
                switch(v.getLoai()){
                    case NANG_CAP:capVuKhi=Math.min(3,capVuKhi+1);break; // 1 -> 2 -> 3 đường đạn, không vượt quá 3
                    case KHIEU:skillCharges[0]++;break;
                    case TANG_TOC:skillCharges[1]++;break;
                    case CAO:skillCharges[2]++;break;
                    case THEM_MANG:lives++;break;
                    case NGoi_SAO:
                        // Chỉ nhánh va chạm này mới được kích hoạt đạn vàng.
                        // Tăng đường đạn là một trạng thái riêng, không phụ thuộc vào đạn vàng.
                        capVuKhi=Math.min(MAX_PLAYER_LANES,capVuKhi+1);
                        kichHoatDanVang(System.currentTimeMillis());
                        break;
                    case NAM_CHAM:hetNamChamLuc=System.currentTimeMillis()+60000;break;
                }
                effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.LOANG_NUOC));it.remove();itemPool.addLast(v);
            }
        }

        if(!gameOver&&enemies.isEmpty()&&bossCuoi==null){
            if(level<10){
                level++;score+=level*1200;createEnemies();
            }else if(!daHienThiBossCuoi){
                daHienThiBossCuoi=true;recycleItems();recycleEnemyBullets();bossCuoi=new BossCuoi();
            }
        }
    }

    /** Cập nhật tuổi hiệu ứng và loại bỏ hiệu ứng đã kết thúc. */
    private void updateEffects(){
        for(Iterator<HieuUng> it=effects.iterator();it.hasNext();){
            HieuUng e=it.next();e.update();
            if(e.done()){it.remove();effectPool.addLast(e);}
        }
    }


    /** Đếm lần trúng; mỗi hai lần trúng làm mất một mạng. Sau mỗi hai lần chết thì giảm một đường đạn. */
    private void matMang(){
        long now=System.currentTimeMillis();if(now<hetBatTuLuc||gameOver)return;
        hitCount++;
        if(hitCount>=2){
            lives--;hitCount=0;
            // Bộ đếm tổng số lần mất mạng không được reset khi hồi sinh.
            // Chỉ lần chết thứ 2, 4, 6... mới trừ một đường đạn.
            soLanChet++;
            if(soLanChet%2==0){
                capVuKhi=Math.max(1,capVuKhi-1);
            }
            hetBatTuLuc=now+CauHinhUngDung.PLAYER_RESPAWN_INVULNERABILITY_MS;
            hetBaoVeHoiSinhLuc=now+CauHinhUngDung.PLAYER_RESPAWN_INVULNERABILITY_MS;
            hetChopNhayHoiSinhLuc=now+RESPAWN_BLINK_MS;
            player.respawn(BOARD_WIDTH,BOARD_HEIGHT);
            updateTimedEffects(now);
            if(lives<=0)ketThucGame(false);
        }else{
            hetBatTuLuc=now+CauHinhUngDung.PLAYER_HIT_INVULNERABILITY_MS;
        }
    }

    /** Chỉ nhánh nhặt sao được phép gọi: bắt đầu hoặc làm mới hiệu ứng đạn vàng 60 giây. */
    private void kichHoatDanVang(long now){
        danVangActive=true;
        hetDanVangLuc=now+GOLD_CLAW_EFFECT_MS;
    }
    /** Đánh dấu ván chơi thắng sau khi Boss bị tiêu diệt. */
    private void ketThucChienThang(){ketThucGame(true);}
    /** Khóa trạng thái cuối ván và kiểm tra điều kiện lưu điểm cao. */
    private void ketThucGame(boolean win){
        if(gameOver)return;gameOver=true;chienThang=win;
        if(!daKiemTraDiem){daKiemTraDiem=true;checkForHighScore();}
    }

    /** Chọn ngẫu nhiên một vật phẩm theo các ngưỡng rơi hiện tại. */
    private void roiVatPham(KeDich enemy){
        soLanGoiRoiVatPham++;
        double r=Math.random();
        VatPham.Loai loai=chonLoaiVatPham(r,level);
        if(loai!=null){
            vatPhams.add(acquireItem(enemy.getX(),enemy.getY(),loai));
            soVatPhamDuocTao++;
        }
        CauHinhUngDung.log("Drop: random="+r+", level="+level+", item="+loai+", active="+vatPhams.size());
    }

    /** Chọn loại vật phẩm với các ngưỡng cố định để có thể kiểm thử có kiểm soát. */
    public static VatPham.Loai chonLoaiVatPham(double r,int level){
        // Tỷ lệ rơi: Tim 2%; Khiên 5%; Tốc độ 5%; Cào 4%; Sao 4,2%;
        // Nam châm 4%; Tăng đạn 7,8%; không rơi 68%.
        if(r<0.02)return VatPham.Loai.THEM_MANG;
        if(r<0.07)return VatPham.Loai.KHIEU;
        if(r<0.12)return VatPham.Loai.TANG_TOC;
        if(r<0.16)return VatPham.Loai.CAO;
        if(r<0.202)return level>=5&&level<=10?VatPham.Loai.NGoi_SAO:null;
        if(r<0.242)return VatPham.Loai.NAM_CHAM;
        if(r<0.320)return VatPham.Loai.NANG_CAP;
        return null;
    }

    /** Chỉ mở hộp thoại tên khi presenter có view và điểm đủ điều kiện. */
    private void checkForHighScore(){if(view!=null&&highScoreRepository.isQualifyingScore(score))view.showHighScoreDialog(score,level);}
    /** Lưu điểm cao sau khi người chơi xác nhận tên. */
    public void onHighScoreSubmitted(String playerName,int score,int level){
        if(highScoreRepository.saveHighScore(playerName,score,level))view.showHighScoreSuccess();else view.showHighScoreLỗi();
    }

    /** Dùng độc lập một trong ba kỹ năng Q/W/E; mỗi nhánh không tác động kỹ năng khác. */
    public void kichHoatKyNang(int skill){
        if(isPaused||gameOver||skill<1||skill>3)return;
        long now=System.currentTimeMillis();int i=skill-1;
        if(skillCharges[i]<=0||now<skillCooldownUntil[i])return;
        skillCharges[i]--;
        switch(skill){
            case 1:
                // Khiên Q độc lập: tối đa 2 đòn trong 20 giây, không cộng đạn vàng.
                shieldHits=2;
                hetKhienLuc=now+SHIELD_EFFECT_MS;
                skillCooldownUntil[i]=now+60000;
                effects.add(acquireEffect(player.getX()+39,player.getY()+30,HieuUng.Loai.DIEN));
                break;
            case 2: hetTangTocLuc=now+CauHinhUngDung.PLAYER_BOOST_DURATION_MS;skillCooldownUntil[i]=now+CauHinhUngDung.PLAYER_BOOST_DURATION_MS+15000;effects.add(acquireEffect(player.getX()+39,player.getY()+30,HieuUng.Loai.LOANG_NUOC));break;
            case 3: skillCooldownUntil[i]=now+20000;clawSkills.add(new KyNangCao(player.getX()+3,player.getY()-8,0,player));effects.add(acquireEffect(player.getX()+39,player.getY()+18,HieuUng.Loai.THU_HUT));break;
        }
        updateTimedEffects(now);
    }
    /** Trả về số lượt còn lại của Q/W/E; mã kỹ năng ngoài 1..3 không có lượt. */
    public int getSkillCharges(int skill){return skill<1||skill>3?0:skillCharges[skill-1];}

    /** Trả về thời gian còn lại; riêng W bắt đầu hồi chiêu sau khi tăng tốc kết thúc. */
    public long getSkillCooldownRemaining(int skill) {
        if (skill < 1 || skill > 3) return 0;
        long now=System.currentTimeMillis();
        // Trong 30 giây Tốc đang có hiệu lực, chưa tính 15 giây hồi chiêu.
        if(skill==2 && now<hetTangTocLuc) return 0;
        return Math.max(0, skillCooldownUntil[skill-1] - now);
    }

    /** Kiểm tra lượt dùng và hồi chiêu trước khi giao diện bật sáng nút kỹ năng. */
    public boolean skillReady(int skill) {
        return skill>=1 && skill<=3 && skillCharges[skill-1]>0
                && !(skill==2 && isSpeedActive()) && getSkillCooldownRemaining(skill)==0;
    }

    /** Nhận phím điều khiển, kỹ năng, tạm dừng và lựa chọn sau khi kết thúc. */
    public void onKeyPressed(int keyCode){
        pressedKeys.add(keyCode);
        if(gameOver){
            if(keyCode==KeyEvent.VK_R)restartGame();else if(keyCode==KeyEvent.VK_M)onReturnToMenu();
        }else{
            CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
            if(keyCode==config.getShield())kichHoatKyNang(1);
            else if(keyCode==config.getSpeed())kichHoatKyNang(2);
            else if(keyCode==config.getClaw())kichHoatKyNang(3);
            else if(keyCode==KeyEvent.VK_P||keyCode==KeyEvent.VK_ESCAPE)togglePause();
        }
    }
    /** Bỏ phím khỏi tập phím giữ để dừng di chuyển/bắn liên tục. */
    public void onKeyReleased(int keyCode){pressedKeys.remove(keyCode);}
    public void onMousePressed(int button){
        pressedMouseButtons.add(button);
        CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
        if(!isPaused&&!gameOver&&config.getShootMouseButton()==button)tryFirePlayerWeapon(System.currentTimeMillis());
    }
    public void onMouseReleased(int button){pressedMouseButtons.remove(button);}
    public void setMousePosition(int x,int y){mouseX=x;mouseY=y;}
    /** Đảo trạng thái tạm dừng; update() sẽ dừng toàn bộ mô phỏng khi đang pause. */
    private void togglePause(){isPaused=!isPaused;}
    /** Đánh dấu yêu cầu trở về menu và xóa trạng thái phím đang giữ. */
    public void onReturnToMenu(){returnToMenu=true;isPaused=false;pressedKeys.clear();pressedMouseButtons.clear();}
    public boolean isPaused(){return isPaused;}
    public boolean shouldReturnToMenu(){return returnToMenu;}
    public void resetReturnToMenu(){returnToMenu=false;}

    // Các getter dưới đây cung cấp snapshot trạng thái cho lớp vẽ Swing.
    public NguoiChoi getPlayer(){return player;}
    public ArrayList<DanNguoiChoi> getBullets(){return bullets;}
    public ArrayList<KeDich> getEnemies(){return enemies;}
    public ArrayList<DanKeDich> getEnemyBullets(){return enemyBullets;}
    public ArrayList<VatPham> getVatPhams(){return vatPhams;}
    public ArrayList<HieuUng> getEffects(){return effects;}
    public ArrayList<KyNangCao> getClawSkills(){return clawSkills;}
    public List<DiemCao> getHighScores(){return highScoreRepository.getTopHighScores();}
    public int getSoQuaiChet(){return soQuaiChet;}
    public int getSoLanGoiRoiVatPham(){return soLanGoiRoiVatPham;}
    public int getSoVatPhamDuocTao(){return soVatPhamDuocTao;}
    public int getCapVuKhi(){return capVuKhi;}public int getScore(){return score;}
    public int getLevel(){return level;}public int getLives(){return lives;}
    public boolean isGameOver(){return gameOver;}public boolean isChienThang(){return chienThang;}
    public boolean isShieldActive(){return shieldHits>0&&System.currentTimeMillis()<hetKhienLuc;}
    public boolean isSpeedActive(){return System.currentTimeMillis()<hetTangTocLuc;}
    public boolean isGoldClawEffectActive(){return danVangActive&&System.currentTimeMillis()<hetDanVangLuc;}
    public long getGoldClawEffectRemainingMs(){return isGoldClawEffectActive()?Math.max(0L,hetDanVangLuc-System.currentTimeMillis()):0L;}
    public int getSoLanChet(){return soLanChet;}
    public BossCuoi getBossCuoi(){return bossCuoi;}
    public long getLastObjectsUpdateNanos(){return lastObjectsUpdateNanos;}
    public long getLastCollisionUpdateNanos(){return lastCollisionUpdateNanos;}
    public long getLastEffectsUpdateNanos(){return lastEffectsUpdateNanos;}
}