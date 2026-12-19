// Vẽ màn hình chính, bảng điểm, cài đặt và thành tựu.
package vn.daichienbiensau.giaodien;

import vn.daichienbiensau.dieukhien.CauHinhDieuKhien;
import vn.daichienbiensau.dieuphoi.TrinhDieuPhoiManHinhChinh;
import vn.daichienbiensau.mohinh.DiemCao;
import vn.daichienbiensau.mohinh.TaiNguyenAnh;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.*;

public class GiaoDienManHinhChinh extends JPanel implements KeyListener {
    private TrinhDieuPhoiManHinhChinh dieuPhoi;
    private boolean dangHienTrangChinh = true,
            dangHienBangDiem = false,
            dangHienCaiDat = false,
            dangHienDieuKhien = false;
    private List<DiemCao> bangDiem;
    private final BufferedImage nenChinh = TaiNguyenAnh.lay("Backgroud_Modau.png");
    private int mucTroChuot = -1;
    private int mucDangNhan = -1;
    private int mucChoChon = -1;
    private Runnable khiThoat;
    private Runnable khiDoiToanManHinh;
    private boolean daBatToanManHinh;
    private int choGanPhim = -1;

    private boolean dangHienBachKhoa, dangHienThanhTuu;
    private final BachKhoaBienSau bachKhoa = new BachKhoaBienSau();
    private int mucTraCuuTro = -1, mucTraCuuNhan = -1;
    private boolean dangKeo;

    private vn.daichienbiensau.luutru.kho.KhoThanhTuu.TienTrinh thanhTuu;
    private static final int RONG = 1280, CAO = 720;
    private static final int KHUNG_X = 420, KHUNG_Y = 300;
    private static final int RONG_NUT = 440, CAO_NUT = 54, BUOC_NUT = 66;
    private static final Color XANH_TRANG_CHINH = new Color(118, 232, 221);
    private static final Color VIEN_TRANG_CHINH = new Color(82, 160, 177);
    private static final Rectangle NUT_QUAY_LAI = new Rectangle(495, 616, 290, 48);
    private static final int LENH_QUAY_LAI = BachKhoaBienSau.CAC_THE.size();

    private static final CauHinhDieuKhien.ChatLuong[] CAC_MUC_CHAT_LUONG =
            CauHinhDieuKhien.ChatLuong.values();

    public GiaoDienManHinhChinh() {
        taoGiaoDien();
        dieuPhoi = new TrinhDieuPhoiManHinhChinh();
        dieuPhoi.datGiaoDien(this);
    }

    private void taoGiaoDien() {
        setPreferredSize(new Dimension(RONG, CAO));
        setBackground(new Color(2, 12, 42));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent e) {
                        requestFocusInWindow();
                        int[] diemChuot = doiToaDo(e.getX(), e.getY());
                        if (diemChuot == null) return;

                        if (dangHienDieuKhien && choGanPhim == 10) {
                            String xungDot =
                                    CauHinhDieuKhien.layBanDungChung()
                                            .ganNutChuotBan(e.getButton());
                            if (xungDot == null) {
                                phatTiengNhan();
                                CauHinhDieuKhien.layBanDungChung().luu();
                                choGanPhim = -1;
                                repaint();
                            } else {
                                hienLoiGanPhim(xungDot);
                            }
                            e.consume();
                            return;
                        }

                        if (dangHienCaiDat) {
                            xuLyNhanCaiDat(diemChuot[0], diemChuot[1]);
                            return;
                        }
                        if (dangHienDieuKhien) {
                            xuLyNhanDieuKhien(diemChuot[0], diemChuot[1]);
                            return;
                        }

                        if (dangHienBachKhoa) {
                            if (e.getButton() != MouseEvent.BUTTON1) return;
                            mucTraCuuNhan = lenhTraCuu(diemChuot);
                            dangKeo =
                                    !dangHienThanhTuu
                                            && bachKhoa.thuocThanhCuon(diemChuot[0], diemChuot[1]);
                            if (dangKeo) {
                                bachKhoa.datThanhCuon(diemChuot[1]);
                            }
                            repaint();
                            return;
                        }
                        if (!dangHienTrangChinh) return;

                        for (int i = 0; i < dieuPhoi.layCacLuaChon().length; i++) {
                            if (khungLuaChon(i).contains(diemChuot[0], diemChuot[1])) {
                                mucChoChon = i;
                                mucDangNhan = i;
                                dieuPhoi.chonMuc(i);
                                repaint();
                                return;
                            }
                        }
                    }

                    @Override
                    public void mouseReleased(MouseEvent e) {
                        if (dangHienBachKhoa && e.getButton() == MouseEvent.BUTTON1) {
                            int xuong = mucTraCuuNhan;
                            mucTraCuuNhan = -1;
                            dangKeo = false;

                            int len = lenhTraCuu(doiToaDo(e.getX(), e.getY()));
                            if (xuong >= 0 && xuong == len) {
                                phatTiengNhan();
                                if (len == LENH_QUAY_LAI) hienTrangChinh();
                                else bachKhoa.chon(len);
                            }
                            repaint();
                            return;
                        }
                        int luaChon = mucChoChon;
                        mucChoChon = -1;
                        mucDangNhan = -1;
                        repaint();
                        int[] diemChuot = doiToaDo(e.getX(), e.getY());

                        if (luaChon >= 0
                                && diemChuot != null
                                && khungLuaChon(luaChon).contains(diemChuot[0], diemChuot[1])) {
                            phatTiengNhan();
                            xuLyPhim(KeyEvent.VK_ENTER);
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        if (dangHienBachKhoa) {
                            mucTraCuuTro = -1;
                            setCursor(Cursor.getDefaultCursor());
                            repaint();
                        }
                    }
                });
        addMouseMotionListener(
                new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        int[] diemChuot = doiToaDo(e.getX(), e.getY());
                        if (dangHienBachKhoa) {
                            int keTiep = lenhTraCuu(diemChuot);
                            if (keTiep != mucTraCuuTro) {
                                mucTraCuuTro = keTiep;
                                setCursor(
                                        Cursor.getPredefinedCursor(
                                                keTiep >= 0
                                                        ? Cursor.HAND_CURSOR
                                                        : Cursor.DEFAULT_CURSOR));
                                repaint();
                            }
                            return;
                        }
                        int keTiep = -1;

                        if (diemChuot != null && dangHienTrangChinh) {
                            for (int i = 0; i < dieuPhoi.layCacLuaChon().length; i++)
                                if (khungLuaChon(i).contains(diemChuot[0], diemChuot[1])) {
                                    keTiep = i;
                                    break;
                                }
                        }
                        if (keTiep != mucTroChuot) {
                            mucTroChuot = keTiep;
                            setCursor(
                                    Cursor.getPredefinedCursor(
                                            keTiep >= 0
                                                    ? Cursor.HAND_CURSOR
                                                    : Cursor.DEFAULT_CURSOR));
                            repaint();
                        }
                    }

                    @Override
                    public void mouseDragged(MouseEvent e) {
                        if (!dangHienBachKhoa || !dangKeo) return;
                        int[] diemChuot = doiToaDo(e.getX(), e.getY());
                        if (diemChuot != null) {
                            bachKhoa.datThanhCuon(diemChuot[1]);
                            repaint();
                        }
                    }
                });

        addMouseWheelListener(
                e -> {
                    if (!dangHienBachKhoa || dangHienThanhTuu) return;
                    int[] diemChuot = doiToaDo(e.getX(), e.getY());
                    if (diemChuot != null && bachKhoa.chua(diemChuot[0], diemChuot[1])) {
                        bachKhoa.cuonThem((int) Math.round(e.getPreciseWheelRotation() * 66));
                        repaint();
                    }
                });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        veNenPhu(g2, getWidth(), getHeight());

        double tyLe = Math.min(getWidth() / (double) RONG, getHeight() / (double) CAO);
        int ox = (int) ((getWidth() - RONG * tyLe) / 2),
                oy = (int) ((getHeight() - CAO * tyLe) / 2);
        g2.translate(ox, oy);
        g2.scale(tyLe, tyLe);
        veDaiDuong(g2);

        if (dangHienTrangChinh) veTrangChinh(g2);
        else if (dangHienBangDiem) veBangDiem(g2);
        else if (dangHienCaiDat) veCaiDat(g2);
        else if (dangHienDieuKhien) veDieuKhien(g2);
        else if (dangHienBachKhoa) veTraCuu(g2);
        g2.dispose();
    }

    private void veDaiDuong(Graphics2D g) {
        g.setColor(new Color(0, 12, 40, 38));
        g.fillRect(0, 0, RONG, CAO);
    }

    private void veNenPhu(Graphics2D g, int chieuRong, int chieuCao) {
        if (chieuRong <= 0 || chieuCao <= 0) return;

        double tyLe =
                Math.max(
                        chieuRong / (double) nenChinh.getWidth(),
                        chieuCao / (double) nenChinh.getHeight());
        int rongAnh = (int) Math.ceil(nenChinh.getWidth() * tyLe);
        int caoAnh = (int) Math.ceil(nenChinh.getHeight() * tyLe);
        g.drawImage(
                nenChinh,
                (chieuRong - rongAnh) / 2,
                (chieuCao - caoAnh) / 2,
                rongAnh,
                caoAnh,
                null);
    }

    private void veTrangChinh(Graphics2D g) {
        String[] danhSachLuaChon = dieuPhoi.layCacLuaChon();

        int daChon = dieuPhoi.layMucDaChon();
        for (int i = 0; i < danhSachLuaChon.length; i++) {
            veNutChinh(
                    g,
                    i,
                    khungLuaChon(i),
                    danhSachLuaChon[i],
                    i == daChon,
                    i == mucTroChuot,
                    i == mucDangNhan);
        }
    }

    private void veNutChinh(
            Graphics2D g,
            int chiSo,
            Rectangle vungVaCham,
            String nhan,
            boolean daChon,
            boolean dangTro,
            boolean dangNhan) {
        Graphics2D nut = (Graphics2D) g.create();

        if (dangNhan) nut.translate(0, 2);
        boolean dangBat = daChon || dangTro;
        boolean chinh = chiSo == 0;
        Shape bong = hinhNut(vungVaCham);

        nut.setColor(new Color(1, 12, 27, 180));
        nut.fill(
                hinhNut(
                        new Rectangle(
                                vungVaCham.x,
                                vungVaCham.y + 4,
                                vungVaCham.width,
                                vungVaCham.height)));
        Color dinh =
                chinh
                        ? (dangBat ? new Color(31, 124, 132) : new Color(22, 96, 108))
                        : (dangBat ? new Color(19, 68, 91) : new Color(12, 44, 65));
        Color day = chinh ? new Color(10, 59, 76) : new Color(5, 25, 43);
        nut.setPaint(
                new GradientPaint(0, vungVaCham.y, dinh, 0, vungVaCham.y + vungVaCham.height, day));
        nut.fill(bong);
        nut.setColor(dangBat || chinh ? XANH_TRANG_CHINH : VIEN_TRANG_CHINH);
        nut.setStroke(new BasicStroke(dangBat ? 2f : 1f));
        nut.draw(bong);
        if (daChon) nut.fillRoundRect(vungVaCham.x + 19, vungVaCham.y + 17, 4, 20, 4, 4);
        if (dangNhan) {
            nut.setColor(new Color(255, 255, 255, 28));
            nut.fill(bong);
        }
        nut.setColor(new Color(239, 252, 253));
        nut.setFont(new Font("Dialog", Font.BOLD, chinh ? 21 : 18));

        FontMetrics kichThuocChu = nut.getFontMetrics();
        int chanChu =
                vungVaCham.y
                        + (vungVaCham.height - kichThuocChu.getHeight()) / 2
                        + kichThuocChu.getAscent();
        nut.drawString(
                nhan,
                vungVaCham.x + (vungVaCham.width - kichThuocChu.stringWidth(nhan)) / 2,
                chanChu);
        nut.dispose();
    }

    private Shape hinhNut(Rectangle vungVaCham) {
        int c = 18;
        Path2D hinh = new Path2D.Double();
        hinh.moveTo(vungVaCham.x + c, vungVaCham.y);
        hinh.lineTo(vungVaCham.x + vungVaCham.width - c, vungVaCham.y);
        hinh.lineTo(vungVaCham.x + vungVaCham.width, vungVaCham.y + c);
        hinh.lineTo(vungVaCham.x + vungVaCham.width, vungVaCham.y + vungVaCham.height - c);
        hinh.lineTo(vungVaCham.x + vungVaCham.width - c, vungVaCham.y + vungVaCham.height);
        hinh.lineTo(vungVaCham.x + c, vungVaCham.y + vungVaCham.height);
        hinh.lineTo(vungVaCham.x, vungVaCham.y + vungVaCham.height - c);
        hinh.lineTo(vungVaCham.x, vungVaCham.y + c);
        hinh.closePath();
        return hinh;
    }

    private Rectangle khungLuaChon(int chiSo) {
        return new Rectangle(KHUNG_X, KHUNG_Y + chiSo * BUOC_NUT, RONG_NUT, CAO_NUT);
    }

    private int[] doiToaDo(int mx, int my) {
        double tyLe = Math.min(getWidth() / (double) RONG, getHeight() / (double) CAO);
        if (tyLe <= 0) return null;

        int ox = (int) ((getWidth() - RONG * tyLe) / 2),
                oy = (int) ((getHeight() - CAO * tyLe) / 2);
        if (mx < ox || my < oy || mx >= ox + RONG * tyLe || my >= oy + CAO * tyLe) return null;
        return new int[] {(int) ((mx - ox) / tyLe), (int) ((my - oy) / tyLe)};
    }

    private void canGiua(Graphics2D g, String s, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, cx - fm.stringWidth(s) / 2, y);
    }

    private void veBangDiem(Graphics2D g) {
        veTieuDePhu(g, "BẢNG XẾP HẠNG", 42, 82);
        bang(g, 220, 115, 840, 470);
        g.setColor(new Color(130, 225, 255));
        g.setFont(new Font("Dialog", Font.BOLD, 15));
        g.drawString("HẠNG", 255, 155);
        g.drawString("NGƯỜI CHƠI", 350, 155);
        g.drawString("ĐIỂM", 650, 155);
        g.drawString("CẤP", 800, 155);
        g.drawString("NGÀY", 900, 155);

        if (bangDiem != null && !bangDiem.isEmpty()) {
            for (int i = 0; i < bangDiem.size() && i < 10; i++) {
                DiemCao s = bangDiem.get(i);
                int y = 190 + i * 34;
                if (i % 2 == 0) {
                    g.setColor(new Color(20, 55, 95, 150));
                    g.fillRoundRect(240, y - 22, 800, 29, 12, 12);
                }
                g.setColor(i == 0 ? new Color(255, 220, 95) : Color.WHITE);
                g.setFont(new Font("Dialog", Font.BOLD, 14));
                g.drawString("#" + (i + 1), 255, y);
                g.drawString(s.layTenNguoiChoi(), 350, y);
                g.drawString(String.format("%,d", s.layDiem()), 650, y);
                g.drawString("" + s.layCapDatDuoc(), 800, y);
                g.drawString(s.dinhDangNgay(), 900, y);
            }
        } else {
            g.setColor(Color.LIGHT_GRAY);
            g.setFont(new Font("Dialog", Font.PLAIN, 19));
            canGiua(g, "Chưa có điểm nào được ghi nhận", RONG / 2, 350);
        }
        g.setColor(new Color(130, 225, 255));
        g.setFont(new Font("Dialog", Font.BOLD, 14));
        bang(g, 485, 597, 310, 34);
        g.setColor(new Color(190, 240, 255));
        canGiua(g, "ESC để quay lại menu chính", RONG / 2, 620);
    }

    private void veCaiDat(Graphics2D g) {
        veTieuDePhu(g, "CÀI ĐẶT", 40, 82);
        bang(g, 70, 105, 1140, 500);

        g.setColor(new Color(120, 230, 255));
        g.setFont(new Font("Dialog", Font.BOLD, 19));
        g.drawString("HIỂN THỊ", 110, 150);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.PLAIN, 16));
        g.drawString("TOÀN MÀN HÌNH", 110, 188);
        veCongTac(g, 290, 164, trangThaiToanManHinh(), true);

        g.setColor(new Color(120, 230, 255));
        g.setFont(new Font("Dialog", Font.BOLD, 19));
        g.drawString("ĐIỀU KHIỂN", 110, 260);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.PLAIN, 15));
        g.drawString("Phím bắn • Phím di chuyển • Chuột • Tự động bắn", 110, 292);
        veNutLenh(g, 110, 315, 250, 46, "MỞ ĐIỀU KHIỂN");

        CauHinhDieuKhien amThanh = CauHinhDieuKhien.layBanDungChung();
        g.setColor(new Color(120, 230, 255));
        g.setFont(new Font("Dialog", Font.BOLD, 19));
        g.drawString("ÂM THANH", 110, 390);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.PLAIN, 15));
        g.drawString("BẬT/TẮT", 110, 426);

        veCongTac(g, 290, 402, amThanh.daBatAmThanh(), true);
        g.drawString("NHẠC NỀN  " + amThanh.layAmLuongNhac() + "%", 110, 474);
        veNutLenh(g, 290, 452, 48, 36, "-");
        veNutLenh(g, 348, 452, 48, 36, "+");
        g.drawString("HIỆU ỨNG  " + amThanh.layAmLuongHieuUng() + "%", 110, 528);
        veNutLenh(g, 290, 506, 48, 36, "-");
        veNutLenh(g, 348, 506, 48, 36, "+");

        g.setColor(new Color(255, 190, 115));
        g.setFont(new Font("Dialog", Font.BOLD, 19));
        g.drawString("HƯỚNG DẪN", 650, 150);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.PLAIN, 14));
        g.drawString("DI CHUYỂN  Mũi tên hoặc chuột", 650, 188);
        g.drawString("TẤN CÔNG   SPACE / chuột đã gán", 650, 216);
        g.drawString("KỸ NĂNG     Q Khiên • W Tốc độ • E Cào", 650, 244);
        g.drawString("TẠM DỪNG    P hoặc ESC", 650, 272);
        g.drawString("VẬT PHẨM    Nhặt đạn, khiên, tốc độ, cào, sao", 650, 300);
        g.drawString("MỤC TIÊU    Vượt 10 cấp và hạ Cá Vua", 650, 328);
        g.drawString("Chú ý: vật phẩm rơi có thể được giữ sang cấp.", 650, 356);
        g.setColor(XANH_TRANG_CHINH);
        g.setFont(new Font("Dialog", Font.BOLD, 19));
        g.drawString("CHẤT LƯỢNG ĐỒ HỌA", 650, 405);

        for (int i = 0; i < CAC_MUC_CHAT_LUONG.length; i++) {
            Rectangle vungVaCham = khungChatLuong(i);
            String nhan =
                    (CAC_MUC_CHAT_LUONG[i] == amThanh.layChatLuong() ? "✓ " : "")
                            + CAC_MUC_CHAT_LUONG[i].nhan;
            veNutLenh(g, vungVaCham.x, vungVaCham.y, vungVaCham.width, vungVaCham.height, nhan);
        }

        veNutLenh(g, 495, 520, 290, 48, "QUAY LẠI");
    }

    private void veDieuKhien(Graphics2D g) {
        veTieuDePhu(g, "ĐIỀU CHỈNH ĐIỀU KHIỂN", 38, 70);
        bang(g, 70, 92, 1140, 525);
        CauHinhDieuKhien c = CauHinhDieuKhien.layBanDungChung();

        veNhomDieuKhien(g, 90, 110, 520, 175, "TẤN CÔNG", new Color(255, 190, 115));
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.PLAIN, 17));
        g.drawString("GÁN PHÍM BẮN", 115, 195);

        veNutGanPhim(g, 350, 164, 220, 42, 10, c.layTenNutBan());
        g.drawString("TỰ ĐỘNG BẮN", 115, 250);
        veCongTac(g, 350, 226, c.dangTuBan(), true);

        veNhomDieuKhien(g, 640, 110, 550, 235, "KỸ NĂNG", new Color(120, 230, 255));
        veDongDieuKhien(g, 685, 950, 190, 190, "KHIÊN", 4, c.layPhimKhien());
        veDongDieuKhien(g, 685, 950, 190, 236, "TỐC", 5, c.layPhimTangToc());
        veDongDieuKhien(g, 685, 950, 190, 282, "CÀO", 6, c.layPhimCao());

        veNhomDieuKhien(g, 90, 305, 520, 205, "DI CHUYỂN", new Color(120, 230, 255));
        veDongDieuKhien(g, 115, 190, 150, 390, "LÊN", 0, c.layPhimLen());
        veDongDieuKhien(g, 355, 440, 150, 390, "XUỐNG", 1, c.layPhimXuong());
        veDongDieuKhien(g, 115, 190, 150, 450, "TRÁI", 2, c.layPhimTrai());
        veDongDieuKhien(g, 355, 440, 150, 450, "PHẢI", 3, c.layPhimPhai());

        veNhomDieuKhien(g, 640, 360, 550, 150, "", new Color(120, 230, 255));
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 16));
        g.drawString("DI CHUYỂN BẰNG CHUỘT", 680, 420);
        veCongTac(g, 950, 393, c.dungChuot(), false);

        veNutLenh(g, 375, 545, 250, 48, "KHÔI PHỤC MẶC ĐỊNH");
        veNutLenh(g, 655, 545, 250, 48, "QUAY LẠI");
        if (choGanPhim >= 0) {
            g.setColor(new Color(255, 220, 95));
            g.setFont(new Font("Dialog", Font.BOLD, 15));
            canGiua(
                    g,
                    choGanPhim == 10
                            ? "Nhấn phím hoặc chuột trái/phải • ESC để hủy"
                            : "Nhấn phím mới • ESC để hủy",
                    RONG / 2,
                    530);
        }
    }

    private void veNhomDieuKhien(
            Graphics2D g, int x, int y, int w, int h, String tieuDe, Color mauVe) {
        g.setColor(new Color(2, 18, 48, 175));
        g.fillRoundRect(x, y, w, h, 18, 18);
        g.setColor(new Color(mauVe.getRed(), mauVe.getGreen(), mauVe.getBlue(), 130));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(x, y, w, h, 18, 18);
        if (!tieuDe.isEmpty()) {
            g.setColor(mauVe);
            g.setFont(new Font("Dialog", Font.BOLD, 19));
            g.drawString(tieuDe, x + 22, y + 32);
        }
    }

    private void veDongDieuKhien(
            Graphics2D g,
            int xNhan,
            int xNut,
            int rongNut,
            int y,
            String nhan,
            int maMuc,
            int maPhim) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.PLAIN, 17));
        g.drawString(nhan, xNhan, y);
        veNutGanPhim(g, xNut, y - 30, rongNut, 40, maMuc, KeyEvent.getKeyText(maPhim));
    }

    private void veNutGanPhim(Graphics2D g, int x, int y, int w, int h, int maMuc, String nhan) {
        boolean dangCho = choGanPhim == maMuc;
        if (dangCho) {
            g.setColor(new Color(255, 190, 75, 210));
            g.fillRoundRect(x, y, w, h, 12, 12);
            g.setColor(new Color(255, 230, 150));
        } else {
            g.setColor(new Color(12, 57, 76, 240));
            g.fillRoundRect(x, y, w, h, 12, 12);
            g.setColor(XANH_TRANG_CHINH);
        }
        g.drawRoundRect(x, y, w, h, 12, 12);
        g.setColor(dangCho ? new Color(4, 21, 38) : Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 13));
        canGiua(g, dangCho ? "NHẤN PHÍM..." : nhan, x + w / 2, y + h / 2 + 5);
    }

    private void veNutLenh(Graphics2D g, int x, int y, int w, int h, String nhan) {
        veNutLenh(g, x, y, w, h, nhan, false, false, false);
    }

    private void veNutLenh(
            Graphics2D g,
            int x,
            int y,
            int w,
            int h,
            String nhan,
            boolean dangBat,
            boolean dangTro,
            boolean dangNhan) {
        if (dangNhan) y += 2;
        Polygon nut =
                new Polygon(
                        new int[] {x + 12, x + w - 12, x + w, x + w, x + w - 12, x + 12, x, x},
                        new int[] {y, y, y + 12, y + h - 12, y + h, y + h, y + h - 12, y + 12},
                        8);
        g.setColor(
                dangBat
                        ? new Color(23, 89, 104)
                        : dangTro ? new Color(19, 72, 92) : new Color(12, 57, 76, 240));
        g.fill(nut);
        g.setColor(dangBat || dangTro ? XANH_TRANG_CHINH.brighter() : XANH_TRANG_CHINH);
        g.draw(nut);
        g.setColor(dangBat ? XANH_TRANG_CHINH : Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 13));
        canGiua(g, nhan, x + w / 2, y + h / 2 + 5);
    }

    private void veCongTac(Graphics2D g, int x, int y, boolean bat, boolean cotPhai) {
        g.setColor(bat ? new Color(70, 220, 190) : new Color(95, 105, 125));
        g.fillRoundRect(x, y, 90, 36, 18, 18);
        g.setColor(Color.WHITE);
        g.fillOval(bat ? x + 56 : x + 4, y + 4, 28, 28);
        g.setFont(new Font("Dialog", Font.BOLD, 12));
        g.drawString(bat ? "BẬT" : "TẮT", x + 104, y + 24);
    }

    private boolean trangThaiToanManHinh() {
        return daBatToanManHinh;
    }

    private void hienLoiGanPhim(String xungDot) {
        String noiDung =
                xungDot.startsWith("Phím này") || xungDot.startsWith("Chỉ hỗ trợ")
                        ? "Không thể gán: " + xungDot + "."
                        : "Phím đã được sử dụng bởi " + xungDot + ". Vui lòng chọn phím khác.";
        HopThoaiTroChoi.thongBao(this, "Không thể gán phím", noiDung);
    }

    private void bang(Graphics2D g, int x, int y, int w, int h) {
        Polygon khung =
                new Polygon(
                        new int[] {x + 22, x + w - 22, x + w, x + w, x + w - 22, x + 22, x, x},
                        new int[] {y, y, y + 22, y + h - 22, y + h, y + h, y + h - 22, y + 22},
                        8);
        g.setColor(new Color(5, 25, 43, 239));
        g.fill(khung);
        g.setColor(VIEN_TRANG_CHINH);
        g.setStroke(new BasicStroke(2));
        g.draw(khung);
    }

    private void veTieuDePhu(Graphics2D g, String tieuDe, int kichThuoc, int chanChu) {
        g.setFont(new Font("Dialog", Font.BOLD, kichThuoc));
        int chieuRong = g.getFontMetrics().stringWidth(tieuDe) + 58;
        bang(g, (RONG - chieuRong) / 2, chanChu - 43, chieuRong, 58);
        g.setColor(Color.WHITE);
        canGiua(g, tieuDe, RONG / 2, chanChu);
    }

    private void xuLyNhanCaiDat(int x, int y) {
        if (new Rectangle(290, 164, 194, 36).contains(x, y)) {
            phatTiengNhan();
            if (khiDoiToanManHinh != null) khiDoiToanManHinh.run();
            repaint();
            return;
        }
        CauHinhDieuKhien amThanh = CauHinhDieuKhien.layBanDungChung();

        for (int i = 0; i < CAC_MUC_CHAT_LUONG.length; i++) {
            if (khungChatLuong(i).contains(x, y)) {
                amThanh.datChatLuong(CAC_MUC_CHAT_LUONG[i]);
                amThanh.luu();
                phatTiengNhan();
                repaint();
                return;
            }
        }

        if (new Rectangle(290, 402, 194, 36).contains(x, y)) {
            phatTiengNhan();
            amThanh.datBatAmThanh(!amThanh.daBatAmThanh());
            amThanh.luu();
            vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung().apDungCauHinh();
            if (amThanh.daBatAmThanh())
                vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung()
                        .phatNhac(vn.daichienbiensau.dieukhien.QuanLyAmThanh.AmThanh.NHAC_CHINH);
            repaint();
            return;
        }

        if (new Rectangle(290, 452, 48, 36).contains(x, y)) {
            phatTiengNhan();
            amThanh.datAmLuongNhac(amThanh.layAmLuongNhac() - 10);
            amThanh.luu();
            vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung().apDungCauHinh();
            repaint();
            return;
        }
        if (new Rectangle(348, 452, 48, 36).contains(x, y)) {
            phatTiengNhan();
            amThanh.datAmLuongNhac(amThanh.layAmLuongNhac() + 10);
            amThanh.luu();
            vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung().apDungCauHinh();
            repaint();
            return;
        }
        if (new Rectangle(290, 506, 48, 36).contains(x, y)) {
            phatTiengNhan();
            amThanh.datAmLuongHieuUng(amThanh.layAmLuongHieuUng() - 10);
            amThanh.luu();
            vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung().apDungCauHinh();
            repaint();
            return;
        }
        if (new Rectangle(348, 506, 48, 36).contains(x, y)) {
            phatTiengNhan();
            amThanh.datAmLuongHieuUng(amThanh.layAmLuongHieuUng() + 10);
            amThanh.luu();
            vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung().apDungCauHinh();
            repaint();
            return;
        }
        if (new Rectangle(110, 315, 250, 46).contains(x, y)) {
            phatTiengNhan();
            hienDieuKhien();
            return;
        }
        if (new Rectangle(495, 520, 290, 48).contains(x, y)) {
            phatTiengNhan();
            hienTrangChinh();
            return;
        }
    }

    private void xuLyNhanDieuKhien(int x, int y) {
        CauHinhDieuKhien c = CauHinhDieuKhien.layBanDungChung();
        if (new Rectangle(350, 164, 220, 42).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 10;
            repaint();
            return;
        }
        if (new Rectangle(350, 226, 194, 36).contains(x, y)) {
            phatTiengNhan();
            c.datTuBan(!c.dangTuBan());
            c.luu();
            repaint();
            return;
        }

        if (new Rectangle(950, 160, 190, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 4;
            repaint();
            return;
        }
        if (new Rectangle(950, 206, 190, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 5;
            repaint();
            return;
        }
        if (new Rectangle(950, 252, 190, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 6;
            repaint();
            return;
        }
        if (new Rectangle(190, 360, 150, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 0;
            repaint();
            return;
        }
        if (new Rectangle(440, 360, 150, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 1;
            repaint();
            return;
        }
        if (new Rectangle(190, 420, 150, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 2;
            repaint();
            return;
        }
        if (new Rectangle(440, 420, 150, 40).contains(x, y)) {
            phatTiengNhan();
            choGanPhim = 3;
            repaint();
            return;
        }

        if (new Rectangle(950, 393, 194, 36).contains(x, y)) {
            phatTiengNhan();
            c.datDiChuyenBangChuot(!c.dungChuot());
            c.luu();
            repaint();
            return;
        }
        if (new Rectangle(375, 545, 250, 48).contains(x, y)) {
            phatTiengNhan();
            c.khoiPhucMacDinh();
            choGanPhim = -1;
            repaint();
            return;
        }
        if (new Rectangle(655, 545, 250, 48).contains(x, y)) {
            phatTiengNhan();
            hienTrangCaiDat();
            repaint();
            return;
        }
    }

    public void capNhatMucChon(int mucDaChon) {
        repaint();
    }

    public void hienTrangChinh() {
        choGanPhim = -1;
        dieuPhoi.datLaiManHinhPhu();
        dangHienTrangChinh = true;
        dangHienBangDiem = false;
        dangHienCaiDat = false;
        dangHienDieuKhien = false;
        dangHienBachKhoa = false;
        setCursor(Cursor.getDefaultCursor());
        repaint();
    }

    private Rectangle khungChatLuong(int chiSo) {
        return new Rectangle(650 + 174 * chiSo, 420, 152, 40);
    }

    private Rectangle khungTheTraCuu(int chiSo) {
        return new Rectangle(112 + 265 * chiSo, 108, 246, 36);
    }

    private int lenhTraCuu(int[] diemChuot) {
        if (diemChuot == null) return -1;
        if (NUT_QUAY_LAI.contains(diemChuot[0], diemChuot[1])) return LENH_QUAY_LAI;
        if (!dangHienThanhTuu) {
            for (int i = 0; i < BachKhoaBienSau.CAC_THE.size(); i++)
                if (khungTheTraCuu(i).contains(diemChuot[0], diemChuot[1])) return i;
        }
        return -1;
    }

    public void hienTraCuu(boolean trangThanhTuu) {
        dangHienTrangChinh = false;
        dangHienBachKhoa = true;
        dangHienThanhTuu = trangThanhTuu;
        mucTraCuuTro = -1;
        mucTraCuuNhan = -1;
        dangKeo = false;
        if (!trangThanhTuu) bachKhoa.chon(0);
        setCursor(Cursor.getDefaultCursor());

        if (trangThanhTuu) {
            try {
                thanhTuu = vn.daichienbiensau.luutru.kho.KhoThanhTuu.doc();
            } catch (java.sql.SQLException e) {
                thanhTuu = null;
                System.err.println("Không thể đọc thành tựu: " + e.getMessage());
            }
        }
        repaint();
    }

    private void veTraCuu(Graphics2D g) {
        veTieuDePhu(g, dangHienThanhTuu ? "THÀNH TỰU" : "BÁCH KHOA BIỂN SÂU", 38, 82);
        bang(g, 70, 100, 1140, 495);
        if (dangHienThanhTuu) {
            veThanhTuu(g);
        } else {
            g.setColor(new Color(4, 20, 32, 245));
            g.fillRoundRect(82, 150, 1126, 438, 16, 16);
            for (int i = 0; i < BachKhoaBienSau.CAC_THE.size(); i++) {
                Rectangle the = khungTheTraCuu(i);
                veNutLenh(
                        g,
                        the.x,
                        the.y,
                        the.width,
                        the.height,
                        BachKhoaBienSau.CAC_THE.get(i),
                        i == bachKhoa.the(),
                        i == mucTraCuuTro,
                        i == mucTraCuuNhan);
            }
            bachKhoa.ve(g);
        }
        veNutLenh(
                g,
                NUT_QUAY_LAI.x,
                NUT_QUAY_LAI.y,
                NUT_QUAY_LAI.width,
                NUT_QUAY_LAI.height,
                "QUAY LẠI",
                false,
                mucTraCuuTro == LENH_QUAY_LAI,
                mucTraCuuNhan == LENH_QUAY_LAI);
    }

    private void veThanhTuu(Graphics2D g) {
        g.setFont(new Font("Dialog", Font.BOLD, 18));
        if (thanhTuu == null) {
            g.setColor(Color.WHITE);
            g.drawString("Chưa đọc được tiến trình thành tựu.", 138, 162);
            return;
        }

        motThanhTuu(g, 0, "Thợ săn biển sâu", thanhTuu.quai(), 100);
        motThanhTuu(g, 1, "Thu thập vật phẩm", thanhTuu.vatPham(), 30);
        motThanhTuu(g, 2, "Đánh bại Cá Vua và hoàn thành 10 cấp", thanhTuu.thang(), 1);
        motThanhTuu(g, 3, "Hoàn thành một cấp không trúng đòn", thanhTuu.capSach(), 1);
        motThanhTuu(g, 4, "Chiến thắng khi còn một mạng", thanhTuu.motMang() ? 1 : 0, 1);
        motThanhTuu(g, 5, "Chiến thắng nhiều ván", thanhTuu.thang(), 5);
        g.setColor(XANH_TRANG_CHINH);
        g.drawString("Kỷ lục trên máy  " + thanhTuu.kyLuc(), 138, 554);
    }

    private void motThanhTuu(Graphics2D g, int chiSo, String tieuDe, long tienDo, int mucTieu) {
        int y = 160 + 62 * chiSo;
        g.setColor(tienDo >= mucTieu ? XANH_TRANG_CHINH : Color.WHITE);
        g.drawString(tieuDe, 138, y);
        g.drawString(tienDo >= mucTieu ? "ĐÃ ĐẠT" : tienDo + " / " + mucTieu, 970, y);
        g.setColor(new Color(33, 74, 94));
        g.fillRect(138, y + 11, 993, 4);
        g.setColor(VIEN_TRANG_CHINH);

        g.fillRect(138, y + 11, (int) (993 * Math.min(tienDo / (double) mucTieu, 1)), 4);
    }

    public void hienBangDiem(List<DiemCao> cacDiem) {
        choGanPhim = -1;
        dieuPhoi.vaoBangDiem();
        bangDiem = cacDiem;
        dangHienTrangChinh = false;
        dangHienBangDiem = true;
        dangHienCaiDat = false;
        dangHienDieuKhien = false;
        repaint();
    }

    public void hienTrangCaiDat() {
        choGanPhim = -1;
        dieuPhoi.vaoCaiDat();
        dangHienTrangChinh = false;
        dangHienBangDiem = false;
        dangHienCaiDat = true;
        dangHienDieuKhien = false;
        repaint();
    }

    public void hienDieuKhien() {
        dieuPhoi.vaoCaiDat();
        dangHienCaiDat = false;
        dangHienDieuKhien = true;
        choGanPhim = -1;
        repaint();
    }

    private void xuLyPhim(int maPhim) {
        dieuPhoi.khiNhanPhim(maPhim);

        if (dieuPhoi.yeuCauThoat()) {
            dieuPhoi.huyYeuCauThoat();
            if (khiThoat != null) khiThoat.run();
        }
    }

    public void datLenhThoat(Runnable hanhDong) {
        khiThoat = hanhDong;
    }

    public void datLenhToanManHinh(Runnable hanhDong) {
        khiDoiToanManHinh = hanhDong;
    }

    public void datToanManHinh(boolean choPhep) {
        daBatToanManHinh = choPhep;
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (dangHienBachKhoa) {
            int phim = e.getKeyCode();
            if (phim == KeyEvent.VK_ESCAPE || phim == KeyEvent.VK_BACK_SPACE) {
                hienTrangChinh();
            } else if (!dangHienThanhTuu) {
                switch (phim) {
                    case KeyEvent.VK_LEFT -> bachKhoa.chon(bachKhoa.the() - 1);
                    case KeyEvent.VK_RIGHT -> bachKhoa.chon(bachKhoa.the() + 1);
                    case KeyEvent.VK_UP -> bachKhoa.cuonThem(-50);
                    case KeyEvent.VK_DOWN -> bachKhoa.cuonThem(50);
                    case KeyEvent.VK_PAGE_UP -> bachKhoa.cuonThem(-396);
                    case KeyEvent.VK_PAGE_DOWN -> bachKhoa.cuonThem(396);
                    case KeyEvent.VK_HOME -> bachKhoa.cuonCuoi(false);
                    case KeyEvent.VK_END -> bachKhoa.cuonCuoi(true);
                    default -> {
                        return;
                    }
                }
                repaint();
            }
            return;
        }
        if (dangHienDieuKhien) {
            CauHinhDieuKhien c = CauHinhDieuKhien.layBanDungChung();

            if (choGanPhim >= 0) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    choGanPhim = -1;
                } else {
                    CauHinhDieuKhien.ThaoTac thaoTac = thaoTacCuaPhim(choGanPhim);
                    String xungDot = c.ganPhim(thaoTac, e.getKeyCode());
                    if (xungDot != null) {
                        hienLoiGanPhim(xungDot);
                        return;
                    }
                    c.luu();
                    choGanPhim = -1;
                }
                repaint();
                return;
            }
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                hienTrangCaiDat();
                repaint();
                return;
            }
        }

        if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
            mucDangNhan = dieuPhoi.layMucDaChon();
            phatTiengNhan();
            repaint();
        }
        xuLyPhim(e.getKeyCode());
    }

    private CauHinhDieuKhien.ThaoTac thaoTacCuaPhim(int maMuc) {
        switch (maMuc) {
            case 0:
                return CauHinhDieuKhien.ThaoTac.LEN;
            case 1:
                return CauHinhDieuKhien.ThaoTac.XUONG;
            case 2:
                return CauHinhDieuKhien.ThaoTac.TRAI;
            case 3:
                return CauHinhDieuKhien.ThaoTac.PHAI;
            case 4:
                return CauHinhDieuKhien.ThaoTac.KHIEN;
            case 5:
                return CauHinhDieuKhien.ThaoTac.TANG_TOC;
            case 6:
                return CauHinhDieuKhien.ThaoTac.CAO;
            case 10:
                return CauHinhDieuKhien.ThaoTac.BAN;
            default:
                throw new IllegalArgumentException("Ô gán phím không hợp lệ: " + maMuc);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
            mucDangNhan = -1;
            repaint();
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    public boolean yeuCauChoi() {
        return dieuPhoi.yeuCauChoi();
    }

    public void huyYeuCauChoi() {
        dieuPhoi.huyYeuCauChoi();
    }

    private void phatTiengNhan() {
        vn.daichienbiensau.dieukhien.QuanLyAmThanh.layBanDungChung()
                .phatHieuUng(vn.daichienbiensau.dieukhien.QuanLyAmThanh.AmThanh.NHAN_NUT);
    }
}
