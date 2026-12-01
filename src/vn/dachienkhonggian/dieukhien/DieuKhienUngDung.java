package vn.dachienkhonggian.dieukhien;

import vn.dachienkhonggian.giaodien.*;
import vn.dachienkhonggian.mohinh.TaiNguyenAnh;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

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

    /** Thiết lập giao diện và mở màn hình đầu tiên. */
    public DieuKhienUngDung(){ initializeApplication(); }

    /** Khởi tạo look-and-feel, cửa sổ, menu và bộ theo dõi trạng thái. */
    private void initializeApplication(){
        setupLookAndFeel();
        createMainWindow();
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
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter(){
            @Override public void windowClosing(WindowEvent e){shutdown();}
        });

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
        if(!fullscreen){
            windowedBounds = frame.getBounds();
            frame.dispose();
            frame.setUndecorated(true);
            frame.setResizable(false);
            GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
            if(gd.isFullScreenSupported()) gd.setFullScreenWindow(frame);
            else frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            fullscreen = true;
        } else {
            GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
            if(gd.getFullScreenWindow()==frame) gd.setFullScreenWindow(null);
            frame.dispose();
            frame.setUndecorated(false);
            frame.setResizable(true);
            if(windowedBounds!=null) frame.setBounds(windowedBounds);
            else frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setVisible(true);
        }
    }

    /** Dừng màn hình cũ và hiển thị menu chính. */
    private void showTitleScreen(){
        clearCurrentScreen();
        titleScreen = new GiaoDienManHinhChinh();
        titleScreen.setExitGameAction(this::shutdown);
        frame.setContentPane(titleScreen);
        refreshScreenContent();
        titleScreen.requestFocusInWindow();
    }

    /** Tạo màn chơi mới và gắn hành động thoát ứng dụng. */
    private void showGameScreen(){
        clearCurrentScreen();
        gameView = new GiaoDienTroChoi();
        frame.setContentPane(gameView);
        refreshScreenContent();
        gameView.requestFocusInWindow();
    }

    /** Dừng timer của màn hình trước khi gỡ nó khỏi cửa sổ. */
    private void clearCurrentScreen(){
        if(titleScreen!=null){ titleScreen.stopAnimation(); frame.remove(titleScreen); titleScreen=null; }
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
        if(titleScreen!=null && titleScreen.isStartGame()){
            titleScreen.resetStartGame(); showGameScreen();
        }
        if(gameView!=null && gameView.getPresenter().shouldReturnToMenu()){
            gameView.getPresenter().resetReturnToMenu(); showTitleScreen();
        }
    }

    /** Giữ điểm gọi thống nhất cho launcher; giao diện đã khởi chạy trong constructor. */
    public void start(){}

    /** Dừng timer, đóng cửa sổ rồi kết thúc tiến trình. */
    public void shutdown(){
        if(gameStateMonitor!=null) gameStateMonitor.stop();
        if(titleScreen!=null) titleScreen.stopAnimation();
        if(gameView!=null) gameView.stopGameTimer();
        if(frame!=null) frame.dispose();
        System.exit(0);
    }
}
