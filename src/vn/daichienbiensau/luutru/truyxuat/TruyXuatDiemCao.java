// Đọc, ghi và giữ lại các điểm cao nhất trong SQLite.
package vn.daichienbiensau.luutru.truyxuat;

import vn.daichienbiensau.luutru.cauhinh.CauHinhCoSoDuLieu;
import vn.daichienbiensau.mohinh.DiemCao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TruyXuatDiemCao {
    public TruyXuatDiemCao() {
        khoiTaoDuLieu();
    }

    private void khoiTaoDuLieu() {
        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU)) {
            if (ketNoi != null) {
                System.out.println("✅ Đã kết nối SQLite");
                taoBang(ketNoi);
            }
        } catch (SQLException e) {
            System.err.println("❌ Không thể kết nối cơ sở dữ liệu: " + e.getMessage());
        }
    }

    private void taoBang(Connection ketNoi) throws SQLException {
        try (Statement cauLenh = ketNoi.createStatement()) {
            cauLenh.execute(CauHinhCoSoDuLieu.LENH_TAO_BANG);
            System.out.println("✅ Bảng 'high_scores' đã sẵn sàng");
        }
    }

    public boolean them(DiemCao diemCao) {
        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU);
                PreparedStatement lenhThem =
                        ketNoi.prepareStatement(CauHinhCoSoDuLieu.LENH_THEM_DIEM)) {
            lenhThem.setString(1, diemCao.layTenNguoiChoi());
            lenhThem.setInt(2, diemCao.layDiem());
            lenhThem.setInt(3, diemCao.layCapDatDuoc());

            int soDongThayDoi = lenhThem.executeUpdate();

            if (soDongThayDoi > 0) {
                System.out.println(
                        "✅ Đã lưu điểm cao: "
                                + diemCao.layTenNguoiChoi()
                                + " - "
                                + diemCao.layDiem());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("❌ Không thể thêm điểm cao: " + e.getMessage());
        }

        return false;
    }

    public List<DiemCao> layDiemDanDau(int gioiHan) {
        List<DiemCao> diemDanDau = new ArrayList<>();

        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU);
                PreparedStatement lenhThem =
                        ketNoi.prepareStatement(CauHinhCoSoDuLieu.LENH_LAY_DIEM_CAO)) {
            lenhThem.setInt(1, gioiHan);

            try (ResultSet tapKetQua = lenhThem.executeQuery()) {
                while (tapKetQua.next()) {
                    DiemCao diemCao =
                            new DiemCao(
                                    tapKetQua.getString("player_name"),
                                    tapKetQua.getInt("score"),
                                    tapKetQua.getInt("level_reached"),
                                    tapKetQua.getString("date_achieved"));
                    diemDanDau.add(diemCao);
                }
            }

            System.out.println("✅ Đã đọc " + diemDanDau.size() + " điểm cao");

        } catch (SQLException e) {
            System.err.println("❌ Không thể đọc bảng điểm: " + e.getMessage());
        }

        return diemDanDau;
    }

    public boolean laDiemCao(int diem) {
        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU)) {
            try (Statement cauLenh = ketNoi.createStatement();
                    ResultSet ketQuaDem = cauLenh.executeQuery(CauHinhCoSoDuLieu.LENH_DEM_DIEM)) {
                if (ketQuaDem.next()
                        && ketQuaDem.getInt(1) < CauHinhCoSoDuLieu.SO_DIEM_CAO_TOI_DA) {
                    return true;
                }
            }

            try (PreparedStatement lenhThem =
                    ketNoi.prepareStatement(CauHinhCoSoDuLieu.LENH_LAY_DIEM_THAP_NHAT)) {
                lenhThem.setInt(1, CauHinhCoSoDuLieu.SO_DIEM_CAO_TOI_DA);
                try (ResultSet ketQuaNhoNhat = lenhThem.executeQuery()) {
                    return ketQuaNhoNhat.next() && diem > ketQuaNhoNhat.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Không thể kiểm tra điểm cao: " + e.getMessage());
        }

        return false;
    }

    public void xoaDiemCu() {
        try (Connection ketNoi = DriverManager.getConnection(CauHinhCoSoDuLieu.DIA_CHI_DU_LIEU);
                PreparedStatement lenhThem =
                        ketNoi.prepareStatement(CauHinhCoSoDuLieu.LENH_XOA_DIEM_CU)) {
            lenhThem.setInt(1, CauHinhCoSoDuLieu.SO_DIEM_CAO_TOI_DA);
            int soDongDaXoa = lenhThem.executeUpdate();

            if (soDongDaXoa > 0) {
                System.out.println("🧹 Đã xóa " + soDongDaXoa + " điểm cũ");
            }

        } catch (SQLException e) {
            System.err.println("❌ Lỗi al limpiar điểm cũ: " + e.getMessage());
        }
    }
}
