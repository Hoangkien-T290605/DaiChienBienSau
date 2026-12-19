// Nhận tên người chơi để ghi điểm cao.
package vn.daichienbiensau.giaodien;

import java.awt.*;

import javax.swing.*;

public class HopThoaiNhapTen extends JDialog {
    private static final Color MAU_BIEN = new Color(4, 21, 38);
    private static final Color XANH_NGOC = new Color(157, 232, 243);
    private String tenNguoiChoi = null;
    private JTextField oNhapTen;
    private boolean daGui = false;

    public HopThoaiNhapTen(JFrame cha, int diem, int capDo) {
        super(cha, "Chúc mừng! Điểm cao mới", true);

        setResizable(false);
        getContentPane().setBackground(MAU_BIEN);
        taoThanhPhan();
        sapXep(diem, capDo);
        ganSuKien();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(cha);
    }

    private void taoThanhPhan() {
        oNhapTen = new JTextField(20);
        oNhapTen.setFont(new Font("Arial", Font.PLAIN, 16));
        oNhapTen.setBackground(new Color(12, 44, 65));
        oNhapTen.setForeground(Color.WHITE);
        oNhapTen.setCaretColor(Color.WHITE);
        oNhapTen.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(XANH_NGOC),
                        BorderFactory.createEmptyBorder(5, 8, 5, 8)));
    }

    private void sapXep(int diem, int capDo) {
        setLayout(new BorderLayout());

        JPanel bangTren = new JPanel();
        bangTren.setBackground(MAU_BIEN);
        bangTren.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        JLabel nhanThongBao = new JLabel("CHÚC MỪNG!");
        nhanThongBao.setForeground(XANH_NGOC);
        nhanThongBao.setFont(new Font("Arial", Font.BOLD, 24));
        bangTren.add(nhanThongBao);

        JPanel bangGiua = new JPanel(new GridLayout(2, 1, 0, 8));
        bangGiua.setBackground(MAU_BIEN);
        bangGiua.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));

        JLabel nhanThongTin =
                new JLabel(
                        String.format("%,d điểm  •  Cấp %d", diem, capDo), SwingConstants.CENTER);
        nhanThongTin.setForeground(Color.WHITE);
        nhanThongTin.setFont(new Font("Arial", Font.BOLD, 16));

        JPanel bangNhap = new JPanel(new FlowLayout());
        bangNhap.setBackground(MAU_BIEN);
        JLabel nhanTen = new JLabel("Nhập tên của bạn: ");
        nhanTen.setForeground(Color.WHITE);
        nhanTen.setFont(new Font("Arial", Font.PLAIN, 14));
        bangNhap.add(nhanTen);
        bangNhap.add(oNhapTen);

        bangGiua.add(nhanThongTin);
        bangGiua.add(bangNhap);

        JPanel bangDuoi = new JPanel();
        bangDuoi.setBackground(MAU_BIEN);
        bangDuoi.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JButton nutGui = new JButton("Lưu điểm");
        JButton nutHuy = new JButton("Hủy");

        dinhDangNut(nutGui, new Color(18, 91, 111));
        dinhDangNut(nutHuy, new Color(12, 44, 65));

        getRootPane().setDefaultButton(nutGui);

        nutGui.addActionListener(e -> guiTen());
        nutHuy.addActionListener(e -> dispose());

        bangDuoi.add(nutGui);
        bangDuoi.add(nutHuy);

        add(bangTren, BorderLayout.NORTH);
        add(bangGiua, BorderLayout.CENTER);
        add(bangDuoi, BorderLayout.SOUTH);
    }

    private void dinhDangNut(JButton nut, Color mauVe) {
        nut.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        nut.setBackground(mauVe);
        nut.setForeground(Color.WHITE);
        nut.setFont(new Font("Arial", Font.BOLD, 14));
        nut.setRolloverEnabled(true);

        nut.getModel()
                .addChangeListener(
                        e ->
                                nut.setBackground(
                                        nut.getModel().isPressed()
                                                ? mauVe.darker()
                                                : nut.getModel().isRollover()
                                                        ? mauVe.brighter()
                                                        : mauVe));
        nut.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(XANH_NGOC),
                        BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        nut.addFocusListener(
                new java.awt.event.FocusAdapter() {
                    @Override
                    public void focusGained(java.awt.event.FocusEvent e) {
                        capNhatVien();
                    }

                    @Override
                    public void focusLost(java.awt.event.FocusEvent e) {
                        capNhatVien();
                    }

                    private void capNhatVien() {
                        Color duongVien = nut.hasFocus() ? new Color(255, 220, 140) : XANH_NGOC;
                        nut.setBorder(
                                BorderFactory.createCompoundBorder(
                                        BorderFactory.createLineBorder(duongVien, 2),
                                        BorderFactory.createEmptyBorder(6, 13, 6, 13)));
                    }
                });
    }

    private void ganSuKien() {
        oNhapTen.addActionListener(e -> guiTen());

        addWindowListener(
                new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowOpened(java.awt.event.WindowEvent e) {
                        oNhapTen.requestFocusInWindow();
                    }
                });
    }

    private void guiTen() {
        String ten = oNhapTen.getText().trim();

        if (!ten.isEmpty() && ten.length() <= 20) {
            tenNguoiChoi = ten;
            daGui = true;
            dispose();
        } else {
            String noiDung =
                    ten.isEmpty() ? "Vui lòng nhập tên hợp lệ" : "Tên không được vượt quá 20 ký tự";

            HopThoaiTroChoi.thongBao(this, "Lỗi", noiDung);
            oNhapTen.requestFocusInWindow();
        }
    }

    public String layTenNguoiChoi() {
        return tenNguoiChoi;
    }

    public boolean daGuiTen() {
        return daGui;
    }
}
