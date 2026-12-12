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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/** Quản lý tập trung nhạc nền và hiệu ứng WAV. */
public final class QuanLyAmThanh {
    public enum AmThanh {
        PLAYER_SHOOT, ENEMY_HIT, ENEMY_DESTROY, BOSS_APPEAR, BOSS_ATTACK,
        BOSS_DEFEATED, SHIELD_ACTIVATE, SPEED_ACTIVATE, CLAW_SKILL,
        STAR_PICKUP, POWERUP_PICKUP, MAGNET_PICKUP, HEART_PICKUP,
        SKILL_EXPIRE, UI_CLICK, GAME_START, GAME_OVER, VICTORY,
        MUSIC_MENU, MUSIC_GAMEPLAY, MUSIC_BOSS
    }

    private static final String RESOURCE_DIRECTORY = "/assets/DaiChienBienSau_Hybrid_Audio/";
    private static final int MAX_CLIPS_PER_EFFECT = 2;
    private static final long PLAYER_SHOOT_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(80);
    private static final QuanLyAmThanh INSTANCE = new QuanLyAmThanh();

    private final ExecutorService audioExecutor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "dai-chien-bien-sau-audio");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<AmThanh, byte[]> samples = new EnumMap<>(AmThanh.class);
    private final Map<AmThanh, List<Clip>> effectPools = new EnumMap<>(AmThanh.class);
    private final Map<AmThanh, Integer> nextPoolIndexes = new EnumMap<>(AmThanh.class);
    private final Set<AmThanh> gainWarnings = new HashSet<>();
    private final AtomicLong lastPlayerShootNanos = new AtomicLong();
    private volatile boolean closed;
    private Clip musicClip;
    private AmThanh currentMusic;

    private QuanLyAmThanh() {
        submit(this::preload);
    }

    public static QuanLyAmThanh getInstance() {
        return INSTANCE;
    }

    private void submit(Runnable action) {
        if (closed) return;
        try {
            audioExecutor.execute(() -> {
                if (!closed) action.run();
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            if (!closed) {
                System.err.println("Không thể đưa tác vụ âm thanh vào hàng đợi: " + e.getMessage());
            }
        }
    }

    private void preload() {
        for (AmThanh sound : AmThanh.values()) {
            String file = fileName(sound);
            String resource = RESOURCE_DIRECTORY + file;
            try (InputStream raw = QuanLyAmThanh.class.getResourceAsStream(resource)) {
                if (raw == null) {
                    System.err.println("Không tìm thấy tài nguyên âm thanh " + resource
                            + " (tệp: " + file + ").");
                    continue;
                }
                byte[] bytes = raw.readAllBytes();
                try (AudioInputStream ignored =
                             AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
                    samples.put(sound, bytes);
                }
            } catch (UnsupportedAudioFileException | IOException e) {
                logAudioError("Không tải hoặc giải mã được " + resource, e);
            }
        }
    }

    public void applyConfig() {
        submit(this::applyConfigOnAudioThread);
    }

    private void applyConfigOnAudioThread() {
        CauHinhDieuKhien config = CauHinhDieuKhien.getInstance();
        if (!config.isAudioEnabled()) {
            stopMusicInternal();
            stopEffectsInternal(false);
            return;
        }
        setClipVolume(musicClip, config.getMusicVolume(), currentMusic);
        for (Map.Entry<AmThanh, List<Clip>> entry : effectPools.entrySet()) {
            for (Clip clip : entry.getValue()) {
                setClipVolume(clip, config.getEffectsVolume(), entry.getKey());
            }
        }
    }

    public void playEffect(AmThanh sound) {
        if (sound == null || isMusic(sound)) return;
        if (sound == AmThanh.PLAYER_SHOOT) {
            long now = System.nanoTime();
            long previous = lastPlayerShootNanos.get();
            if ((previous != 0 && now - previous < PLAYER_SHOOT_INTERVAL_NANOS)
                    || !lastPlayerShootNanos.compareAndSet(previous, now)) {
                return;
            }
        }
        submit(() -> playEffectOnAudioThread(sound));
    }

    private void playEffectOnAudioThread(AmThanh sound) {
        CauHinhDieuKhien config = CauHinhDieuKhien.getInstance();
        if (!config.isAudioEnabled()) return;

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
        if (available == null && !pool.isEmpty()) {
            int next = nextPoolIndexes.getOrDefault(sound, 0) % pool.size();
            available = pool.get(next);
            nextPoolIndexes.put(sound, (next + 1) % pool.size());
        }
        if (available == null) return;

        available.stop();
        available.flush();
        available.setFramePosition(0);
        setClipVolume(available, config.getEffectsVolume(), sound);
        available.start();
    }

    public void playMusic(AmThanh music) {
        if (!isMusic(music)) {
            throw new IllegalArgumentException("Được yêu cầu phát nhạc nền");
        }
        submit(() -> playMusicOnAudioThread(music));
    }

    private void playMusicOnAudioThread(AmThanh music) {
        CauHinhDieuKhien config = CauHinhDieuKhien.getInstance();
        if (!config.isAudioEnabled()) {
            stopMusicInternal();
            return;
        }
        if (musicClip != null && currentMusic == music) {
            setClipVolume(musicClip, config.getMusicVolume(), music);
            if (!musicClip.isRunning()) {
                musicClip.setFramePosition(0);
                musicClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
            return;
        }

        stopMusicInternal();
        musicClip = createClip(music);
        if (musicClip == null) return;
        setClipVolume(musicClip, config.getMusicVolume(), music);
        musicClip.setFramePosition(0);
        musicClip.loop(Clip.LOOP_CONTINUOUSLY);
        currentMusic = music;
    }

    public void stopMusic() {
        submit(this::stopMusicInternal);
    }

    private void stopMusicInternal() {
        if (musicClip != null) {
            musicClip.stop();
            musicClip.flush();
            musicClip.close();
            musicClip = null;
        }
        currentMusic = null;
    }

    public void stopAll() {
        if (closed) return;
        CompletableFuture<Void> stopped = new CompletableFuture<>();
        try {
            audioExecutor.execute(() -> {
                try {
                    stopMusicInternal();
                    stopEffectsInternal(true);
                    closed = true;
                    stopped.complete(null);
                } catch (RuntimeException e) {
                    stopped.completeExceptionally(e);
                }
            });
            stopped.get(3, TimeUnit.SECONDS);
            audioExecutor.shutdown();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Bị gián đoạn khi giải phóng tài nguyên âm thanh.");
        } catch (ExecutionException e) {
            logAudioError("Không thể giải phóng toàn bộ tài nguyên âm thanh", e.getCause());
        } catch (TimeoutException e) {
            System.err.println("Hết thời gian chờ giải phóng tài nguyên âm thanh.");
        } catch (java.util.concurrent.RejectedExecutionException e) {
            if (!closed) {
                System.err.println("Không thể lên lịch giải phóng tài nguyên âm thanh: " + e.getMessage());
            }
        }
    }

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
            if (clip != null) clip.close();
            logAudioError("Không thể mở âm thanh " + RESOURCE_DIRECTORY + fileName(sound), e);
            return null;
        }
    }

    private void setClipVolume(Clip clip, int percent, AmThanh sound) {
        if (clip == null) return;
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            if (gainWarnings.add(sound)) {
                System.err.println("Mixer không hỗ trợ điều chỉnh âm lượng cho " + fileName(sound) + ".");
            }
            return;
        }
        FloatControl control = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float normalized = Math.max(0, Math.min(100, percent)) / 100f;
        float decibels = normalized == 0 ? control.getMinimum() : (float) (20 * Math.log10(normalized));
        control.setValue(Math.max(control.getMinimum(), Math.min(control.getMaximum(), decibels)));
    }

    private static boolean isMusic(AmThanh sound) {
        return sound == AmThanh.MUSIC_MENU || sound == AmThanh.MUSIC_GAMEPLAY || sound == AmThanh.MUSIC_BOSS;
    }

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

    private static void logAudioError(String action, Throwable error) {
        System.err.println(action + ": " + error.getClass().getSimpleName() + ": " + error.getMessage());
    }
}
