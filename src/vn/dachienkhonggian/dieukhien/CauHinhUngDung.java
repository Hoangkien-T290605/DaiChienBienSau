package vn.dachienkhonggian.dieukhien;

/** Tập hợp tiêu đề, kích thước cửa sổ và thông số cân bằng dùng chung. */
public class CauHinhUngDung {
    // Tiêu đề cửa sổ chính của trò chơi.
    public static final String APP_TITLE = "Đại Chiến Biển Sâu";
    // Kích thước thiết kế ban đầu; các panel tự co giãn khi cửa sổ thay đổi.
    // Kích thước logic tính bằng pixel. Thanh trạng thái chiếm thêm một dải riêng ngoài vùng chơi.
    public static final int WINDOW_WIDTH = 1280;
    public static final int WINDOW_HEIGHT = 720;
    public static final int HUD_HEIGHT = 80;
    // Sau đội hình cuối cùng của cấp 10, người chơi còn phải hạ Cá Vua.
    public static final int TOTAL_LEVELS = 10;
    // Mỗi giây mô phỏng có 60 bước. Nhân vận tốc với 1/60 để tính quãng đường mỗi bước.
    public static final int SIMULATION_HZ = 60;
    public static final double SIMULATION_STEP_SECONDS = 1.0 / SIMULATION_HZ;
    // Đổi thời gian đo bằng nano giây sang giây và giới hạn số bước chạy bù khi khung hình bị chậm.
    public static final long NANOS_PER_SECOND = 1_000_000_000L;
    public static final int MAX_CATCH_UP_STEPS = 4;
    // Chu kỳ cập nhật gameplay và chu kỳ kiểm tra chuyển màn hình (mili giây).
    // 15 ms tránh làm tròn lên hai nhịp của bộ định thời Windows; mô phỏng vẫn chạy 60 bước/s.
    public static final int GAME_TIMER_DELAY = 15;
    // Tốc độ cuộn nền tính theo pixel/giây. Bộ điều khiển kiểm tra chuyển màn hình theo mili giây.
    public static final double BACKGROUND_SCROLL_PX_PER_SECOND = 40.0;
    public static final int STATE_CHECK_DELAY = 100;
    public static final boolean DEBUG_MODE = false;

    // Tốc độ, thời gian bất tử, nhịp bắn và thông số rơi/hút vật phẩm.
    public static final int PLAYER_SPEED_PX_PER_SECOND = 240;
    // Khi tăng tốc, vận tốc cơ bản được nhân đôi.
    public static final int PLAYER_BOOST_MULTIPLIER = 2;
    public static final int PLAYER_BOOST_SPEED_PX_PER_SECOND = PLAYER_SPEED_PX_PER_SECOND * PLAYER_BOOST_MULTIPLIER;
    // Đạn và vệt cào có vận tốc riêng, cùng tính bằng pixel/giây.
    public static final double PLAYER_BULLET_PX_PER_SECOND = 380;
    public static final double CLAW_PX_PER_SECOND = 445;
    // Mỗi ván có ba mạng ban đầu. Hai lần trúng đòn không được bảo vệ sẽ mất một mạng.
    public static final int PLAYER_STARTING_LIVES = 3;
    public static final int PLAYER_HITS_PER_LIFE = 2;
    // Đạn vàng gây sát thương gấp đôi. Số đường đạn phụ thuộc cấp vũ khí và tối đa là ba.
    public static final int PLAYER_NORMAL_DAMAGE = 100;
    public static final int PLAYER_GOLD_DAMAGE = 200;
    public static final int PLAYER_MAX_LANES = 3;
    // Khiên mất tác dụng khi đỡ đủ số đòn hoặc hết thời gian. Các mốc hồi chiêu tính bằng mili giây.
    public static final int PLAYER_SHIELD_HITS = 2;
    public static final int PLAYER_SHIELD_DURATION_MS = 20_000;
    public static final int PLAYER_SHIELD_COOLDOWN_MS = 60_000;
    public static final int PLAYER_BOOST_COOLDOWN_MS = 15_000;
    public static final int PLAYER_CLAW_COOLDOWN_MS = 20_000;
    // Từ cấp này, khoảng xác suất dành cho sao mới cho ra vật phẩm.
    public static final int GOLD_STAR_FIRST_LEVEL = 5;
    // Tên tệp ảnh dùng để nhận diện ba kỹ năng trên giao diện.
    public static final String SHIELD_ICON = "skill_shield.png";
    public static final String BOOST_ICON = "skill_speed.png";
    public static final String CLAW_ICON = "skill_claw.png";
    // Tốc độ vào sân và tốc độ di chuyển của Cá Vua ở ba giai đoạn, tính bằng pixel/giây.
    public static final double BOSS_ENTRY_PX_PER_SECOND = 72;
    public static final double BOSS_PHASE_ONE_PX_PER_SECOND = 84;
    public static final double BOSS_PHASE_TWO_PX_PER_SECOND = 120;
    public static final double BOSS_PHASE_THREE_PX_PER_SECOND = 156;
    // Thời lượng tăng tốc, thời gian miễn sát thương sau đòn đánh và thông số nhấp nháy tính bằng mili giây.
    public static final int PLAYER_BOOST_DURATION_MS = 30000;
    public static final int PLAYER_HIT_INVULNERABILITY_MS = 1000;
    public static final int PLAYER_HIT_BLINK_MS = 800;
    // Bảo vệ sau hồi sinh giữ chiến cơ an toàn trong 10 giây.
    public static final int PLAYER_RESPAWN_INVULNERABILITY_MS = 10000;
    // Khoảng cách giữa hai loạt bắn và giới hạn riêng cho đạn địch đang bay và đạn dự trữ.
    public static final int PLAYER_SHOOT_INTERVAL_MS = 250;
    public static final int MAX_ACTIVE_ENEMY_BULLETS = 48;
    public static final int MAX_ENEMY_BULLET_POOL_SIZE = 48;
    // Thời gian chờ chung giảm theo cấp nhưng không thấp hơn mức tối thiểu.
    public static final int ENEMY_SHOT_TURN_INITIAL_DELAY_MS = 850;
    public static final int ENEMY_SHOT_TURN_LEVEL_REDUCTION_MS = 35;
    public static final int ENEMY_SHOT_TURN_MIN_DELAY_MS = 550;
    // Tuổi thọ vật phẩm và thời gian hút tính bằng mili giây. Phạm vi hút tính từ người chơi theo pixel.
    public static final int ITEM_LIFETIME_MS = 2000;
    public static final int MAGNET_DURATION_MS = 60000;
    public static final int MAGNET_RADIUS_PX = 150;
    // Tốc độ hút và tốc độ rơi tự nhiên tính theo pixel/giây.
    public static final int MAGNET_PULL_SPEED_PX_PER_SECOND = 350;
    public static final int ITEM_FALL_SPEED_PX_PER_SECOND = 120;

    /** Trả về lượt dùng ban đầu theo chỉ số index. Chỉ khiên ở ô 0 có sẵn một lượt. */
    public static int startingSkillCharges(int index){return index==0?1:0;}

    /** Chỉ ghi nội dung message ra màn hình khi bật DEBUG_MODE. */
    public static void log(String message) {
        if (DEBUG_MODE) System.out.println("[DEBUG] " + message);
    }
}
