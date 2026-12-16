package vn.dachienkhonggian.dieuphoi;

import vn.dachienkhonggian.mohinh.DiemCao;
import vn.dachienkhonggian.luutru.kho.KhoDiemCao;
import vn.dachienkhonggian.giaodien.GiaoDienManHinhChinh;
import java.awt.event.KeyEvent;
import java.util.List;

/** Xử lý lựa chọn menu, điều hướng bàn phím và truy vấn bảng điểm cao. */
public class TrinhDieuPhoiManHinhChinh {
    // Giao diện phụ trách vẽ, kho điểm phụ trách đọc dữ liệu xếp hạng.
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
    
    /** Đổi mã phím keyCode thành thao tác điều hướng, xác nhận hoặc quay lại. */
    public void onKeyPressed(int keyCode) {
        // Phím mũi tên đổi mục. Enter và phím cách cùng xác nhận, Escape đóng trang phụ đang mở.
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
        // Chỉ điều hướng trên menu. Cộng độ dài trước khi lấy dư để từ mục đầu quay về mục cuối.
        if (!showHighScores && !showSettings) {
            selectedOption = (selectedOption - 1 + menuOptions.length) % menuOptions.length;
            view.updateSelectedOption(selectedOption);
        }
    }
    
    /** Chọn mục phía dưới trong menu chính, theo vòng. */
    private void navigateDown() {
        // Phép lấy dư đưa chỉ số về 0 sau mục cuối.
        if (!showHighScores && !showSettings) {
            selectedOption = (selectedOption + 1) % menuOptions.length;
            view.updateSelectedOption(selectedOption);
        }
    }
    
    /** Thực thi chức năng của mục menu đang được chọn. */
    private void selectCurrentOption() {
        // Chỉ số khớp với thứ tự nhãn trong menuOptions. Mỗi nhánh bật cờ hoặc mở trang tương ứng.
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

    /** Cập nhật mục được chuột chọn theo chỉ số index để dùng chung thao tác xác nhận với bàn phím. */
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
    /** Cho biết đã có lệnh bắt đầu ván hay chưa. */
    public boolean isStartGame() { return startGame; }
    /** Cho biết trang xếp hạng có đang được chọn không. */
    public boolean isShowHighScores() { return showHighScores; }
    /** Cho biết trang cài đặt có đang được chọn không. */
    public boolean isShowSettings() { return showSettings; }
    /** Cho biết người chơi đã chọn thoát hay chưa. */
    public boolean isExitGame() { return exitGame; }
    /** Trả về mảng nhãn theo đúng thứ tự vẽ các nút. */
    public String[] getMenuOptions() { return menuOptions; }
    /** Trả về chỉ số mục đang được chọn, bắt đầu từ 0. */
    public int getSelectedOption() { return selectedOption; }
    
    /** Xóa yêu cầu vào ván khi cửa sổ đã chuyển sang màn chơi. */
    public void resetStartGame() {
        startGame = false;
    }

    /** Hủy cờ thoát để lần kiểm tra kế tiếp không xử lý lại. */
    public void resetExitGame() {
        exitGame = false;
    }
    
    /** Đặt lại trạng thái điều hướng của menu. */
    public void resetStates() {
        showHighScores = false;
        showSettings = false;
        selectedOption = 0;
    }

    /** Xóa hai cờ trang phụ để phím điều hướng hoạt động trở lại. */
    public void resetSubScreenStates() {
        showHighScores = false;
        showSettings = false;
        startGame = false;
    }

    /** Đánh dấu trang cài đặt đang được chọn. */
    public void enterSettingsScreen() {
        showHighScores = false;
        showSettings = true;
    }

    /** Đánh dấu trang điểm cao đang được chọn. */
    public void enterHighScoresScreen() {
        showHighScores = true;
        showSettings = false;
    }
}
