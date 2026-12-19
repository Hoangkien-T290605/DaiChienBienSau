// Lưu tên, điểm, cấp đạt được và ngày lập thành tích.
package vn.daichienbiensau.mohinh;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DiemCao {
    private final String tenNguoiChoi;
    private final int diem;
    private final int capDatDuoc;
    private final LocalDateTime ngayDat;

    public DiemCao(String tenNguoiChoi, int diem, int capDatDuoc, String ngayDat) {
        this.tenNguoiChoi = tenNguoiChoi;
        this.diem = diem;
        this.capDatDuoc = capDatDuoc;

        this.ngayDat = LocalDateTime.parse(ngayDat.replace(" ", "T"));
    }

    public DiemCao(String tenNguoiChoi, int diem, int capDatDuoc) {
        this.tenNguoiChoi = tenNguoiChoi;
        this.diem = diem;
        this.capDatDuoc = capDatDuoc;

        this.ngayDat = LocalDateTime.now();
    }

    public String layTenNguoiChoi() {
        return tenNguoiChoi;
    }

    public int layDiem() {
        return diem;
    }

    public int layCapDatDuoc() {
        return capDatDuoc;
    }

    public LocalDateTime layNgayDat() {
        return ngayDat;
    }

    public String dinhDangNgay() {
        return ngayDat.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
    }

    @Override
    public String toString() {
        return String.format(
                "%s - %d pts (Level %d) - %s", tenNguoiChoi, diem, capDatDuoc, dinhDangNgay());
    }
}
