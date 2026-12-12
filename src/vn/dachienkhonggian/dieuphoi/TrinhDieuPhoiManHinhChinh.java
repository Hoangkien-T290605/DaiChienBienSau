package vn.dachienkhonggian.dieuphoi;

import vn.dachienkhonggian.mohinh.DiemCao;
import vn.dachienkhonggian.luutru.kho.KhoDiemCao;
import vn.dachienkhonggian.giaodien.GiaoDienManHinhChinh;
import java.awt.event.KeyEvent;
import java.util.List;

/** Xử lý lựa chọn menu, điều hướng bàn phím và truy vấn bảng điểm cao. */
public class TrinhDieuPhoiManHinhChinh {
    private GiaoDienManHinhChinh view;
    private KhoDiemCao highScoreRepository;
    
    // Chỉ số mục đang chọn và nhãn được vẽ theo đúng thứ tự này.
    private int selectedOption = 0;
    private final String[] menuOptions = {
        "BẮT ĐẦU",
        "BẢNG XẾP HẠNG",
        "CÀI ĐẶT",
        "BÁCH KHOA BIỂN SÂU",
        "THÀNH TỰU",
        "THOÁT"
    };
    
    // Các cờ được màn hình/điều phối ứng dụng đọc để chuyển trang hoặc thoát.
    private boolean startGame = false;
    private boolean showHighScores = false;
    private boolean showSettings = false;
    private boolean exitGame = false;
    
    /** Tạo lớp truy cập điểm cao dùng chung cho menu. */
    public TrinhDieuPhoiManHinhChinh() {
        this.highScoreRepository = new KhoDiemCao();
    }
    
    /** Gắn view để presenter yêu cầu đổi trang hoặc vẽ lại mục được chọn. */
    public void setView(GiaoDienManHinhChinh view) {
        this.view = view;
    }
    
    /** Chuyển phím điều hướng/xác nhận thành thao tác trên menu. */
    public void onKeyPressed(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_UP:
                navigateUp();
                break;
            case KeyEvent.VK_DOWN:
                navigateDown();
                break;
            case KeyEvent.VK_ENTER:
            case KeyEvent.VK_SPACE:
                selectCurrentOption();
                break;
            case KeyEvent.VK_ESCAPE:
                if (showHighScores || showSettings) {
                    // Trở về menu chính từ trang con.
                    showHighScores = false;
                    showSettings = false;
                    view.showMainMenu();
                }
                break;
        }
    }
    
    /** Chọn mục phía trên trong menu chính, theo vòng. */
    private void navigateUp() {
        if (!showHighScores && !showSettings) {
            selectedOption = (selectedOption - 1 + menuOptions.length) % menuOptions.length;
            view.updateSelectedOption(selectedOption);
        }
    }
    
    /** Chọn mục phía dưới trong menu chính, theo vòng. */
    private void navigateDown() {
        if (!showHighScores && !showSettings) {
            selectedOption = (selectedOption + 1) % menuOptions.length;
            view.updateSelectedOption(selectedOption);
        }
    }
    
    /** Thực thi chức năng của mục menu đang được chọn. */
    private void selectCurrentOption() {
        switch (selectedOption) {
            case 0: // BẮT ĐẦU
                startGame = true;
                break;
            case 1: // BẢNG XẾP HẠNG
                showHighScores = true;
                view.showHighScoresScreen(getHighScores());
                break;
            case 2: // CÀI ĐẶT
                showSettings = true;
                view.showSettingsScreen();
                break;
            case 3:
                view.showReference(false);
                break;
            case 4:
                view.showReference(true);
                break;
            case 5: // THOÁT
                exitGame = true;
                break;
        }
    }

    /** Cập nhật lựa chọn menu do chuột mà không đổi cơ chế bàn phím hiện có. */
    public void selectMenuOption(int index) {
        if (index < 0 || index >= menuOptions.length || showHighScores || showSettings) return;
        selectedOption = index;
        if (view != null) view.updateSelectedOption(index);
    }
    
    /** Lấy tối đa mười điểm cao để hiển thị. */
    private List<DiemCao> getHighScores() {
        return highScoreRepository.getTopHighScores();
    }
    
    // Các phương thức truy xuất trạng thái menu.
    public boolean isStartGame() { return startGame; }
    public boolean isShowHighScores() { return showHighScores; }
    public boolean isShowSettings() { return showSettings; }
    public boolean isExitGame() { return exitGame; }
    public String[] getMenuOptions() { return menuOptions; }
    public int getSelectedOption() { return selectedOption; }
    
    public void resetStartGame() {
        startGame = false;
    }

    public void resetExitGame() {
        exitGame = false;
    }
    
    public void resetStates() {
        showHighScores = false;
        showSettings = false;
        selectedOption = 0;
    }

    public void resetSubScreenStates() {
        showHighScores = false;
        showSettings = false;
        startGame = false;
    }

    public void enterSettingsScreen() {
        showHighScores = false;
        showSettings = true;
    }

    public void enterHighScoresScreen() {
        showHighScores = true;
        showSettings = false;
    }
}
