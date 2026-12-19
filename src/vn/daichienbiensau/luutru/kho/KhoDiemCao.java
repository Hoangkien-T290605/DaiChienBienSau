// Xét điều kiện ghi điểm và lấy bảng xếp hạng.
package vn.daichienbiensau.luutru.kho;

import vn.daichienbiensau.luutru.truyxuat.TruyXuatDiemCao;
import vn.daichienbiensau.mohinh.DiemCao;

import java.util.List;

public class KhoDiemCao {
    private final TruyXuatDiemCao truyXuatDiem;

    public KhoDiemCao() {
        this.truyXuatDiem = new TruyXuatDiemCao();
    }

    public boolean luuDiemCao(String tenNguoiChoi, int diem, int capDatDuoc) {
        DiemCao diemCao = new DiemCao(tenNguoiChoi, diem, capDatDuoc);
        boolean thanhCong = truyXuatDiem.them(diemCao);

        if (thanhCong) {
            truyXuatDiem.xoaDiemCu();
        }

        return thanhCong;
    }

    public List<DiemCao> layDiemCao() {
        // Hiển thị tối đa 10 thành tích cao nhất.
        return truyXuatDiem.layDiemDanDau(10);
    }

    public boolean duDieuKien(int diem) {
        return truyXuatDiem.laDiemCao(diem);
    }
}
