package vn.dachienkhonggian.dieukhien;

/** Tập hợp tiêu đề, kích thước cửa sổ và thông số cân bằng dùng chung. */
public class CauHinhUngDung {
    public static final String APP_TITLE = "Đại Chiến Biển Sâu";
    // Kích thước thiết kế ban đầu; các panel tự co giãn khi cửa sổ thay đổi.
    public static final int WINDOW_WIDTH = 1280;
    public static final int WINDOW_HEIGHT = 720;
    public static final int HUD_HEIGHT = 80;
    public static final int TOTAL_LEVELS = 10;
    public static final int SIMULATION_HZ = 60;
    public static final double SIMULATION_STEP_SECONDS = 1.0 / SIMULATION_HZ;
    public static final long NANOS_PER_SECOND = 1_000_000_000L;
    public static final int MAX_CATCH_UP_STEPS = 4;
    // Chu kỳ cập nhật gameplay và chu kỳ kiểm tra chuyển màn hình (mili giây).
    // 15 ms tránh làm tròn lên hai nhịp của bộ định thời Windows; mô phỏng vẫn chạy 60 bước/s.
    public static final int GAME_TIMER_DELAY = 15;
    public static final double BACKGROUND_SCROLL_PX_PER_SECOND = 40.0;
    public static final int STATE_CHECK_DELAY = 100;
    public static final boolean DEBUG_MODE = false;

    // Tốc độ, thời gian bất tử, nhịp bắn và thông số rơi/hút vật phẩm.
    public static final int PLAYER_SPEED_PX_PER_SECOND = 240;
    public static final int PLAYER_BOOST_MULTIPLIER = 2;
    public static final int PLAYER_BOOST_SPEED_PX_PER_SECOND = PLAYER_SPEED_PX_PER_SECOND * PLAYER_BOOST_MULTIPLIER;
    public static final double PLAYER_BULLET_PX_PER_SECOND = 380;
    public static final double CLAW_PX_PER_SECOND = 445;
    public static final int PLAYER_STARTING_LIVES = 3;
    public static final int PLAYER_HITS_PER_LIFE = 2;
    public static final int PLAYER_NORMAL_DAMAGE = 100;
    public static final int PLAYER_GOLD_DAMAGE = 200;
    public static final int PLAYER_MAX_LANES = 3;
    public static final int PLAYER_SHIELD_HITS = 2;
    public static final int PLAYER_SHIELD_DURATION_MS = 20_000;
    public static final int PLAYER_SHIELD_COOLDOWN_MS = 60_000;
    public static final int PLAYER_BOOST_COOLDOWN_MS = 15_000;
    public static final int PLAYER_CLAW_COOLDOWN_MS = 20_000;
    public static final int GOLD_STAR_FIRST_LEVEL = 5;
    public static final String SHIELD_ICON = "skill_shield.png";
    public static final String BOOST_ICON = "skill_speed.png";
    public static final String CLAW_ICON = "skill_claw.png";
    public static final double BOSS_ENTRY_PX_PER_SECOND = 72;
    public static final double BOSS_PHASE_ONE_PX_PER_SECOND = 84;
    public static final double BOSS_PHASE_TWO_PX_PER_SECOND = 120;
    public static final double BOSS_PHASE_THREE_PX_PER_SECOND = 156;
    public static final int PLAYER_BOOST_DURATION_MS = 30000;
    public static final int PLAYER_HIT_INVULNERABILITY_MS = 1000;
    public static final int PLAYER_HIT_BLINK_MS = 800;
    // Bảo vệ sau hồi sinh giữ chiến cơ an toàn trong 10 giây.
    public static final int PLAYER_RESPAWN_INVULNERABILITY_MS = 10000;
    public static final int PLAYER_SHOOT_INTERVAL_MS = 250;
    public static final int MAX_ACTIVE_ENEMY_BULLETS = 48;
    public static final int MAX_ENEMY_BULLET_POOL_SIZE = 48;
    public static final int ENEMY_SHOT_TURN_INITIAL_DELAY_MS = 850;
    public static final int ENEMY_SHOT_TURN_LEVEL_REDUCTION_MS = 35;
    public static final int ENEMY_SHOT_TURN_MIN_DELAY_MS = 550;
    public static final int ITEM_LIFETIME_MS = 2000;
    public static final int MAGNET_DURATION_MS = 60000;
    public static final int MAGNET_RADIUS_PX = 150;
    public static final int MAGNET_PULL_SPEED_PX_PER_SECOND = 350;
    public static final int ITEM_FALL_SPEED_PX_PER_SECOND = 120;

    public static int startingSkillCharges(int index){return index==0?1:0;}

    /** Ghi thông tin gỡ lỗi khi DEBUG_MODE được bật. */
    public static void log(String message) {
        if (DEBUG_MODE) System.out.println("[DEBUG] " + message);
    }
}
