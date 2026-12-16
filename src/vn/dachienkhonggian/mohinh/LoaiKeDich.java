package vn.dachienkhonggian.mohinh;

/** Danh mục loại kẻ địch; mỗi mục gắn điểm thưởng và HP tối đa cơ sở. */
public enum LoaiKeDich {
    // Mỗi loài có điểm gốc, máu, tốc độ chiến đấu và vào sân (pixel/giây), tên ảnh và kiểu đạn.
    BEE(100,500,105,92,"CaThuong",DanKeDich.LoaiDan.GIOT),
    RED(160,1000,195,108,"CaNhanh",DanKeDich.LoaiDan.CUA),
    GIAP(260,2000,75,75,"CaBocGiap",DanKeDich.LoaiDan.RADIAL),
    PHUN_NUOC(320,2500,90,85,"CaPhunNuoc",DanKeDich.LoaiDan.NUOC),
    SUA_DIEN(380,3000,132,90,"SuaDien",DanKeDich.LoaiDan.DIEN);
    // Thông số bất biến được presenter dùng khi tính điểm và tạo quái.
    private final int baseScore,maxHp;
    private final double combatPixelsPerSecond, entryPixelsPerSecond;
    private final String leftSprite,rightSprite;
    private final DanKeDich.LoaiDan projectile;
    /** Gắn điểm score và máu hp với hai tốc độ, tên ảnh gốc sprite và đạn projectile của loài. */
    LoaiKeDich(int score,int hp,double combatPixelsPerSecond,double entryPixelsPerSecond,
               String sprite,DanKeDich.LoaiDan projectile){
        baseScore=score;maxHp=hp;
        this.combatPixelsPerSecond=combatPixelsPerSecond;
        this.entryPixelsPerSecond=entryPixelsPerSecond;
        // Sứa dùng một ảnh cho cả hai hướng, các loài khác ghép hậu tố theo hướng bơi.
        leftSprite=sprite+(sprite.equals("SuaDien")?".png":"_MatTrai.png");
        rightSprite=sprite+(sprite.equals("SuaDien")?".png":"_MatPhai.png");
        this.projectile=projectile;
    }
    /** Trả về điểm cơ sở khi loại quái này bị tiêu diệt. */
    public int getBaseScore(){return baseScore;}
    /** Trả về máu tối đa khi tạo cá thuộc loài này. */
    public int getMaxHp(){return maxHp;}
    /** Trả về tốc độ chiến đấu gốc trước khi nhân hệ số cấp. */
    public double getCombatPixelsPerSecond(){return combatPixelsPerSecond;}
    /** Trả về tốc độ dùng riêng cho quãng vào đội hình. */
    public double getEntryPixelsPerSecond(){return entryPixelsPerSecond;}
    /** Trả về ảnh hướng phải nếu facingRight bật, nếu không chọn ảnh hướng trái. */
    public String sprite(boolean facingRight){return facingRight?rightSprite:leftSprite;}
    /** Trả về kiểu đạn dùng khi loài này tấn công. */
    public DanKeDich.LoaiDan projectile(){return projectile;}
}
