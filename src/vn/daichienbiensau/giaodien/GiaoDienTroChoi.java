// Vẽ trận đấu và chuyển thao tác chuột, bàn phím vào trò chơi.
package vn.daichienbiensau.giaodien;

import vn.daichienbiensau.dieukhien.CauHinhDieuKhien;
import vn.daichienbiensau.dieukhien.CauHinhUngDung;
import vn.daichienbiensau.dieuphoi.*;
import vn.daichienbiensau.mohinh.*;

import java.awt.*;
import java.awt.event.*;
import java.lang.management.ManagementFactory;

import javax.swing.*;

public class GiaoDienTroChoi extends JPanel implements ActionListener, KeyListener {
    private final TrinhDieuPhoiTroChoi dieuPhoi;
    private Runnable khiDoiConTro;
    private Timer dongHo;
    private static final int RONG_KHUNG = CauHinhUngDung.CHIEU_RONG_SAN,
            CAO_KHUNG = CauHinhUngDung.CHIEU_CAO_SAN;
    private static final int CAO_THANH = CauHinhUngDung.CHIEU_CAO_THANH_TRANG_THAI;
    private final ThanhTrangThai thanhTrangThai = new ThanhTrangThai();
    private final BoCuc boCuc = new BoCuc();
    private long phanDu;
    private static final Rectangle TIEP_TUC = new Rectangle(442, 382, 184, 52);
    private static final Rectangle TAM_DUNG_VE_CHINH = new Rectangle(654, 382, 184, 52);
    private static final Rectangle CHOI_LAI = new Rectangle(432, 566, 192, 51);
    private static final Rectangle KET_QUA_VE_CHINH = new Rectangle(652, 566, 192, 51);
    private static final Color LOP_PHU = new Color(0, 5, 25, 155);
    private static final Color NEN_LUOI = new Color(255, 115, 80, 32);
    private static final Color NET_LUOI = new Color(255, 209, 150, 160);
    private final QuanLyNen moiTruong = new QuanLyNen(RONG_KHUNG, CAO_KHUNG);
    private long nhipCuoiNs;
    private boolean cuaSoHoatDong = true;
    private int troNutDung = -1;
    private int nhanNutDung = -1;
    private static final Font CHU_TIEU_DE_DUNG = new Font("Dialog", Font.BOLD, 34);
    private static final Font CHU_TAM_DUNG = new Font("Dialog", Font.PLAIN, 15);
    private static final Font CHU_PHU = new Font("Dialog", Font.BOLD, 17);
    private static final Font CHU_KET_THUC = new Font("Dialog", Font.BOLD, 38);
    private long dauKy = System.nanoTime();
    private int soKhung;
    private int soNhip;
    private int soBuocDaChay;
    private long thoiGianBoQuaNs;
    private long tongCapNhatNs;
    private long tongVeNs;
    private long capNhatLauNhatNs;
    private long veLauNhatNs;
    private long tongDoiTuongNs;
    private long tongVaChamNs;
    private long tongHieuUngNs;
    private long thoiGianDonBoNhoMs;
    private long soLanDonBoNho;

    public GiaoDienTroChoi() {
        taoGiaoDien();
        dieuPhoi = new TrinhDieuPhoiTroChoi();
        dieuPhoi.datGiaoDien(this);
        datLaiMoiTruong();
        chayDongHo();
    }

    private void taoGiaoDien() {
        setPreferredSize(new Dimension(RONG_KHUNG, CAO_KHUNG + CAO_THANH));
        setBackground(ThanhTrangThai.NEN);
        setFocusable(true);
        addKeyListener(this);
        MouseAdapter chuot =
                new MouseAdapter() {
                    @Override
                    public void mousePressed(MouseEvent e) {
                        requestFocusInWindow();
                        int x = boCuc.x(e.getX()), y = boCuc.y(e.getY());

                        if (dieuPhoi.dangTamDung() || dieuPhoi.daKetThuc()) {
                            nhanNutDung =
                                    e.getButton() == MouseEvent.BUTTON1 ? lenhLopPhu(x, y) : 0;
                            repaint();
                            return;
                        }

                        if (y < 0) {
                            int kyNang = thanhTrangThai.kyNangTai(x, y + CAO_THANH);
                            if (kyNang > 0 && e.getButton() == MouseEvent.BUTTON1)
                                dieuPhoi.kichHoatKyNang(kyNang);
                            return;
                        }

                        if (trongTran(x, y)) {
                            datTauTheoChuot(e.getX(), e.getY());
                            dieuPhoi.khiNhanChuot(e.getButton());
                        }
                    }

                    @Override
                    public void mouseReleased(MouseEvent e) {
                        dieuPhoi.khiThaChuot(e.getButton());
                        if (e.getButton() != MouseEvent.BUTTON1 || nhanNutDung <= 0) return;
                        int mucChon = lenhLopPhu(boCuc.x(e.getX()), boCuc.y(e.getY()));

                        if (mucChon == nhanNutDung) {
                            if (mucChon == 2) dieuPhoi.khiVeTrangChinh();
                            else if (dieuPhoi.daKetThuc()) dieuPhoi.choiLai();
                            else dungTuGiaoDien();
                            baoDoiConTro();
                        }
                        nhanNutDung = 0;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        datTauTheoChuot(e.getX(), e.getY());
                        troNutDung = 0;
                        repaint();
                    }

                    @Override
                    public void mouseEntered(MouseEvent e) {
                        diChuot(e);
                    }

                    @Override
                    public void mouseMoved(MouseEvent e) {
                        diChuot(e);
                    }

                    @Override
                    public void mouseDragged(MouseEvent e) {
                        diChuot(e);
                    }
                };
        addMouseListener(chuot);
        addMouseMotionListener(chuot);
        addComponentListener(
                new ComponentAdapter() {
                    @Override
                    public void componentResized(ComponentEvent e) {
                        dongBoViTriChuot();
                    }
                });
    }

    private void diChuot(MouseEvent suKien) {
        datTauTheoChuot(suKien.getX(), suKien.getY());
        int x = boCuc.x(suKien.getX()), y = boCuc.y(suKien.getY());
        int keTiep = lenhLopPhu(x, y);
        if (keTiep != troNutDung) {
            troNutDung = keTiep;
            repaint();
        }
    }

    private void datTauTheoChuot(int x, int y) {
        if (!dangChay()) return;
        boCuc.lamMoi();

        if (boCuc.tyLe > 0 && dieuPhoi.datViTriChuot(boCuc.xSan(x), boCuc.ySan(y))) repaint();
    }

    private void dongBoViTriChuot() {
        if (!isShowing() || !dangChay() || !CauHinhDieuKhien.layBanDungChung().dungChuot()) return;
        Point chuot = getMousePosition();
        if (chuot != null) datTauTheoChuot(chuot.x, chuot.y);
    }

    // Đồng bộ chuột sau khi chiến cơ trở về vị trí hồi sinh.
    public void dongBoChuotSauHoiSinh() {
        if (CauHinhDieuKhien.layBanDungChung().dungChuot())
            SwingUtilities.invokeLater(this::dongBoViTriChuot);
    }

    private boolean trongTran(int x, int y) {
        return x >= 0 && y >= 0 && x < RONG_KHUNG && y < CAO_KHUNG;
    }

    private int lenhLopPhu(int x, int y) {
        if (dieuPhoi.dangTamDung())
            return TIEP_TUC.contains(x, y) ? 1 : TAM_DUNG_VE_CHINH.contains(x, y) ? 2 : 0;
        if (dieuPhoi.daKetThuc())
            return CHOI_LAI.contains(x, y) ? 1 : KET_QUA_VE_CHINH.contains(x, y) ? 2 : 0;
        return 0;
    }

    private final class BoCuc {
        private int chieuRong = -1, chieuCao = -1, trai, dinh, rongVungChoi, caoVungChoi;
        private double tyLe;

        void lamMoi() {
            if (chieuRong == getWidth() && chieuCao == getHeight()) return;
            chieuRong = getWidth();
            chieuCao = getHeight();

            tyLe =
                    Math.min(
                            chieuRong / (double) RONG_KHUNG,
                            chieuCao / (double) (CAO_KHUNG + CAO_THANH));
            rongVungChoi = (int) Math.floor(RONG_KHUNG * tyLe);
            dinh = (int) Math.floor(CAO_THANH * tyLe);
            caoVungChoi = (int) Math.floor(CAO_KHUNG * tyLe);
            trai = (chieuRong - rongVungChoi) / 2;
        }

        double xSan(int x) {
            return (x - trai) / tyLe;
        }

        double ySan(int y) {
            return (y - dinh) / tyLe;
        }

        int x(int x) {
            lamMoi();
            return (int) Math.floor(xSan(x));
        }

        int y(int y) {
            lamMoi();
            return (int) Math.floor(ySan(y));
        }
    }

    private void dungTuGiaoDien() {
        boolean daTamDung = dieuPhoi.dangTamDung();
        dieuPhoi.chuyenTamDung();
        if (daTamDung != dieuPhoi.dangTamDung()) {
            datLaiNhip();
            dongBoViTriChuot();
            baoDoiConTro();
        }
    }

    private void baoDoiConTro() {
        if (khiDoiConTro != null) khiDoiConTro.run();
    }

    public void datLenhDoiConTro(Runnable hanhDong) {
        khiDoiConTro = hanhDong;
    }

    private void chayDongHo() {
        dongHo = new Timer(CauHinhUngDung.CHU_KY_CAP_NHAT_MS, this);
        dongHo.start();
    }

    public void datLaiMoiTruong() {
        moiTruong.datLai();
        troNutDung = 0;
        nhanNutDung = 0;
        datLaiNhip();
        dongBoViTriChuot();
    }

    public void datTrangThaiCuaSo(boolean coTieuDiem) {
        if (cuaSoHoatDong == coTieuDiem) return;
        cuaSoHoatDong = coTieuDiem;
        dieuPhoi.boGiuPhimVaChuot();
        datLaiNhip();
        if (coTieuDiem) dongBoViTriChuot();
    }

    private void datLaiNhip() {
        phanDu = 0;
        nhipCuoiNs = System.nanoTime();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        long batDau = System.nanoTime();

        long khoangNs = batDau - nhipCuoiNs;
        nhipCuoiNs = batDau;
        if (!dangChay()) return;
        tienMoPhong(khoangNs);
        if (dieuPhoi.daKetThuc()) baoDoiConTro();

        long daQua = System.nanoTime() - batDau;
        soNhip++;
        tongCapNhatNs += daQua;
        capNhatLauNhatNs = Math.max(capNhatLauNhatNs, daQua);
        repaint();
    }

    // Chạy bù một số bước khi máy vẽ chậm để giữ nhịp trò chơi.
    private void tienMoPhong(long khoangNs) {
        if (!dangChay() || khoangNs <= 0) return;
        long buoc = CauHinhUngDung.NANO_GIAY_MOI_GIAY;
        int tanSo = CauHinhUngDung.SO_BUOC_MOI_GIAY;

        long khoangToiDa = (buoc * CauHinhUngDung.SO_BUOC_BU_TOI_DA + tanSo - 1) / tanSo;
        long daQua = Math.min(khoangNs, khoangToiDa);
        thoiGianBoQuaNs += khoangNs - daQua;

        phanDu += daQua * tanSo;
        int soBuocConLai = CauHinhUngDung.SO_BUOC_BU_TOI_DA;

        while (phanDu >= buoc && soBuocConLai > 0 && dangChay()) {
            phanDu -= buoc;
            soBuocConLai--;

            dieuPhoi.capNhat();
            moiTruong.capNhat(CauHinhUngDung.THOI_GIAN_MOI_BUOC_GIAY);
            soBuocDaChay++;
            tongDoiTuongNs += dieuPhoi.layThoiGianCapNhatNs();
            tongVaChamNs += dieuPhoi.layThoiGianVaChamNs();
            tongHieuUngNs += dieuPhoi.layThoiGianHieuUngNs();
        }
    }

    private boolean dangChay() {
        return cuaSoHoatDong
                && !dieuPhoi.dangTamDung()
                && !dieuPhoi.daKetThuc()
                && !dieuPhoi.canVeTrangChinh();
    }

    @Override
    protected void paintComponent(Graphics g) {
        long batDau = System.nanoTime();
        super.paintComponent(g);
        boCuc.lamMoi();
        if (boCuc.tyLe <= 0) return;

        Graphics2D cacTieuDe = (Graphics2D) g.create();
        cacTieuDe.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        cacTieuDe.setColor(ThanhTrangThai.NEN);
        cacTieuDe.fillRect(0, 0, getWidth(), boCuc.dinh);
        cacTieuDe.clipRect(boCuc.trai, 0, boCuc.rongVungChoi, boCuc.dinh);
        cacTieuDe.translate(boCuc.trai, 0);
        cacTieuDe.scale(boCuc.tyLe, boCuc.tyLe);
        thanhTrangThai.ve(cacTieuDe, dieuPhoi);
        cacTieuDe.dispose();

        Graphics2D vungChoi =
                (Graphics2D)
                        g.create(boCuc.trai, boCuc.dinh, boCuc.rongVungChoi, boCuc.caoVungChoi);
        moiTruong.veNen(vungChoi, boCuc.rongVungChoi, boCuc.caoVungChoi);
        vungChoi.scale(boCuc.tyLe, boCuc.tyLe);
        veTroChoi(vungChoi);
        vungChoi.dispose();
        long daQua = System.nanoTime() - batDau;
        tongVeNs += daQua;
        veLauNhatNs = Math.max(veLauNhatNs, daQua);
        soKhung++;
        ghiHieuSuat();
    }

    private void veTroChoi(Graphics2D g2) {
        moiTruong.veNuoc(g2, CauHinhDieuKhien.layBanDungChung().layChatLuong());
        veCanhBaoLuoi(g2);

        for (VatPham v : dieuPhoi.layDanhSachVatPham()) v.ve(g2);
        for (DanNguoiChoi b : dieuPhoi.layDanhSachDan()) b.ve(g2);
        for (KyNangCao k : dieuPhoi.layCacXoayCao()) k.ve(g2);
        for (DanKeDich b : dieuPhoi.layDanDichDangBay()) b.ve(g2);
        for (KeDich e : dieuPhoi.layDanhSachQuai()) e.ve(g2);
        if (dieuPhoi.layCaVua() != null) dieuPhoi.layCaVua().ve(g2);
        if (dieuPhoi.laySoMang() > 0) {
            dieuPhoi.layNguoiChoi().ve(g2, CauHinhDieuKhien.layBanDungChung().dungChuot());
        }
        for (HieuUng e : dieuPhoi.layDanhSachHieuUng()) e.ve(g2);

        if (dieuPhoi.dangTamDung()) veManTamDung(g2);
        if (dieuPhoi.daKetThuc()) veKetQua(g2);
    }

    private void veCanhBaoLuoi(Graphics2D g) {
        for (var diemBan : dieuPhoi.layCanhBaoLuoi()) {
            g.setColor(NEN_LUOI);
            g.fillRect(
                    Math.max(0, diemBan.x() - 22),
                    diemBan.y(),
                    diemBan.x() == 0 ? 22 : 44,
                    CAO_KHUNG - diemBan.y());
            g.setColor(NET_LUOI);
            g.drawLine(diemBan.x(), diemBan.y(), diemBan.x(), CAO_KHUNG);
            g.drawOval(diemBan.x() - 9, diemBan.y() - 9, 18, 18);
        }
    }

    private static final Color NEN_THANH = new Color(4, 21, 38, 224);
    private static final Color VIEN_THANH = new Color(103, 206, 210);
    private static final BasicStroke NET_THANH = new BasicStroke(1.2f);

    private void bangTrangThai(Graphics2D g, int x, int y, int w, int h, Color vien) {
        g.setColor(NEN_THANH);
        g.fillRoundRect(x, y, w, h, 15, 15);
        g.setColor(vien);
        g.setStroke(NET_THANH);
        g.drawRoundRect(x, y, w, h, 15, 15);
    }

    private void veManTamDung(Graphics2D g) {
        g.setColor(new Color(0, 5, 25, 145));
        g.fillRect(0, 0, RONG_KHUNG, CAO_KHUNG);

        int x = 400, y = 238, w = 480, h = 250;
        bangTrangThai(g, x, y, w, h, VIEN_THANH);

        g.setColor(new Color(130, 235, 255));
        g.setFont(CHU_TIEU_DE_DUNG);
        canGiuaChu(g, "TẠM DỪNG", RONG_KHUNG / 2, 300);
        g.setColor(new Color(105, 220, 255, 170));
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(505, 318, 775, 318);
        g.setColor(new Color(224, 246, 255));
        g.setFont(CHU_TAM_DUNG);
        canGiuaChu(g, "P hoặc ESC để tiếp tục", RONG_KHUNG / 2, 351);

        veNutDung(g, TIEP_TUC, "TIẾP TỤC", troNutDung == 1, nhanNutDung == 1);
        veNutDung(g, TAM_DUNG_VE_CHINH, "VỀ MENU", troNutDung == 2, nhanNutDung == 2);
    }

    private void veNutDung(
            Graphics2D g, Rectangle r, String vanBan, boolean troChuot, boolean dangNhan) {
        boolean noiBat = troChuot || dangNhan;

        g.setColor(new Color(0, 8, 28, 155));
        g.fillRoundRect(r.x, r.y + 4, r.width, r.height, 17, 17);
        g.setColor(new Color(65, 220, 255, noiBat ? 95 : 30));
        g.setStroke(new BasicStroke(noiBat ? 8f : 3f));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 17, 17);
        Color dinh =
                dangNhan
                        ? new Color(20, 116, 170, 250)
                        : troChuot ? new Color(14, 101, 158, 245) : new Color(5, 39, 86, 236);
        Color day = dangNhan ? new Color(4, 51, 100, 250) : new Color(2, 20, 56, 245);
        g.setPaint(new GradientPaint(r.x, r.y, dinh, r.x, r.y + r.height, day));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 17, 17);
        g.setColor(noiBat ? new Color(157, 246, 255) : new Color(74, 190, 245, 225));
        g.setStroke(new BasicStroke(noiBat ? 2.6f : 1.6f));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 17, 17);
        g.setColor(Color.WHITE);
        g.setFont(CHU_TAM_DUNG);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(
                vanBan,
                r.x + (r.width - fm.stringWidth(vanBan)) / 2,
                r.y + (r.height - fm.getHeight() / 2) / 2 + fm.getAscent() - 2);
    }

    private void canGiuaChu(Graphics2D g, String vanBan, int tamX, int yChanChu) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(vanBan, tamX - fm.stringWidth(vanBan) / 2, yChanChu);
    }

    public void dungDongHo() {
        if (dongHo != null) dongHo.stop();
    }

    private void ghiHieuSuat() {
        long hienTai = System.nanoTime();
        double soGiayDaQua = (hienTai - dauKy) / 1_000_000_000.0;

        if (soGiayDaQua < 10.0) return;
        double khungMoiGiay = soKhung / soGiayDaQua;
        double buocMoiGiay = soBuocDaChay / soGiayDaQua;

        double capNhatTrungBinhMs = soNhip == 0 ? 0.0 : (tongCapNhatNs / 1_000_000.0 / soNhip);
        double veTrungBinhMs = soKhung == 0 ? 0.0 : (tongVeNs / 1_000_000.0 / soKhung);
        double doiTuongTrungBinhMs =
                soBuocDaChay == 0 ? 0.0 : (tongDoiTuongNs / 1_000_000.0 / soBuocDaChay);
        double vaChamTrungBinhMs =
                soBuocDaChay == 0 ? 0.0 : (tongVaChamNs / 1_000_000.0 / soBuocDaChay);
        double hieuUngTrungBinhMs =
                soBuocDaChay == 0 ? 0.0 : (tongHieuUngNs / 1_000_000.0 / soBuocDaChay);
        Runtime mayAo = Runtime.getRuntime();

        long daDungMb = (mayAo.totalMemory() - mayAo.freeMemory()) / 1048576L;
        long soLanDon =
                ManagementFactory.getGarbageCollectorMXBeans().stream()
                        .mapToLong(b -> b.getCollectionCount() < 0 ? 0 : b.getCollectionCount())
                        .sum();
        long thoiGianDon =
                ManagementFactory.getGarbageCollectorMXBeans().stream()
                        .mapToLong(b -> b.getCollectionTime() < 0 ? 0 : b.getCollectionTime())
                        .sum();
        if (soLanDonBoNho == 0 && thoiGianDonBoNhoMs == 0) {
            soLanDonBoNho = soLanDon;
            thoiGianDonBoNhoMs = thoiGianDon;
        }

        long chenhLechSoLanDon = soLanDon - soLanDonBoNho;
        long chenhLechThoiGianDon = thoiGianDon - thoiGianDonBoNhoMs;
        soLanDonBoNho = soLanDon;
        thoiGianDonBoNhoMs = thoiGianDon;
        System.out.printf(
                "PERF level=%d fps=%.1f ups=%.1f discarded=%.1fms updateAvg=%.3fms updateMax=%.3fms objectsAvg=%.3fms collisionAvg=%.3fms effectsAvg=%.3fms paintAvg=%.3fms paintMax=%.3fms heapUsed=%dMB objects=e%d/bP%d/bE%d/p%d/v%d/effect%d/claw%d boss=%s gcCountDelta=%d gcTimeDelta=%dms%n",
                dieuPhoi.layCapDo(),
                khungMoiGiay,
                buocMoiGiay,
                thoiGianBoQuaNs / 1_000_000.0,
                capNhatTrungBinhMs,
                capNhatLauNhatNs / 1_000_000.0,
                doiTuongTrungBinhMs,
                vaChamTrungBinhMs,
                hieuUngTrungBinhMs,
                veTrungBinhMs,
                veLauNhatNs / 1_000_000.0,
                daDungMb,
                dieuPhoi.layDanhSachQuai().size(),
                dieuPhoi.layDanhSachDan().size(),
                dieuPhoi.layDanDichDangBay().size(),
                dieuPhoi.layNguoiChoi() == null ? 0 : 1,
                dieuPhoi.layDanhSachVatPham().size(),
                dieuPhoi.layDanhSachHieuUng().size(),
                dieuPhoi.layCacXoayCao().size(),
                dieuPhoi.layCaVua() == null ? "no" : "yes",
                chenhLechSoLanDon,
                chenhLechThoiGianDon);

        dauKy = hienTai;
        soKhung = 0;
        tongCapNhatNs = 0;
        tongVeNs = 0;
        soNhip = 0;
        soBuocDaChay = 0;
        thoiGianBoQuaNs = 0;
        tongDoiTuongNs = 0;
        tongVaChamNs = 0;
        tongHieuUngNs = 0;
        capNhatLauNhatNs = 0;
        veLauNhatNs = 0;
    }

    private void veKetQua(Graphics2D g) {
        boolean chienThangVan = dieuPhoi.daChienThang();
        g.setColor(LOP_PHU);
        g.fillRect(0, 0, RONG_KHUNG, CAO_KHUNG);
        bangTrangThai(
                g,
                376,
                110,
                528,
                529,
                chienThangVan ? new Color(126, 230, 221) : new Color(233, 111, 153));
        g.setColor(chienThangVan ? new Color(255, 220, 95) : new Color(255, 130, 171));
        g.setFont(CHU_KET_THUC);
        canGiuaChu(g, chienThangVan ? "CHIẾN THẮNG!" : "HẾT MẠNG!", RONG_KHUNG / 2, 170);
        long giay = dieuPhoi.laySoGiayChoi();
        veMotKetQua(g, "Tổng điểm", String.format("%,d", dieuPhoi.layDiem()), 223);
        veMotKetQua(g, "Cấp độ", dieuPhoi.layCapDo() + " / " + CauHinhUngDung.TONG_SO_CAP, 262);
        veMotKetQua(g, "Quái đã tiêu diệt", "" + dieuPhoi.laySoQuaiChet(), 301);
        veMotKetQua(g, "Thời gian chiến đấu", String.format("%d:%02d", giay / 60, giay % 60), 340);
        veMotKetQua(g, "Số lần mất mạng", "" + dieuPhoi.laySoLanChet(), 379);
        veMotKetQua(g, "Vật phẩm đã nhặt", "" + dieuPhoi.laySoDoDaNhat(), 418);
        veMotKetQua(g, "Kỹ năng đã dùng", "" + dieuPhoi.laySoLanDungKyNang(), 457);
        veMotKetQua(g, "Cá Vua Biển Sâu", chienThangVan ? "Đã đánh bại" : "Chưa đánh bại", 496);
        if (dieuPhoi.layKyLucCaNhan() > 0)
            veMotKetQua(g, "Kỷ lục trên máy", String.format("%,d", dieuPhoi.layKyLucCaNhan()), 535);
        veNutDung(g, CHOI_LAI, "CHƠI LẠI  ·  R", troNutDung == 1, nhanNutDung == 1);
        veNutDung(g, KET_QUA_VE_CHINH, "VỀ MENU  ·  M", troNutDung == 2, nhanNutDung == 2);
    }

    private void veMotKetQua(Graphics2D g, String nhan, String giaTri, int y) {
        g.setFont(CHU_PHU);
        g.setColor(new Color(170, 211, 229));
        g.drawString(nhan, 432, y);
        g.setColor(Color.WHITE);
        g.drawString(giaTri, 844 - g.getFontMetrics().stringWidth(giaTri), y);
    }

    public void hienNhapDiemCao(int diem, int capDo) {
        SwingUtilities.invokeLater(
                () -> {
                    JFrame cha = (JFrame) SwingUtilities.getWindowAncestor(this);
                    HopThoaiNhapTen d = new HopThoaiNhapTen(cha, diem, capDo);
                    d.setVisible(true);
                    if (d.daGuiTen()) dieuPhoi.khiGuiDiemCao(d.layTenNguoiChoi(), diem, capDo);
                });
    }

    public void baoLuuThanhCong() {
        SwingUtilities.invokeLater(
                () ->
                        HopThoaiTroChoi.thongBao(
                                this, "Thành công", "Lưu bảng xếp hạng thành công!"));
    }

    public void baoLoiLuuDiem() {
        SwingUtilities.invokeLater(
                () ->
                        HopThoaiTroChoi.thongBao(
                                this, "Lỗi", "Lỗi khi lưu bảng xếp hạng. Vui lòng thử lại."));
    }

    @Override
    public void keyPressed(KeyEvent e) {
        boolean daTamDung = dieuPhoi.dangTamDung();
        boolean daHetVan = dieuPhoi.daKetThuc();
        dieuPhoi.khiNhanPhim(e.getKeyCode());
        if (daTamDung != dieuPhoi.dangTamDung() || daHetVan != dieuPhoi.daKetThuc()) {
            datLaiNhip();
            dongBoViTriChuot();
            baoDoiConTro();
            repaint();
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        dieuPhoi.khiThaPhim(e.getKeyCode());
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    public TrinhDieuPhoiTroChoi layDieuPhoi() {
        return dieuPhoi;
    }
}
