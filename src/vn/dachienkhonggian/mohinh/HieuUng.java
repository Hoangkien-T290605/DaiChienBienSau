package vn.dachienkhonggian.mohinh;

import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

/** Hiệu ứng hạt va chạm, kết liễu, điện, nước và hút vật phẩm. */
public class HieuUng {
    /** Loại hiệu ứng quyết định màu sắc, sprite và cách các hạt chuyển động. */
    public enum Loai { NO, LOANG_NUOC, DIEN, THU_HUT }
    // Tâm hiệu ứng, tuổi hiện tại và giới hạn tuổi của hiệu ứng.
    private double x,y;
    private Loai loai;
    private int age=0, maxAge;
    // Mỗi phần tử là vận tốc và kích thước của một hạt độc lập.
    private double[] dx,dy;
    private int[] size;

    /** Khởi tạo vị trí, tuổi thọ và vận tốc ngẫu nhiên của các hạt hiệu ứng. */
    public HieuUng(double x,double y,Loai loai){
        this.x=x;this.y=y;this.loai=loai;maxAge=loai==Loai.NO?22:30;
        int n=loai==Loai.NO?14:8;
        dx=new double[n];dy=new double[n];size=new int[n];
        createParticles(n);
    }
    /** Tái khởi tạo hiệu ứng lấy từ pool nhưng giữ nguyên tuổi thọ và hình dáng. */
    public HieuUng reset(double x,double y,Loai loai){
        this.x=x;this.y=y;
        this.loai=loai;
        age=0;maxAge=loai==Loai.NO?22:30;
        int n=loai==Loai.NO?14:8;
        if(dx.length!=n){dx=new double[n];dy=new double[n];size=new int[n];}
        createParticles(n);
        return this;
    }
    private void createParticles(int n){
        for(int i=0;i<n;i++){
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
        float a=1f-age/(float)maxAge;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,a));
        Color c=loai==Loai.NO?new Color(255,210,80):loai==Loai.DIEN?new Color(100,240,255):new Color(70,210,255);
        if(loai==Loai.NO){
            int sizeNow=42+age*3;
            TaiNguyenAnh.draw(g2,"hieu_ung_ket_lieu.png",(int)x-sizeNow/2,(int)y-sizeNow/2,sizeNow,sizeNow);
        }
        for(int i=0;i<dx.length;i++){
            double xx=x+dx[i]*age, yy=y+dy[i]*age;
            g2.setColor(c);g2.fillOval((int)xx-size[i]/2,(int)yy-size[i]/2,size[i],size[i]);
        }
        if(loai==Loai.LOANG_NUOC||loai==Loai.THU_HUT){
            int r=4+age*2;g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),100));
            g2.setStroke(new BasicStroke(2));g2.drawOval((int)x-r,(int)y-r,r*2,r*2);
        }
        g2.setComposite(oldComposite);
        g2.setStroke(oldStroke);
    }
}