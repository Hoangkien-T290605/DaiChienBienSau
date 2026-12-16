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

/** Quản lý phím, chuột, đồ họa và âm lượng dùng chung. Lớp final không cho phép tạo lớp con. */
public final class CauHinhDieuKhien {
    /** Mỗi mức đồ họa quy định số bong bóng, hạt phù du và quầng sáng được vẽ. */
    public enum ChatLuong {
        THAP("THẤP", 6, 8, 1), TRUNG_BINH("TRUNG BÌNH", 11, 16, 2), CAO("CAO", 16, 24, 3);
        public final String label;
        public final int bubbles, plankton, lights;

        /** Gắn nhãn label với số bong bóng bubbles, hạt plankton và nguồn sáng lights. */
        ChatLuong(String label,int bubbles,int plankton,int lights) {
            this.label=label;
            this.bubbles=bubbles;
            this.plankton=plankton;
            this.lights=lights;
        }
    }
    /** Liệt kê các thao tác có thể đổi phím để kiểm tra xung đột theo từng chức năng. */
    public enum Binding {
        UP, DOWN, LEFT, RIGHT, SHOOT, SHIELD, SPEED, CLAW
    }

    // Khởi tạo một cấu hình duy nhất khi lớp được nạp.
    private static final CauHinhDieuKhien INSTANCE = new CauHinhDieuKhien();

    // Mặc định dùng phím mũi tên, phím cách để bắn và Q, W, E cho ba kỹ năng.
    private int up = KeyEvent.VK_UP;
    private int down = KeyEvent.VK_DOWN;
    private int left = KeyEvent.VK_LEFT;
    private int right = KeyEvent.VK_RIGHT;
    private int shoot = KeyEvent.VK_SPACE;
    private int shootMouseButton;
    private int shield = KeyEvent.VK_Q;
    private int speed = KeyEvent.VK_W;
    private int claw = KeyEvent.VK_E;
    // Hai tùy chọn độc lập cho phép tự bắn và điều khiển vị trí bằng chuột.
    private boolean autoShoot;
    private boolean mouseMovement;
    // volatile giúp luồng âm thanh đọc được thay đổi từ giao diện. Hai âm lượng tính theo phần trăm.
    private volatile boolean audioEnabled = true;
    private volatile int musicVolume = 50;
    private volatile int effectsVolume = 80;
    // Đánh dấu dữ liệu cần sửa khi đọc tệp. Mức hình ảnh mặc định là cao.
    private boolean invalidConfig;
    private ChatLuong chatLuong=ChatLuong.CAO;

    /** Giới hạn khởi tạo trong lớp và nạp tùy chọn đã lưu của người dùng. */
    private CauHinhDieuKhien() {
        load();
    }

    /** Trả về cấu hình chung để menu và màn chơi cùng sử dụng các lựa chọn mới nhất. */
    public static CauHinhDieuKhien getInstance() {
        return INSTANCE;
    }

    /** Trả về đường dẫn controls.properties trong thư mục dữ liệu người dùng, tạo thư mục nếu thiếu. */
    private Path configFile() {
        String appData = System.getenv("APPDATA");
        // Khi thiếu APPDATA, dùng thư mục riêng bên trong thư mục cá nhân.
        Path directory = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".dai-chien-bien-sau")
                : Path.of(appData, "DaiChienBienSau");
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            // Không thể chuẩn bị thư mục nên chuyển lỗi nhập xuất thành lỗi khởi tạo lớp.
            throw new ExceptionInInitializerError(e);
        }
        return directory.resolve("controls.properties");
    }

    /** Đọc các cặp khóa và giá trị, giữ mặc định khi thiếu tệp và lưu lại nếu phải sửa cấu hình. */
    private void load() {
        Properties properties = new Properties();
        invalidConfig = false;
        // Luồng tự đóng sau khi đọc. Thiếu tệp ở lần chạy đầu được bỏ qua, lỗi đọc khác được báo.
        try (InputStream input = Files.newInputStream(configFile())) {
            properties.load(input);
        } catch (NoSuchFileException e) {
            return;
        } catch (IOException e) {
            System.err.println("Không thể đọc cấu hình điều khiển: " + e.getMessage());
            return;
        }
        // Đọc riêng từng hướng để một giá trị lỗi không làm mất các tùy chọn hợp lệ khác.
        up = readKey(properties, "up", up);
        down = readKey(properties, "down", down);
        left = readKey(properties, "left", left);
        right = readKey(properties, "right", right);
        int loadedMouseButton = readInt(properties, "shootMouseButton", shootMouseButton);
        // Chấp nhận 0 khi không gán chuột, 1 cho nút trái và 3 cho nút phải.
        if (loadedMouseButton == 0 || loadedMouseButton == 1 || loadedMouseButton == 3) {
            shootMouseButton = loadedMouseButton;
        } else {
            System.err.println("Bỏ qua nút chuột điều khiển không hợp lệ: " + loadedMouseButton);
            invalidConfig = true;
            shootMouseButton = 0;
        }
        // Cấu hình bắn chuột lưu shoot=0; chỉ kiểm tra mã phím khi dùng bàn phím.
        // Khi đã bắn bằng chuột thì bỏ phím bắn. Nếu cả hai đều trống, dùng phím cách.
        shoot = shootMouseButton != 0 ? 0 : readKey(properties, "shoot", shoot);
        shield = readKey(properties, "shield", shield);
        speed = readKey(properties, "speed", speed);
        claw = readKey(properties, "claw", claw);
        if (shoot == 0 && shootMouseButton == 0) shoot = KeyEvent.VK_SPACE;
        // Đọc các công tắc và âm lượng trước khi chuyển tên mức đồ họa về giá trị enum.
        autoShoot = readBoolean(properties, "autoShoot", autoShoot);
        mouseMovement = readBoolean(properties, "mouseMovement", mouseMovement);
        audioEnabled = readBoolean(properties, "audioEnabled", audioEnabled);
        musicVolume = readVolume(properties, "musicVolume", musicVolume);
        effectsVolume = readVolume(properties, "effectsVolume", effectsVolume);
        try { chatLuong=ChatLuong.valueOf(properties.getProperty("graphicsQuality",ChatLuong.CAO.name())); }
        catch (IllegalArgumentException e) { invalidConfig=true; }
        // Chỉ ghi lại tệp nếu phát hiện giá trị sai hoặc phải thay phím trùng.
        if (normalizeLoadedKeys()) invalidConfig = true;
        if (invalidConfig) {
            System.err.println("Cấu hình điều khiển có dữ liệu không hợp lệ; đã khôi phục các giá trị hợp lệ.");
            save();
        }
    }

    /** Đọc khóa name từ properties, trả về mã phím được phép hoặc defaultValue nếu không hợp lệ. */
    private int readKey(Properties properties, String name, int defaultValue) {
        int value = readInt(properties, name, defaultValue);
        if (!isAssignableKey(value)) {
            invalidConfig = true;
            return defaultValue;
        }
        return value;
    }

    /** Kiểm tra mã keyCode trong giới hạn mà game chấp nhận và dành riêng Escape để điều hướng. */
    private boolean isAssignableKey(int keyCode) {
        return keyCode > 0 && keyCode <= KeyEvent.KEY_LAST && keyCode != KeyEvent.VK_ESCAPE;
    }

    /** Đọc name trong properties không phân biệt hoa thường với true và false, trả defaultValue nếu thiếu hoặc sai. */
    private boolean readBoolean(Properties properties, String name, boolean defaultValue) {
        String value = properties.getProperty(name);
        if (value == null) return defaultValue;
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        System.err.println("Bỏ qua giá trị cấu hình điều khiển không hợp lệ (" + name + "): " + value);
        invalidConfig = true;
        return defaultValue;
    }

    /** Đọc số nguyên name từ properties, trả defaultValue khi thiếu khóa hoặc không phân tích được số. */
    private int readInt(Properties properties, String name, int defaultValue) {
        String value = properties.getProperty(name);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        // Ghi nhận lỗi định dạng để lần lưu kế tiếp thay chuỗi sai bằng giá trị dự phòng.
        } catch (NumberFormatException e) {
            System.err.println("Bỏ qua giá trị cấu hình điều khiển không hợp lệ (" + name + "): " + value);
            invalidConfig = true;
            return defaultValue;
        }
    }

    /** Đọc âm lượng name từ properties, chỉ nhận 0 đến 100 và trả defaultValue nếu vượt khoảng. */
    private int readVolume(Properties properties, String name, int defaultValue) {
        int value = readInt(properties, name, defaultValue);
        if (value < 0 || value > 100) {
            invalidConfig = true;
            System.err.println("Bỏ qua âm lượng cấu hình không hợp lệ (" + name + "): " + value);
            return defaultValue;
        }
        return value;
    }

    /** Sửa các phím trùng hoặc không hợp lệ theo thứ tự ưu tiên, trả true khi có thay đổi. */
    private boolean normalizeLoadedKeys() {
        // Hai mảng song song ghép mỗi thao tác với phím mặc định ở cùng chỉ số.
        Binding[] bindings = {Binding.UP, Binding.DOWN, Binding.LEFT, Binding.RIGHT,
                Binding.SHOOT, Binding.SHIELD, Binding.SPEED, Binding.CLAW};
        int[] defaults = {KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT,
                KeyEvent.VK_SPACE, KeyEvent.VK_Q, KeyEvent.VK_W, KeyEvent.VK_E};
        Set<Integer> occupied = new HashSet<>();
        boolean changed = false;
        // Tập occupied giữ mã đã dùng. Bỏ qua mã 0 vì thao tác này chưa gán phím.
        for (int i = 0; i < bindings.length; i++) {
            int key = getKey(bindings[i]);
            if (key == 0) continue;
            if (occupied.contains(key) || !isAssignableKey(key)) {
                // Ưu tiên phím mặc định còn trống, sau đó tìm một phím chức năng dự phòng.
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

    /** Trả về phím đầu tiên từ F1 đến F8 chưa thuộc tập occupied, báo lỗi nếu đã hết. */
    private int findFreeFallbackKey(Set<Integer> occupied) {
        int[] candidates = {KeyEvent.VK_F1, KeyEvent.VK_F2, KeyEvent.VK_F3, KeyEvent.VK_F4,
                KeyEvent.VK_F5, KeyEvent.VK_F6, KeyEvent.VK_F7, KeyEvent.VK_F8};
        for (int candidate : candidates) {
            if (!occupied.contains(candidate)) return candidate;
        }
        throw new IllegalStateException("Không còn phím hợp lệ để khôi phục cấu hình điều khiển");
    }

    /** Gán trực tiếp keyCode cho thao tác binding đã được kiểm tra, bỏ nút chuột nếu đổi phím bắn. */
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

    /** Lưu các lựa chọn dưới dạng chuỗi và thay tệp cấu hình sau khi ghi xong. */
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
        // Ghi tệp tạm cùng thư mục để lỗi ghi không làm hỏng cấu hình đang dùng.
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream output = Files.newOutputStream(temp)) {
            properties.store(output, "Dai Chien Bien Sau controls");
        } catch (IOException e) {
            System.err.println("Không thể lưu cấu hình điều khiển: " + e.getMessage());
            return;
        }
        // Ưu tiên thay tệp trong một thao tác nguyên tử. Nếu thất bại, thử thay theo cách thông thường.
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

    /** Trả về mức chi tiết hiện dùng để giới hạn số hạt khi vẽ nền. */
    public ChatLuong getChatLuong(){return chatLuong;}
    /** Nhận mức đồ họa chatLuong do người chơi chọn. */
    public void setChatLuong(ChatLuong chatLuong){this.chatLuong=java.util.Objects.requireNonNull(chatLuong);}

    /** Khôi phục điều khiển và âm thanh mặc định rồi lưu lại, giữ nguyên mức đồ họa. */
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

    /** Tra mã phím của thao tác binding, mã 0 biểu thị không gán phím. */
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

    /** Gán keyCode cho binding. Trả về null khi thành công, ngược lại trả lời báo lỗi hoặc tên thao tác đang dùng phím. */
    public String assignKey(Binding binding, int keyCode) {
        if (!isAssignableKey(keyCode)) {
            return "Phím này không thể gán";
        }
        // Không so thao tác với chính nó để người dùng có thể chọn lại phím cũ.
        for (Binding other : Binding.values()) {
            if (other != binding && getKey(other) == keyCode) {
                return bindingName(other);
            }
        }
        // Chỉ cập nhật sau khi kiểm tra xong toàn bộ thao tác khác.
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

    /** Chọn nút chuột button để bắn và bỏ phím bắn. Trả null khi thành công hoặc thông báo lỗi. */
    public String assignMouseShoot(int button) {
        if (button != 1 && button != 3) return "Chỉ hỗ trợ chuột trái hoặc chuột phải";
        shoot = 0;
        shootMouseButton = button;
        return null;
    }

    /** Trả về nhãn tiếng Việt của thao tác binding để chỉ rõ phím đang bị trùng. */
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

    /** Trả về mã phím đi lên. */
    public int getUp() { return up; }
    /** Trả về mã phím đi xuống. */
    public int getDown() { return down; }
    /** Trả về mã phím sang trái. */
    public int getLeft() { return left; }
    /** Trả về mã phím sang phải. */
    public int getRight() { return right; }
    /** Trả về phím bắn hoặc 0 nếu dùng chuột. */
    public int getShoot() { return shoot; }
    /** Trả về nút chuột để bắn hoặc 0 nếu dùng phím. */
    public int getShootMouseButton() { return shootMouseButton; }
    /** Trả về tên nút chuột hoặc tên phím bắn để hiển thị trong cài đặt. */
    public String getShootBindingText() {
        if (shootMouseButton == 1) return "chuột trái";
        if (shootMouseButton == 3) return "chuột phải";
        return KeyEvent.getKeyText(shoot);
    }
    /** Trả về phím kích hoạt khiên. */
    public int getShield() { return shield; }
    /** Trả về phím tăng tốc. */
    public int getSpeed() { return speed; }
    /** Trả về phím dùng kỹ năng cào. */
    public int getClaw() { return claw; }
    /** Cho biết có bắn tự động khi không giữ nút hay không. */
    public boolean isAutoShoot() { return autoShoot; }
    /** Cho biết tàu di chuyển theo chuột hay không. */
    public boolean isMouseMovement() { return mouseMovement; }
    /** Cho biết hệ thống âm thanh đang bật hay tắt. */
    public boolean isAudioEnabled() { return audioEnabled; }
    /** Trả về phần trăm âm lượng nhạc nền. */
    public int getMusicVolume() { return musicVolume; }
    /** Trả về phần trăm âm lượng hiệu ứng. */
    public int getEffectsVolume() { return effectsVolume; }
    /** Bật tự bắn khi value là true, tắt khi là false. */
    public void setAutoShoot(boolean value) { autoShoot = value; }
    /** Dùng chuột di chuyển khi value là true, dùng phím khi là false. */
    public void setMouseMovement(boolean value) { mouseMovement = value; }
    /** Đặt trạng thái âm thanh theo cờ value. */
    public void setAudioEnabled(boolean value) { audioEnabled = value; }
    /** Nhận mức nhạc value và giới hạn trong khoảng 0 đến 100. */
    public void setMusicVolume(int value) { musicVolume = Math.max(0, Math.min(100, value)); }
    /** Nhận mức hiệu ứng value và giới hạn trong khoảng 0 đến 100. */
    public void setEffectsVolume(int value) { effectsVolume = Math.max(0, Math.min(100, value)); }
}
