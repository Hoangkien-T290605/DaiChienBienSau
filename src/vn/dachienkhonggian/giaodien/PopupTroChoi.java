package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.dieukhien.QuanLyAmThanh;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Kế thừa JPanel để đặt thông báo hoặc câu hỏi lên lớp phủ của cửa sổ và chặn thao tác bên dưới. */
public final class PopupTroChoi extends JPanel {
    private static final Color CYAN = new Color(157, 232, 243);
    // Mảng nút theo thứ tự điều hướng. Vòng lặp phụ giữ giao diện phản hồi trong lúc chờ lựa chọn.
    private final JButton[] buttons;
    private final SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    // selected là chỉ số nút đang chọn, confirmed lưu kết quả sau khi đóng.
    private int selected;
    private boolean confirmed;

    /** Tạo khung có tiêu đề title và nội dung message. Nếu thiếu confirmLabel thì chỉ hiện nút OK. */
    private PopupTroChoi(String title, String message, String confirmLabel) {
        super(new GridBagLayout());
        setOpaque(false);
        // Nhận sự kiện chuột trên lớp phủ và tiêu thụ thao tác cuộn để không tác động trang phía dưới.
        MouseAdapter blocker = new MouseAdapter() {};
        addMouseListener(blocker);
        addMouseMotionListener(blocker);
        addMouseWheelListener(event -> event.consume());

        JPanel card = new JPanel(new GridBagLayout()) {
            /** Vẽ nền chuyển sắc và đường viền vát góc của thẻ thông báo trên g. */
            @Override protected void paintComponent(Graphics g) {
                Graphics2D paint = (Graphics2D) g.create();
                paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Polygon outline = beveled(getWidth(), getHeight(), 20);
                paint.setPaint(new GradientPaint(0, 0, new Color(5, 25, 43),
                        0, getHeight(), new Color(12, 57, 76)));
                paint.fill(outline);
                paint.setColor(CYAN);
                paint.setStroke(new BasicStroke(2));
                paint.draw(outline);
                paint.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(28, 34, 25, 34));

        // Xếp tiêu đề, nội dung và hàng nút vào cùng một cột, tăng chỉ số hàng sau mỗi phần.
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.fill = GridBagConstraints.HORIZONTAL;
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(new Font("Dialog", Font.BOLD, 24));
        heading.setForeground(CYAN);
        card.add(heading, row);

        // Dùng vùng chữ chỉ đọc, tự ngắt theo từ khi thông báo quá rộng cho một nhãn.
        JTextArea body = new JTextArea(message);
        body.setFont(new Font("Dialog", Font.PLAIN, 16));
        body.setForeground(Color.WHITE);
        body.setOpaque(false);
        body.setEditable(false);
        body.setFocusable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setColumns(40);
        // Căn giữa thông báo một dòng, cho phép xuống dòng với lỗi dài trong mục điều khiển.
        JLabel line = new JLabel(message, SwingConstants.CENTER);
        line.setFont(body.getFont());
        line.setForeground(body.getForeground());
        row.gridy++;
        row.insets = new Insets(14, 0, 20, 0);
        card.add(line.getPreferredSize().width <= 440 ? line : body, row);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        actions.setOpaque(false);
        // Thông báo chỉ cần OK. Câu hỏi xác nhận có hai nút và đặt lựa chọn ban đầu ở Hủy.
        if (confirmLabel == null) {
            buttons = new JButton[]{button("OK", false)};
        } else {
            buttons = new JButton[]{button(confirmLabel, true), button("HỦY", false)};
            selected = 1;
        }
        for (JButton button : buttons) actions.add(button);
        row.gridy++;
        row.insets = new Insets(0, 0, 0, 0);
        card.add(actions, row);
        add(card);
    }

    /** Hiện tiêu đề title và nội dung message trên cửa sổ chứa owner cho đến khi người chơi đóng thông báo. */
    public static void thongBao(Component owner, String title, String message) {
        show(owner, title, message, null);
    }

    /** Hỏi trên cửa sổ chứa owner với title, message và nhãn confirmLabel, trả true nếu người chơi đồng ý. */
    public static boolean xacNhan(Component owner, String title, String message, String confirmLabel) {
        return show(owner, title, message, confirmLabel);
    }

    /** Kiểm tra lớp phủ của owner có đang là hộp thoại trò chơi hay không. */
    public static boolean dangMo(RootPaneContainer owner) {
        return owner.getGlassPane() instanceof PopupTroChoi;
    }

    /** Hiện title và message trên cửa sổ của owner, trả kết quả nút confirmLabel hoặc false nếu không thể mở. */
    private static boolean show(Component owner, String title, String message, String confirmLabel) {
        JRootPane root = SwingUtilities.getRootPane(owner);
        // Không chồng hai thông báo hoặc gắn vào cửa sổ chưa hiển thị.
        if (root == null || !root.isShowing() || root.getGlassPane() instanceof PopupTroChoi) return false;

        PopupTroChoi popup = new PopupTroChoi(title, message, confirmLabel);
        // Ghi lại lớp phủ, tiêu điểm và cách đóng cửa sổ cũ để khôi phục khi kết thúc.
        Component previousGlass = root.getGlassPane();
        boolean previousGlassVisible = previousGlass.isVisible();
        KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        Component previousFocus = focus.getFocusOwner();
        KeyEventDispatcher keys = popup::handleKey;
        Window window = SwingUtilities.getWindowAncestor(root);
        JDialog dialog = window instanceof JDialog ownedDialog ? ownedDialog : null;
        int closeOperation = dialog == null ? 0 : dialog.getDefaultCloseOperation();
        WindowAdapter closing = new WindowAdapter() {
            /** Thoát vòng chờ nếu event báo cửa sổ chủ đã đóng. */
            @Override public void windowClosed(WindowEvent event) { popup.loop.exit(); }
        };
        window.addWindowListener(closing);
        // Tạm khóa nút đóng của hộp thoại chủ, đặt lớp phủ mới và chuyển phím đến thông báo.
        if (dialog != null) dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        root.setGlassPane(popup);
        popup.setVisible(true);
        focus.addKeyEventDispatcher(keys);
        SwingUtilities.invokeLater(popup::focusSelected);
        try {
            // Vòng lặp phụ vẫn xử lý sự kiện Swing cho tới khi finish hoặc cửa sổ chủ yêu cầu thoát.
            popup.loop.enter();
            return popup.confirmed;
        } finally {
            // Khối finally luôn tháo bộ nghe và phục hồi trạng thái cũ, kể cả khi phát sinh ngoại lệ.
            window.removeWindowListener(closing);
            if (dialog != null) dialog.setDefaultCloseOperation(closeOperation);
            focus.removeKeyEventDispatcher(keys);
            popup.setVisible(false);
            root.setGlassPane(previousGlass);
            previousGlass.setVisible(previousGlassVisible);
            if (previousFocus != null) previousFocus.requestFocusInWindow();
        }
    }

    /** Xử lý phím trong event và luôn trả true để phím không truyền tiếp xuống màn hình game. */
    private boolean handleKey(KeyEvent event) {
        if (event.getID() == KeyEvent.KEY_PRESSED) {
            // Tab và các phím hướng chuyển lựa chọn. Enter hoặc cách chỉ tạo trạng thái nhấn ở bước này.
            switch (event.getKeyCode()) {
                case KeyEvent.VK_TAB -> moveFocus(event.isShiftDown() ? -1 : 1);
                case KeyEvent.VK_LEFT, KeyEvent.VK_UP -> moveFocus(-1);
                case KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN -> moveFocus(1);
                case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> buttons[selected].getModel().setPressed(true);
                default -> { }
            }
        } else if (event.getID() == KeyEvent.KEY_RELEASED) {
            // Khi nhả, Escape hủy, Enter hoặc cách kích hoạt nút nếu trước đó nút ở trạng thái nhấn.
            switch (event.getKeyCode()) {
                case KeyEvent.VK_ESCAPE -> finish(false);
                case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                    if (buttons[selected].getModel().isPressed()) {
                        buttons[selected].getModel().setPressed(false);
                        buttons[selected].doClick(0);
                    }
                }
                default -> { }
            }
        }
        return true;
    }

    /** Dịch lựa chọn offset vị trí, dùng phần dư không âm để đi vòng qua hai đầu mảng. */
    private void moveFocus(int offset) {
        buttons[selected].getModel().setPressed(false);
        selected = Math.floorMod(selected + offset, buttons.length);
        focusSelected();
    }

    /** Yêu cầu Swing chuyển quyền nhận phím tới nút đang chọn. */
    private void focusSelected() {
        buttons[selected].requestFocusInWindow();
    }

    /** Phát tiếng nhấn, lưu quyết định result rồi kết thúc vòng chờ để trả điều khiển cho nơi gọi. */
    private void finish(boolean result) {
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.UI_CLICK);
        confirmed = result;
        loop.exit();
    }

    /** Trả về nút mang nhãn label và kết thúc hộp thoại với giá trị result khi được chọn. */
    private JButton button(String label, boolean result) {
        JButton button = new JButton(label) {
            /** Vẽ nút trên g theo trạng thái nhấn, trỏ chuột và tiêu điểm trước khi Swing vẽ chữ. */
            @Override protected void paintComponent(Graphics g) {
                Graphics2D paint = (Graphics2D) g.create();
                paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Polygon outline = beveled(getWidth(), getHeight(), 12);
                ButtonModel model = getModel();
                paint.setColor(model.isPressed() ? new Color(8, 37, 57)
                        : model.isRollover() || hasFocus() ? new Color(23, 89, 104) : new Color(12, 57, 76));
                paint.fill(outline);
                paint.setColor(hasFocus() ? CYAN.brighter() : CYAN);
                paint.setStroke(new BasicStroke(hasFocus() ? 2 : 1));
                paint.draw(outline);
                paint.dispose();
                super.paintComponent(g);
            }
        };
        // Tắt nền, viền và dấu tiêu điểm mặc định vì các phần đó đã được vẽ riêng.
        button.setUI(new BasicButtonUI());
        button.setFont(new Font("Dialog", Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setPreferredSize(new Dimension(150, 44));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> finish(result));
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            /** Vẽ lại viền khi event báo nút nhận tiêu điểm. */
            @Override public void focusGained(java.awt.event.FocusEvent event) { button.repaint(); }
            /** Vẽ lại viền khi event báo nút mất tiêu điểm. */
            @Override public void focusLost(java.awt.event.FocusEvent event) { button.repaint(); }
        });
        return button;
    }

    /** Phủ màu bán trong suốt lên g để làm tối màn hình phía sau hộp thoại. */
    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(2, 10, 21, 155));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    /** Trả về đa giác tám đỉnh trong khung width × height, vát mỗi góc một khoảng cut. */
    private static Polygon beveled(int width, int height, int cut) {
        int right = width - 2, bottom = height - 2;
        return new Polygon(new int[]{cut, right-cut, right, right, right-cut, cut, 1, 1},
                new int[]{1, 1, cut, bottom-cut, bottom, bottom, bottom-cut, cut}, 8);
    }
}
