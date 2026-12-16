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
    // Giao diện nhận yêu cầu hiển thị. Các danh sách bên dưới chỉ giữ đối tượng đang tham gia ván chơi.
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
    // Các cờ phân biệt lần xuất hiện của Cá Vua, kết quả ván, việc xét điểm và trạng thái đạn vàng.
    private boolean daHienThiBossCuoi, chienThang, daKiemTraDiem, danVangActive;
    // Ghi nhớ trạng thái ở bước trước để chỉ phát tiếng hết hiệu lực một lần.
    private boolean shieldWasActive, speedWasActive;
    // hitCount đếm đòn trong mạng hiện tại, soLanChet đếm mạng đã mất, shieldHits đếm lượt đỡ còn lại.
    private int capVuKhi, score, level, lives, hitCount, soLanChet, shieldHits;
    // Tách số quái chết, số lần xét rơi và số vật phẩm thực sự xuất hiện để theo dõi xác suất.
    private int soQuaiChet, soLanGoiRoiVatPham, soVatPhamDuocTao;
    // Chỉ số luân phiên kiểu bắn đặc biệt của Boss, không ảnh hưởng cờ hồi sinh.
    private int bossPatternIndex;
    // Ba ô lượt dùng tương ứng Q/W/E; hồi chiêu dùng đồng hồ của ván.
    // Ba ô lần lượt ứng với khiên, tốc độ và cào. Mảng hồi chiêu dùng cùng thứ tự.
    private final int[] skillCharges = new int[3];
    // Lưu thời điểm hết hiệu lực trên đồng hồ mô phỏng, tính bằng mili giây.
    private long hetNamChamLuc, hetDanVangLuc, hetBaoVeHoiSinhLuc, hetChopNhayHoiSinhLuc;
    private long hetKhienLuc, hetTangTocLuc, hetBatTuLuc, lastShootTime;
    private final long[] skillCooldownUntil = new long[3];
    // Phím giữ liên tục được lấy mẫu mỗi nhịp để di chuyển và bắn liên tục.
    // Tập hợp chỉ giữ một bản của mỗi mã phím dù hệ điều hành gửi nhiều sự kiện nhấn.
    private Set<Integer> pressedKeys;
    private boolean gameOver, returnToMenu, isPaused;
    // Đếm bước chạy để tính thời gian và lưu hạn hiển thị thông báo cấp mới.
    private long simulationTicks, levelNoticeUntil;
    // Ghi nhận cú nhấp nhanh kể cả khi nút đã nhả trước bước cập nhật tiếp theo.
    private boolean pendingShot;
    // Thống kê mục tiêu, vật phẩm, lượt dùng chiêu, cấp sạch và kỷ lục dùng cho kết quả ván.
    private int levelTargets, collectedItems, usedSkills, flawlessLevels, localBest;
    private boolean levelDamaged, achievementsRecorded;

    /** Trả về thời gian ván tính bằng mili giây từ số bước mô phỏng đã hoàn tất. */
    private long gameTimeMillis() {
        return simulationTicks * 1000L / CauHinhUngDung.SIMULATION_HZ;
    }
    // Lịch bắn chung gồm thời điểm sớm nhất và vị trí bắt đầu tìm quái cho lượt kế.
    private long nextEnemyAttackTime;
    private int nextEnemyAttackIndex;
    // Đo riêng chi phí cập nhật vật thể, va chạm và hiệu ứng bằng nano giây.
    private long lastObjectsUpdateNanos;
    private long lastCollisionUpdateNanos;
    private long lastEffectsUpdateNanos;
    private final Set<Integer> pressedMouseButtons=new HashSet<>();

    // Nhịp bắn và biên sân lấy từ cấu hình chung để khớp với giao diện.
    private static final int SHOOT_DELAY=CauHinhUngDung.PLAYER_SHOOT_INTERVAL_MS;
    private static final int BOARD_WIDTH=CauHinhUngDung.WINDOW_WIDTH, BOARD_HEIGHT=CauHinhUngDung.WINDOW_HEIGHT;
    // Dùng số cấp làm chỉ số nên ô 0 bỏ trống. Mỗi giá trị là số quái trước khi xét chuyển cấp.
    private static final int[] LEVEL_TARGETS = {0,6,7,8,9,10,10,11,11,12,13};
    // Sao cho đạn vàng trong 60 giây. Ba hằng tiếp theo chọn hình động khi dùng kỹ năng.
    public static final long GOLD_CLAW_EFFECT_MS=60000L;
    public static final HieuUng.Loai SHIELD_EFFECT=HieuUng.Loai.DIEN;
    public static final HieuUng.Loai BOOST_EFFECT=HieuUng.Loai.LOANG_NUOC;
    public static final HieuUng.Loai CLAW_EFFECT=HieuUng.Loai.THU_HUT;
    // Cảnh báo trước 450 ms cho loạt từ 15 viên. Thời gian chớp hồi sinh được tính riêng.
    public static final int BOSS_WARNING_MS=450;
    public static final int BOSS_WARNING_MIN_SHOTS=15;
    private static final long RESPAWN_BLINK_MS=2000L;
    private static final List<GridShot> BOSS_GRID = createBossGrid();

    /** Mỗi cặp x, y là một điểm xuất phát trên lưới, dùng chung cho cảnh báo và đòn thật. */
    public record GridShot(int x, int y) {}

    /** Dùng chung các điểm xuất phát cho đạn lưới và vùng cảnh báo. */
    private static List<GridShot> createBossGrid(){
        List<GridShot> shots=new ArrayList<>();
        // Ba hàng cách nhau 80 pixel. Bỏ những cột cách trục x = 640 dưới 220 pixel để chừa lối giữa.
        for(int y=190;y<=350;y+=80){
            for(int x=0;x<BOARD_WIDTH;x+=160){
                if(Math.abs(x-640)>=220)shots.add(new GridShot(x,y));
            }
        }
        return List.copyOf(shots);
    }
    // Giới hạn này tính cả đạn của quái thường và Cá Vua.
    private static final int MAX_ACTIVE_ENEMY_BULLETS=CauHinhUngDung.MAX_ACTIVE_ENEMY_BULLETS;
    // Số đường đạn tối đa giữ nguyên giới hạn hiện có của game.

    private final ArrayDeque<DanNguoiChoi> playerBulletPool=new ArrayDeque<>();
    private final ArrayDeque<DanKeDich> enemyBulletPool=new ArrayDeque<>();
    private final ArrayDeque<HieuUng> effectPool=new ArrayDeque<>();
    private final ArrayDeque<VatPham> itemPool=new ArrayDeque<>();
    // Kho điểm kiểm tra điều kiện vào bảng xếp hạng và lưu tên người chơi.
    private KhoDiemCao highScoreRepository;

    /** Chuẩn bị tập phím và kho điểm dùng lại qua nhiều ván, sau đó khởi tạo ván đầu. */
    public TrinhDieuPhoiTroChoi(){
        pressedKeys=new HashSet<>();highScoreRepository=new KhoDiemCao();initGame();
    }
    /** Gắn giao diện để presenter có thể yêu cầu hiển thị thông báo/kết quả. */
    public void setView(GiaoDienTroChoi view){this.view=view;}

    /** Khởi tạo người chơi, danh sách vật thể và trạng thái cấp đầu. */
    public void initGame(){
        // Thu hồi đối tượng cũ trước khi thay danh sách và đưa đồng hồ về đầu ván.
        recycleActiveObjects();
        simulationTicks=0;
        isPaused=false;
        // Trừ nửa chiều rộng để tàu nằm giữa sân theo phương ngang, gần mép dưới.
        player=new NguoiChoi(BOARD_WIDTH/2-44,BOARD_HEIGHT-92);
        bullets=new ArrayList<>();enemies=new ArrayList<>();enemyBullets=new ArrayList<>();
        vatPhams=new ArrayList<>();effects=new ArrayList<>();clawSkills=new ArrayList<>();
        // Xóa trạng thái trận trước, kể cả các mốc bảo vệ và thứ tự đòn của Cá Vua.
        bossCuoi=null;daHienThiBossCuoi=false;chienThang=false;daKiemTraDiem=false;
        shieldWasActive=false;speedWasActive=false;
        capVuKhi=1;bossPatternIndex=0;hetKhienLuc=0;hetTangTocLuc=0;hetBatTuLuc=0;hetBaoVeHoiSinhLuc=0;hetChopNhayHoiSinhLuc=0;hitCount=0;soLanChet=0;shieldHits=0;hetNamChamLuc=0;hetDanVangLuc=0;danVangActive=false;
        nextEnemyAttackTime=0;nextEnemyAttackIndex=0;
        // Mọi kỹ năng hết thời gian chờ, nhưng chỉ có thể dùng nếu còn lượt.
        Arrays.fill(skillCooldownUntil, 0L);
        for(int i=0;i<skillCharges.length;i++)skillCharges[i]=startingSkillCharges(i);
        // Đặt lần bắn trước ở thời điểm âm để người chơi có thể bắn ngay khi bắt đầu.
        score=0;level=1;lives=PLAYER_STARTING_LIVES;gameOver=false;lastShootTime=-SHOOT_DELAY;returnToMenu=false;
        levelNoticeUntil=0;
        collectedItems=0;usedSkills=0;flawlessLevels=0;localBest=0;achievementsRecorded=false;
        clearHeldInput();
        soQuaiChet=0;soLanGoiRoiVatPham=0;soVatPhamDuocTao=0;
        // Tạo đội hình cấp đầu, phát nhạc và đồng bộ nền nếu giao diện đã được gắn.
        createEnemies();
        QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_GAMEPLAY);
        if(view!=null)view.resetEnvironment();
    }
    /** Đặt lại trạng thái và khởi động lại ván chơi. */
    public void restartGame(){initGame();}

    /** Lấy đạn từ kho hoặc tạo mới tại x, y với sát thương damage và cờ đạn vàng gold. */
    private DanNguoiChoi acquirePlayerBullet(int x,int y,int damage,boolean gold){
        DanNguoiChoi bullet=playerBulletPool.pollFirst();
        return bullet==null?new DanNguoiChoi(x,y,damage,gold):bullet.reset(x,y,damage,gold);
    }
    /** Trả về đạn loại type tại x, y với vận tốc ngang dx và dọc dy, ưu tiên dùng lại đạn cũ. */
    private DanKeDich acquireEnemyBullet(int x,int y,double dx,double dy,DanKeDich.LoaiDan type){
        DanKeDich bullet=enemyBulletPool.pollFirst();
        return bullet==null?new DanKeDich(x,y,dx,dy,type):bullet.reset(x,y,dx,dy,type);
    }
    /** Trả về hiệu ứng loại loai tại x, y sau khi tạo mới hoặc đặt lại trạng thái. */
    private HieuUng acquireEffect(double x,double y,HieuUng.Loai loai){
        HieuUng effect=effectPool.pollFirst();
        return effect==null?new HieuUng(x,y,loai):effect.reset(x,y,loai);
    }
    /** Chuẩn bị vật phẩm loại loai tại x, y và trả về đối tượng có thể đưa vào sân. */
    private VatPham acquireItem(int x,int y,VatPham.Loai loai){
        VatPham item=itemPool.pollFirst();
        return item==null?new VatPham(x,y,loai):item.reset(x,y,loai);
    }
    /** Thu hồi cả loạt đạn địch rồi xóa danh sách đang bay. */
    private void recycleEnemyBullets(){
        if(enemyBullets!=null){
            for(DanKeDich bullet:enemyBullets)recycleEnemyBullet(bullet);
            enemyBullets.clear();
        }
    }
    /** Giữ viên đạn bullet để tái sử dụng nếu kho còn chỗ. */
    private void recycleEnemyBullet(DanKeDich bullet){
        if(enemyBulletPool.size()<CauHinhUngDung.MAX_ENEMY_BULLET_POOL_SIZE)enemyBulletPool.addLast(bullet);
    }
    /** Chuyển vật phẩm còn trên sân về kho dự trữ. */
    private void recycleItems(){
        if(vatPhams!=null){itemPool.addAll(vatPhams);vatPhams.clear();}
    }
    /** Thu hồi các đối tượng có thể tái sử dụng khi người chơi bắt đầu ván mới. */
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
        // Xóa đội hình, đạn và lịch bắn cũ để cấp mới bắt đầu từ lượt đầu tiên.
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
        // Xếp tối đa sáu cột. Khoảng cách từ cột đầu đến cột cuối bằng số khe nhân độ rộng mỗi khe.
        int cols=Math.min(6, total);
        int gapX=92, gapY=72;
        int startX=(BOARD_WIDTH-((cols-1)*gapX))/2;
        int startY=92;

        for(int i=0;i<total;i++){
            // Chia nguyên để lấy hàng, lấy phần dư để xác định cột trong hàng.
            int row=i/cols, col=i%cols;
            LoaiKeDich type=typeForLevel(level,row,col);
            int x=startX+col*gapX;
            int y=startY+row*gapY;
            KeDich e=new KeDich(x,y,type);
            // Mỗi cấp sau cấp đầu cộng 0,055 vào hệ số tốc độ, tối đa 1,5 lần.
            double levelMultiplier = Math.min(1.50, 1.0 + (level - 1) * 0.055);
            e.applyLevelSpeed(levelMultiplier);
            // Hàng dưới có độ trễ nhỏ hơn. Các hàng xuất phát ở độ cao và độ lệch ngang khác nhau.
            int rowApproach = (total-1)/cols - row;
            int fromX = x + (row == 0 ? -24 : row == 2 ? 24 : 0);
            int fromY = -80 - 50*rowApproach;
            // Quái RED ở hai cột biên đi từ ngoài cạnh trái hoặc phải vào đúng hàng của nó.
            if (type == LoaiKeDich.RED && (col == 0 || col == cols-1)) {
                fromX = col == 0 ? -92 : BOARD_WIDTH + 14;
                fromY = y;
            }
            // Lệch 110 ms theo cột và 170 ms theo thứ tự hàng để quái vào lần lượt.
            e.startEntry(fromX,fromY,now + 110L*col + 170L*rowApproach);
            enemies.add(e);
        }
    }

    /** Trả về loài ở cấp lv, hàng row và cột col. Hàng và cột bắt đầu từ 0. */
    private LoaiKeDich typeForLevel(int lv,int row,int col){
        // Tiến trình quái theo cấp: cấp 1 chỉ cá thường; mỗi cấp sau mở
        // thêm một loại mới rồi phối hợp đội hình cũ + mới.
        // Cấp 1 chỉ có BEE. Cấp 2 thay các cột chia hết cho bốn bằng RED, kể cả cột 0.
        if(lv<=1) return LoaiKeDich.BEE;
        if(lv==2) return (col%4==0) ? LoaiKeDich.RED : LoaiKeDich.BEE;
        // Cấp 3 ưu tiên giáp ở cột chẵn hàng đầu rồi mới xét RED và BEE.
        if(lv==3){
            if(row==0 && col%2==0) return LoaiKeDich.GIAP;
            return col%3==0 ? LoaiKeDich.RED : LoaiKeDich.BEE;
        }
        // Cấp 4 bổ sung quái phun nước vào cột chẵn của hàng thứ hai.
        if(lv==4){
            if(row==0 && col%2==0) return LoaiKeDich.GIAP;
            if(row==1 && col%2==0) return LoaiKeDich.PHUN_NUOC;
            return col%3==0 ? LoaiKeDich.RED : LoaiKeDich.BEE;
        }
        // Cấp 5 xếp sứa ở hàng đầu trước khi phân bổ giáp, phun nước, RED và BEE.
        if(lv==5){
            if(row==0 && col%3==0) return LoaiKeDich.SUA_DIEN;
            if(row==0 || (row==1 && col%2==0)) return LoaiKeDich.GIAP;
            if(col%3==0) return LoaiKeDich.PHUN_NUOC;
            return col%2==0 ? LoaiKeDich.RED : LoaiKeDich.BEE;
        }
        // Từ cấp 6: phối hợp đủ năm loại quái thường, tăng dần mật độ
        // cá giáp, cá phun nước và sứa điện ở các cấp cao.
        // Từ cấp 6, sứa chiếm cột chẵn hàng đầu. Từ cấp 8, giáp được ưu tiên thêm ở cột chia hết cho bốn.
        if(row==0 && col%2==0) return LoaiKeDich.SUA_DIEN;
        if(row==0 || (lv>=8 && col%4==0)) return LoaiKeDich.GIAP;
        if(row==1 && col%2==0) return LoaiKeDich.PHUN_NUOC;
        if(col%3==0) return LoaiKeDich.RED;
        return LoaiKeDich.BEE;
    }

    /** Đọc các phím đang giữ để di chuyển và xét bắn ở thời điểm mô phỏng now (ms). */
    private void handleContinuousInput(long now){
        CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
        // Ở chế độ phím, trừ hai hướng đối nhau để chúng triệt tiêu khi cùng được giữ.
        if(!config.isMouseMovement()){
            int dx=(pressedKeys.contains(config.getRight())?1:0)-(pressedKeys.contains(config.getLeft())?1:0);
            int dy=(pressedKeys.contains(config.getDown())?1:0)-(pressedKeys.contains(config.getUp())?1:0);
            player.moveDirection(dx,dy,BOARD_WIDTH,BOARD_HEIGHT,CauHinhUngDung.SIMULATION_STEP_SECONDS);
        }
        // Mã 0 biểu thị chưa gán. Gộp giữ phím, giữ chuột, tự bắn và nhấp nhanh thành một yêu cầu.
        boolean shootKey=config.getShoot()!=0&&pressedKeys.contains(config.getShoot());
        boolean shootMouse=config.getShootMouseButton()!=0&&pressedMouseButtons.contains(config.getShootMouseButton());
        if(config.isAutoShoot()||shootKey||shootMouse||pendingShot)tryFirePlayerWeapon(now);
        pendingShot=false;
    }

    /** Chỉ ghi nhận lần bắn tại thời điểm now (ms) nếu đã đủ khoảng cách giữa hai loạt. */
    private void tryFirePlayerWeapon(long now){
        if(now-lastShootTime>=SHOOT_DELAY){
            firePlayerWeapon(now);
            lastShootTime=now;
        }
    }

    /** Tạo một đến ba đường đạn, xét hiệu lực đạn vàng tại thời điểm now (ms). */
    private void firePlayerWeapon(long now){
        int px=player.getX(),py=player.getY()+2;
        // Chốt sát thương khi tạo viên đạn để việc hết hiệu lực sau đó không làm đổi đạn đang bay.
        boolean gold=danVangActive&&now<hetDanVangLuc;
        int damage=gold?PLAYER_GOLD_DAMAGE:PLAYER_NORMAL_DAMAGE;
        int lanes=Math.min(PLAYER_MAX_LANES,capVuKhi);
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.PLAYER_SHOOT);
        // Một đường ở giữa, hai đường ở hai bên, ba đường gồm cả giữa và hai cánh.
        if(lanes==1) bullets.add(acquirePlayerBullet(px+39,py,damage,gold));
        else if(lanes==2){bullets.add(acquirePlayerBullet(px+18,py+7,damage,gold));bullets.add(acquirePlayerBullet(px+60,py+7,damage,gold));}
        else {bullets.add(acquirePlayerBullet(px+39,py,damage,gold));bullets.add(acquirePlayerBullet(px+9,py+12,damage,gold));bullets.add(acquirePlayerBullet(px+69,py+12,damage,gold));}
        effects.add(acquireEffect(px+39,py,HieuUng.Loai.LOANG_NUOC));
    }

    /** Không cập nhật mô phỏng khi tạm dừng, kết thúc hoặc đang rời màn chơi. */
    public void update(){
        // Khi dừng hoặc rời ván, đồng hồ không tăng nên các mốc hết hiệu lực cũng đứng yên.
        if(gameOver||isPaused||returnToMenu)return;
        simulationTicks++;
        long now=gameTimeMillis();
        player.updateAnimation();
        updateTimedEffects(now);
        handleContinuousInput(now);
        // Đo thời gian thực từng công đoạn. Vị trí mới được dùng ngay khi xét va chạm.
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

    /** Dùng thời điểm now (ms) để cập nhật hiệu lực, tốc độ, hình ảnh và âm báo hết hạn. */
    private void updateTimedEffects(long now){
        if(now>=hetDanVangLuc)danVangActive=false;
        if(now>=hetKhienLuc)shieldHits=0;
        boolean respawnProtected=now<hetBaoVeHoiSinhLuc;
        boolean shieldActive=now<hetKhienLuc;
        boolean speedActive=now<hetTangTocLuc;
        // Chỉ phát âm thanh ở bước chuyển từ đang có hiệu lực sang hết hiệu lực.
        if((shieldWasActive&&!shieldActive)||(speedWasActive&&!speedActive)){
            QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.SKILL_EXPIRE);
        }
        shieldWasActive=shieldActive;
        speedWasActive=speedActive;
        // Sprite khiên chỉ báo bảo vệ khi còn đòn chặn hoặc đang bất tử hồi sinh.
        // Hiện lớp bảo vệ khi hồi sinh hoặc khi khiên còn lượt đỡ. Chớp sáng có hạn riêng.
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
        // Cho vật phẩm rơi rồi xét lực hút. Xóa qua iterator để có thể tiếp tục duyệt an toàn.
        for(Iterator<VatPham> it=vatPhams.iterator();it.hasNext();){
            VatPham v=it.next();v.move(now);if(now<hetNamChamLuc)v.magnetMove(player,CauHinhUngDung.MAGNET_RADIUS_PX);if(v.hetManHinh(now)){it.remove();itemPool.addLast(v);}
        }
        // Vệt cào bay lên và đổi góc theo tàu. Thu hồi đạn người chơi khi đạn qua mép trên.
        for(Iterator<KyNangCao> it=clawSkills.iterator();it.hasNext();){
            KyNangCao k=it.next(); k.move(player); if(k.done()) it.remove();
        }
        for(Iterator<DanNguoiChoi> it=bullets.iterator();it.hasNext();){
            DanNguoiChoi b=it.next();b.move();if(b.getY()<0){it.remove();playerBulletPool.addLast(b);}
        }

        // Di chuyển trước khi chọn quái bắn để điểm xuất phát khớp với vị trí mới.
        for(KeDich e:enemies)e.move(player,BOARD_WIDTH,BOARD_HEIGHT,now);
        updateEnemyAttacks(now);

        if(bossCuoi!=null){
            bossCuoi.move(BOARD_WIDTH);
            // Chỉ tính thời gian hồi đòn khi Cá Vua thực sự tạo được một loạt đạn.
            if(bossCuoi.canAttack(now)&&fireBossAttack())bossCuoi.markAttack(now);
        }

        // Kỹ năng Cào: projectile bay thẳng phía trước, xuyên qua nhiều quái.
        for(Iterator<KyNangCao> ki=clawSkills.iterator();ki.hasNext();) {
            KyNangCao k=ki.next();
            boolean consumed=false;
            for(Iterator<KeDich> ei=enemies.iterator();ei.hasNext();) {
                KeDich e=ei.next();
                // Vệt cào chỉ trúng quái có vùng va chạm giao với sân. Dừng ngay sau mục tiêu đầu tiên.
                if(isInBattle(e.getBounds()) && k.getBounds().intersects(e.getBounds())) {
                    if(e.nhanSatThuong(k.getDamage())) {
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.ENEMY_DESTROY);
                        effects.add(acquireEffect(e.getX()+30,e.getY()+25,HieuUng.Loai.NO));
                        // Hạ quái bằng kỹ năng cào được cộng 35 điểm cho mỗi cấp vượt cấp 1.
                        score += e.getType().getBaseScore() + (level-1)*35;
                        soQuaiChet++;
                        roiVatPham(e); ei.remove();
                    } else {
                        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.ENEMY_HIT);
                    }
                    consumed=true; break;
                }
            }
            // Chỉ xét Cá Vua nếu lượt cào chưa trúng quái thường. Hạ Cá Vua nhận 18.000 điểm.
            if(!consumed && bossCanBeHit() && k.getBounds().intersects(bossCuoi.getBounds())) {
                effects.add(acquireEffect(k.getX()+17,k.getY()+20,HieuUng.Loai.NO));
                bossCuoi.nhanSatThuong(k.getDamage());
                if(bossCuoi.getMau()<=0) { score += 18000; bossCuoi=null; ketThucChienThang(); }
                consumed=true;
            }
            if(consumed) ki.remove();
        }

        // Loại đạn đã đi quá biên dưới hoặc hai cạnh bên, có chừa khoảng cho ảnh đạn.
        for(Iterator<DanKeDich> it=enemyBullets.iterator();it.hasNext();){
            DanKeDich b=it.next();b.move();
            if(b.getY()>BOARD_HEIGHT+30||b.getX()<-50||b.getX()>BOARD_WIDTH+50){it.remove();recycleEnemyBullet(b);}
        }
    }

    /** Dùng thời điểm now (ms) để tìm tối đa một quái đủ điều kiện bắn trong lượt chung. */
    private void updateEnemyAttacks(long now){
        if(enemies.isEmpty()||now<nextEnemyAttackTime)return;
        int count=enemies.size();
        // Chuẩn hóa chỉ số sau khi đội hình mất quái, rồi duyệt vòng tối đa một lượt.
        int start=Math.floorMod(nextEnemyAttackIndex,count);
        for(int offset=0;offset<count;offset++){
            int index=(start+offset)%count;
            KeDich enemy=enemies.get(index);
            // Bỏ qua quái còn hồi chiêu hoặc không thể bắn trọn loạt. Lượt sau bắt đầu từ quái kế tiếp.
            if(!enemy.canAttack(now,KeDich.attackCooldown(enemy.getType(),level)))continue;
            if(!fireEnemyAttack(enemy))continue;
            enemy.markAttack(now);
            nextEnemyAttackIndex=(index+1)%count;
            nextEnemyAttackTime=now+enemyAttackGapMs(level);
            return;
        }
    }

    /** Trả về thời gian chờ giữa hai lượt của cả đội theo cấp level, tính bằng mili giây và có cận dưới. */
    public static long enemyAttackGapMs(int level){
        int reduction=Math.max(0,level-1)*CauHinhUngDung.ENEMY_SHOT_TURN_LEVEL_REDUCTION_MS;
        return Math.max(CauHinhUngDung.ENEMY_SHOT_TURN_MIN_DELAY_MS,CauHinhUngDung.ENEMY_SHOT_TURN_INITIAL_DELAY_MS-reduction);
    }

    /** Trả về số viên cần cho một loạt của loại type ở cấp level, kể cả các viên phụ mở ở cấp cao. */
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

    /** Trả về true nếu còn đủ chỗ cho toàn bộ bulletCount viên mà không vượt giới hạn. */
    private boolean hasEnemyBulletCapacity(int bulletCount){
        return bulletCount>=0&&bulletCount<=MAX_ACTIVE_ENEMY_BULLETS-enemyBullets.size();
    }

    /** Bắn trọn loạt của quái e, trả false nếu thiếu chỗ. Các vận tốc tính theo pixel/giây. */
    private boolean fireEnemyAttack(KeDich e){
        // Nếu không đủ chỗ, trả về false trước khi thêm bất kỳ viên nào của quái e.
        if(!hasEnemyBulletCapacity(enemyAttackBulletCount(e.getType(),level)))return false;
        int x=e.getX()+30,y=e.getY()+35;
        DanKeDich.LoaiDan projectile=e.getType().projectile();
        switch(e.getType()){
            case BEE:
                // BEE bắn xuống, từ cấp 5 thêm hai viên lệch trái và phải.
                enemyBullets.add(acquireEnemyBullet(x,y,0,178+level*5.5,projectile));
                if(level>=5) { enemyBullets.add(acquireEnemyBullet(x-12,y,-20,166+level*5,projectile)); enemyBullets.add(acquireEnemyBullet(x+12,y,20,166+level*5,projectile)); }
                break;
            case RED:
                // RED lấy độ lệch tới tâm tàu để tính vận tốc ngang có giới hạn, rồi bắn ba hướng gần nhau.
                double aim=Math.clamp((player.getX()+44-x)*0.55,-134,134);
                enemyBullets.add(acquireEnemyBullet(x,y,aim,206+level*4.5,projectile));
                enemyBullets.add(acquireEnemyBullet(x,y,aim-36,195+level*4,projectile));
                enemyBullets.add(acquireEnemyBullet(x,y,aim+36,195+level*4,projectile));break;
            case GIAP:
                // Năm giá trị từ −2 đến 2 tạo hình quạt đối xứng quanh viên giữa.
                for(int i=-2;i<=2;i++)enemyBullets.add(acquireEnemyBullet(x,y,i*28.8,180+level*5.4,projectile));break;
            case PHUN_NUOC:
                // Phun nước nhắm theo vị trí ngang của tàu. Từ cấp 6 có thêm hai tia bên.
                double a=Math.clamp((player.getX()+44-x)*0.63,-135,135);
                enemyBullets.add(acquireEnemyBullet(x,y,a,207+level*4.5,projectile));
                if(level>=6){enemyBullets.add(acquireEnemyBullet(x-14,y,a-22,192+level*4,projectile));enemyBullets.add(acquireEnemyBullet(x+14,y,a+22,192+level*4,projectile));}
                break;
            case SUA_DIEN:
                // Ba góc lệch khoảng 120 độ. Tọa độ ngang của sứa làm thay đổi hướng của cả cụm.
                for(int i=0;i<3;i++){
                    double ang= i*2.094+e.getX()*.01;
                    enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(ang)*112,164+Math.sin(ang)*42+level*3.4,projectile));
                }
                break;
            default: break;
        }
        return true;
    }

    /** Trả về số điểm đã tạo trên lưới để tính số viên cần cấp phát. */
    public static int bossGridShotCount(){return BOSS_GRID.size();}

    /** Trả về đòn kế tiếp theo giai đoạn tấn công và số loạt đã bắn. */
    private BossCuoi.DonTanCong bossPattern(){
        return BossCuoi.attackFor(bossCuoi.getAttackPhase(),bossPatternIndex);
    }

    /** Trả về số viên của đòn sắp tới. Riêng lưới dùng số điểm thực tế đã tạo. */
    private int bossAttackBulletCount(){
        var pattern=bossPattern();
        return pattern==BossCuoi.DonTanCong.LUOI?bossGridShotCount():pattern.shots;
    }

    /** Chọn đòn theo giai đoạn và thứ tự lượt, trả true khi đã bắn được cả loạt. */
    private boolean fireBossAttack(){
        if(!hasEnemyBulletCapacity(bossAttackBulletCount()))return false;
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.BOSS_ATTACK);
        int x=bossCuoi.getTamX(),y=bossCuoi.getDay();
        var pattern=bossPattern();
        switch(pattern){
            case THANG, THANG_TOA -> {
                // Giới hạn độ lệch ngang của viên chính. Biến thể tỏa thêm các tia đối xứng quanh tâm.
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
        // Chỉ đổi thứ tự đòn sau khi bắn thành công.
        bossPatternIndex++;
        return true;
    }

    /** Từ tâm x, y, tạo hai vòng đạn loại projectile với hướng xoay ngược nhau. */
    private void fireSpiralStorm(int x,int y,DanKeDich.LoaiDan projectile){
        for(int i=0;i<BossCuoi.SPIRAL_STREAM_SIZE;i++){
            // Đổi độ sang radian để tách vận tốc thành hai thành phần. Mỗi loạt xoay thêm 12 độ.
            double angle=Math.toRadians(i*45+bossPatternIndex*12);
            double speed=BossCuoi.SPIRAL_OUTER;
            enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(angle)*speed,Math.sin(angle)*speed,projectile));
        }
        // Đảo dấu góc và dùng tốc độ vòng trong để tạo lớp xoắn ngược chiều.
        for(int i=0;i<BossCuoi.SPIRAL_STREAM_SIZE;i++){
            double angle=-Math.toRadians(i*45+bossPatternIndex*12);
            double speed=BossCuoi.SPIRAL_INNER;
            enemyBullets.add(acquireEnemyBullet(x,y,Math.cos(angle)*speed,Math.sin(angle)*speed,projectile));
        }
    }

    /** Tạo hai cụm đạn loại projectile ở độ cao y, lấy x của Cá Vua để tính độ lệch so với tàu. */
    private void fireTargetRain(int x,int y,DanKeDich.LoaiDan projectile){
        // Lấy tâm ngang tàu một lần cho cả loạt. Mỗi cụm có một viên chính và hai viên cách 58 pixel.
        int targetX=player.getX()+44;
        for(int wave=0;wave<BossCuoi.RAIN_WAVES;wave++){
            int offsetX=(wave==0?-28:28);
            double dx=Math.clamp((targetX+offsetX-x)*0.36,-BossCuoi.RAIN_AIM_LIMIT,BossCuoi.RAIN_AIM_LIMIT);
            enemyBullets.add(acquireEnemyBullet(targetX+offsetX,y,dx,BossCuoi.RAIN_FORWARD,projectile));
            enemyBullets.add(acquireEnemyBullet(targetX-58+offsetX,y,dx*BossCuoi.RAIN_SIDE_FACTOR,BossCuoi.RAIN_SIDE_FORWARD,projectile));
            enemyBullets.add(acquireEnemyBullet(targetX+58+offsetX,y,dx*BossCuoi.RAIN_SIDE_FACTOR,BossCuoi.RAIN_SIDE_FORWARD,projectile));
        }
    }

    /** Thả đạn loại projectile từ ba hàng lưới chừa lối giữa ở lượt có chỉ số chẵn của giai đoạn cuối. */
    private void fireDeadlyGrid(DanKeDich.LoaiDan projectile){
        // Dùng chính các tọa độ đã báo trước, với vận tốc ngang bằng 0.
        for(GridShot shot:BOSS_GRID){
            enemyBullets.add(acquireEnemyBullet(shot.x(),shot.y(),0,projectile.maxPixelsPerSecond(),projectile));
        }
    }

    /**
     * Xử lý lần lượt đạn người chơi, đạn/quái đối phương, vật phẩm và điều kiện
     * sang cấp/Boss để mỗi va chạm chỉ được tiêu thụ một lần.
     */
    private void checkCollisions(){
        // Mỗi viên chỉ gây sát thương một lần. Cờ hit ngăn xét lại viên đã trúng quái khi kiểm tra Cá Vua.
        for(Iterator<DanNguoiChoi> bi=bullets.iterator();bi.hasNext();){
            DanNguoiChoi b=bi.next();boolean hit=false;
            for(Iterator<KeDich> ei=enemies.iterator();ei.hasNext();){
                KeDich e=ei.next();
                // Khi hai hình chữ nhật giao nhau, thu hồi viên đạn rồi dùng sát thương đã lưu của nó.
                if(isInBattle(e.getBounds()) && b.getBounds().intersects(e.getBounds())){
                    bi.remove();playerBulletPool.addLast(b);hit=true;
                    boolean dead=e.nhanSatThuong(b.getDamage());
                    effects.add(acquireEffect(e.getX()+30,e.getY()+25,dead?HieuUng.Loai.NO:HieuUng.Loai.LOANG_NUOC));
                    // Chỉ quái hết máu mới bị xóa, xét rơi đồ và cộng điểm gốc cộng 55 cho mỗi cấp vượt cấp 1.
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
            // Cá Vua chỉ nhận sát thương sau khi vào sân. Đòn kết liễu cộng điểm và kết thúc ván.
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
            // Thu hồi đạn kể cả khi tàu bất tử. Ưu tiên miễn sát thương, rồi trừ lượt khiên trước khi tính đòn trúng.
            if(b.getBounds().intersects(player.getBounds())){
                it.remove();
                recycleEnemyBullet(b);
                if(gameTimeMillis()<hetBatTuLuc){continue;}
                if(shieldHits>0){shieldHits--;updateTimedEffects(gameTimeMillis());effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.DIEN));continue;}
                effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.NO));
                matMang();break;
            }
        }
        // Va vào thân Cá Vua cũng tiêu hao khiên hoặc tính một đòn nếu tàu hết bất tử.
        if(bossCanBeHit()&&bossCuoi.getBounds().intersects(player.getBounds())&&gameTimeMillis()>=hetBatTuLuc){
            if(shieldHits>0){shieldHits--;updateTimedEffects(gameTimeMillis());effects.add(acquireEffect(player.getX()+44,player.getY()+30,HieuUng.Loai.DIEN));}
            else matMang();
        }

        // Mỗi vật phẩm giao với tàu được tính một lần rồi trả về kho sau khi áp dụng tác dụng.
        for(Iterator<VatPham> it=vatPhams.iterator();it.hasNext();){
            VatPham v=it.next();
            if(v.getBounds().intersects(player.getBounds())){
                collectedItems++;
                switch(v.getLoai()){
                    case NANG_CAP:capVuKhi=Math.min(PLAYER_MAX_LANES,capVuKhi+1);QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.POWERUP_PICKUP);break; // 1 -> 2 -> 3 đường đạn, không vượt quá 3
                    // Ba loại bổ sung lượt dùng vào đúng ô kỹ năng, còn trái tim tăng số mạng ngay.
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

        // Chỉ chuyển cấp khi ván còn chạy và trên sân không còn quái lẫn Cá Vua.
        if(!gameOver&&enemies.isEmpty()&&bossCuoi==null){
            if(level<CauHinhUngDung.TOTAL_LEVELS){
                if(!levelDamaged)flawlessLevels++;
                // Thông báo kéo dài 1,6 giây. Tăng cấp trước nên điểm thưởng dựa trên cấp mới.
                levelNoticeUntil=gameTimeMillis()+1600;
                level++;score+=level*1200;createEnemies();
            }else if(!daHienThiBossCuoi){
                // Sau đội hình cuối, xóa đồ và đạn địch còn sót, tạo Cá Vua một lần và chuyển nhạc.
                daHienThiBossCuoi=true;recycleItems();recycleEnemyBullets();bossCuoi=new BossCuoi();
                QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.BOSS_APPEAR);
                QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_BOSS);
            }
        }
    }

    /** Trả về true khi hình chữ nhật bounds có ít nhất một phần nằm trong sân. */
    private static boolean isInBattle(java.awt.Rectangle bounds) {
        return bounds.intersects(0,0,BOARD_WIDTH,BOARD_HEIGHT);
    }

    /** Trả về true nếu Cá Vua tồn tại và đã hoàn tất đường vào sân. */
    private boolean bossCanBeHit() {
        return bossCuoi!=null && !bossCuoi.isEntering();
    }

    /** Cập nhật tuổi hiệu ứng và loại bỏ hiệu ứng đã kết thúc. */
    private void updateEffects(){
        // Cho từng hiệu ứng tiến một bước và thu hồi ngay khi hết thời lượng.
        for(Iterator<HieuUng> it=effects.iterator();it.hasNext();){
            HieuUng e=it.next();e.update();
            if(e.done()){it.remove();effectPool.addLast(e);}
        }
    }


    /** Đếm lần trúng; mỗi hai lần trúng làm mất một mạng. Sau mỗi hai lần chết thì giảm một đường đạn. */
    private void matMang(){
        levelDamaged=true;
        long now=gameTimeMillis();if(now<hetBatTuLuc||gameOver)return;
        // Tích lũy số đòn trên mạng hiện tại. Chỉ trừ mạng khi đạt ngưỡng cấu hình.
        hitCount++;
        if(hitCount>=PLAYER_HITS_PER_LIFE){
            lives--;hitCount=0;
            // Bộ đếm tổng số lần mất mạng không được reset khi hồi sinh.
            // Chỉ lần chết thứ 2, 4, 6... mới trừ một đường đạn.
            soLanChet++;
            // Cứ hai lần mất mạng thì giảm một cấp vũ khí nhưng vẫn giữ ít nhất một đường đạn.
            if(soLanChet%2==0){
                capVuKhi=Math.max(1,capVuKhi-1);
            }
            // Đặt đồng thời hạn miễn sát thương và hạn hiện bảo vệ. Chớp sáng kết thúc sớm hơn.
            hetBatTuLuc=now+CauHinhUngDung.PLAYER_RESPAWN_INVULNERABILITY_MS;
            hetBaoVeHoiSinhLuc=now+CauHinhUngDung.PLAYER_RESPAWN_INVULNERABILITY_MS;
            hetChopNhayHoiSinhLuc=now+RESPAWN_BLINK_MS;
            player.respawn(BOARD_WIDTH,BOARD_HEIGHT);
            if(view!=null && lives>0)view.syncMousePositionAfterRespawn();
            updateTimedEffects(now);
            // Hết mạng thì thua. Nếu chỉ bị thương, tàu được miễn sát thương trong khoảng ngắn.
            if(lives<=0)ketThucGame(false);
        }else{
            hetBatTuLuc=now+CauHinhUngDung.PLAYER_HIT_INVULNERABILITY_MS;
        }
    }

    /** Nhặt sao tại thời điểm now (ms) sẽ bắt đầu hoặc đặt lại thời hạn đạn vàng thành 60 giây. */
    private void kichHoatDanVang(long now){
        danVangActive=true;
        hetDanVangLuc=now+GOLD_CLAW_EFFECT_MS;
    }
    /** Đánh dấu ván chơi thắng sau khi Boss bị tiêu diệt. */
    private void ketThucChienThang(){ketThucGame(true);}
    /** Khóa kết quả theo cờ thắng win và xét điều kiện lưu điểm một lần. */
    private void ketThucGame(boolean win){
        // Chặn lần kết thúc lặp lại. Cờ win quyết định âm thanh và nội dung màn hình kết quả.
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
        // Đánh dấu trước khi mở hộp thoại để tránh hỏi tên nhiều lần.
        if(!daKiemTraDiem){daKiemTraDiem=true;checkForHighScore();}
    }

    /** Xét khả năng rơi vật phẩm tại vị trí quái enemy vừa bị hạ. */
    private void roiVatPham(KeDich enemy){
        soLanGoiRoiVatPham++;
        // Lấy mẫu trong [0, 1). Chỉ tạo vật phẩm tại vị trí quái nếu kết quả khác null.
        double r=Math.random();
        VatPham.Loai loai=chonLoaiVatPham(r,level);
        if(loai!=null){
            vatPhams.add(acquireItem(enemy.getX(),enemy.getY(),loai));
            soVatPhamDuocTao++;
        }
        CauHinhUngDung.log("Drop: random="+r+", level="+level+", item="+loai+", active="+vatPhams.size());
    }

    /** Tra mẫu ngẫu nhiên r từ 0 đến dưới 1 và cấp level để trả về loại vật phẩm hoặc null nếu không rơi. */
    public static VatPham.Loai chonLoaiVatPham(double r,int level){
        // Tỷ lệ rơi: Tim 2%; Khiên 5%; Tốc độ 5%; Cào 4%; Sao 4,2%;
        // Nam châm 4%; Tăng đạn 7,8%; không rơi 68%.
        // Các ngưỡng là cận trên liên tiếp. Ví dụ khoảng từ 0,02 đến dưới 0,07 cho 5% cơ hội nhận khiên.
        if(r<0.02)return VatPham.Loai.THEM_MANG;
        if(r<0.07)return VatPham.Loai.KHIEU;
        if(r<0.12)return VatPham.Loai.TANG_TOC;
        if(r<0.16)return VatPham.Loai.CAO;
        // Nếu chưa đủ cấp, khoảng dành cho sao trả về null và không chuyển sang vật phẩm kế tiếp.
        if(r<0.202)return level>=GOLD_STAR_FIRST_LEVEL&&level<=TOTAL_LEVELS?VatPham.Loai.NGoi_SAO:null;
        if(r<0.242)return VatPham.Loai.NAM_CHAM;
        if(r<0.320)return VatPham.Loai.NANG_CAP;
        return null;
    }

    /** Chỉ mở hộp thoại tên khi presenter có view và điểm đủ điều kiện. */
    private void checkForHighScore(){if(view!=null&&highScoreRepository.isQualifyingScore(score))view.showHighScoreDialog(score,level);}
    /** Lưu tên playerName, điểm score và cấp level rồi báo kết quả cho giao diện. */
    public void onHighScoreSubmitted(String playerName,int score,int level){
        if(highScoreRepository.saveHighScore(playerName,score,level))view.showHighScoreSuccess();else view.showHighScoreLỗi();
    }

    /** Kích hoạt theo mã skill (1 khiên, 2 tăng tốc, 3 cào). Q, W, E là các phím mặc định. */
    public void kichHoatKyNang(int skill){
        if(isPaused||gameOver||skill<1||skill>3)return;
        // Đổi mã kỹ năng 1–3 thành chỉ số 0–2. Kiểm tra cả lượt và thời gian chờ trước khi trừ lượt.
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
            // Tốc độ bắt đầu hồi sau khi hết tăng tốc. Cào tính hồi ngay khi tạo vệt đánh.
            case 2: hetTangTocLuc=now+CauHinhUngDung.PLAYER_BOOST_DURATION_MS;skillCooldownUntil[i]=now+CauHinhUngDung.PLAYER_BOOST_DURATION_MS+PLAYER_BOOST_COOLDOWN_MS;effects.add(acquireEffect(player.getX()+39,player.getY()+30,BOOST_EFFECT));QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.SPEED_ACTIVATE);break;
            case 3: skillCooldownUntil[i]=now+PLAYER_CLAW_COOLDOWN_MS;clawSkills.add(new KyNangCao(player.getX()+3,player.getY()-8,0,player));effects.add(acquireEffect(player.getX()+39,player.getY()+18,CLAW_EFFECT));QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.CLAW_SKILL);break;
        }
        updateTimedEffects(now);
    }
    /** Trả số lượt còn lại cho mã skill từ 1 đến 3, ngoài khoảng này trả 0. */
    public int getSkillCharges(int skill){return skill<1||skill>3?0:skillCharges[skill-1];}

    /** Trả số mili giây hồi còn lại của skill. Tăng tốc chỉ hiện thời gian hồi sau khi hết tác dụng. */
    public long getSkillCooldownRemaining(int skill) {
        if (skill < 1 || skill > 3) return 0;
        long now=gameTimeMillis();
        // Trong 30 giây Tốc đang có hiệu lực, chưa tính 15 giây hồi chiêu.
        if(skill==2 && now<hetTangTocLuc) return 0;
        return Math.max(0, skillCooldownUntil[skill-1] - now);
    }

    /** Trả true nếu skill hợp lệ, còn lượt và hết thời gian chờ, riêng tăng tốc phải hết hiệu lực. */
    public boolean skillReady(int skill) {
        return skill>=1 && skill<=3 && skillCharges[skill-1]>0
                && !(skill==2 && isSpeedActive()) && getSkillCooldownRemaining(skill)==0;
    }

    /** Nhận phím điều khiển, kỹ năng, tạm dừng và lựa chọn sau khi kết thúc. */
    public void onKeyPressed(int keyCode){
        // Set.add chỉ trả về true khi phím chưa có trong tập, tránh đảo tạm dừng liên tục khi giữ phím.
        boolean firstPress=pressedKeys.add(keyCode);
        if(gameOver){
            // Ở màn kết quả, R chơi lại và M yêu cầu về menu.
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
    /** Nhớ nút chuột button đang giữ và lưu yêu cầu bắn nếu đó là nút đã gán trong lúc chơi. */
    public void onMousePressed(int button){
        pressedMouseButtons.add(button);
        CauHinhDieuKhien config=CauHinhDieuKhien.getInstance();
        if(!isPaused&&!gameOver&&config.getShootMouseButton()==button)pendingShot=true;
    }
    /** Bỏ mã button khỏi tập nút đang giữ khi người chơi nhả chuột. */
    public void onMouseReleased(int button){pressedMouseButtons.remove(button);}
    /** Đặt tâm tàu theo tọa độ sân x, y. Trả về false nếu trạng thái ván hoặc cấu hình chặn di chuyển chuột. */
    public boolean setMousePosition(double x,double y){
        if(isPaused || gameOver || returnToMenu || !CauHinhDieuKhien.getInstance().isMouseMovement())return false;
        player.setCenterPosition(x,y,BOARD_WIDTH,BOARD_HEIGHT);
        return true;
    }
    /** Đảo trạng thái tạm dừng; update() sẽ dừng toàn bộ mô phỏng khi đang pause. */
    public void togglePause(){
        if(gameOver||returnToMenu)return;
        // Đảo trạng thái và hủy yêu cầu bắn còn treo để tránh bắn ngoài ý muốn khi tiếp tục.
        isPaused=!isPaused;
        pendingShot=false;
    }

    /** Báo trước các đợt đạn dày theo chu kỳ bắn hiện có của Boss. */
    public boolean isBossAttackWarning(){
        return bossCanBeHit() && !gameOver && bossAttackBulletCount()>=BOSS_WARNING_MIN_SHOTS
                && bossCuoi.millisUntilAttack(gameTimeMillis())<=BOSS_WARNING_MS;
    }
    /** Trả về các vị trí cần cảnh báo khi sắp bắn lưới và đủ chỗ cho cả loạt, nếu không trả danh sách rỗng. */
    public List<GridShot> getBossGridWarning(){
        return isBossAttackWarning() && bossPattern()==BossCuoi.DonTanCong.LUOI
                && hasEnemyBulletCapacity(BOSS_GRID.size()) ? BOSS_GRID : List.of();
    }

    /** Cho biết thông báo chuyển cấp còn trong thời hạn hiển thị hay không. */
    public boolean showLevelNotice(){return gameTimeMillis()<levelNoticeUntil;}
    /** Trả về số quái ban đầu của cấp. */
    public int getLevelTargets(){return levelTargets;}
    /** Lấy số ban đầu trừ số còn sống để tính tiến độ diệt quái. */
    public int getCompletedTargets(){return levelTargets-enemies.size();}
    /** Trả về số vật phẩm đã nhặt trong ván. */
    public int getCollectedItems(){return collectedItems;}
    /** Trả về tổng lượt kích hoạt kỹ năng thành công. */
    public int getUsedSkills(){return usedSkills;}
    /** Trả về kỷ lục cục bộ đã nhận khi lưu thành tựu. */
    public int getLocalBest(){return localBest;}
    /** Đổi số bước mô phỏng sang giây tròn, bỏ thời gian tạm dừng. */
    public long getRoundSeconds(){return simulationTicks/CauHinhUngDung.SIMULATION_HZ;}
    /** Trả về số mili giây hút còn lại, bằng 0 khi hết hạn. */
    public long getMagnetRemainingMs(){return Math.max(0,hetNamChamLuc-gameTimeMillis());}
    /** Kiểm tra kỹ năng skill đang hoạt động. Với mã 3, phải còn vệt cào trên sân. */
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
    /** Xóa mọi phím, nút chuột và yêu cầu bắn còn giữ để tránh kẹt điều khiển. */
    public void clearHeldInput(){
        pressedKeys.clear();
        pressedMouseButtons.clear();
        pendingShot=false;
    }
    /** Cộng thành tựu một lần cho mỗi ván có kết quả hoặc đã hạ quái hay nhặt đồ. */
    public void recordAchievements(){
        if(achievementsRecorded || (!gameOver && soQuaiChet==0 && collectedItems==0))return;
        try {
            // Cấp cuối chỉ tính là cấp sạch nếu thắng và chưa chịu đòn trong cấp đó.
            int cleanLevels=flawlessLevels+(chienThang && !levelDamaged?1:0);
            localBest=KhoThanhTuu.ghiVan(soQuaiChet,collectedItems,chienThang,cleanLevels,
                    chienThang && lives==1,score);
            achievementsRecorded=true;
        // Báo lỗi SQLite qua luồng lỗi. Cờ đã ghi chỉ được bật khi lưu thành công.
        } catch(java.sql.SQLException e) {
            System.err.println("Không thể lưu thành tựu: "+e.getMessage());
        }
    }
    /** Cho biết mô phỏng đang tạm dừng hay không. */
    public boolean isPaused(){return isPaused;}
    /** Cho biết người chơi đã yêu cầu trở lại màn hình chính chưa. */
    public boolean shouldReturnToMenu(){return returnToMenu;}
    /** Xóa yêu cầu sau khi bộ điều khiển đã nhận tín hiệu chuyển màn hình. */
    public void resetReturnToMenu(){returnToMenu=false;}

    // Các danh sách trả về dưới đây là đối tượng đang dùng trong ván. Giao diện đọc chúng để vẽ.
    /** Trả về tàu hiện tại để giao diện đọc vị trí và vẽ. */
    public NguoiChoi getPlayer(){return player;}
    /** Trả về các viên đạn của người chơi còn trên sân. */
    public ArrayList<DanNguoiChoi> getBullets(){return bullets;}
    /** Trả về đội hình quái thường còn sống. */
    public ArrayList<KeDich> getEnemies(){return enemies;}
    /** Trả về đạn đang bay của cả quái thường và Cá Vua. */
    public ArrayList<DanKeDich> getEnemyBullets(){return enemyBullets;}
    /** Trả về vật phẩm đang chờ người chơi thu thập. */
    public ArrayList<VatPham> getVatPhams(){return vatPhams;}
    /** Trả về các hiệu ứng hình ảnh chưa kết thúc. */
    public ArrayList<HieuUng> getEffects(){return effects;}
    /** Trả về các vệt cào còn tham gia va chạm. */
    public ArrayList<KyNangCao> getClawSkills(){return clawSkills;}
    /** Đọc danh sách điểm dẫn đầu từ kho điểm. */
    public List<DiemCao> getHighScores(){return highScoreRepository.getTopHighScores();}
    /** Trả về số quái thường đã bị hạ trong ván. */
    public int getSoQuaiChet(){return soQuaiChet;}
    /** Trả về số lần xét khả năng rơi vật phẩm. */
    public int getSoLanGoiRoiVatPham(){return soLanGoiRoiVatPham;}
    /** Trả về số vật phẩm đã sinh, kể cả vật phẩm chưa nhặt. */
    public int getSoVatPhamDuocTao(){return soVatPhamDuocTao;}
    /** Trả về cấp vũ khí dùng để xác định số đường đạn. */
    public int getCapVuKhi(){return capVuKhi;}
    /** Trả về tổng điểm của ván hiện tại. */
    public int getScore(){return score;}
    /** Trả về cấp hiện tại của ván. */
    public int getLevel(){return level;}
    /** Trả về số mạng còn lại. */
    public int getLives(){return lives;}
    // Chỉ các đòn đã lọt qua khiên và bất tử mới vào bộ đếm này.
    /** Trả về số đòn đã chịu từ lần mất mạng gần nhất. */
    public int getHitCount(){return hitCount;}
    /** Trả về thời gian bảo vệ còn lại sau hồi sinh (ms), bằng 0 khi ván đã kết thúc. */
    public long getRespawnProtectionRemainingMs(){
        return gameOver?0:Math.max(0L,hetBaoVeHoiSinhLuc-gameTimeMillis());
    }
    /** Cho biết ván đã kết thúc do thắng hoặc hết mạng hay chưa. */
    public boolean isGameOver(){return gameOver;}
    /** Cho biết ván đã kết thúc bằng việc hạ Cá Vua hay chưa. */
    public boolean isChienThang(){return chienThang;}
    /** Khiên chỉ hoạt động khi còn lượt đỡ và chưa hết giờ. */
    public boolean isShieldActive(){return shieldHits>0&&gameTimeMillis()<hetKhienLuc;}
    /** Cho biết thời điểm hiện tại còn trong khoảng tăng tốc hay không. */
    public boolean isSpeedActive(){return gameTimeMillis()<hetTangTocLuc;}
    /** Kiểm tra cả cờ kích hoạt lẫn hạn sử dụng đạn vàng. */
    public boolean isGoldClawEffectActive(){return danVangActive&&gameTimeMillis()<hetDanVangLuc;}
    /** Trả về số mili giây còn được bắn đạn vàng, bằng 0 nếu đã tắt. */
    public long getGoldClawEffectRemainingMs(){return isGoldClawEffectActive()?Math.max(0L,hetDanVangLuc-gameTimeMillis()):0L;}
    /** Trả về tổng số mạng đã mất trong ván. */
    public int getSoLanChet(){return soLanChet;}
    /** Trả về Cá Vua hiện tại hoặc null khi chưa xuất hiện hay đã bị hạ. */
    public BossCuoi getBossCuoi(){return bossCuoi;}
    /** Trả về thời gian cập nhật vật thể ở bước gần nhất bằng nano giây. */
    public long getLastObjectsUpdateNanos(){return lastObjectsUpdateNanos;}
    /** Trả về thời gian xét va chạm gần nhất bằng nano giây. */
    public long getLastCollisionUpdateNanos(){return lastCollisionUpdateNanos;}
    /** Trả về thời gian cập nhật hiệu ứng gần nhất bằng nano giây. */
    public long getLastEffectsUpdateNanos(){return lastEffectsUpdateNanos;}
}
