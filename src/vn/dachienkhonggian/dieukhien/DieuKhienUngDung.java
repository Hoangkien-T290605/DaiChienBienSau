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
    private JFrame frame;
    private GiaoDienManHinhChinh titleScreen;
    private GiaoDienTroChoi gameView;
    // Timer đọc các cờ kết thúc/chuyển màn hình từ các presenter.
    private Timer gameStateMonitor;
    // Lưu khung cửa sổ trước khi bật toàn màn hình để khôi phục chính xác.
    private boolean fullscreen = false;
    private Rectangle windowedBounds;
    private Cursor hiddenCursor;

    /** Thiết lập giao diện và mở màn hình đầu tiên. */
    public DieuKhienUngDung(){ initializeApplication(); }

    /** Khởi tạo look-and-feel, cửa sổ, menu và bộ theo dõi trạng thái. */
    private void initializeApplication(){
        setupLookAndFeel();
        createMainWindow();
        QuanLyAmThanh.getInstance().playMusic(QuanLyAmThanh.AmThanh.MUSIC_MENU);
        showTitleScreen();
        startGameStateMonitoring();
    }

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
        frame.setMinimumSize(new Dimension(960, 540));
        frame.setSize(CauHinhUngDung.WINDOW_WIDTH, CauHinhUngDung.WINDOW_HEIGHT);
        frame.setLocationRelativeTo(null);
        frame.setExtendedState(JFrame.NORMAL);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter(){
            @Override public void windowClosing(WindowEvent e){shutdown();}
        });
        frame.addWindowFocusListener(new WindowAdapter(){
            @Override public void windowGainedFocus(WindowEvent e){
                if(gameView!=null && !PopupTroChoi.dangMo(frame))gameView.setWindowFocused(true);
                updateCursorVisibility();
            }
            @Override public void windowLostFocus(WindowEvent e){
                if(gameView!=null)gameView.setWindowFocused(false);
                restoreSystemCursor();
            }
        });
        frame.addWindowStateListener(e -> updateCursorVisibility());

        JRootPane root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "toggleFullscreen");
        root.getActionMap().put("toggleFullscreen", new AbstractAction(){
            @Override public void actionPerformed(ActionEvent e){ toggleFullscreen(); }
        });

        frame.setVisible(true);
    }

    /** Chuyển giữa chế độ toàn màn hình và kích thước cửa sổ trước đó. */
    private void toggleFullscreen(){
        GraphicsDevice device=GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if(!fullscreen){
            windowedBounds = frame.getBounds();
            frame.dispose();
            frame.setUndecorated(true);
            frame.setResizable(false);
            if(device.isFullScreenSupported()){
                device.setFullScreenWindow(frame);
            }else{
                frame.setBounds(device.getDefaultConfiguration().getBounds());
            }
            frame.setVisible(true);
            fullscreen = true;
        } else {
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
        if(titleScreen==null){
            titleScreen = new GiaoDienManHinhChinh();
            titleScreen.setExitGameAction(this::shutdown);
            titleScreen.setToggleFullscreenAction(this::toggleFullscreen);
        }
        titleScreen.setFullscreenEnabled(fullscreen);
        titleScreen.showMainMenu();
        frame.setContentPane(titleScreen);
        refreshScreenContent();
        titleScreen.requestFocusInWindow();
        updateCursorVisibility();
    }

    /** Tạo màn chơi mới và gắn hành động thoát ứng dụng. */
    private void showGameScreen(){
        clearGameScreen();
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

    private void updateCursorVisibility(){
        if(!SwingUtilities.isEventDispatchThread()){
            SwingUtilities.invokeLater(this::updateCursorVisibility);
            return;
        }
        if(frame==null)return;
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

    private Cursor getHiddenCursor(){
        if(hiddenCursor==null){
            try{
                BufferedImage image=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
                hiddenCursor=Toolkit.getDefaultToolkit().createCustomCursor(image,new Point(0,0),"hidden");
            }catch(HeadlessException|IndexOutOfBoundsException e){
                System.err.println("Không thể tạo con trỏ ẩn: "+e.getMessage());
                hiddenCursor=Cursor.getDefaultCursor();
            }
        }
        return hiddenCursor;
    }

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
        if(gameStateMonitor!=null) gameStateMonitor.stop();
        if(gameView!=null){
            gameView.stopGameTimer();
            gameView.getPresenter().recordAchievements();
        }
        QuanLyAmThanh.getInstance().stopAll();
        if(frame!=null) frame.dispose();
        System.exit(0);
    }
}
