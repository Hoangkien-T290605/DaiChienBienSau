// Xử lý lựa chọn của người chơi trên màn hình chính.
package vn.daichienbiensau.dieuphoi;

import vn.daichienbiensau.giaodien.GiaoDienManHinhChinh;
import vn.daichienbiensau.luutru.kho.KhoDiemCao;
import vn.daichienbiensau.mohinh.DiemCao;

import java.awt.event.KeyEvent;
import java.util.List;

public class TrinhDieuPhoiManHinhChinh {
    private GiaoDienManHinhChinh giaoDien;
    private KhoDiemCao khoDiemCao;
    private int mucDaChon = 0;

    private final String[] cacLuaChon = {
        "BẮT ĐẦU", "BẢNG XẾP HẠNG", "CÀI ĐẶT", "BÁCH KHOA BIỂN SÂU", "THÀNH TỰU", "THOÁT"
    };
    private boolean batDauChoi = false;
    private boolean hienDiemCao = false;
    private boolean hienCaiDat = false;
    private boolean thoatTroChoi = false;

    public TrinhDieuPhoiManHinhChinh() {
        this.khoDiemCao = new KhoDiemCao();
    }

    public void datGiaoDien(GiaoDienManHinhChinh giaoDien) {
        this.giaoDien = giaoDien;
    }

    public void khiNhanPhim(int maPhim) {
        switch (maPhim) {
            case KeyEvent.VK_UP:
                chonMucTren();
                break;
            case KeyEvent.VK_DOWN:
                chonMucDuoi();
                break;
            case KeyEvent.VK_ENTER:
            case KeyEvent.VK_SPACE:
                chonMucHienTai();
                break;
            case KeyEvent.VK_ESCAPE:
                if (hienDiemCao || hienCaiDat) {
                    hienDiemCao = false;
                    hienCaiDat = false;
                    giaoDien.hienTrangChinh();
                }
                break;
        }
    }

    private void chonMucTren() {
        if (!hienDiemCao && !hienCaiDat) {
            mucDaChon = (mucDaChon - 1 + cacLuaChon.length) % cacLuaChon.length;
            giaoDien.capNhatMucChon(mucDaChon);
        }
    }

    private void chonMucDuoi() {
        if (!hienDiemCao && !hienCaiDat) {
            mucDaChon = (mucDaChon + 1) % cacLuaChon.length;
            giaoDien.capNhatMucChon(mucDaChon);
        }
    }

    private void chonMucHienTai() {
        switch (mucDaChon) {
            case 0:
                batDauChoi = true;
                break;

            case 1:
                hienDiemCao = true;
                giaoDien.hienBangDiem(layBangDiem());
                break;

            case 2:
                hienCaiDat = true;
                giaoDien.hienTrangCaiDat();
                break;

            case 3:
                giaoDien.hienTraCuu(false);
                break;

            case 4:
                giaoDien.hienTraCuu(true);
                break;

            case 5:
                thoatTroChoi = true;
                break;
        }
    }

    public void chonMuc(int chiSo) {
        if (chiSo < 0 || chiSo >= cacLuaChon.length || hienDiemCao || hienCaiDat) return;
        mucDaChon = chiSo;
        if (giaoDien != null) giaoDien.capNhatMucChon(chiSo);
    }

    private List<DiemCao> layBangDiem() {
        return khoDiemCao.layDiemCao();
    }

    public boolean yeuCauChoi() {
        return batDauChoi;
    }

    public boolean dangHienDiemCao() {
        return hienDiemCao;
    }

    public boolean dangHienCaiDat() {
        return hienCaiDat;
    }

    public boolean yeuCauThoat() {
        return thoatTroChoi;
    }

    public String[] layCacLuaChon() {
        return cacLuaChon;
    }

    public int layMucDaChon() {
        return mucDaChon;
    }

    public void huyYeuCauChoi() {
        batDauChoi = false;
    }

    public void huyYeuCauThoat() {
        thoatTroChoi = false;
    }

    public void datLaiTrangThai() {
        hienDiemCao = false;
        hienCaiDat = false;
        mucDaChon = 0;
    }

    public void datLaiManHinhPhu() {
        hienDiemCao = false;
        hienCaiDat = false;
        batDauChoi = false;
    }

    public void vaoCaiDat() {
        hienDiemCao = false;
        hienCaiDat = true;
    }

    public void vaoBangDiem() {
        hienDiemCao = true;
        hienCaiDat = false;
    }
}
