package vn.dachienkhonggian.dieukhien;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** Quản lý tập trung nhạc nền và hiệu ứng WAV. */
public final class QuanLyAmThanh {
    /** Định danh từng âm thanh để nơi phát không cần biết tên tệp WAV. */
    public enum AmThanh {
        PLAYER_SHOOT, ENEMY_HIT, ENEMY_DESTROY, BOSS_APPEAR, BOSS_ATTACK,
        BOSS_DEFEATED, SHIELD_ACTIVATE, SPEED_ACTIVATE, CLAW_SKILL,
        STAR_PICKUP, POWERUP_PICKUP, MAGNET_PICKUP, HEART_PICKUP,
        SKILL_EXPIRE, UI_CLICK, GAME_START, GAME_OVER, VICTORY,
        MUSIC_MENU, MUSIC_GAMEPLAY, MUSIC_BOSS
    }

    // Thư mục tài nguyên và giới hạn hai kênh mỗi hiệu ứng. Tiếng bắn có khoảng nghỉ riêng 80 ms.
    private static final String RESOURCE_DIRECTORY = "/assets/DaiChienBienSau_Hybrid_Audio/";
    private static final int MAX_CLIPS_PER_EFFECT = 2;
    private static final long PLAYER_SHOOT_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(80);
    private static final QuanLyAmThanh INSTANCE = new QuanLyAmThanh();

    // Một luồng nền xử lý tuần tự các lệnh âm thanh để không chặn việc vẽ trên Swing.
    private final ExecutorService audioExecutor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "dai-chien-bien-sau-audio");
        thread.setDaemon(true);
        return thread;
    });
    // Lưu dữ liệu gốc theo loại âm, các kênh phát lại và chỉ số kênh tiếp theo khi tất cả đều bận.
    private final Map<AmThanh, byte[]> samples = new EnumMap<>(AmThanh.class);
    private final Map<AmThanh, List<Clip>> effectPools = new EnumMap<>(AmThanh.class);
    private final Map<AmThanh, Integer> nextPoolIndexes = new EnumMap<>(AmThanh.class);
    // Mỗi âm chỉ cảnh báo âm lượng một lần. Mốc tiếng bắn được cập nhật nguyên tử giữa các luồng.
    private final Set<AmThanh> gainWarnings = new HashSet<>();
    private final AtomicLong lastPlayerShootNanos = new AtomicLong();
    // Cờ đóng được chia sẻ giữa các luồng. Nhạc nền có kênh và mã bản nhạc riêng.
    private volatile boolean closed;
    private Clip musicClip;
    private AmThanh currentMusic;

    /** Lên lịch đọc trước âm thanh ngay khi bộ quản lý được tạo. */
    private QuanLyAmThanh() {
        submit(this::preload);
    }

    /** Trả về bộ quản lý dùng chung để các màn hình điều khiển cùng một bản nhạc. */
    public static QuanLyAmThanh getInstance() {
        return INSTANCE;
    }

    /** Đưa công việc action vào hàng đợi nếu hệ thống âm thanh còn mở. */
    private void submit(Runnable action) {
        if (closed) return;
        try {
            audioExecutor.execute(() -> {
                // Kiểm tra lại vì hệ thống có thể đã đóng trong lúc tác vụ chờ tới lượt.
                if (!closed) action.run();
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            // Chỉ báo việc từ chối tác vụ khi bộ quản lý vẫn đang hoạt động.
            if (!closed) {
                System.err.println("Không thể đưa tác vụ âm thanh vào hàng đợi: " + e.getMessage());
            }
        }
    }

    /** Duyệt từng mã âm thanh và giữ các byte mà Java có thể mở dưới dạng luồng âm thanh. */
    private void preload() {
        for (AmThanh sound : AmThanh.values()) {
            if (closed) return;
            String file = fileName(sound);
            String resource = RESOURCE_DIRECTORY + file;
            try (InputStream raw = QuanLyAmThanh.class.getResourceAsStream(resource)) {
                // Bỏ qua tệp thiếu để tiếp tục nạp các âm khác.
                if (raw == null) {
                    System.err.println("Không tìm thấy tài nguyên âm thanh " + resource
                            + " (tệp: " + file + ").");
                    continue;
                }
                byte[] bytes = raw.readAllBytes();
                // Thử mở luồng để kiểm tra định dạng trước khi lưu dữ liệu. Cả hai luồng tự đóng.
                try (AudioInputStream audioInputStream =
                             AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
                    audioInputStream.getFormat();
                    samples.put(sound, bytes);
                }
            } catch (UnsupportedAudioFileException | IOException e) {
                logAudioError("Không tải hoặc giải mã được " + resource, e);
            }
        }
    }

    /** Chuyển yêu cầu áp dụng cài đặt mới sang luồng âm thanh. */
    public void applyConfig() {
        submit(this::applyConfigOnAudioThread);
    }

    /** Dừng nhạc và hiệu ứng nếu bị tắt, nếu còn bật thì cập nhật từng kênh theo nhóm. */
    private void applyConfigOnAudioThread() {
        CauHinhDieuKhien config = CauHinhDieuKhien.getInstance();
        if (!config.isAudioEnabled()) {
            stopMusicInternal();
            stopEffectsInternal(false);
            return;
        }
        setClipVolume(musicClip, config.getMusicVolume(), currentMusic);
        // Duyệt cả các kênh dự phòng để lần phát tiếp theo cũng dùng âm lượng mới.
        for (Map.Entry<AmThanh, List<Clip>> entry : effectPools.entrySet()) {
            for (Clip clip : entry.getValue()) {
                setClipVolume(clip, config.getEffectsVolume(), entry.getKey());
            }
        }
    }

    /** Yêu cầu phát hiệu ứng sound, bỏ qua mã nhạc nền và tiếng bắn quá sát nhau. */
    public void playEffect(AmThanh sound) {
        if (sound == null || isMusic(sound)) return;
        if (sound == AmThanh.PLAYER_SHOOT) {
            long now = System.nanoTime();
            long previous = lastPlayerShootNanos.get();
            // Chỉ một yêu cầu có thể thay thế cùng mốc cũ, tránh hai luồng phát đồng thời một tiếng bắn.
            if ((previous != 0 && now - previous < PLAYER_SHOOT_INTERVAL_NANOS)
                    || !lastPlayerShootNanos.compareAndSet(previous, now)) {
                return;
            }
        }
        submit(() -> playEffectOnAudioThread(sound));
    }

    /** Chọn một kênh cho hiệu ứng sound và phát lại từ đầu với âm lượng hiện hành. */
    private void playEffectOnAudioThread(AmThanh sound) {
        CauHinhDieuKhien config = CauHinhDieuKhien.getInstance();
        if (!config.isAudioEnabled()) return;

        // Tìm kênh rảnh trước, chỉ mở thêm khi chưa đạt giới hạn của hiệu ứng.
        List<Clip> pool = effectPools.computeIfAbsent(sound, ignored -> new ArrayList<>());
        Clip available = null;
        for (Clip clip : pool) {
            if (!clip.isRunning()) {
                available = clip;
                break;
            }
        }
        if (available == null && pool.size() < MAX_CLIPS_PER_EFFECT) {
            available = createClip(sound);
            if (available != null) pool.add(available);
        }
        // Nếu các kênh đều bận, lần lượt chọn lại từng kênh bằng phép chia lấy dư.
        if (available == null && !pool.isEmpty()) {
            int next = nextPoolIndexes.getOrDefault(sound, 0) % pool.size();
            available = pool.get(next);
            nextPoolIndexes.put(sound, (next + 1) % pool.size());
        }
        if (available == null) return;

        // Dừng, xóa phần âm còn đệm và tua về khung đầu để phát trọn hiệu ứng.
        available.stop();
        available.flush();
        available.setFramePosition(0);
        setClipVolume(available, config.getEffectsVolume(), sound);
        if (!closed) available.start();
    }

    /** Gửi yêu cầu phát bản nhạc nền music hợp lệ tới luồng âm thanh. */
    public void playMusic(AmThanh music) {
        if (!isMusic(music)) {
            throw new IllegalArgumentException("Được yêu cầu phát nhạc nền");
        }
        submit(() -> playMusicOnAudioThread(music));
    }

    /** Phát lặp bản music, giữ nguyên vị trí nếu đúng bản nhạc đang chạy. */
    private void playMusicOnAudioThread(AmThanh music) {
        CauHinhDieuKhien config = CauHinhDieuKhien.getInstance();
        if (!config.isAudioEnabled()) {
            stopMusicInternal();
            return;
        }
        // Khi chọn lại cùng bản, chỉ chỉnh âm lượng và khởi động lại nếu kênh đã dừng.
        if (musicClip != null && currentMusic == music) {
            setClipVolume(musicClip, config.getMusicVolume(), music);
            if (!musicClip.isRunning()) {
                musicClip.setFramePosition(0);
                if (!closed) musicClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
            return;
        }

        // Đóng bản cũ trước khi mở bản mới. Nếu mở lỗi thì không gọi phát trên kênh rỗng.
        stopMusicInternal();
        musicClip = createClip(music);
        if (musicClip == null) return;
        setClipVolume(musicClip, config.getMusicVolume(), music);
        musicClip.setFramePosition(0);
        if (!closed) musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        currentMusic = music;
    }

    /** Yêu cầu dừng riêng nhạc nền qua hàng đợi. */
    public void stopMusic() {
        submit(this::stopMusicInternal);
    }

    /** Dừng và đóng kênh nhạc, xóa tham chiếu để lần sau có thể mở bản mới. */
    private void stopMusicInternal() {
        if (musicClip != null) {
            musicClip.stop();
            musicClip.flush();
            musicClip.close();
            musicClip = null;
        }
        currentMusic = null;
    }

    /** Ngừng nhận yêu cầu mới và giao việc dừng, đóng các kênh cho luồng âm thanh. */
    public synchronized void stopAll() {
        if (closed) return;
        // Các tác vụ chưa chạy sẽ bỏ qua phần phát nhạc khi thấy cờ đóng.
        closed = true;
        audioExecutor.execute(() -> {
            // Ngắt tiếng trên mọi kênh trước khi đóng từng Clip vì trình điều khiển có thể đóng chậm.
            List<Clip> clips = new ArrayList<>();
            if (musicClip != null) clips.add(musicClip);
            for (List<Clip> pool : effectPools.values()) clips.addAll(pool);
            for (Clip clip : clips) {
                try {
                    clip.stop();
                    clip.flush();
                } catch (RuntimeException e) {
                    logAudioError("Không thể dừng kênh âm thanh", e);
                }
            }
            for (Clip clip : clips) {
                try {
                    clip.close();
                } catch (RuntimeException e) {
                    logAudioError("Không thể đóng kênh âm thanh", e);
                }
            }
            musicClip = null;
            currentMusic = null;
            effectPools.clear();
            samples.clear();
        });
        // shutdown vẫn cho tác vụ cuối chạy hết và trả quyền điều khiển ngay cho Swing.
        audioExecutor.shutdown();
    }

    /** Chỉ luồng thoát chờ âm thanh. Giới hạn này không áp dụng cho thao tác lưu SQLite. */
    void awaitShutdown() {
        try {
            if (!audioExecutor.awaitTermination(60, TimeUnit.MILLISECONDS)) {
                audioExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            // Khôi phục cờ ngắt để mã gọi biết luồng đã bị gián đoạn.
            Thread.currentThread().interrupt();
            audioExecutor.shutdownNow();
        }
    }

    /** Dừng mọi hiệu ứng và chỉ giải phóng kho kênh khi closeClips là true. */
    private void stopEffectsInternal(boolean closeClips) {
        for (List<Clip> pool : effectPools.values()) {
            for (Clip clip : pool) {
                clip.stop();
                clip.flush();
                if (closeClips) clip.close();
            }
        }
        if (closeClips) {
            effectPools.clear();
            gainWarnings.clear();
        }
    }

    /** Mở kênh từ mẫu sound đã nạp, trả null nếu thiếu dữ liệu hoặc thiết bị không mở được. */
    private Clip createClip(AmThanh sound) {
        byte[] bytes = samples.get(sound);
        if (bytes == null) return null;

        Clip clip = null;
        try (AudioInputStream stream =
                     AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
            clip = AudioSystem.getClip();
            clip.open(stream);
            return clip;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            // Đóng cả kênh đã cấp phát dở nếu không thể nạp luồng âm thanh.
            if (clip != null) clip.close();
            logAudioError("Không thể mở âm thanh " + RESOURCE_DIRECTORY + fileName(sound), e);
            return null;
        }
    }

    /** Đổi âm lượng percent sang decibel cho kênh clip. Mã sound dùng để giới hạn cảnh báo. */
    private void setClipVolume(Clip clip, int percent, AmThanh sound) {
        if (clip == null) return;
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            // Set.add chỉ trả true lần đầu gặp loại âm mà thiết bị không hỗ trợ chỉnh âm lượng.
            if (gainWarnings.add(sound)) {
                System.err.println("Mixer không hỗ trợ điều chỉnh âm lượng cho " + fileName(sound) + ".");
            }
            return;
        }
        FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        // Đưa phần trăm về 0–1 rồi lấy 20 log₁₀ của biên độ. Mức 0 dùng cận dưới để tránh log₁₀(0).
        float normalized = Math.max(0, Math.min(100, percent)) / 100f;
        float decibels = normalized == 0 ? control.getMinimum() : (float) (20 * Math.log10(normalized));
        // Giới hạn kết quả theo khoảng decibel phần cứng chấp nhận.
        control.setValue(Math.max(control.getMinimum(), Math.min(control.getMaximum(), decibels)));
    }

    /** Cho biết sound thuộc một trong ba bản nhạc nền hay là hiệu ứng. */
    private static boolean isMusic(AmThanh sound) {
        return sound == AmThanh.MUSIC_MENU || sound == AmThanh.MUSIC_GAMEPLAY || sound == AmThanh.MUSIC_BOSS;
    }

    /** Trả về tên tệp WAV tương ứng với mã sound trong thư mục âm thanh. */
    private static String fileName(AmThanh sound) {
        switch (sound) {
            case PLAYER_SHOOT: return "01_Player_Shoot.wav";
            case ENEMY_HIT: return "02_Enemy_Hit.wav";
            case ENEMY_DESTROY: return "03_Enemy_Destroy.wav";
            case BOSS_APPEAR: return "04_Boss_Appear.wav";
            case BOSS_ATTACK: return "05_Boss_Attack.wav";
            case BOSS_DEFEATED: return "06_Boss_Defeated.wav";
            case SHIELD_ACTIVATE: return "07_Shield_Activate.wav";
            case SPEED_ACTIVATE: return "08_Speed_Activate.wav";
            case CLAW_SKILL: return "09_Claw_Skill.wav";
            case STAR_PICKUP: return "10_Star_Pickup.wav";
            case POWERUP_PICKUP: return "11_Powerup_Pickup.wav";
            case MAGNET_PICKUP: return "12_Magnet_Pickup.wav";
            case HEART_PICKUP: return "13_Heart_Pickup.wav";
            case SKILL_EXPIRE: return "14_Skill_Expire.wav";
            case UI_CLICK: return "15_UI_Click.wav";
            case GAME_START: return "16_Game_Start.wav";
            case GAME_OVER: return "17_Game_Over.wav";
            case VICTORY: return "18_Victory.wav";
            case MUSIC_MENU: return "19_Music_Menu_Loop.wav";
            case MUSIC_GAMEPLAY: return "20_Music_Gameplay_Loop.wav";
            case MUSIC_BOSS: return "21_Music_Boss_Loop.wav";
            default: throw new IllegalArgumentException("Âm thanh không hợp lệ");
        }
    }

    /** Ghi thao tác action và nguyên nhân error để xác định tài nguyên gặp lỗi. */
    private static void logAudioError(String action, Throwable error) {
        System.err.println(action + ": " + error.getClass().getSimpleName() + ": " + error.getMessage());
    }
}
