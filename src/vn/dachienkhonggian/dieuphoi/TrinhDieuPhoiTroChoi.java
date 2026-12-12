package vn.dachienkhonggian.dieuphoi;

import vn.dachienkhonggian.giaodien.*;
import vn.dachienkhonggian.dieukhien.CauHinhUngDung;
import static vn.dachienkhonggian.dieukhien.CauHinhUngDung.*;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;
import vn.dachienkhonggian.dieukhien.QuanLyAmThanh;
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
    private boolean shieldWasActive, speedWasActive;
    private int capVuKhi, score, level, lives, hitCount, soLanChet, shieldHits;
    private int soQuaiChet, soLanGoiRoiVatPham, soVatPhamDuocTao;
    // Chỉ số luân phiên kiểu bắn đặc biệt của Boss, không ảnh hưởng cờ hồi sinh.
    private int bossPatternIndex;
    // Ba ô lượt dùng tương ứng Q/W/E; hồi chiêu dùng đồng hồ của ván.
    private final int[] skillCharges = new int[3];
    private long hetNamChamLuc, hetDanVangLuc, hetBaoVeHoiSinhLuc, hetChopNhayHoiSinhLuc;
    private long hetKhienLuc, hetTangTocLuc, hetBatTuLuc, lastShootTime;
    private final long[] skillCooldownUntil = new long[3];
    // Phím giữ liên tục được lấy mẫu mỗi nhịp để di chuyển và bắn liên tục.
    private Set<Integer> pressedKeys;
    private boolean gameOver, returnToMenu, isPaused;
    private long simulationTicks, levelNoticeUntil;
    private boolean pendingShot;
    private int levelTargets, collectedItems, usedSkills, flawlessLevels, localBest;
    private boolean levelDamaged, achievementsRecorded;

    /** Đồng hồ của ván tiến đúng một bước cùng chuyển động và va chạm. */
    private long gameTimeMillis() {
        return simulationTicks * 1000L / CauHinhUngDung.SIMULATION_HZ;
    }
    private long nextEnemyAttackTime;
    private int nextEnemyAttackIndex;
    private long lastObjectsUpdateNanos;
    private long lastCollisionUpdateNanos;
    private long lastEffectsUpdateNanos;
    private final Set<Integer> pressedMouseButtons=new HashSet<>();

    private static final int SHOOT_DELAY=CauHinhUngDung.PLAYER_SHOOT_INTERVAL_MS;
    private static final int BOARD_WIDTH=CauHinhUngDung.WINDOW_WIDTH, BOARD_HEIGHT=CauHinhUngDung.WINDOW_HEIGHT;
    private static final int[] LEVEL_TARGETS = {0,6,7,8,9,10,10,11,11,12,13};
    public static final long GOLD_CLAW_EFFECT_MS=60000L;
    public static final HieuUng.Loai SHIELD_EFFECT=HieuUng.Loai.DIEN;
    public static final HieuUng.Loai BOOST_EFFECT=HieuUng.Loai.LOANG_NUOC;
    public static final HieuUng.Loai CLAW_EFFECT=HieuUng.Loai.THU_HUT;
    public static final int BOSS_WARNING_MS=450;
    public static final int BOSS_WARNING_MIN_SHOTS=15;
    private static final long RESPAWN_BLINK_MS=2000L;
    private static final List<GridShot> BOSS_GRID = createBossGrid();

    public record GridShot(int x, int y) {}

    /** Dùng chung các điểm xuất phát cho đạn lưới và vùng cảnh báo. */
    private static List<GridShot> createBossGrid(){
        List<GridShot> shots=new ArrayList<>();
        for(int y=190;y<=350;y+=80){
            for(int x=0;x<BOARD_WIDTH;x+=160){
                if(Math.abs(x-640)>=220)shots.add(new GridShot(x,y));
            }
        }
        return List.copyOf(shots);
    }
    private static final int MAX_ACTIVE_ENEMY_BULLETS=CauHinhUngDung.MAX_ACTIVE_ENEMY_BULLETS;
    // Số đường đạn tối đa giữ nguyên giới hạn hiện có của game.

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
        simulationTicks=0;
        isPaused=false;
        player=new NguoiChoi(BOARD_WIDTH/2-44,BOARD_HEIGHT-92);
        bullets=new ArrayList<>();enemies=new ArrayList<>();enemyBullets=new ArrayList<>();
        vatPhams=new ArrayList<>();effects=new ArrayList<>();clawSkills=new ArrayList<>();
        bossCuoi=null;daHienThiBossCuoi=false;chienThang=false;daKiemTraDiem=false;
        shieldWasActive=false;speedWasActive=false;
        capVuKhi=1;bossPatternIndex=0;hetKhienLuc=0;hetTangTocLuc=0;hetBatTuLuc=0;hetBaoVeHoiSinhLuc=0;hetChopNhayHoiSinhLuc=0;hitCount=0;soLanChet=0;shieldHits=0;hetNamChamLuc=0;hetDanVangLuc=0;danVangActive=false;
        nextEnemyAttackTime=0;nextEnemyAttackIndex=0;
        Arrays.fill(skillCooldownUntil, 0L);
        for(int i=0;i<skillCharges.length;i++)skillCharges[i]=startingSkillCharges(i);
        score=0;level=1;lives=PLAYER_STARTING_LIVES;gameOver=false;lastShootTime=-SHOOT_DELAY;returnToMenu=false;
        levelNoticeUntil=0;
        collectedItems=0;usedSkills=0;flawlessLevels=0;localBest=0;achievementsRecorded=false;
        clearHeldInput();
        soQuaiChet=0;soLanGoiRoiVatPham=0;soVatPhamDuocTao=0;
        createEnemies();
        QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_GAMEPLAY);
        if(view!=null)view.resetEnvironment();
    }
    /** Đặt lại trạng thái và khởi động lại ván chơi. */
    public void restartGame(){initGame();}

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

        int total=LEVEL_TARGETS[level];
        levelTargets=total;
        levelDamaged=false;
        long now=gameTimeMillis();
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
            double levelMultiplier = Math.min(1.50, 1.0 + (level - 1) * 0.055);
            e.applyLevelSpeed(levelMultiplier);
            int rowApproach = (total-1)/cols - row;
            int fromX = x + (row == 0 ? -24 : row == 2 ? 24 : 0);
            int fromY = -80 - 50*rowApproach;
            if (type == LoaiKeDich.RED && (col == 0 || col == cols-1)) {
                fromX = col == 0 ? -92 : BOARD_WIDTH + 14;
                fromY = y;
            }
            e.startEntry(fromX,fromY,now + 110L*col + 170L*rowApproach);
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
        CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
        if(!config.isMouseMovement()){
            int dx=(pressedKeys.contains(config.getRight())?1:0)-(pressedKeys.contains(config.getLeft())?1:0);
            int dy=(pressedKeys.contains(config.getDown())?1:0)-(pressedKeys.contains(config.getUp())?1:0);
            player.moveDirection(dx,dy,BOARD_WIDTH,BOARD_HEIGHT,CauHinhUngDung.SIMULATION_STEP_SECONDS);
        }
        boolean shootKey=config.getShoot()!=0&&pressedKeys.contains(config.getShoot());
        boolean shootMouse=config.getShootMouseButton()!=0&&pressedMouseButtons.contains(config.getShootMouseButton());
        if(config.isAutoShoot()||shootKey||shootMouse||pendingShot)tryFirePlayerWeapon(now);
        pendingShot=false;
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
        int damage=gold?PLAYER_GOLD_DAMAGE:PLAYER_NORMAL_DAMAGE;
        int lanes=Math.min(PLAYER_MAX_LANES,capVuKhi);
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.PLAYER_SHOOT);
        if(lanes==1) bullets.add(acquirePlayerBullet(px+39,py,damage,gold));
        else if(lanes==2){bullets.add(acquirePlayerBullet(px+18,py+7,damage,gold));bullets.add(acquirePlayerBullet(px+60,py+7,damage,gold));}
        else {bullets.add(acquirePlayerBullet(px+39,py,damage,gold));bullets.add(acquirePlayerBullet(px+9,py+12,damage,gold));bullets.add(acquirePlayerBullet(px+69,py+12,damage,gold));}
        effects.add(acquireEffect(px+39,py,HieuUng.Loai.LOANG_NUOC));
    }

    /** Không cập nhật mô phỏng khi tạm dừng, kết thúc hoặc đang rời màn chơi. */
    public void update(){
        if(gameOver||isPaused||returnToMenu)return;
        simulationTicks++;
        long now=gameTimeMillis();
        player.updateAnimation();
        updateTimedEffects(now);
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
        if(gameOver)recordAchievements();
    }

    /** Đồng bộ hiệu ứng có thời hạn và trạng thái hình ảnh ở mỗi nhịp cập nhật. */
    private void updateTimedEffects(long now){
        if(now>=hetDanVangLuc)danVangActive=false;
        if(now>=hetKhienLuc)shieldHits=0;
        boolean respawnProtected=now<hetBaoVeHoiSinhLuc;
        boolean shieldActive=now<hetKhienLuc;
        boolean speedActive=now<hetTangTocLuc;
        if((shieldWasActive&&!shieldActive)||(speedWasActive&&!speedActive)){
            QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.SKILL_EXPIRE);
        }
        shieldWasActive=shieldActive;
        speedWasActive=speedActive;
        // Sprite khiên chỉ báo bảo vệ khi còn đòn chặn hoặc đang bất tử hồi sinh.
        player.setShield(respawnProtected||(shieldActive&&shieldHits>0));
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
            VatPham v=it.next();v.move(now);if(now<hetNamChamLuc)v.magnetMove(player,CauHinhUngDung.MAGNET_RADIUS_PX);if(v.hetManHinh(now)){it.remove();itemPool.addLast(v);}
        }
        for(Iterator<KyNangCao> it=clawSkills.iterator();it.hasNext();){
            KyNangCao k=it.next(); k.move(player); if(k.done()) it.remove();
        }
        for(Iterator<DanNguoiChoi> it=bullets.iterator();it.hasNext();){
            DanNguoiChoi b=it.next();b.move();if(b.getY()<0){it.remove();playerBulletPool.addLast(b);}
        }

        for(KeDich e:enemies)e.move(player,BOARD_WIDTH,BOARD_HEIGHT,now);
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
                if(isInBattle(e.getBounds()) && k.getBounds().intersects(e.getBounds())) {
                    if(e.nhanSatThuong(k.getDamage())) {
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.ENEMY_DESTROY);
                        effects.add(acquireEffect(e.getX()+30,e.getY()+25,HieuUng.Loai.NO));
                        score += e.getType().getBaseScore() + (level-1)*35;
                        soQuaiChet++;
                        roiVatPham(e); ei.remove();
                    } else {
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.ENEMY_HIT);
                    }
                    consumed=true; break;
                }
            }
            if(!consumed && bossCanBeHit() && k.getBounds().intersects(bossCuoi.getBounds())) {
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
            if(!enemy.canAttack(now,KeDich.attackCooldown(enemy.getType(),level)))continue;
            if(!fireEnemyAttack(enemy))continue;
            enemy.markAttack(now);
            nextEnemyAttackIndex=(index+1)%count;
            nextEnemyAttackTime=now+enemyAttackGapMs(level);
            return;
        }
    }

    public static long enemyAttackGapMs(int level){
        int reduction=Math.max(0,level-1)*CauHinhUngDung.ENEMY_SHOT_TURN_LEVEL_REDUCTION_MS;
        return Math.max(CauHinhUngDung.ENEMY_SHOT_TURN_MIN_DELAY_MS,CauHinhUngDung.ENEMY_SHOT_TURN_INITIAL_DELAY_MS-reduction);
    }

    public static int enemyAttackBulletCount(LoaiKeDich type,int level){
        switch(type){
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

    /** Chỉ tạo volley nếu đủ chỗ. Các thành phần vận tốc dùng pixel thiết kế/giây. */
    private boolean fireEnemyAttack(KeDich e){
        if(!hasEnemyBulletCapacity(enemyAttackBulletCount(e.getType(),level)))return false;
        int x=e.getX()+30,y=e.getY()+35;
        DanKeDich.LoaiDan projectile=e.getType().projectile();
        switch(e.getType()){
            case BEE:
                enemyBullets.add(acquireEnemyBullet(x,y,0,178+level*5.5,projectile));
                if(level>=5) { enemyBullets.add(acquireEnemyBullet(x-12,y,-20,166+level*5,projectile)); enemyBullets.add(acquireEnemyBullet(x+12,y,20,166+level*5,projectile)); }
                break;
            case RED:
                double aim=Math.clamp((player.getX()+44-x)*0.55,-134,134);
                enemyBullets.add(acquireEnemyBullet(x,y,aim,206+level*4.5,projectile));
                enemyBullets.add(acquireEnemyBullet(x,y,aim-36,195+level*4,projectile));
                enemyBullets.add(acquireEnemyBullet(x,y,aim+36,195+level*4,projectile));break;
            case GIAP:
                for(int i=-2;i<=2;i++)enemyBullets.add(acquireEnemyBullet(x,y,i*28.8,180+level*5.4,projectile));break;
            case PHUN_NUOC:
                double a=Math.clamp((player.getX()+44-x)*0.63,-135,135);
                enemyBullets.add(acquireEnemyBullet(x,y,a,207+level*4.5,projectile));
                if(level>=6){enemyBullets.add(acquireEnemyBullet(x-14,y,a-22,192+level*4,projectile));enemyBullets.add(acquireEnemyBullet(x+14,y,a+22,192+level*4,projectile));}
                break;
            case SUA_DIEN:
                for(int i=0;i<3;i++){
                    double ang= i*2.094+e.getX()*.01;
                    enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(ang)*112,164+Math.sin(ang)*42+level*3.4,projectile));
                }
                break;
            default: break;
        }
        return true;
    }

    public static int bossGridShotCount(){return BOSS_GRID.size();}

    private BossCuoi.DonTanCong bossPattern(){
        return BossCuoi.attackFor(bossCuoi.getAttackPhase(),bossPatternIndex);
    }

    private int bossAttackBulletCount(){
        var pattern=bossPattern();
        return pattern==BossCuoi.DonTanCong.LUOI?bossGridShotCount():pattern.shots;
    }

    /** Bắn đội hình theo giai đoạn và chỉ số lượt hiện tại. */
    private boolean fireBossAttack(){
        if(!hasEnemyBulletCapacity(bossAttackBulletCount()))return false;
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.BOSS_ATTACK);
        int x=bossCuoi.getTamX(),y=bossCuoi.getDay();
        var pattern=bossPattern();
        switch(pattern){
            case THANG, THANG_TOA -> {
                double aim=Math.clamp((player.getX()+44-x)*0.5,-BossCuoi.FIRST_AIM_LIMIT,BossCuoi.FIRST_AIM_LIMIT);
                enemyBullets.add(acquireEnemyBullet(x,y,aim,BossCuoi.FIRST_FORWARD,pattern.projectile));
                if(pattern==BossCuoi.DonTanCong.THANG_TOA){
                    for(int i=-BossCuoi.FIRST_FAN_EACH_SIDE;i<=BossCuoi.FIRST_FAN_EACH_SIDE;i++){
                        enemyBullets.add(acquireEnemyBullet(x+i*10,y,i*BossCuoi.FIRST_FAN_LATERAL,
                                BossCuoi.FIRST_FAN_FORWARD,DanKeDich.LoaiDan.BOSS_CHIEU_1_TOA));
                    }
                }
            }
            case XOAN_OC -> fireSpiralStorm(x,y,pattern.projectile);
            case MUA -> fireTargetRain(x,y,pattern.projectile);
            case LUOI -> fireDeadlyGrid(pattern.projectile);
        }
        bossPatternIndex++;
        return true;
    }

    /** Bão đạn xoắn ốc: hai luồng ngược chiều, ít viên và tốc độ quay chậm. */
    private void fireSpiralStorm(int x,int y,DanKeDich.LoaiDan projectile){
        for(int i=0;i<BossCuoi.SPIRAL_STREAM_SIZE;i++){
            double angle=Math.toRadians(i*45+bossPatternIndex*12);
            double speed=BossCuoi.SPIRAL_OUTER;
            enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(angle)*speed,Math.sin(angle)*speed,projectile));
        }
        for(int i=0;i<BossCuoi.SPIRAL_STREAM_SIZE;i++){
            double angle=-Math.toRadians(i*45+bossPatternIndex*12);
            double speed=BossCuoi.SPIRAL_INNER;
            enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(angle)*speed,Math.sin(angle)*speed,projectile));
        }
    }

    /** Mưa khóa mục tiêu: hai đợt, mỗi đợt chỉ khóa vị trí tại thời điểm bắn. */
    private void fireTargetRain(int x,int y,DanKeDich.LoaiDan projectile){
        int targetX=player.getX()+44;
        for(int wave=0;wave<BossCuoi.RAIN_WAVES;wave++){
            int offsetX=(wave==0?-28:28);
            double dx=Math.clamp((targetX+offsetX-x)*0.36,-BossCuoi.RAIN_AIM_LIMIT,BossCuoi.RAIN_AIM_LIMIT);
            enemyBullets.add(acquireEnemyBullet(targetX+offsetX,y,dx,BossCuoi.RAIN_FORWARD,projectile));
            enemyBullets.add(acquireEnemyBullet(targetX-58+offsetX,y,dx*BossCuoi.RAIN_SIDE_FACTOR,BossCuoi.RAIN_SIDE_FORWARD,projectile));
            enemyBullets.add(acquireEnemyBullet(targetX+58+offsetX,y,dx*BossCuoi.RAIN_SIDE_FACTOR,BossCuoi.RAIN_SIDE_FORWARD,projectile));
        }
    }

    /** Lưới ba hàng chừa hành lang ở giữa. Đòn này chỉ chạy ở lượt chẵn. */
    private void fireDeadlyGrid(DanKeDich.LoaiDan projectile){
        for(GridShot shot:BOSS_GRID){
            enemyBullets.add(acquireEnemyBullet(shot.x(),shot.y(),0,projectile.maxPixelsPerSecond(),projectile));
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
                if(isInBattle(e.getBounds()) && b.getBounds().intersects(e.getBounds())){
                    bi.remove();playerBulletPool.addLast(b);hit=true;
                    boolean dead=e.nhanSatThuong(b.getDamage());
                    effects.add(acquireEffect(e.getX()+30,e.getY()+25,dead?HieuUng.Loai.NO:HieuUng.Loai.LOANG_NUOC));
                    if(dead){
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.ENEMY_DESTROY);
                        soQuaiChet++;
                        ei.remove();roiVatPham(e);
                        score+=e.getType().getBaseScore()+(level-1)*55;
                    }else{
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.ENEMY_HIT);
                    }
                    break;
                }
            }
            if(!hit&&bossCanBeHit()&&b.getBounds().intersects(bossCuoi.getBounds())){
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
                if(gameTimeMillis()<hetBatTuLuc){continue;}
                if(shieldHits>0){shieldHits--;updateTimedEffects(gameTimeMillis());effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.DIEN));continue;}
                effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.NO));
                matMang();break;
            }
        }
        if(bossCanBeHit()&&bossCuoi.getBounds().intersects(player.getBounds())&&gameTimeMillis()>=hetBatTuLuc){
            if(shieldHits>0){shieldHits--;updateTimedEffects(gameTimeMillis());effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.DIEN));}
            else matMang();
        }

        for(Iterator<VatPham> it=vatPhams.iterator();it.hasNext();){
            VatPham v=it.next();
            if(v.getBounds().intersects(player.getBounds())){
                collectedItems++;
                switch(v.getLoai()){
                    case NANG_CAP:capVuKhi=Math.min(PLAYER_MAX_LANES,capVuKhi+1);QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.POWERUP_PICKUP);break; // 1 -> 2 -> 3 đường đạn, không vượt quá 3
                    case KHIEU:skillCharges[0]++;QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.POWERUP_PICKUP);break;
                    case TANG_TOC:skillCharges[1]++;QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.POWERUP_PICKUP);break;
                    case CAO:skillCharges[2]++;QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.POWERUP_PICKUP);break;
                    case THEM_MANG:lives++;QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.HEART_PICKUP);break;
                    case NGoi_SAO:
                        // Chỉ nhánh va chạm này mới được kích hoạt đạn vàng.
                        // Tăng đường đạn là một trạng thái riêng, không phụ thuộc vào đạn vàng.
                        capVuKhi=Math.min(PLAYER_MAX_LANES,capVuKhi+1);
                        kichHoatDanVang(gameTimeMillis());
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.STAR_PICKUP);
                        break;
                    case NAM_CHAM:hetNamChamLuc=gameTimeMillis()+CauHinhUngDung.MAGNET_DURATION_MS;QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.MAGNET_PICKUP);break;
                }
                effects.add(acquireEffect(player.getX()+44,player.getY()+30,VatPham.PICKUP_EFFECT));it.remove();itemPool.addLast(v);
            }
        }

        if(!gameOver&&enemies.isEmpty()&&bossCuoi==null){
            if(level<CauHinhUngDung.TOTAL_LEVELS){
                if(!levelDamaged)flawlessLevels++;
                levelNoticeUntil=gameTimeMillis()+1600;
                level++;score+=level*1200;createEnemies();
            }else if(!daHienThiBossCuoi){
                daHienThiBossCuoi=true;recycleItems();recycleEnemyBullets();bossCuoi=new BossCuoi();
                QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.BOSS_APPEAR);
                QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_BOSS);
            }
        }
    }

    private static boolean isInBattle(java.awt.Rectangle bounds) {
        return bounds.intersects(0,0,BOARD_WIDTH,BOARD_HEIGHT);
    }

    private boolean bossCanBeHit() {
        return bossCuoi!=null && !bossCuoi.isEntering();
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
        levelDamaged=true;
        long now=gameTimeMillis();if(now<hetBatTuLuc||gameOver)return;
        hitCount++;
        if(hitCount>=PLAYER_HITS_PER_LIFE){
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
            if(view!=null && lives>0)view.syncMousePositionAfterRespawn();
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
        if(gameOver)return;
        gameOver=true;chienThang=win;
        if(win){
            QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.BOSS_DEFEATED);
            QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.VICTORY);
            QuanLyAmThanh.getInstance().stopMusic();
        }else{
            QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.GAME_OVER);
            QuanLyAmThanh.getInstance().stopMusic();
        }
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
        if(r<0.202)return level>=GOLD_STAR_FIRST_LEVEL&&level<=TOTAL_LEVELS?VatPham.Loai.NGoi_SAO:null;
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
        long now=gameTimeMillis();int i=skill-1;
        if(skillCharges[i]<=0||now<skillCooldownUntil[i])return;
        skillCharges[i]--;
        usedSkills++;
        switch(skill){
            case 1:
                // Khiên Q độc lập: tối đa 2 đòn trong 20 giây, không cộng đạn vàng.
                shieldHits=PLAYER_SHIELD_HITS;
                hetKhienLuc=now+PLAYER_SHIELD_DURATION_MS;
                skillCooldownUntil[i]=now+PLAYER_SHIELD_COOLDOWN_MS;
                effects.add(acquireEffect(player.getX()+39,player.getY()+30,SHIELD_EFFECT));
                QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.SHIELD_ACTIVATE);
                break;
            case 2: hetTangTocLuc=now+CauHinhUngDung.PLAYER_BOOST_DURATION_MS;skillCooldownUntil[i]=now+CauHinhUngDung.PLAYER_BOOST_DURATION_MS+PLAYER_BOOST_COOLDOWN_MS;effects.add(acquireEffect(player.getX()+39,player.getY()+30,BOOST_EFFECT));QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.SPEED_ACTIVATE);break;
            case 3: skillCooldownUntil[i]=now+PLAYER_CLAW_COOLDOWN_MS;clawSkills.add(new KyNangCao(player.getX()+3,player.getY()-8,0,player));effects.add(acquireEffect(player.getX()+39,player.getY()+18,CLAW_EFFECT));QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.CLAW_SKILL);break;
        }
        updateTimedEffects(now);
    }
    /** Trả về số lượt còn lại của Q/W/E; mã kỹ năng ngoài 1..3 không có lượt. */
    public int getSkillCharges(int skill){return skill<1||skill>3?0:skillCharges[skill-1];}

    /** Trả về thời gian còn lại; riêng W bắt đầu hồi chiêu sau khi tăng tốc kết thúc. */
    public long getSkillCooldownRemaining(int skill) {
        if (skill < 1 || skill > 3) return 0;
        long now=gameTimeMillis();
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
        boolean firstPress=pressedKeys.add(keyCode);
        if(gameOver){
            if(keyCode==KeyEvent.VK_R)restartGame();else if(keyCode==KeyEvent.VK_M)onReturnToMenu();
        }else{
            CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
            if(keyCode==config.getShield())kichHoatKyNang(1);
            else if(keyCode==config.getSpeed())kichHoatKyNang(2);
            else if(keyCode==config.getClaw())kichHoatKyNang(3);
            else if(firstPress&&(keyCode==KeyEvent.VK_P||keyCode==KeyEvent.VK_ESCAPE))togglePause();
        }
    }
    /** Bỏ phím khỏi tập phím giữ để dừng di chuyển/bắn liên tục. */
    public void onKeyReleased(int keyCode){pressedKeys.remove(keyCode);}
    public void onMousePressed(int button){
        pressedMouseButtons.add(button);
        CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
        if(!isPaused&&!gameOver&&config.getShootMouseButton()==button)pendingShot=true;
    }
    public void onMouseReleased(int button){pressedMouseButtons.remove(button);}
    public boolean setMousePosition(double x,double y){
        if(isPaused || gameOver || returnToMenu || !CauHinhDieuKhien.getInstance().isMouseMovement())return false;
        player.setCenterPosition(x,y,BOARD_WIDTH,BOARD_HEIGHT);
        return true;
    }
    /** Đảo trạng thái tạm dừng; update() sẽ dừng toàn bộ mô phỏng khi đang pause. */
    public void togglePause(){
        if(gameOver||returnToMenu)return;
        isPaused=!isPaused;
        pendingShot=false;
    }

    /** Báo trước các đợt đạn dày theo chu kỳ bắn hiện có của Boss. */
    public boolean isBossAttackWarning(){
        return bossCanBeHit() && !gameOver && bossAttackBulletCount()>=BOSS_WARNING_MIN_SHOTS
                && bossCuoi.millisUntilAttack(gameTimeMillis())<=BOSS_WARNING_MS;
    }
    public List<GridShot> getBossGridWarning(){
        return isBossAttackWarning() && bossPattern()==BossCuoi.DonTanCong.LUOI
                && hasEnemyBulletCapacity(BOSS_GRID.size()) ? BOSS_GRID : List.of();
    }

    public boolean showLevelNotice(){return gameTimeMillis()<levelNoticeUntil;}
    public int getLevelTargets(){return levelTargets;}
    public int getCompletedTargets(){return levelTargets-enemies.size();}
    public int getCollectedItems(){return collectedItems;}
    public int getUsedSkills(){return usedSkills;}
    public int getLocalBest(){return localBest;}
    public long getRoundSeconds(){return simulationTicks/CauHinhUngDung.SIMULATION_HZ;}
    public long getMagnetRemainingMs(){return Math.max(0,hetNamChamLuc-gameTimeMillis());}
    public boolean isSkillActive(int skill) {
        return switch (skill) {
            case 1 -> isShieldActive();
            case 2 -> isSpeedActive();
            case 3 -> !clawSkills.isEmpty();
            default -> false;
        };
    }
    /** Đánh dấu yêu cầu trở về menu và xóa trạng thái phím đang giữ. */
    public void onReturnToMenu(){recordAchievements();returnToMenu=true;isPaused=false;clearHeldInput();}
    public void clearHeldInput(){
        pressedKeys.clear();
        pressedMouseButtons.clear();
        pendingShot=false;
    }
    public void recordAchievements(){
        if(achievementsRecorded || (!gameOver && soQuaiChet==0 && collectedItems==0))return;
        try {
            int cleanLevels=flawlessLevels+(chienThang && !levelDamaged?1:0);
            localBest=KhoThanhTuu.ghiVan(soQuaiChet,collectedItems,chienThang,cleanLevels,
                    chienThang && lives==1,score);
            achievementsRecorded=true;
        } catch(java.sql.SQLException e) {
            System.err.println("Không thể lưu thành tựu: "+e.getMessage());
        }
    }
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
    // Chỉ các đòn đã lọt qua khiên và bất tử mới vào bộ đếm này.
    public int getHitCount(){return hitCount;}
    public long getRespawnProtectionRemainingMs(){
        return gameOver?0:Math.max(0L,hetBaoVeHoiSinhLuc-gameTimeMillis());
    }
    public boolean isGameOver(){return gameOver;}public boolean isChienThang(){return chienThang;}
    public boolean isShieldActive(){return shieldHits>0&&gameTimeMillis()<hetKhienLuc;}
    public boolean isSpeedActive(){return gameTimeMillis()<hetTangTocLuc;}
    public boolean isGoldClawEffectActive(){return danVangActive&&gameTimeMillis()<hetDanVangLuc;}
    public long getGoldClawEffectRemainingMs(){return isGoldClawEffectActive()?Math.max(0L,hetDanVangLuc-gameTimeMillis()):0L;}
    public int getSoLanChet(){return soLanChet;}
    public BossCuoi getBossCuoi(){return bossCuoi;}
    public long getLastObjectsUpdateNanos(){return lastObjectsUpdateNanos;}
    public long getLastCollisionUpdateNanos(){return lastCollisionUpdateNanos;}
    public long getLastEffectsUpdateNanos(){return lastEffectsUpdateNanos;}
}
