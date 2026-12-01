package vn.dachienkhonggian.mohinh;

/** Danh mục loại kẻ địch; mỗi mục gắn điểm thưởng và HP tối đa cơ sở. */
public enum LoaiKeDich {
    BEE(100,500), RED(160,1000), GIAP(260,2000), PHUN_NUOC(320,2500), SUA_DIEN(380,3000), BOSS(1000,10000);
    // Thông số bất biến được presenter dùng khi tính điểm và tạo quái.
    private final int baseScore,maxHp;
    LoaiKeDich(int score,int hp){baseScore=score;maxHp=hp;}
    /** Trả về điểm cơ sở khi loại quái này bị tiêu diệt. */
    public int getBaseScore(){return baseScore;} public int getMaxHp(){return maxHp;}
}
