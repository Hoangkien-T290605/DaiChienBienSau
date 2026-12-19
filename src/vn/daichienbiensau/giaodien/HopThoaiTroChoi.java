// Hiện thông báo và nhận lựa chọn xác nhận của người chơi.
package vn.daichienbiensau.giaodien;

import vn.daichienbiensau.dieukhien.QuanLyAmThanh;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;

public final class HopThoaiTroChoi extends JPanel {
    private static final Color XANH_NGOC = new Color(157, 232, 243);

    private final JButton[] cacNut;
    // Vẫn cho phép vẽ cửa sổ trong lúc chờ người chơi trả lời.
    private final SecondaryLoop vongLap =
            Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    private int daChon;
    private boolean daXacNhan;

    private HopThoaiTroChoi(String tieuDe, String noiDung, String nhanXacNhan) {
        super(new GridBagLayout());
        setOpaque(false);

        MouseAdapter lopChan = new MouseAdapter() {};
        addMouseListener(lopChan);
        addMouseMotionListener(lopChan);
        addMouseWheelListener(suKien -> suKien.consume());

        JPanel theHienThi =
                new JPanel(new GridBagLayout()) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D paint = (Graphics2D) g.create();
                        paint.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        Polygon duongVien = vatGoc(getWidth(), getHeight(), 20);
                        paint.setPaint(
                                new GradientPaint(
                                        0,
                                        0,
                                        new Color(5, 25, 43),
                                        0,
                                        getHeight(),
                                        new Color(12, 57, 76)));
                        paint.fill(duongVien);
                        paint.setColor(XANH_NGOC);
                        paint.setStroke(new BasicStroke(2));
                        paint.draw(duongVien);
                        paint.dispose();
                        super.paintComponent(g);
                    }
                };
        theHienThi.setOpaque(false);
        theHienThi.setBorder(BorderFactory.createEmptyBorder(28, 34, 25, 34));

        GridBagConstraints hang = new GridBagConstraints();
        hang.gridx = 0;
        hang.gridy = 0;
        hang.fill = GridBagConstraints.HORIZONTAL;
        JLabel tieuDeChinh = new JLabel(tieuDe, SwingConstants.CENTER);
        tieuDeChinh.setFont(new Font("Dialog", Font.BOLD, 24));
        tieuDeChinh.setForeground(XANH_NGOC);
        theHienThi.add(tieuDeChinh, hang);

        JTextArea than = new JTextArea(noiDung);
        than.setFont(new Font("Dialog", Font.PLAIN, 16));
        than.setForeground(Color.WHITE);
        than.setOpaque(false);
        than.setEditable(false);
        than.setFocusable(false);
        than.setLineWrap(true);
        than.setWrapStyleWord(true);
        than.setColumns(40);

        JLabel dong = new JLabel(noiDung, SwingConstants.CENTER);
        dong.setFont(than.getFont());
        dong.setForeground(than.getForeground());
        hang.gridy++;
        hang.insets = new Insets(14, 0, 20, 0);
        theHienThi.add(dong.getPreferredSize().width <= 440 ? dong : than, hang);

        JPanel cacLenh = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        cacLenh.setOpaque(false);

        if (nhanXacNhan == null) {
            cacNut = new JButton[] {nut("OK", false)};
        } else {
            cacNut = new JButton[] {nut(nhanXacNhan, true), nut("HỦY", false)};
            daChon = 1;
        }
        for (JButton nut : cacNut) cacLenh.add(nut);
        hang.gridy++;
        hang.insets = new Insets(0, 0, 0, 0);
        theHienThi.add(cacLenh, hang);
        add(theHienThi);
    }

    public static void thongBao(Component cuaSoCha, String tieuDe, String noiDung) {
        hien(cuaSoCha, tieuDe, noiDung, null);
    }

    public static boolean xacNhan(
            Component cuaSoCha, String tieuDe, String noiDung, String nhanXacNhan) {
        return hien(cuaSoCha, tieuDe, noiDung, nhanXacNhan);
    }

    public static boolean dangMo(RootPaneContainer cuaSoCha) {
        return cuaSoCha.getGlassPane() instanceof HopThoaiTroChoi;
    }

    private static boolean hien(
            Component cuaSoCha, String tieuDe, String noiDung, String nhanXacNhan) {
        JRootPane goc = SwingUtilities.getRootPane(cuaSoCha);

        if (goc == null || !goc.isShowing() || goc.getGlassPane() instanceof HopThoaiTroChoi)
            return false;

        HopThoaiTroChoi hopThoai = new HopThoaiTroChoi(tieuDe, noiDung, nhanXacNhan);

        Component lopCu = goc.getGlassPane();
        boolean daHienLopCu = lopCu.isVisible();
        KeyboardFocusManager tieuDiem = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        Component tieuDiemCu = tieuDiem.getFocusOwner();
        KeyEventDispatcher cacPhim = hopThoai::xuLyNut;
        Window cuaSoHienTai = SwingUtilities.getWindowAncestor(goc);
        JDialog cuaSoThoai = cuaSoHienTai instanceof JDialog hopThoaiCon ? hopThoaiCon : null;
        int cachDong = cuaSoThoai == null ? 0 : cuaSoThoai.getDefaultCloseOperation();
        WindowAdapter dangDongCuaSo =
                new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent suKien) {
                        hopThoai.vongLap.exit();
                    }
                };
        cuaSoHienTai.addWindowListener(dangDongCuaSo);

        if (cuaSoThoai != null)
            cuaSoThoai.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        goc.setGlassPane(hopThoai);
        hopThoai.setVisible(true);
        tieuDiem.addKeyEventDispatcher(cacPhim);
        SwingUtilities.invokeLater(hopThoai::chonNutHienTai);
        try {
            hopThoai.vongLap.enter();
            return hopThoai.daXacNhan;
        } finally {
            cuaSoHienTai.removeWindowListener(dangDongCuaSo);
            if (cuaSoThoai != null) cuaSoThoai.setDefaultCloseOperation(cachDong);
            tieuDiem.removeKeyEventDispatcher(cacPhim);
            hopThoai.setVisible(false);
            goc.setGlassPane(lopCu);
            lopCu.setVisible(daHienLopCu);
            if (tieuDiemCu != null) tieuDiemCu.requestFocusInWindow();
        }
    }

    private boolean xuLyNut(KeyEvent suKien) {
        if (suKien.getID() == KeyEvent.KEY_PRESSED) {
            switch (suKien.getKeyCode()) {
                case KeyEvent.VK_TAB -> doiTieuDiem(suKien.isShiftDown() ? -1 : 1);
                case KeyEvent.VK_LEFT, KeyEvent.VK_UP -> doiTieuDiem(-1);
                case KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN -> doiTieuDiem(1);
                case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE ->
                        cacNut[daChon].getModel().setPressed(true);
                default -> {}
            }
        } else if (suKien.getID() == KeyEvent.KEY_RELEASED) {
            switch (suKien.getKeyCode()) {
                case KeyEvent.VK_ESCAPE -> hoanTat(false);
                case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                    if (cacNut[daChon].getModel().isPressed()) {
                        cacNut[daChon].getModel().setPressed(false);
                        cacNut[daChon].doClick(0);
                    }
                }
                default -> {}
            }
        }
        return true;
    }

    private void doiTieuDiem(int doLech) {
        cacNut[daChon].getModel().setPressed(false);
        daChon = Math.floorMod(daChon + doLech, cacNut.length);
        chonNutHienTai();
    }

    private void chonNutHienTai() {
        cacNut[daChon].requestFocusInWindow();
    }

    private void hoanTat(boolean ketQua) {
        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.NHAN_NUT);
        daXacNhan = ketQua;
        vongLap.exit();
    }

    private JButton nut(String nhan, boolean ketQua) {
        JButton nut =
                new JButton(nhan) {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D paint = (Graphics2D) g.create();
                        paint.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        Polygon duongVien = vatGoc(getWidth(), getHeight(), 12);
                        ButtonModel moHinh = getModel();
                        paint.setColor(
                                moHinh.isPressed()
                                        ? new Color(8, 37, 57)
                                        : moHinh.isRollover() || hasFocus()
                                                ? new Color(23, 89, 104)
                                                : new Color(12, 57, 76));
                        paint.fill(duongVien);
                        paint.setColor(hasFocus() ? XANH_NGOC.brighter() : XANH_NGOC);
                        paint.setStroke(new BasicStroke(hasFocus() ? 2 : 1));
                        paint.draw(duongVien);
                        paint.dispose();
                        super.paintComponent(g);
                    }
                };

        nut.setUI(new BasicButtonUI());
        nut.setFont(new Font("Dialog", Font.BOLD, 15));
        nut.setForeground(Color.WHITE);
        nut.setPreferredSize(new Dimension(150, 44));
        nut.setContentAreaFilled(false);
        nut.setBorderPainted(false);
        nut.setFocusPainted(false);
        nut.setRolloverEnabled(true);
        nut.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        nut.addActionListener(suKien -> hoanTat(ketQua));
        nut.addFocusListener(
                new java.awt.event.FocusAdapter() {
                    @Override
                    public void focusGained(java.awt.event.FocusEvent suKien) {
                        nut.repaint();
                    }

                    @Override
                    public void focusLost(java.awt.event.FocusEvent suKien) {
                        nut.repaint();
                    }
                });
        return nut;
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(new Color(2, 10, 21, 155));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    private static Polygon vatGoc(int chieuRong, int chieuCao, int doCat) {
        int phai = chieuRong - 2, day = chieuCao - 2;
        return new Polygon(
                new int[] {doCat, phai - doCat, phai, phai, phai - doCat, doCat, 1, 1},
                new int[] {1, 1, doCat, day - doCat, day, day, day - doCat, doCat},
                8);
    }
}
