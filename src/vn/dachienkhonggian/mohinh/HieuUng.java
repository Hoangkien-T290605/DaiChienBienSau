package vn.dachienkhonggian.mohinh;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

/** Hiệu ứng hạt va chạm, kết liễu, điện, nước và hút vật phẩm. */
public class HieuUng {
    /** Loại hiệu ứng quyết định màu sắc, sprite và cách các hạt chuyển động. */
    public enum Loai { NO, LOANG_NUOC, DIEN, THU_HUT }
    // Tâm hiệu ứng, tuổi hiện tại và giới hạn tuổi của hiệu ứng.
    // Tâm hiệu ứng tính theo pixel, tuổi và giới hạn tuổi tính theo số bước mô phỏng.
    private double x,y;
    private Loai loai;
    private int age=0, maxAge;
    // Mỗi phần tử là vận tốc và kích thước của một hạt độc lập.
    private double[] dx,dy;
    private int[] size;

    /** Tạo hiệu ứng loại loai tại tâm x, y với tuổi thọ theo loại và vận tốc hạt ngẫu nhiên. */
    public HieuUng(double x,double y,Loai loai){
        // Vụ nổ dùng 14 hạt trong 22 bước. Các loại khác dùng 8 hạt trong 30 bước.
        this.x=x;this.y=y;this.loai=loai;maxAge=loai==Loai.NO?22:30;
        int n=loai==Loai.NO?14:8;
        dx=new double[n];dy=new double[n];size=new int[n];
        createParticles(n);
    }
    /** Đặt lại tâm x, y, loại loai, tuổi và hạt rồi trả về chính hiệu ứng để tái sử dụng. */
    public HieuUng reset(double x,double y,Loai loai){
        this.x=x;this.y=y;
        this.loai=loai;
        age=0;maxAge=loai==Loai.NO?22:30;
        int n=loai==Loai.NO?14:8;
        // Chỉ cấp phát lại các mảng song song khi số hạt thay đổi giữa hai lần dùng.
        if(dx.length!=n){dx=new double[n];dy=new double[n];size=new int[n];}
        createParticles(n);
        return this;
    }
    /** Tạo n hạt, mỗi chỉ số lưu độ dịch chuyển ngang, dọc và kích thước của cùng một hạt. */
    private void createParticles(int n){
        for(int i=0;i<n;i++){
            // Chọn một góc trên cả vòng tròn và tách tốc độ theo cos, sin để hạt tỏa ra từ tâm.
            double a=ThreadLocalRandom.current().nextDouble(Math.PI*2);
            double s=ThreadLocalRandom.current().nextDouble(.5,2.8);
            dx[i]=Math.cos(a)*s;dy[i]=Math.sin(a)*s;size[i]=2+ThreadLocalRandom.current().nextInt(5);
        }
    }
    /** Cho biết hiệu ứng đã hết thời gian hiển thị. */
    public boolean done(){return age>=maxAge;}
    /** Cập nhật vị trí và tuổi của hiệu ứng thêm một nhịp. */
    public void update(){x+=Math.sin(age*.12)*.3;y+=loai==Loai.NO?0:-.15;age++;}
    /** Vẽ sprite kết liễu, các hạt và vòng sáng với alpha giảm dần theo tuổi. */
    public void draw(Graphics g){
        Graphics2D g2=(Graphics2D)g;
        Composite oldComposite=g2.getComposite();
        Stroke oldStroke=g2.getStroke();
        // Tỷ lệ tuổi càng lớn thì độ đục càng nhỏ, làm hiệu ứng mờ dần.
        float a=1f-age/(float)maxAge;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,a));
        Color c=loai==Loai.NO?new Color(255,210,80):loai==Loai.DIEN?new Color(100,240,255):new Color(70,210,255);
        // Ảnh nổ nở thêm 3 pixel mỗi bước và luôn được căn giữa.
        if(loai==Loai.NO){
            int sizeNow=42+age*3;
            TaiNguyenAnh.draw(g2,"hieu_ung_ket_lieu.png",(int)x-sizeNow/2,(int)y-sizeNow/2,sizeNow,sizeNow);
        }
        // Nhân độ dịch mỗi bước với tuổi để suy ra vị trí từng hạt mà không lưu thêm tọa độ.
        for(int i=0;i<dx.length;i++){
            double xx=x+dx[i]*age, yy=y+dy[i]*age;
            g2.setColor(c);g2.fillOval((int)xx-size[i]/2,(int)yy-size[i]/2,size[i],size[i]);
        }
        // Riêng loang nước và thu hút có thêm vòng tròn tiếp tục nở theo tuổi.
        if(loai==Loai.LOANG_NUOC||loai==Loai.THU_HUT){
            int r=4+age*2;g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),100));
            g2.setStroke(new BasicStroke(2));g2.drawOval((int)x-r,(int)y-r,r*2,r*2);
        }
        // Trả lại độ trong suốt và nét vẽ cũ để không ảnh hưởng vật thể vẽ sau.
        g2.setComposite(oldComposite);
        g2.setStroke(oldStroke);
    }
}