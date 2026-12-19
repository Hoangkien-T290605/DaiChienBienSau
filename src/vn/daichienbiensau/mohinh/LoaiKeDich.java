// Quy định điểm, máu, tốc độ, hình ảnh và loại đạn của từng quái.
package vn.daichienbiensau.mohinh;

public enum LoaiKeDich {
    // 100 điểm, 500 máu. Bơi 105 px/s, vào sân 92 px/s.
    CA_THUONG(100, 500, 105, 92, "CaThuong", DanKeDich.LoaiDan.GIOT),

    // 160 điểm, 1000 máu. Bơi 195 px/s, vào sân 108 px/s.
    CA_NHANH(160, 1000, 195, 108, "CaNhanh", DanKeDich.LoaiDan.CUA),

    // 260 điểm, 2000 máu. Bơi 75 px/s, vào sân 75 px/s.
    CA_BOC_GIAP(260, 2000, 75, 75, "CaBocGiap", DanKeDich.LoaiDan.TOA_TRON),

    // 320 điểm, 2500 máu. Bơi 90 px/s, vào sân 85 px/s.
    CA_PHUN_NUOC(320, 2500, 90, 85, "CaPhunNuoc", DanKeDich.LoaiDan.NUOC),

    // 380 điểm, 3000 máu. Bơi 132 px/s, vào sân 90 px/s.
    SUA_DIEN(380, 3000, 132, 90, "SuaDien", DanKeDich.LoaiDan.DIEN);
    private final int diemCoBan, mauToiDa;
    private final double tocDoChienDau, tocDoVaoSan;
    private final String anhTrai, anhPhai;

    private final DanKeDich.LoaiDan kieuDan;

    LoaiKeDich(
            int diem,
            int mauHienTai,
            double tocDoChienDau,
            double tocDoVaoSan,
            String anhHienThi,
            DanKeDich.LoaiDan kieuDan) {
        diemCoBan = diem;
        mauToiDa = mauHienTai;
        this.tocDoChienDau = tocDoChienDau;
        this.tocDoVaoSan = tocDoVaoSan;

        anhTrai = anhHienThi + (anhHienThi.equals("SuaDien") ? ".png" : "_MatTrai.png");
        anhPhai = anhHienThi + (anhHienThi.equals("SuaDien") ? ".png" : "_MatPhai.png");
        this.kieuDan = kieuDan;
    }

    public int layDiemCoBan() {
        return diemCoBan;
    }

    public int layGioiHanMau() {
        return mauToiDa;
    }

    public double layTocDoChienDau() {
        return tocDoChienDau;
    }

    public double layTocDoVaoSan() {
        return tocDoVaoSan;
    }

    public String anhHienThi(boolean quaySangPhai) {
        return quaySangPhai ? anhPhai : anhTrai;
    }

    public DanKeDich.LoaiDan kieuDan() {
        return kieuDan;
    }
}
