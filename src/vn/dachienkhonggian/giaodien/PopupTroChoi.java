package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.dieukhien.QuanLyAmThanh;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Hộp thoại chung nằm trong cửa sổ hiện tại và chặn thao tác với màn hình bên dưới. */
public final class PopupTroChoi extends JPanel {
    private static final Color CYAN = new Color(157, 232, 243);
    private final JButton[] buttons;
    private final SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    private int selected;
    private boolean confirmed;

    private PopupTroChoi(String title, String message, String confirmLabel) {
        super(new GridBagLayout());
        setOpaque(false);
        MouseAdapter blocker = new MouseAdapter() {};
        addMouseListener(blocker);
        addMouseMotionListener(blocker);
        addMouseWheelListener(event -> event.consume());

        JPanel card = new JPanel(new GridBagLayout()) {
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

        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.fill = GridBagConstraints.HORIZONTAL;
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(new Font("Dialog", Font.BOLD, 24));
        heading.setForeground(CYAN);
        card.add(heading, row);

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

    /** Dùng chung cho lỗi và thông báo đang chờ người chơi đọc. */
    public static void thongBao(Component owner, String title, String message) {
        show(owner, title, message, null);
    }

    public static boolean xacNhan(Component owner, String title, String message, String confirmLabel) {
        return show(owner, title, message, confirmLabel);
    }

    public static boolean dangMo(RootPaneContainer owner) {
        return owner.getGlassPane() instanceof PopupTroChoi;
    }

    private static boolean show(Component owner, String title, String message, String confirmLabel) {
        JRootPane root = SwingUtilities.getRootPane(owner);
        if (root == null || !root.isShowing() || root.getGlassPane() instanceof PopupTroChoi) return false;

        PopupTroChoi popup = new PopupTroChoi(title, message, confirmLabel);
        Component previousGlass = root.getGlassPane();
        boolean previousGlassVisible = previousGlass.isVisible();
        KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        Component previousFocus = focus.getFocusOwner();
        KeyEventDispatcher keys = popup::handleKey;
        Window window = SwingUtilities.getWindowAncestor(root);
        JDialog dialog = window instanceof JDialog ownedDialog ? ownedDialog : null;
        int closeOperation = dialog == null ? 0 : dialog.getDefaultCloseOperation();
        WindowAdapter closing = new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { popup.loop.exit(); }
        };
        window.addWindowListener(closing);
        if (dialog != null) dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        root.setGlassPane(popup);
        popup.setVisible(true);
        focus.addKeyEventDispatcher(keys);
        SwingUtilities.invokeLater(popup::focusSelected);
        try {
            popup.loop.enter();
            return popup.confirmed;
        } finally {
            window.removeWindowListener(closing);
            if (dialog != null) dialog.setDefaultCloseOperation(closeOperation);
            focus.removeKeyEventDispatcher(keys);
            popup.setVisible(false);
            root.setGlassPane(previousGlass);
            previousGlass.setVisible(previousGlassVisible);
            if (previousFocus != null) previousFocus.requestFocusInWindow();
        }
    }

    private boolean handleKey(KeyEvent event) {
        if (event.getID() == KeyEvent.KEY_PRESSED) {
            switch (event.getKeyCode()) {
                case KeyEvent.VK_TAB -> moveFocus(event.isShiftDown() ? -1 : 1);
                case KeyEvent.VK_LEFT, KeyEvent.VK_UP -> moveFocus(-1);
                case KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN -> moveFocus(1);
                case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> buttons[selected].getModel().setPressed(true);
                default -> { }
            }
        } else if (event.getID() == KeyEvent.KEY_RELEASED) {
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

    private void moveFocus(int offset) {
        buttons[selected].getModel().setPressed(false);
        selected = Math.floorMod(selected + offset, buttons.length);
        focusSelected();
    }

    private void focusSelected() {
        buttons[selected].requestFocusInWindow();
    }

    private void finish(boolean result) {
        QuanLyAmThanh.getInstance().playEffect(QuanLyAmThanh.AmThanh.UI_CLICK);
        confirmed = result;
        loop.exit();
    }

    private JButton button(String label, boolean result) {
        JButton button = new JButton(label) {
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
            @Override public void focusGained(java.awt.event.FocusEvent event) { button.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent event) { button.repaint(); }
        });
        return button;
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(2, 10, 21, 155));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private static Polygon beveled(int width, int height, int cut) {
        int right = width - 2, bottom = height - 2;
        return new Polygon(new int[]{cut, right-cut, right, right, right-cut, cut, 1, 1},
                new int[]{1, 1, cut, bottom-cut, bottom, bottom, bottom-cut, cut}, 8);
    }
}
