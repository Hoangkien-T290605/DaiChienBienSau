package vn.dachienkhonggian.dieukhien;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.HashSet;
import java.util.Set;

/** Persistent keyboard and mouse bindings for the gameplay view. */
public final class CauHinhDieuKhien {
    public enum ChatLuong {
        THAP("THẤP", 6, 8, 1), TRUNG_BINH("TRUNG BÌNH", 11, 16, 2), CAO("CAO", 16, 24, 3);
        public final String label;
        public final int bubbles, plankton, lights;

        ChatLuong(String label,int bubbles,int plankton,int lights) {
            this.label=label;
            this.bubbles=bubbles;
            this.plankton=plankton;
            this.lights=lights;
        }
    }
    public enum Binding {
        UP, DOWN, LEFT, RIGHT, SHOOT, SHIELD, SPEED, CLAW
    }

    private static final CauHinhDieuKhien INSTANCE = new CauHinhDieuKhien();

    private int up = KeyEvent.VK_UP;
    private int down = KeyEvent.VK_DOWN;
    private int left = KeyEvent.VK_LEFT;
    private int right = KeyEvent.VK_RIGHT;
    private int shoot = KeyEvent.VK_SPACE;
    private int shootMouseButton;
    private int shield = KeyEvent.VK_Q;
    private int speed = KeyEvent.VK_W;
    private int claw = KeyEvent.VK_E;
    private boolean autoShoot;
    private boolean mouseMovement;
    private volatile boolean audioEnabled = true;
    private volatile int musicVolume = 50;
    private volatile int effectsVolume = 80;
    private boolean invalidConfig;
    private ChatLuong chatLuong=ChatLuong.CAO;

    private CauHinhDieuKhien() {
        load();
    }

    public static CauHinhDieuKhien getInstance() {
        return INSTANCE;
    }

    private Path configFile() {
        String appData = System.getenv("APPDATA");
        Path directory = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".dai-chien-bien-sau")
                : Path.of(appData, "DaiChienBienSau");
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        return directory.resolve("controls.properties");
    }

    private void load() {
        Properties properties = new Properties();
        invalidConfig = false;
        try (InputStream input = Files.newInputStream(configFile())) {
            properties.load(input);
        } catch (NoSuchFileException e) {
            return;
        } catch (IOException e) {
            System.err.println("Không thể đọc cấu hình điều khiển: " + e.getMessage());
            return;
        }
        up = readKey(properties, "up", up);
        down = readKey(properties, "down", down);
        left = readKey(properties, "left", left);
        right = readKey(properties, "right", right);
        int loadedMouseButton = readInt(properties, "shootMouseButton", shootMouseButton);
        if (loadedMouseButton == 0 || loadedMouseButton == 1 || loadedMouseButton == 3) {
            shootMouseButton = loadedMouseButton;
        } else {
            System.err.println("Bỏ qua nút chuột điều khiển không hợp lệ: " + loadedMouseButton);
            invalidConfig = true;
            shootMouseButton = 0;
        }
        // Cấu hình bắn chuột lưu shoot=0; chỉ kiểm tra mã phím khi dùng bàn phím.
        shoot = shootMouseButton != 0 ? 0 : readKey(properties, "shoot", shoot);
        shield = readKey(properties, "shield", shield);
        speed = readKey(properties, "speed", speed);
        claw = readKey(properties, "claw", claw);
        if (shoot == 0 && shootMouseButton == 0) shoot = KeyEvent.VK_SPACE;
        autoShoot = readBoolean(properties, "autoShoot", autoShoot);
        mouseMovement = readBoolean(properties, "mouseMovement", mouseMovement);
        audioEnabled = readBoolean(properties, "audioEnabled", audioEnabled);
        musicVolume = readVolume(properties, "musicVolume", musicVolume);
        effectsVolume = readVolume(properties, "effectsVolume", effectsVolume);
        try { chatLuong=ChatLuong.valueOf(properties.getProperty("graphicsQuality",ChatLuong.CAO.name())); }
        catch (IllegalArgumentException e) { invalidConfig=true; }
        if (normalizeLoadedKeys()) invalidConfig = true;
        if (invalidConfig) {
            System.err.println("Cấu hình điều khiển có dữ liệu không hợp lệ; đã khôi phục các giá trị hợp lệ.");
            save();
        }
    }

    private int readKey(Properties properties, String name, int defaultValue) {
        int value = readInt(properties, name, defaultValue);
        if (!isAssignableKey(value)) {
            invalidConfig = true;
            return defaultValue;
        }
        return value;
    }

    private boolean isAssignableKey(int keyCode) {
        return keyCode > 0 && keyCode <= KeyEvent.KEY_LAST && keyCode != KeyEvent.VK_ESCAPE;
    }

    private boolean readBoolean(Properties properties, String name, boolean defaultValue) {
        String value = properties.getProperty(name);
        if (value == null) return defaultValue;
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        System.err.println("Bỏ qua giá trị cấu hình điều khiển không hợp lệ (" + name + "): " + value);
        invalidConfig = true;
        return defaultValue;
    }

    private int readInt(Properties properties, String name, int defaultValue) {
        String value = properties.getProperty(name);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            System.err.println("Bỏ qua giá trị cấu hình điều khiển không hợp lệ (" + name + "): " + value);
            invalidConfig = true;
            return defaultValue;
        }
    }

    private int readVolume(Properties properties, String name, int defaultValue) {
        int value = readInt(properties, name, defaultValue);
        if (value < 0 || value > 100) {
            invalidConfig = true;
            System.err.println("Bỏ qua âm lượng cấu hình không hợp lệ (" + name + "): " + value);
            return defaultValue;
        }
        return value;
    }

    private boolean normalizeLoadedKeys() {
        Binding[] bindings = {Binding.UP, Binding.DOWN, Binding.LEFT, Binding.RIGHT,
                Binding.SHOOT, Binding.SHIELD, Binding.SPEED, Binding.CLAW};
        int[] defaults = {KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT,
                KeyEvent.VK_SPACE, KeyEvent.VK_Q, KeyEvent.VK_W, KeyEvent.VK_E};
        Set<Integer> occupied = new HashSet<>();
        boolean changed = false;
        for (int i = 0; i < bindings.length; i++) {
            int key = getKey(bindings[i]);
            if (key == 0) continue;
            if (occupied.contains(key) || !isAssignableKey(key)) {
                int replacement = isAssignableKey(defaults[i]) && !occupied.contains(defaults[i])
                        ? defaults[i] : findFreeFallbackKey(occupied);
                String conflictName = bindingName(bindings[i]);
                System.err.println("Phát hiện phím điều khiển trùng/xấu ở " + conflictName
                        + "; đã thay bằng " + KeyEvent.getKeyText(replacement) + ".");
                assignKeyUnchecked(bindings[i], replacement);
                key = replacement;
                changed = true;
            }
            occupied.add(key);
        }
        return changed;
    }

    private int findFreeFallbackKey(Set<Integer> occupied) {
        int[] candidates = {KeyEvent.VK_F1, KeyEvent.VK_F2, KeyEvent.VK_F3, KeyEvent.VK_F4,
                KeyEvent.VK_F5, KeyEvent.VK_F6, KeyEvent.VK_F7, KeyEvent.VK_F8};
        for (int candidate : candidates) {
            if (!occupied.contains(candidate)) return candidate;
        }
        throw new IllegalStateException("Không còn phím hợp lệ để khôi phục cấu hình điều khiển");
    }

    private void assignKeyUnchecked(Binding binding, int keyCode) {
        switch (binding) {
            case UP: up = keyCode; break;
            case DOWN: down = keyCode; break;
            case LEFT: left = keyCode; break;
            case RIGHT: right = keyCode; break;
            case SHOOT: shoot = keyCode; shootMouseButton = 0; break;
            case SHIELD: shield = keyCode; break;
            case SPEED: speed = keyCode; break;
            case CLAW: claw = keyCode; break;
        }
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("up", String.valueOf(up));
        properties.setProperty("down", String.valueOf(down));
        properties.setProperty("left", String.valueOf(left));
        properties.setProperty("right", String.valueOf(right));
        properties.setProperty("shoot", String.valueOf(shoot));
        properties.setProperty("shootMouseButton", String.valueOf(shootMouseButton));
        properties.setProperty("shield", String.valueOf(shield));
        properties.setProperty("speed", String.valueOf(speed));
        properties.setProperty("claw", String.valueOf(claw));
        properties.setProperty("autoShoot", String.valueOf(autoShoot));
        properties.setProperty("mouseMovement", String.valueOf(mouseMovement));
        properties.setProperty("audioEnabled", String.valueOf(audioEnabled));
        properties.setProperty("musicVolume", String.valueOf(musicVolume));
        properties.setProperty("effectsVolume", String.valueOf(effectsVolume));
        properties.setProperty("graphicsQuality",chatLuong.name());
        Path file = configFile();
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream output = Files.newOutputStream(temp)) {
            properties.store(output, "Dai Chien Bien Sau controls");
        } catch (IOException e) {
            System.err.println("Không thể lưu cấu hình điều khiển: " + e.getMessage());
            return;
        }
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicError) {
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                System.err.println("Không thể lưu cấu hình điều khiển: " + e.getMessage());
            }
        }
    }

    public ChatLuong getChatLuong(){return chatLuong;}
    public void setChatLuong(ChatLuong chatLuong){this.chatLuong=java.util.Objects.requireNonNull(chatLuong);}

    public void restoreDefaults() {
        up = KeyEvent.VK_UP;
        down = KeyEvent.VK_DOWN;
        left = KeyEvent.VK_LEFT;
        right = KeyEvent.VK_RIGHT;
        shoot = KeyEvent.VK_SPACE;
        shootMouseButton = 0;
        shield = KeyEvent.VK_Q;
        speed = KeyEvent.VK_W;
        claw = KeyEvent.VK_E;
        autoShoot = false;
        mouseMovement = false;
        audioEnabled = true;
        musicVolume = 50;
        effectsVolume = 80;
        save();
    }

    public int getKey(Binding binding) {
        switch (binding) {
            case UP: return up;
            case DOWN: return down;
            case LEFT: return left;
            case RIGHT: return right;
            case SHOOT: return shoot;
            case SHIELD: return shield;
            case SPEED: return speed;
            case CLAW: return claw;
            default: throw new IllegalArgumentException("Phím điều khiển không hợp lệ: " + binding);
        }
    }

    /** Returns the conflicting binding name, or null when the key was stored. */
    public String assignKey(Binding binding, int keyCode) {
        if (!isAssignableKey(keyCode)) {
            return "Phím này không thể gán";
        }
        for (Binding other : Binding.values()) {
            if (other != binding && getKey(other) == keyCode) {
                return bindingName(other);
            }
        }
        switch (binding) {
            case UP: up = keyCode; break;
            case DOWN: down = keyCode; break;
            case LEFT: left = keyCode; break;
            case RIGHT: right = keyCode; break;
            case SHOOT: shoot = keyCode; shootMouseButton = 0; break;
            case SHIELD: shield = keyCode; break;
            case SPEED: speed = keyCode; break;
            case CLAW: claw = keyCode; break;
            default: throw new IllegalArgumentException("Phím điều khiển không hợp lệ: " + binding);
        }
        return null;
    }

    public String assignMouseShoot(int button) {
        if (button != 1 && button != 3) return "Chỉ hỗ trợ chuột trái hoặc chuột phải";
        shoot = 0;
        shootMouseButton = button;
        return null;
    }

    public String bindingName(Binding binding) {
        switch (binding) {
            case UP: return "DI CHUYỂN LÊN";
            case DOWN: return "DI CHUYỂN XUỐNG";
            case LEFT: return "DI CHUYỂN TRÁI";
            case RIGHT: return "DI CHUYỂN PHẢI";
            case SHOOT: return "BẮN";
            case SHIELD: return "KHIÊN";
            case SPEED: return "TỐC";
            case CLAW: return "CÀO";
            default: throw new IllegalArgumentException("Phím điều khiển không hợp lệ: " + binding);
        }
    }

    public int getUp() { return up; }
    public int getDown() { return down; }
    public int getLeft() { return left; }
    public int getRight() { return right; }
    public int getShoot() { return shoot; }
    public int getShootMouseButton() { return shootMouseButton; }
    public String getShootBindingText() {
        if (shootMouseButton == 1) return "chuột trái";
        if (shootMouseButton == 3) return "chuột phải";
        return KeyEvent.getKeyText(shoot);
    }
    public int getShield() { return shield; }
    public int getSpeed() { return speed; }
    public int getClaw() { return claw; }
    public boolean isAutoShoot() { return autoShoot; }
    public boolean isMouseMovement() { return mouseMovement; }
    public boolean isAudioEnabled() { return audioEnabled; }
    public int getMusicVolume() { return musicVolume; }
    public int getEffectsVolume() { return effectsVolume; }
    public void setAutoShoot(boolean value) { autoShoot = value; }
    public void setMouseMovement(boolean value) { mouseMovement = value; }
    public void setAudioEnabled(boolean value) { audioEnabled = value; }
    public void setMusicVolume(int value) { musicVolume = Math.max(0, Math.min(100, value)); }
    public void setEffectsVolume(int value) { effectsVolume = Math.max(0, Math.min(100, value)); }
}
