// Tập hợp thông số chung của sân chơi, chiến cơ và các cấp.
package vn.daichienbiensau.dieukhien;

public class CauHinhUngDung {

    // Màn hình
    public static final String TIEU_DE = "Đại Chiến Biển Sâu";
    // Sân rộng 1280 px. Tăng lên 1440 để có thêm chỗ né.
    public static final int CHIEU_RONG_SAN = 1280;
    // Sân cao 720 px. Tăng lên 800 để kéo dài đường bay.
    public static final int CHIEU_CAO_SAN = 720;
    // Thanh trạng thái cao 80 px. Tăng lên 90 để rộng hơn.
    public static final int CHIEU_CAO_THANH_TRANG_THAI = 80;
    // Nền trôi 40 px/s. Tăng lên 50 để tạo cảm giác bơi nhanh hơn.
    public static final double TOC_DO_TROI_NEN = 40.0;

    // Vòng lặp trò chơi
    // Mỗi giây chạy 60 bước.
    public static final int SO_BUOC_MOI_GIAY = 60;
    public static final double THOI_GIAN_MOI_BUOC_GIAY = 1.0 / SO_BUOC_MOI_GIAY;
    public static final long NANO_GIAY_MOI_GIAY = 1_000_000_000L;
    // Mỗi nhịp chạy bù tối đa 4 bước.
    public static final int SO_BUOC_BU_TOI_DA = 4;
    // Gọi cập nhật mỗi 15 ms.
    public static final int CHU_KY_CAP_NHAT_MS = 15;
    public static final int CHU_KY_KIEM_TRA_MS = 100;
    public static final boolean BAT_NHAT_KY = false;

    // Chiến cơ
    // Đi bằng phím với tốc độ 240 px/s. Tăng lên 300 để đi nhanh hơn.
    public static final int TOC_DO_NGUOI_CHOI = 240;

    // Đạn người chơi
    // Đạn bay lên 380 px/s. Tăng lên 420 để đến đích sớm hơn.
    public static final double TOC_DO_DAN_NGUOI_CHOI = 380;
    // Đạn thường gây 100 sát thương.
    public static final int SAT_THUONG_DAN_THUONG = 100;
    // Đạn vàng gây 250 sát thương.
    public static final int SAT_THUONG_DAN_VANG = 250;
    // Vũ khí lên tối đa mức 3.
    public static final int SO_LAN_DAN_TOI_DA = 3;
    // Hai loạt cách nhau 250 ms. Giảm còn 150 để bắn nhanh hơn.
    public static final int KHOANG_CACH_LUOT_BAN_MS = 250;

    // Mạng và hồi sinh
    // Bắt đầu với 3 mạng.
    public static final int SO_MANG_BAN_DAU = 3;
    // Trúng 2 đòn mất một mạng.
    public static final int SO_DON_MAT_MANG = 2;
    // Miễn sát thương 1 giây sau khi trúng đòn.
    public static final int THOI_GIAN_BAT_TU_MS = 1 * 1000;
    // Mốc 800 ms dự phòng, hiện không dùng để chớp khi hồi sinh.
    public static final int THOI_GIAN_CHOP_MS = 800;
    // Bảo vệ 10 giây sau hồi sinh.
    public static final int THOI_GIAN_BAO_VE_HOI_SINH_MS = 10 * 1000;

    // Kỹ năng Khiên
    public static final String ANH_KHIEN = "skill_shield.png";
    // Chặn 2 đòn.
    public static final int SO_DON_KHIEN_CHAN = 2;
    // Khiên tồn tại tối đa 20 giây.
    public static final int THOI_GIAN_KHIEN_MS = 20 * 1000;
    // Hồi sau 60 giây từ lúc bật.
    public static final int HOI_CHIEU_KHIEN_MS = 60 * 1000;

    // Kỹ năng Tăng tốc
    public static final String ANH_TANG_TOC = "skill_speed.png";
    // Tốc độ nhân 2.
    public static final int HE_SO_TANG_TOC = 2;
    public static final int TOC_DO_KHI_TANG_TOC = TOC_DO_NGUOI_CHOI * HE_SO_TANG_TOC;
    // Tăng tốc trong 30 giây.
    public static final int THOI_GIAN_TANG_TOC_MS = 30 * 1000;
    // Chờ thêm 15 giây sau khi hết tăng tốc.
    public static final int HOI_CHIEU_TANG_TOC_MS = 15 * 1000;

    // Kỹ năng Cào
    public static final String ANH_CAO = "skill_claw.png";
    // Xoáy bay 445 px/s. Tăng lên 500 để bay nhanh hơn.
    public static final double TOC_DO_CAO = 445;
    // Hồi sau 20 giây từ lúc tạo xoáy.
    public static final int HOI_CHIEU_CAO_MS = 20 * 1000;

    // Quái
    // Cấp đầu cách 850 ms giữa hai lượt bắn chung.
    public static final int KHOANG_BAN_DICH_DAU_MS = 850;
    // Mỗi cấp giảm 35 ms. Tăng lên 45 để tăng độ khó nhanh hơn.
    public static final int MUC_GIAM_KHOANG_BAN_MS = 35;
    // Hai lượt cách ít nhất 550 ms. Giảm còn 500 để tăng nhịp cuối trận.
    public static final int KHOANG_BAN_DICH_TOI_THIEU_MS = 550;

    // Đạn địch
    // Tối đa 50 viên trên sân.
    public static final int SO_DAN_DICH_TOI_DA = 50;
    public static final int SO_DAN_DICH_DU_TRU = 50;

    // Cá Vua Biển Sâu
    // Vào sân với tốc độ 72 px/s.
    public static final double TOC_DO_VUA_VAO_SAN = 72;
    // Giai đoạn một với tốc độ 84 px/s.
    public static final double TOC_DO_VUA_GIAI_DOAN_MOT = 84;
    // Giai đoạn hai với tốc độ 120 px/s.
    public static final double TOC_DO_VUA_GIAI_DOAN_HAI = 120;
    // Giai đoạn ba với tốc độ 156 px/s.
    public static final double TOC_DO_VUA_GIAI_DOAN_BA = 156;

    // Vật phẩm
    // Biến mất sau 2 giây chạm đáy.
    public static final int THOI_GIAN_CHO_NHAT_MS = 2 * 1000;
    // Nam châm hút trong 60 giây.
    public static final int THOI_GIAN_NAM_CHAM_MS = 60 * 1000;
    // Hút trong bán kính 150 px.
    public static final int BAN_KINH_NAM_CHAM = 150;
    // Hút với tốc độ 350 px/s.
    public static final int TOC_DO_HUT = 350;
    // Rơi 120 px/s.
    public static final int TOC_DO_ROI_VAT_PHAM = 120;

    // Tỷ lệ rơi đồ theo phần trăm
    // Sao rơi từ cấp 5.
    public static final int CAP_BAT_DAU_ROI_SAO = 5;
    // Tim rơi 3%.
    public static final double TY_LE_ROI_TIM = 3.0;
    // Khiên rơi 5%.
    public static final double TY_LE_ROI_KHIEN = 5.0;
    // Tăng tốc rơi 5%.
    public static final double TY_LE_ROI_TANG_TOC = 5.0;
    // Cào rơi 4%.
    public static final double TY_LE_ROI_CAO = 4.0;
    // Sao rơi 4.2%.
    public static final double TY_LE_ROI_SAO = 4.2;
    // Nam châm rơi 4%.
    public static final double TY_LE_ROI_NAM_CHAM = 4.0;
    // Nâng đạn rơi 7.8%.
    public static final double TY_LE_ROI_NANG_DAN = 7.8;

    // Cấp độ và điểm thưởng
    // Có 10 cấp. Nếu giảm còn 8, Cá Vua xuất hiện sau cấp 8.
    public static final int TONG_SO_CAP = 10;
    // Hạ bằng Cào cộng 35 điểm mỗi cấp sau cấp đầu.
    public static final int DIEM_THEM_CAO = 35;
    // Hạ bằng đạn cộng 55 điểm mỗi cấp sau cấp đầu.
    public static final int DIEM_THEM_DAN = 55;
    // Hạ Cá Vua được 18 000 điểm.
    public static final int DIEM_CA_VUA = 18_000;
    // Qua cấp nhận số cấp mới nhân 1200.
    public static final int DIEM_QUA_CAP = 1200;

    // Ô 0 có 1 lượt Khiên. Đổi 1 thành 2 để thêm một lượt đầu ván.
    public static int luotKyNangBanDau(int chiSo) {
        return chiSo == 0 ? 1 : 0;
    }

    public static void ghiNhatKy(String noiDung) {
        if (BAT_NHAT_KY) System.out.println("[DEBUG] " + noiDung);
    }
}
