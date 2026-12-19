// Quản lý cửa sổ, chuyển màn hình và đóng trò chơi.
package vn.daichienbiensau.dieukhien;

import vn.daichienbiensau.giaodien.*;
import vn.daichienbiensau.mohinh.TaiNguyenAnh;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

import javax.swing.*;

public class DieuKhienUngDung {
    private JFrame khung;
    private GiaoDienManHinhChinh manHinhChinh;
    private GiaoDienTroChoi giaoDienTroChoi;
    private Timer boTheoDoiTrangThai;
    private boolean dangDong;
    private boolean toanManHinh = false;
    private Rectangle khungCuaSo;
    private Cursor conTroAn;

    public DieuKhienUngDung() {
        khoiTaoUngDung();
    }

    private void khoiTaoUngDung() {
        caiGiaoDien();
        taoCuaSoChinh();
        QuanLyAmThanh.layBanDungChung().phatNhac(QuanLyAmThanh.AmThanh.NHAC_CHINH);
        hienManHinhChinh();
        batDauTheoDoi();
    }

    private void caiGiaoDien() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
    }

    private void taoCuaSoChinh() {
        khung = new JFrame(CauHinhUngDung.TIEU_DE);
        khung.setIconImage(TaiNguyenAnh.lay("Bieu_tuong_game.png"));
        khung.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        khung.setResizable(true);

        khung.setMinimumSize(new Dimension(960, 540));
        khung.setSize(CauHinhUngDung.CHIEU_RONG_SAN, CauHinhUngDung.CHIEU_CAO_SAN);
        khung.setLocationRelativeTo(null);
        khung.setExtendedState(JFrame.NORMAL);

        khung.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        khung.addWindowListener(
                new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent e) {
                        dong();
                    }
                });
        khung.addWindowFocusListener(
                new WindowAdapter() {
                    @Override
                    public void windowGainedFocus(WindowEvent e) {
                        if (giaoDienTroChoi != null && !HopThoaiTroChoi.dangMo(khung))
                            giaoDienTroChoi.datTrangThaiCuaSo(true);
                        capNhatConTro();
                    }

                    @Override
                    public void windowLostFocus(WindowEvent e) {
                        if (giaoDienTroChoi != null) giaoDienTroChoi.datTrangThaiCuaSo(false);
                        khoiPhucConTro();
                    }
                });
        khung.addWindowStateListener(e -> capNhatConTro());

        JRootPane goc = khung.getRootPane();
        goc.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "toggleFullscreen");
        goc.getActionMap()
                .put(
                        "toggleFullscreen",
                        new AbstractAction() {
                            @Override
                            public void actionPerformed(ActionEvent e) {
                                chuyenToanManHinh();
                            }
                        });

        khung.setVisible(true);
    }

    private void chuyenToanManHinh() {
        GraphicsDevice thietBi =
                GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        if (!toanManHinh) {
            khungCuaSo = khung.getBounds();
            khung.dispose();
            khung.setUndecorated(true);
            khung.setResizable(false);

            if (thietBi.isFullScreenSupported()) {
                thietBi.setFullScreenWindow(khung);
            } else {
                khung.setBounds(thietBi.getDefaultConfiguration().getBounds());
            }
            khung.setVisible(true);
            toanManHinh = true;
        } else {
            if (thietBi.getFullScreenWindow() == khung) thietBi.setFullScreenWindow(null);
            khung.dispose();
            khung.setUndecorated(false);
            khung.setResizable(true);
            khung.setExtendedState(JFrame.NORMAL);
            if (khungCuaSo != null) khung.setBounds(khungCuaSo);
            else {
                khung.setSize(CauHinhUngDung.CHIEU_RONG_SAN, CauHinhUngDung.CHIEU_CAO_SAN);
                khung.setLocationRelativeTo(null);
            }
            khung.setVisible(true);
            toanManHinh = false;
        }
        if (manHinhChinh != null) manHinhChinh.datToanManHinh(toanManHinh);
    }

    private void hienManHinhChinh() {
        donManHinhChoi();

        if (manHinhChinh == null) {
            manHinhChinh = new GiaoDienManHinhChinh();
            manHinhChinh.datLenhThoat(this::dong);
            manHinhChinh.datLenhToanManHinh(this::chuyenToanManHinh);
        }
        manHinhChinh.datToanManHinh(toanManHinh);
        manHinhChinh.hienTrangChinh();

        khung.setContentPane(manHinhChinh);
        lamMoiManHinh();
        manHinhChinh.requestFocusInWindow();
        capNhatConTro();
    }

    private void hienManHinhChoi() {
        donManHinhChoi();

        giaoDienTroChoi = new GiaoDienTroChoi();
        giaoDienTroChoi.datTrangThaiCuaSo(khung.isFocused());
        giaoDienTroChoi.datLenhDoiConTro(this::capNhatConTro);
        khung.setContentPane(giaoDienTroChoi);
        lamMoiManHinh();
        giaoDienTroChoi.requestFocusInWindow();
        capNhatConTro();
        QuanLyAmThanh.layBanDungChung().phatHieuUng(QuanLyAmThanh.AmThanh.BAT_DAU_VAN);
        QuanLyAmThanh.layBanDungChung().phatNhac(QuanLyAmThanh.AmThanh.NHAC_TRONG_VAN);
    }

    private void donManHinhChoi() {
        if (giaoDienTroChoi != null) {
            giaoDienTroChoi.dungDongHo();
            khung.remove(giaoDienTroChoi);
            giaoDienTroChoi = null;
        }
    }

    private void lamMoiManHinh() {
        khung.revalidate();
        khung.repaint();
    }

    private void batDauTheoDoi() {
        boTheoDoiTrangThai =
                new Timer(CauHinhUngDung.CHU_KY_KIEM_TRA_MS, e -> kiemTraChuyenManHinh());
        boTheoDoiTrangThai.start();
    }

    private void kiemTraChuyenManHinh() {
        if (HopThoaiTroChoi.dangMo(khung)) return;
        if (manHinhChinh != null && manHinhChinh.yeuCauChoi()) {
            manHinhChinh.huyYeuCauChoi();
            hienManHinhChoi();
        }
        if (giaoDienTroChoi != null && giaoDienTroChoi.layDieuPhoi().canVeTrangChinh()) {
            giaoDienTroChoi.layDieuPhoi().huyVeTrangChinh();
            hienManHinhChinh();
            QuanLyAmThanh.layBanDungChung().phatNhac(QuanLyAmThanh.AmThanh.NHAC_CHINH);
        }
        capNhatConTro();
    }

    private void capNhatConTro() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::capNhatConTro);
            return;
        }
        if (khung == null) return;

        boolean anConTro =
                giaoDienTroChoi != null
                        && !HopThoaiTroChoi.dangMo(khung)
                        && !giaoDienTroChoi.layDieuPhoi().dangTamDung()
                        && !giaoDienTroChoi.layDieuPhoi().daKetThuc()
                        && !giaoDienTroChoi.layDieuPhoi().canVeTrangChinh()
                        && CauHinhDieuKhien.layBanDungChung().dungChuot()
                        && khung.isFocused()
                        && (khung.getExtendedState() & Frame.ICONIFIED) == 0;
        Cursor conTroCanDung = anConTro ? layConTroAn() : Cursor.getDefaultCursor();
        if (khung.getCursor() != conTroCanDung) khung.setCursor(conTroCanDung);
    }

    private Cursor layConTroAn() {
        if (conTroAn == null) {
            try {
                BufferedImage anh = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                conTroAn =
                        Toolkit.getDefaultToolkit()
                                .createCustomCursor(anh, new Point(0, 0), "hidden");
            } catch (HeadlessException | IndexOutOfBoundsException e) {
                System.err.println("Không thể tạo con trỏ ẩn: " + e.getMessage());
                conTroAn = Cursor.getDefaultCursor();
            }
        }
        return conTroAn;
    }

    private void khoiPhucConTro() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::khoiPhucConTro);
            return;
        }
        if (khung != null && khung.getCursor() != Cursor.getDefaultCursor()) {
            khung.setCursor(Cursor.getDefaultCursor());
        }
    }

    public void batDau() {}

    public void dong() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::dong);
            return;
        }
        if (dangDong) return;

        if (khung != null && HopThoaiTroChoi.dangMo(khung)) return;
        khoiPhucConTro();
        if (khung != null) {
            if (giaoDienTroChoi != null) giaoDienTroChoi.datTrangThaiCuaSo(false);
            if (!HopThoaiTroChoi.xacNhan(
                    khung,
                    "XÁC NHẬN THOÁT",
                    "Bạn có chắc chắn muốn thoát trò chơi?",
                    "THOÁT GAME")) {
                if (giaoDienTroChoi != null) giaoDienTroChoi.datTrangThaiCuaSo(khung.isFocused());
                capNhatConTro();
                return;
            }
        }

        dangDong = true;
        if (boTheoDoiTrangThai != null) boTheoDoiTrangThai.stop();
        if (giaoDienTroChoi != null) giaoDienTroChoi.dungDongHo();

        var troChoi = giaoDienTroChoi == null ? null : giaoDienTroChoi.layDieuPhoi();
        if (khung != null) khung.setVisible(false);
        var amThanh = QuanLyAmThanh.layBanDungChung();
        amThanh.dungTatCa();

        // Chờ ghi thành tựu và đóng âm thanh trước khi thoát.
        Thread.ofPlatform()
                .name("dai-chien-bien-sau-shutdown")
                .daemon(false)
                .start(
                        () -> {
                            try {
                                if (troChoi != null) troChoi.ghiThanhTuu();
                                amThanh.choDong();
                            } finally {
                                System.exit(0);
                            }
                        });

        if (khung != null) khung.dispose();
    }
}
