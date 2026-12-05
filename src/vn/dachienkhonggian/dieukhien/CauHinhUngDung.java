package vn.dachienkhonggian.dieukhien;

/** Tập hợp tiêu đề, kích thước cửa sổ và thông số cân bằng dùng chung. */
public class CauHinhUngDung {
    public static final String APP_TITLE = "Đại Chiến Biển Sâu";
    // Kích thước thiết kế ban đầu; các panel tự co giãn khi cửa sổ thay đổi.
    public static final int WINDOW_WIDTH = 1280;
    public static final int WINDOW_HEIGHT = 720;
    // Chu kỳ cập nhật gameplay và chu kỳ kiểm tra chuyển màn hình (mili giây).
    public static final int GAME_TIMER_DELAY = 16;
    public static final int STATE_CHECK_DELAY = 100;
    public static final boolean DEBUG_MODE = false;

    // Tốc độ, thời gian bất tử, nhịp bắn và thông số rơi/hút vật phẩm.
    public static final int PLAYER_SPEED_PX_PER_SECOND = 300;
    public static final int PLAYER_BOOST_SPEED_PX_PER_SECOND = 600;
    public static final int PLAYER_BOOST_MULTIPLIER = 2;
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

    /** Ghi thông tin gỡ lỗi khi DEBUG_MODE được bật. */
    public static void log(String message) {
        if (DEBUG_MODE) System.out.println("[DEBUG] " + message);
    }
}
