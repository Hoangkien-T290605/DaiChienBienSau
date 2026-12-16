package vn.dachienkhonggian.dieukhien;

import vn.dachienkhonggian.giaodien.*;
import vn.dachienkhonggian.mohinh.TaiNguyenAnh;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

/** Quản lý cửa sổ chính, vòng đời màn hình và chuyển cảnh giữa menu/game. */
public class DieuKhienUngDung {
    // Chỉ một màn hình con được gắn vào cửa sổ tại một thời điểm.
    // Một JFrame dùng chung cho menu và màn chơi. Chỉ nội dung bên trong được thay khi chuyển cảnh.
    private JFrame frame;
    private GiaoDienManHinhChinh titleScreen;
    private GiaoDienTroChoi gameView;
    // Timer đọc các cờ kết thúc/chuyển màn hình từ các presenter.
    // Bộ định giờ kiểm tra yêu cầu điều hướng độc lập với bộ định giờ mô phỏng.
    private Timer gameStateMonitor;
    // Chỉ luồng Swing đọc và ghi cờ này để nhiều yêu cầu đóng không lưu cùng ván hai lần.
    private boolean shuttingDown;
    // Lưu khung cửa sổ trước khi bật toàn màn hình để khôi phục chính xác.
    // Lưu trạng thái toàn màn hình, khung cửa sổ cũ và con trỏ trong suốt để dùng lại.
    private boolean fullscreen = false;
    private Rectangle windowedBounds;
    private Cursor hiddenCursor;

    /** Thiết lập giao diện và mở màn hình đầu tiên. */
    public DieuKhienUngDung(){ initializeApplication(); }

    /** Khởi tạo look-and-feel, cửa sổ, menu và bộ theo dõi trạng thái. */
    private void initializeApplication(){
        // Chọn giao diện hệ thống trước khi dựng cửa sổ, sau đó mở nhạc và menu.
        setupLookAndFeel();
        createMainWindow();
        QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_MENU);
        showTitleScreen();
        startGameStateMonitoring();
    }

    /** Áp dụng kiểu hiển thị Swing của hệ điều hành. Nếu lỗi, báo ra luồng lỗi rồi tiếp tục. */
    private void setupLookAndFeel(){
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch(Exception e){ System.err.println(e.getMessage()); }
    }

    /** Tạo cửa sổ chính, phím tắt toàn màn hình và xử lý đóng an toàn. */
    private void createMainWindow(){
        frame = new JFrame(CauHinhUngDung.APP_TITLE);
        frame.setIconImage(TaiNguyenAnh.get("Bieu_tuong_game.png"));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(true);
        // Đặt kích thước tối thiểu, kích thước ban đầu và đưa cửa sổ ra giữa màn hình.
        frame.setMinimumSize(new Dimension(960, 540));
        frame.setSize(CauHinhUngDung.WINDOW_WIDTH, CauHinhUngDung.WINDOW_HEIGHT);
        frame.setLocationRelativeTo(null);
        frame.setExtendedState(JFrame.NORMAL);
        // Ghi đè chế độ đóng ban đầu để nút X cũng đi qua bước xác nhận.
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter(){
            /** Chuyển sự kiện đóng cửa sổ e sang quy trình thoát chung. */
            @Override public void windowClosing(WindowEvent e){shutdown();}
        });
        frame.addWindowFocusListener(new WindowAdapter(){
            /** Sau sự kiện nhận tiêu điểm e, chỉ cho màn chơi chạy khi không có hộp thoại phủ lên. */
            @Override public void windowGainedFocus(WindowEvent e){
                if(gameView!=null && !PopupTroChoi.dangMo(frame))gameView.setWindowFocused(true);
                updateCursorVisibility();
            }
            /** Khi sự kiện e báo mất tiêu điểm, ngừng nhận điều khiển và hiện lại chuột. */
            @Override public void windowLostFocus(WindowEvent e){
                if(gameView!=null)gameView.setWindowFocused(false);
                restoreSystemCursor();
            }
        });
        frame.addWindowStateListener(e -> updateCursorVisibility());

        // Đặt phím F11 ở cấp cửa sổ để dùng được ở cả menu lẫn màn chơi.
        JRootPane root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "toggleFullscreen");
        root.getActionMap().put("toggleFullscreen", new AbstractAction(){
            /** Đảo chế độ hiển thị khi Swing chuyển phím F11 thành sự kiện e. */
            @Override public void actionPerformed(ActionEvent e){ toggleFullscreen(); }
        });

        frame.setVisible(true);
    }

    /** Chuyển giữa chế độ toàn màn hình và kích thước cửa sổ trước đó. */
    private void toggleFullscreen(){
        GraphicsDevice device=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if(!fullscreen){
            // Lưu vị trí và giải phóng khung hiển thị trước khi thay đổi viền cửa sổ.
            windowedBounds = frame.getBounds();
            frame.dispose();
            frame.setUndecorated(true);
            frame.setResizable(false);
            // Nếu thiết bị thiếu chế độ toàn màn hình, dùng kích thước màn hình làm phương án dự phòng.
            if(device.isFullScreenSupported()){
                device.setFullScreenWindow(frame);
            }else{
                frame.setBounds(device.getDefaultConfiguration().getBounds());
            }
            frame.setVisible(true);
            fullscreen = true;
        } else {
            // Thoát toàn màn hình, phục hồi viền và khung cũ hoặc căn giữa nếu chưa lưu kích thước.
            if(device.getFullScreenWindow()==frame) device.setFullScreenWindow(null);
            frame.dispose();
            frame.setUndecorated(false);
            frame.setResizable(true);
            frame.setExtendedState(JFrame.NORMAL);
            if(windowedBounds!=null) frame.setBounds(windowedBounds);
            else{
                frame.setSize(CauHinhUngDung.WINDOW_WIDTH,CauHinhUngDung.WINDOW_HEIGHT);
                frame.setLocationRelativeTo(null);
            }
            frame.setVisible(true);
            fullscreen = false;
        }
        if(titleScreen!=null)titleScreen.setFullscreenEnabled(fullscreen);
    }

    /** Dừng màn hình cũ và hiển thị menu chính. */
    private void showTitleScreen(){
        clearGameScreen();
        // Tạo menu một lần rồi nối nút thoát và toàn màn hình với thao tác của cửa sổ.
        if(titleScreen==null){
            titleScreen = new GiaoDienManHinhChinh();
            titleScreen.setExitGameAction(this::shutdown);
            titleScreen.setToggleFullscreenAction(this::toggleFullscreen);
        }
        titleScreen.setFullscreenEnabled(fullscreen);
        titleScreen.showMainMenu();
        // Thay nội dung, tính lại bố cục và chuyển quyền nhận phím về menu.
        frame.setContentPane(titleScreen);
        refreshScreenContent();
        titleScreen.requestFocusInWindow();
        updateCursorVisibility();
    }

    /** Tạo màn chơi mới, đồng bộ con trỏ và chuyển sang nhạc trong trận. */
    private void showGameScreen(){
        clearGameScreen();
        // Đồng bộ tiêu điểm và gắn hàm cập nhật chuột trước khi đưa màn chơi mới vào cửa sổ.
        gameView = new GiaoDienTroChoi();
        gameView.setWindowFocused(frame.isFocused());
        gameView.setCursorStateChangeAction(this::updateCursorVisibility);
        frame.setContentPane(gameView);
        refreshScreenContent();
        gameView.requestFocusInWindow();
        updateCursorVisibility();
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.GAME_START);
        QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_GAMEPLAY);
    }

    /** Dừng và gỡ duy nhất màn gameplay cũ, không tạo lại menu. */
    private void clearGameScreen(){
        if(gameView!=null){ gameView.stopGameTimer(); frame.remove(gameView); gameView=null; }
    }

    /** Đồng bộ lại bố cục và yêu cầu Swing vẽ nội dung màn hình mới. */
    private void refreshScreenContent(){ frame.revalidate(); frame.repaint(); }

    /** Bắt đầu nhịp giám sát cờ điều hướng mà không tham gia cập nhật gameplay. */
    private void startGameStateMonitoring(){
        gameStateMonitor = new Timer(CauHinhUngDung.STATE_CHECK_DELAY, e -> checkScreenTransitions());
        gameStateMonitor.start();
    }

    /** Đọc cờ từ màn hình hiện tại và điều hướng sang màn kế tiếp. */
    private void checkScreenTransitions(){
        // Đợi hộp thoại đóng rồi mới xử lý và xóa từng cờ chuyển trang.
        if(PopupTroChoi.dangMo(frame))return;
        if(titleScreen!=null && titleScreen.isStartGame()){
            titleScreen.resetStartGame(); showGameScreen();
        }
        if(gameView!=null && gameView.getPresenter().shouldReturnToMenu()){
            gameView.getPresenter().resetReturnToMenu();
            showTitleScreen();
            QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_MENU);
        }
        updateCursorVisibility();
    }

    /** Ẩn chuột hệ thống khi tàu đang theo chuột trong cửa sổ chơi có tiêu điểm. */
    private void updateCursorVisibility(){
        // Chuyển thao tác về luồng sự kiện Swing nếu được gọi từ luồng khác.
        if(!SwingUtilities.isEventDispatchThread()){
            SwingUtilities.invokeLater(this::updateCursorVisibility);
            return;
        }
        if(frame==null)return;
        // Giữ con trỏ khi có thông báo, tạm dừng, kết thúc ván, mất tiêu điểm hoặc thu nhỏ cửa sổ.
        boolean hideCursor=gameView!=null
                && !PopupTroChoi.dangMo(frame)
                && !gameView.getPresenter().isPaused()
                && !gameView.getPresenter().isGameOver()
                && !gameView.getPresenter().shouldReturnToMenu()
                && CauHinhDieuKhien.getInstance().isMouseMovement()
                && frame.isFocused()
                && (frame.getExtendedState()&Frame.ICONIFIED)==0;
        Cursor desired=hideCursor?getHiddenCursor():Cursor.getDefaultCursor();
        if(frame.getCursor()!=desired)frame.setCursor(desired);
    }

    /** Trả về con trỏ trong suốt đã tạo hoặc con trỏ mặc định nếu hệ thống không hỗ trợ. */
    private Cursor getHiddenCursor(){
        if(hiddenCursor==null){
            try{
                // Ảnh ARGB mới có độ trong suốt hoàn toàn nên con trỏ không che tàu.
                BufferedImage image=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
                hiddenCursor=Toolkit.getDefaultToolkit().createCustomCursor(image,new Point(0,0),"hidden");
            }catch(HeadlessException|IndexOutOfBoundsException e){
                System.err.println("Không thể tạo con trỏ ẩn: "+e.getMessage());
                hiddenCursor=Cursor.getDefaultCursor();
            }
        }
        return hiddenCursor;
    }

    /** Khôi phục con trỏ mặc định trên luồng sự kiện Swing khi rời vùng chơi. */
    private void restoreSystemCursor(){
        if(!SwingUtilities.isEventDispatchThread()){
            SwingUtilities.invokeLater(this::restoreSystemCursor);
            return;
        }
        if(frame!=null&&frame.getCursor()!=Cursor.getDefaultCursor()){
            frame.setCursor(Cursor.getDefaultCursor());
        }
    }

    /** Giữ điểm gọi thống nhất cho launcher; giao diện đã khởi chạy trong constructor. */
    public void start(){}

    /** Dừng timer, đóng cửa sổ rồi kết thúc tiến trình. */
    public void shutdown(){
        if(!SwingUtilities.isEventDispatchThread()){
            SwingUtilities.invokeLater(this::shutdown);
            return;
        }
        if(shuttingDown)return;
        // Tránh mở hai hộp thoại. Khi hủy thoát, đồng bộ lại tiêu điểm và con trỏ.
        if(frame!=null && PopupTroChoi.dangMo(frame))return;
        restoreSystemCursor();
        if(frame!=null){
            if(gameView!=null)gameView.setWindowFocused(false);
            if(!PopupTroChoi.xacNhan(frame,"XÁC NHẬN THOÁT",
                    "Bạn có chắc chắn muốn thoát trò chơi?","THOÁT GAME")){
                if(gameView!=null)gameView.setWindowFocused(frame.isFocused());
                updateCursorVisibility();
                return;
            }
        }
        // Dừng cả hai bộ định giờ, ghi thành tựu và giải phóng âm thanh trước khi thoát JVM.
        shuttingDown=true;
        if(gameStateMonitor!=null) gameStateMonitor.stop();
        if(gameView!=null) gameView.stopGameTimer();
        // Giữ bộ điều phối của ván đã dừng, tránh truy cập thành phần Swing từ luồng lưu dữ liệu.
        var game=gameView==null ? null : gameView.getPresenter();
        if(frame!=null) frame.setVisible(false);
        var audio=QuanLyAmThanh.getInstance();
        audio.stopAll();

        // Điểm đã xác nhận được ghi đồng bộ khi gửi tên. Chờ ghi xong thành tựu trước khi thoát.
        Thread.ofPlatform().name("dai-chien-bien-sau-shutdown").daemon(false).start(() -> {
            try {
                if(game!=null) game.recordAchievements();
                audio.awaitShutdown();
            } finally {
                System.exit(0);
            }
        });
        // Swing dọn cửa sổ song song với việc ghi dữ liệu, kể cả khi Windows thu hồi tiêu điểm chậm.
        if(frame!=null) frame.dispose();
    }
}
