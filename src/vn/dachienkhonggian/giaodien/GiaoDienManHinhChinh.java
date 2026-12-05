package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.mohinh.DiemCao;
import vn.dachienkhonggian.dieuphoi.TrinhDieuPhoiManHinhChinh;
import vn.dachienkhonggian.mohinh.TaiNguyenAnh;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import java.util.List;
import java.awt.image.BufferedImage;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Vẽ menu, bảng xếp hạng và hướng dẫn; xử lý chuột và bàn phím cho các mục menu.
 * Các nút được dựng trực tiếp bằng Java2D để giữ phong cách kính phát sáng mà
 * không phụ thuộc vào ảnh nút tĩnh.
 */
public class GiaoDienManHinhChinh extends JPanel implements KeyListener {
    // Presenter giữ trạng thái lựa chọn và chuyển các lệnh menu thành hành động.
    private TrinhDieuPhoiManHinhChinh presenter;
    private boolean showingMainMenu=true, showingHighScores=false, showingSettings=false, showingControls=false;
    private List<DiemCao> highScores;
    private final BufferedImage menuBackground=TaiNguyenAnh.get("Backgroud_Modau.png");
    // Chỉ số mục đang rê chuột, nhấn chuột hoặc được giữ để hoàn tất thao tác nhấn-thả.
    private int hoveredOption=-1;
    private int pressedOption=-1;
    private int armedOption=-1;
    private Runnable exitGameAction;
    private Runnable toggleFullscreenAction;
    private boolean fullscreenEnabled;
    private int waitingControl=-1;

    // Hệ tọa độ thiết kế chuẩn; nội dung được co giãn đồng đều theo panel thực tế.
    private static final int W=1280,H=720;
    private static final int BUTTON_X=420, BUTTON_Y=300;
    private static final int BUTTON_WIDTH=440, BUTTON_HEIGHT=54, BUTTON_STEP=66;
    // Mỗi nút có sắc độ riêng nhưng cùng nền xanh biển để giữ thống nhất thị giác.
    private static final Color[] BUTTON_ACCENTS={
        new Color(90,238,226), new Color(235,207,146),
        new Color(100,211,245), new Color(184,157,245)
    };
    private static final Color[] BUTTON_TOPS={
        new Color(14,101,132), new Color(16,75,111),
        new Color(10,87,130), new Color(54,58,119)
    };
    private static final Color[] BUTTON_BOTTOMS={
        new Color(3,43,82), new Color(3,36,73),
        new Color(3,42,82), new Color(24,27,72)
    };

    /** Nạp presenter, đăng ký tương tác và khởi động hoạt ảnh nhẹ của menu. */
    public GiaoDienManHinhChinh(){
        setupView();
        presenter=new TrinhDieuPhoiManHinhChinh();
        presenter.setView(this);
    }

    /** Đặt kích thước chuẩn, nhận phím và gắn tương tác chuột cho các nút. */
    private void setupView(){
        setPreferredSize(new Dimension(W,H));
        setBackground(new Color(2,12,42));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(new MouseAdapter(){
            @Override public void mousePressed(MouseEvent e){
                requestFocusInWindow();
                int[] point=toWorld(e.getX(),e.getY());
                if(point==null)return;
                if(showingControls&&waitingControl==10){
                    String conflict=CauHinhDieuKhien.getInstance().assignMouseShoot(e.getButton());
                    if(conflict==null){
                        CauHinhDieuKhien.getInstance().save();
                        waitingControl=-1;
                        repaint();
                    }else{
                        showBindingError(conflict);
                    }
                    e.consume();
                    return;
                }
                if(showingSettings){
                    handleSettingsClick(point[0],point[1]);
                    return;
                }
                if(showingControls){
                    handleControlClick(point[0],point[1]);
                    return;
                }
                if(!showingMainMenu)return;
                for(int i=0;i<4;i++){
                    if(menuOptionBounds(i).contains(point[0],point[1])){
                        armedOption=i;
                        pressedOption=i;
                        presenter.selectMenuOption(i);
                        repaint();
                        return;
                    }
                }
            }
            @Override public void mouseReleased(MouseEvent e){
                int option=armedOption;
                armedOption=-1;
                pressedOption=-1;
                repaint();
                int[] point=toWorld(e.getX(),e.getY());
                if(option>=0&&point!=null&&menuOptionBounds(option).contains(point[0],point[1])){
                    dispatchKey(KeyEvent.VK_ENTER);
                }
            }
        });
        addMouseMotionListener(new MouseAdapter(){
            @Override public void mouseMoved(MouseEvent e){
                int[] point=toWorld(e.getX(),e.getY());
                int next=-1;
                if(point!=null&&showingMainMenu){
                    for(int i=0;i<4;i++)if(menuOptionBounds(i).contains(point[0],point[1])){next=i;break;}
                }
                if(next!=hoveredOption){
                    hoveredOption=next;
                    setCursor(Cursor.getPredefinedCursor(next>=0?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }
        });
    }

    /** Vẽ background trước, sau đó co giãn nội dung theo vùng hiển thị. */
    @Override protected void paintComponent(Graphics g){
        super.paintComponent(g);
        Graphics2D g2=(Graphics2D)g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        drawBackgroundCover(g2,getWidth(),getHeight());
        double scale=Math.min(getWidth()/(double)W,getHeight()/(double)H);
        int ox=(int)((getWidth()-W*scale)/2), oy=(int)((getHeight()-H*scale)/2);
        g2.translate(ox,oy);g2.scale(scale,scale);
        drawOcean(g2);
        if(showingMainMenu)drawMainMenu(g2);
        else if(showingHighScores)drawHighScoresScreen(g2);
        else if(showingSettings)drawSettingsScreen(g2);
        else if(showingControls)drawControlsScreen(g2);
        g2.dispose();
    }

    /** Tạo lớp phủ tối nhẹ để chữ và nút dễ đọc trên ảnh menu. */
    private void drawOcean(Graphics2D g){
        g.setColor(new Color(0,12,40,38));g.fillRect(0,0,W,H);
    }

    /** Phủ kín vùng vẽ bằng ảnh nền, giữ tỷ lệ gốc và cắt phần thừa ở giữa. */
    private void drawBackgroundCover(Graphics2D g,int width,int height){
        if(width<=0||height<=0)return;
        double scale=Math.max(width/(double)menuBackground.getWidth(),height/(double)menuBackground.getHeight());
        int drawWidth=(int)Math.ceil(menuBackground.getWidth()*scale);
        int drawHeight=(int)Math.ceil(menuBackground.getHeight()*scale);
        g.drawImage(menuBackground,(width-drawWidth)/2,(height-drawHeight)/2,drawWidth,drawHeight,null);
    }


    /** Vẽ menu chính công nghệ gồm đúng bốn nút góc cắt. */
    private void drawMainMenu(Graphics2D g){
        String[] options=presenter.getMenuOptions();
        int selected=presenter.getSelectedOption();
        for(int i=0;i<options.length;i++){
            drawMenuButton(g,i,menuOptionBounds(i),options[i],i==selected,i==hoveredOption,i==pressedOption);
        }
    }

    /**
     * Dựng một nút theo từng lớp: bóng, quầng sáng, nền chuyển sắc, phản chiếu,
     * vệt năng lượng cong, viền và chữ. Các trạng thái chỉ đổi cường độ/màu,
     * không đổi kích thước hay vị trí nút.
     */
    private void drawMenuButton(Graphics2D g,int index,Rectangle bounds,String label,
            boolean selected,boolean hovered,boolean pressed){
        Graphics2D button=(Graphics2D)g.create();
        if(pressed)button.translate(0,2);

        Color accent=BUTTON_ACCENTS[index];
        boolean active=selected||hovered;
        int pulse=active?12:0;
        Shape silhouette=buttonShape(bounds);

        // Bóng lệch thấp tạo chiều sâu mà không làm nút giống một khung cứng.
        button.setColor(new Color(0,8,32,115));
        button.fill(buttonShape(new Rectangle(bounds.x,bounds.y+4,bounds.width,bounds.height)));

        // Quầng cyan/tím/vàng mờ nằm dưới viền chính, tăng nhẹ khi rê hoặc chọn.
        button.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),active?24+pulse:12));
        button.setStroke(new BasicStroke(active?7f:4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        button.draw(silhouette);

        Color upper=active?BUTTON_TOPS[index].brighter():BUTTON_TOPS[index];
        Color lower=active?BUTTON_BOTTOMS[index].brighter():BUTTON_BOTTOMS[index];
        upper=new Color(upper.getRed(),upper.getGreen(),upper.getBlue(),active?244:235);
        lower=new Color(lower.getRed(),lower.getGreen(),lower.getBlue(),active?250:245);
        button.setPaint(new GradientPaint(bounds.x,bounds.y,upper,bounds.x,bounds.y+bounds.height,lower));
        button.fill(silhouette);

        // Ánh sáng loang từ đầu trái hòa vào nền kính; clip giữ toàn bộ hiệu ứng trong viên nang.
        Shape oldClip=button.getClip();
        button.clip(silhouette);
        button.setPaint(new RadialGradientPaint(
                new Point2D.Float(bounds.x+bounds.width*.20f,bounds.y+bounds.height*.34f),bounds.width*.78f,
                new float[]{0f,.52f,1f},
                new Color[]{
                    new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),active?58+pulse:34),
                    new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),active?22:14),
                    new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),0)
                }));
        button.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);

        // Dải phản chiếu mỏng ở nửa trên mô phỏng bề mặt kính bóng.
        Path2D reflection=new Path2D.Double();
        reflection.moveTo(bounds.x+bounds.height/2.0,bounds.y+3);
        reflection.curveTo(bounds.x+bounds.width*.32,bounds.y+1,bounds.x+bounds.width*.68,bounds.y+1,
                bounds.x+bounds.width-bounds.height/2.0,bounds.y+3);
        reflection.curveTo(bounds.x+bounds.width*.72,bounds.y+15,bounds.x+bounds.width*.28,bounds.y+15,
                bounds.x+bounds.height/2.0,bounds.y+3);
        reflection.closePath();
        button.setPaint(new GradientPaint(bounds.x,bounds.y,new Color(216,252,255,active?48:32),
                bounds.x,bounds.y+16,new Color(135,226,255,0)));
        button.fill(reflection);

        // Hai nét Bezier rất mảnh gợi dòng năng lượng dưới nước, không thêm biểu tượng.
        Path2D wave=new Path2D.Double();
        wave.moveTo(bounds.x+bounds.width*.13,bounds.y+bounds.height*.69);
        wave.curveTo(bounds.x+bounds.width*.27,bounds.y+bounds.height*.36,
                bounds.x+bounds.width*.40,bounds.y+bounds.height*.87,
                bounds.x+bounds.width*.54,bounds.y+bounds.height*.54);
        wave.curveTo(bounds.x+bounds.width*.68,bounds.y+bounds.height*.23,
                bounds.x+bounds.width*.80,bounds.y+bounds.height*.76,
                bounds.x+bounds.width*.89,bounds.y+bounds.height*.42);
        button.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),active?42:25));
        button.setStroke(new BasicStroke(1.1f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        button.draw(wave);
        Path2D secondWave=new Path2D.Double();
        secondWave.moveTo(bounds.x+bounds.width*.18,bounds.y+bounds.height*.80);
        secondWave.curveTo(bounds.x+bounds.width*.31,bounds.y+bounds.height*.61,
                bounds.x+bounds.width*.43,bounds.y+bounds.height*.91,
                bounds.x+bounds.width*.56,bounds.y+bounds.height*.70);
        button.setColor(new Color(185,245,255,active?26:15));
        button.setStroke(new BasicStroke(.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        button.draw(secondWave);
        button.setClip(oldClip);

        // Một viền chính mảnh; độ sáng thay đổi theo mục đang tương tác.
        button.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),
                selected?225:hovered?190:135));
        button.setStroke(new BasicStroke(selected?1.8f:1.25f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        button.draw(silhouette);

        if(hovered){
            oldClip=button.getClip();
            button.clip(silhouette);
            button.setPaint(new RadialGradientPaint(
                    new Point2D.Float(bounds.x+bounds.width*.22f,bounds.y+bounds.height/2f),bounds.width*.62f,
                    new float[]{0f,.55f,1f},
                    new Color[]{
                        new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),38+pulse),
                        new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),12),
                        new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),0)
                    }));
            button.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);
            button.setClip(oldClip);
        }

        if(selected){
            button.setColor(new Color(220,252,255,115+pulse));
            button.setStroke(new BasicStroke(1.45f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            button.draw(silhouette);
        }
        if(pressed){
            button.setColor(new Color(220,252,255,48));
            button.fill(silhouette);
        }

        // Chỉ dùng nhãn chữ, căn tâm theo cả chiều ngang lẫn chiều dọc.
        button.setColor(new Color(244,253,255,active?255:238));
        button.setFont(new Font("Dialog",Font.BOLD,index==0?20:19));
        FontMetrics metrics=button.getFontMetrics();
        int baseline=bounds.y+(bounds.height-metrics.getHeight())/2+metrics.getAscent();
        button.drawString(label,bounds.x+(bounds.width-metrics.stringWidth(label))/2,baseline);
        button.dispose();
    }

    private Shape buttonShape(Rectangle bounds){
        int c=18;
        Path2D shape=new Path2D.Double();
        shape.moveTo(bounds.x+c,bounds.y);
        shape.lineTo(bounds.x+bounds.width-c,bounds.y);
        shape.lineTo(bounds.x+bounds.width,bounds.y+c);
        shape.lineTo(bounds.x+bounds.width,bounds.y+bounds.height-c);
        shape.lineTo(bounds.x+bounds.width-c,bounds.y+bounds.height);
        shape.lineTo(bounds.x+c,bounds.y+bounds.height);
        shape.lineTo(bounds.x,bounds.y+bounds.height-c);
        shape.lineTo(bounds.x,bounds.y+c);
        shape.closePath();
        return shape;
    }

    /** Tính vùng tương tác từng mục; cùng tọa độ với hình vẽ và khoảng cách đều. */
    private Rectangle menuOptionBounds(int index){
        return new Rectangle(BUTTON_X,BUTTON_Y+index*BUTTON_STEP,BUTTON_WIDTH,BUTTON_HEIGHT);
    }

    /** Đổi tọa độ chuột về hệ tọa độ menu, loại bỏ viền trống khi co giãn panel. */
    private int[] toWorld(int mx,int my){
        double scale=Math.min(getWidth()/(double)W,getHeight()/(double)H);
        if(scale<=0)return null;
        int ox=(int)((getWidth()-W*scale)/2),oy=(int)((getHeight()-H*scale)/2);
        if(mx<ox||my<oy||mx>=ox+W*scale||my>=oy+H*scale)return null;
        return new int[]{(int)((mx-ox)/scale),(int)((my-oy)/scale)};
    }

    private void center(Graphics2D g,String s,int cx,int y){
        FontMetrics fm=g.getFontMetrics();
        g.drawString(s,cx-fm.stringWidth(s)/2,y);
    }

    /** Vẽ danh sách tối đa mười điểm cao lấy từ SQLite. */
    private void drawHighScoresScreen(Graphics2D g){
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,42));center(g,"BẢNG XẾP HẠNG",W/2,82);
        panel(g,220,115,840,470);
        g.setColor(new Color(130,225,255));g.setFont(new Font("Dialog",Font.BOLD,15));
        g.drawString("HẠNG",255,155);g.drawString("NGƯỜI CHƠI",350,155);g.drawString("ĐIỂM",650,155);
        g.drawString("CẤP",800,155);g.drawString("NGÀY",900,155);
        if(highScores!=null&&!highScores.isEmpty()){
            for(int i=0;i<highScores.size()&&i<10;i++){
                DiemCao s=highScores.get(i);int y=190+i*34;
                if(i%2==0){g.setColor(new Color(20,55,95,150));g.fillRoundRect(240,y-22,800,29,12,12);}
                g.setColor(i==0?new Color(255,220,95):Color.WHITE);
                g.setFont(new Font("Dialog",Font.BOLD,14));
                g.drawString("#"+(i+1),255,y);
                g.drawString(s.getPlayerName(),350,y);
                g.drawString(String.format("%,d",s.getScore()),650,y);
                g.drawString(""+s.getLevelReached(),800,y);
                g.drawString(s.getFormattedDate(),900,y);
            }
        }else{
            g.setColor(Color.LIGHT_GRAY);g.setFont(new Font("Dialog",Font.PLAIN,19));
            center(g,"Chưa có điểm nào được ghi nhận",W/2,350);
        }
        g.setColor(new Color(130,225,255));g.setFont(new Font("Dialog",Font.BOLD,14));
        center(g,"ESC để quay lại menu chính",W/2,620);
    }

    /** Render the settings screen with only implemented display/control actions. */
    private void drawSettingsScreen(Graphics2D g){
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,40));center(g,"CÀI ĐẶT",W/2,82);
        panel(g,70,105,1140,500);

        g.setColor(new Color(120,230,255));g.setFont(new Font("Dialog",Font.BOLD,19));
        g.drawString("HIỂN THỊ",110,150);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,16));
        g.drawString("TOÀN MÀN HÌNH",110,188);
        drawToggle(g,290,164,fullscreenState(),true);

        g.setColor(new Color(120,230,255));g.setFont(new Font("Dialog",Font.BOLD,19));
        g.drawString("ĐIỀU KHIỂN",110,260);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,15));
        g.drawString("Phím bắn • Phím di chuyển • Chuột • Tự động bắn",110,292);
        drawActionButton(g,110,315,250,46,"MỞ ĐIỀU KHIỂN");

        g.setColor(new Color(255,190,115));g.setFont(new Font("Dialog",Font.BOLD,19));
        g.drawString("HƯỚNG DẪN",650,150);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,14));
        g.drawString("DI CHUYỂN  Mũi tên hoặc chuột",650,188);
        g.drawString("TẤN CÔNG   SPACE / chuột đã gán",650,216);
        g.drawString("KỸ NĂNG     Q Khiên • W Tốc độ • E Cào",650,244);
        g.drawString("TẠM DỪNG    P hoặc ESC",650,272);
        g.drawString("VẬT PHẨM    Nhặt đạn, khiên, tốc độ, cào, sao",650,300);
        g.drawString("MỤC TIÊU    Vượt 10 cấp và hạ Cá Vua",650,328);
        g.drawString("Chú ý: vật phẩm rơi có thể được giữ sang cấp.",650,356);

        drawActionButton(g,495,520,290,48,"QUAY LẠI");
    }

    /** Render the dedicated two-column control remapping screen. */
    private void drawControlsScreen(Graphics2D g){
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,38));center(g,"ĐIỀU CHỈNH ĐIỀU KHIỂN",W/2,70);
        panel(g,70,92,1140,525);
        CauHinhDieuKhien c=CauHinhDieuKhien.getInstance();

        drawControlSection(g,90,110,520,175,"TẤN CÔNG",new Color(255,190,115));
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,17));
        g.drawString("GÁN PHÍM BẮN",115,195);
        drawBindingButton(g,350,164,220,42,10,controlShootName(c));
        g.drawString("TỰ ĐỘNG BẮN",115,250);
        drawToggle(g,350,226,c.isAutoShoot(),true);

        drawControlSection(g,640,110,550,235,"KỸ NĂNG",new Color(120,230,255));
        drawControlRow(g,685,950,190,190,"KHIÊN",4,c.getShield());
        drawControlRow(g,685,950,190,236,"TỐC",5,c.getSpeed());
        drawControlRow(g,685,950,190,282,"CÀO",6,c.getClaw());

        drawControlSection(g,90,305,520,205,"DI CHUYỂN",new Color(120,230,255));
        drawControlRow(g,115,190,150,390,"LÊN",0,c.getUp());
        drawControlRow(g,355,440,150,390,"XUỐNG",1,c.getDown());
        drawControlRow(g,115,190,150,450,"TRÁI",2,c.getLeft());
        drawControlRow(g,355,440,150,450,"PHẢI",3,c.getRight());

        drawControlSection(g,640,360,550,150,"",new Color(120,230,255));
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,16));
        g.drawString("DI CHUYỂN BẰNG CHUỘT",680,420);
        drawToggle(g,950,393,c.isMouseMovement(),false);

        drawActionButton(g,375,545,250,48,"KHÔI PHỤC MẶC ĐỊNH");
        drawActionButton(g,655,545,250,48,"QUAY LẠI");
        if(waitingControl>=0){
            g.setColor(new Color(255,220,95));g.setFont(new Font("Dialog",Font.BOLD,15));
            center(g,waitingControl==10?"Nhấn phím hoặc chuột trái/phải • ESC để hủy":"Nhấn phím mới • ESC để hủy",W/2,530);
        }
    }

    private void drawControlSection(Graphics2D g,int x,int y,int w,int h,String title,Color color){
        g.setColor(new Color(2,18,48,175));g.fillRoundRect(x,y,w,h,18,18);
        g.setColor(new Color(color.getRed(),color.getGreen(),color.getBlue(),130));
        g.setStroke(new BasicStroke(1.2f));g.drawRoundRect(x,y,w,h,18,18);
        if(!title.isEmpty()){
            g.setColor(color);g.setFont(new Font("Dialog",Font.BOLD,19));g.drawString(title,x+22,y+32);
        }
    }

    private void drawControlRow(Graphics2D g,int labelX,int buttonX,int buttonWidth,int y,String label,int id,int keyCode){
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,17));
        g.drawString(label,labelX,y);
        drawBindingButton(g,buttonX,y-30,buttonWidth,40,id,KeyEvent.getKeyText(keyCode));
    }

    private void drawBindingButton(Graphics2D g,int x,int y,int w,int h,int id,String label){
        boolean waiting=waitingControl==id;
        if(waiting){
            g.setColor(new Color(255,190,75,210));g.fillRoundRect(x,y,w,h,12,12);
            g.setColor(new Color(255,230,150));
        }else{
            g.setColor(new Color(8,69,105,235));g.fillRoundRect(x,y,w,h,12,12);
            g.setColor(new Color(95,210,240));
        }
        g.drawRoundRect(x,y,w,h,12,12);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,13));
        center(g,waiting?"NHẤN PHÍM...":label,x+w/2,y+h/2+5);
    }

    private void drawActionButton(Graphics2D g,int x,int y,int w,int h,String label){
        Polygon button=new Polygon(
                new int[]{x+12,x+w-12,x+w,x+w,x+w-12,x+12,x,x},
                new int[]{y,y,y+12,y+h-12,y+h,y+h,y+h-12,y+12},8);
        g.setColor(new Color(8,69,105,235));g.fill(button);
        g.setColor(new Color(95,210,240));g.draw(button);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,13));
        center(g,label,x+w/2,y+h/2+5);
    }

    private void drawToggle(Graphics2D g,int x,int y,boolean on,boolean rightColumn){
        g.setColor(on?new Color(70,220,190):new Color(95,105,125));
        g.fillRoundRect(x,y,90,36,18,18);
        g.setColor(Color.WHITE);
        g.fillOval(on?x+56:x+4,y+4,28,28);
        g.setFont(new Font("Dialog",Font.BOLD,12));
        g.drawString(on?"BẬT":"TẮT",x+104,y+24);
    }

    private boolean fullscreenState(){
        return fullscreenEnabled;
    }

    private String controlShootName(CauHinhDieuKhien c){
        if(c.getShootMouseButton()==MouseEvent.BUTTON1)return "CHUỘT TRÁI";
        if(c.getShootMouseButton()==MouseEvent.BUTTON3)return "CHUỘT PHẢI";
        return c.getShoot()==0?"CHƯA GÁN":KeyEvent.getKeyText(c.getShoot());
    }

    private void showBindingError(String conflict){
        String message=conflict.startsWith("Phím này")||conflict.startsWith("Chỉ hỗ trợ")
                ? "Không thể gán: "+conflict+"."
                : "Phím đã được sử dụng bởi "+conflict+". Vui lòng chọn phím khác.";
        JOptionPane.showMessageDialog(this,message,"Không thể gán phím",JOptionPane.WARNING_MESSAGE);
    }

    private void panel(Graphics2D g,int x,int y,int w,int h){
        Polygon frame=new Polygon(
                new int[]{x+22,x+w-22,x+w,x+w,x+w-22,x+22,x,x},
                new int[]{y,y,y+22,y+h-22,y+h,y+h,y+h-22,y+22},8);
        g.setColor(new Color(3,25,62,225));g.fill(frame);
        g.setColor(new Color(80,190,255));g.setStroke(new BasicStroke(2));g.draw(frame);
    }

    private void handleSettingsClick(int x,int y){
        if(new Rectangle(290,164,194,36).contains(x,y)){
            if(toggleFullscreenAction!=null)toggleFullscreenAction.run();
            repaint();
            return;
        }
        if(new Rectangle(110,315,250,46).contains(x,y)){showControlScreen();return;}
        if(new Rectangle(495,520,290,48).contains(x,y)){showMainMenu();return;}
    }

    private void handleControlClick(int x,int y){
        CauHinhDieuKhien c=CauHinhDieuKhien.getInstance();
        if(new Rectangle(350,164,220,42).contains(x,y)){waitingControl=10;repaint();return;}
        if(new Rectangle(350,226,194,36).contains(x,y)){c.setAutoShoot(!c.isAutoShoot());c.save();repaint();return;}
        if(new Rectangle(950,160,190,40).contains(x,y)){waitingControl=4;repaint();return;}
        if(new Rectangle(950,206,190,40).contains(x,y)){waitingControl=5;repaint();return;}
        if(new Rectangle(950,252,190,40).contains(x,y)){waitingControl=6;repaint();return;}
        if(new Rectangle(190,360,150,40).contains(x,y)){waitingControl=0;repaint();return;}
        if(new Rectangle(440,360,150,40).contains(x,y)){waitingControl=1;repaint();return;}
        if(new Rectangle(190,420,150,40).contains(x,y)){waitingControl=2;repaint();return;}
        if(new Rectangle(440,420,150,40).contains(x,y)){waitingControl=3;repaint();return;}
        if(new Rectangle(950,393,194,36).contains(x,y)){c.setMouseMovement(!c.isMouseMovement());c.save();repaint();return;}
        if(new Rectangle(375,545,250,48).contains(x,y)){c.restoreDefaults();waitingControl=-1;repaint();return;}
        if(new Rectangle(655,545,250,48).contains(x,y)){showSettingsScreen();repaint();return;}
    }

    /** Yêu cầu Swing vẽ lại để phản ánh mục được chọn mới. */
    public void updateSelectedOption(int selectedOption){repaint();}
    /** Chuyển về menu chính và phát lớp phủ chuyển cảnh ngắn. */
    public void showMainMenu(){
        waitingControl=-1;
        presenter.resetSubScreenStates();
        showingMainMenu=true;
        showingHighScores=false;
        showingSettings=false;
        showingControls=false;
        repaint();
    }
    /** Lưu danh sách cần vẽ rồi chuyển sang bảng xếp hạng. */
    public void showHighScoresScreen(List<DiemCao> scores){
        waitingControl=-1;
        presenter.enterHighScoresScreen();
        highScores=scores;
        showingMainMenu=false;
        showingHighScores=true;
        showingSettings=false;
        showingControls=false;
        repaint();
    }
    /** Open the settings submenu. */
    public void showSettingsScreen(){
        waitingControl=-1;
        presenter.enterSettingsScreen();
        showingMainMenu=false;
        showingHighScores=false;
        showingSettings=true;
        showingControls=false;
        repaint();
    }
    /** Open the dedicated control remapping screen. */
    public void showControlScreen(){
        presenter.enterSettingsScreen();
        showingSettings=false;
        showingControls=true;
        waitingControl=-1;
        repaint();
    }
    /** Dừng timer khi menu bị thay thế hoặc ứng dụng đóng. */
    public void stopAnimation(){}
    /** Chuyển phím cho presenter và thực thi lệnh thoát nếu được chọn. */
    private void dispatchKey(int keyCode){
        presenter.onKeyPressed(keyCode);
        if(presenter.isExitGame()){
            presenter.resetExitGame();
            if(exitGameAction!=null)exitGameAction.run();
        }
    }

    /** Gắn hành động đóng ứng dụng do bộ điều khiển cửa sổ cung cấp. */
    public void setExitGameAction(Runnable action){exitGameAction=action;}
    public void setToggleFullscreenAction(Runnable action){toggleFullscreenAction=action;}
    public void setFullscreenEnabled(boolean enabled){fullscreenEnabled=enabled;repaint();}
    /** Cập nhật trạng thái nhấn rồi chuyển phím cho presenter để xử lý chức năng. */
    @Override public void keyPressed(KeyEvent e){
        if(showingControls){
            CauHinhDieuKhien c=CauHinhDieuKhien.getInstance();
            if(waitingControl>=0){
                if(e.getKeyCode()==KeyEvent.VK_ESCAPE){
                    waitingControl=-1;
                }else{
                    CauHinhDieuKhien.Binding binding=bindingForControl(waitingControl);
                    String conflict=c.assignKey(binding,e.getKeyCode());
                    if(conflict!=null){showBindingError(conflict);return;}
                    c.save();
                    waitingControl=-1;
                }
                repaint();return;
            }
            if(e.getKeyCode()==KeyEvent.VK_ESCAPE){
                showSettingsScreen();
                repaint();
                return;
            }
        }
        if(e.getKeyCode()==KeyEvent.VK_ENTER||e.getKeyCode()==KeyEvent.VK_SPACE){
            pressedOption=presenter.getSelectedOption();
            repaint();
        }
        dispatchKey(e.getKeyCode());
    }

    private CauHinhDieuKhien.Binding bindingForControl(int id){
        switch(id){
            case 0:return CauHinhDieuKhien.Binding.UP;
            case 1:return CauHinhDieuKhien.Binding.DOWN;
            case 2:return CauHinhDieuKhien.Binding.LEFT;
            case 3:return CauHinhDieuKhien.Binding.RIGHT;
            case 4:return CauHinhDieuKhien.Binding.SHIELD;
            case 5:return CauHinhDieuKhien.Binding.SPEED;
            case 6:return CauHinhDieuKhien.Binding.CLAW;
            case 10:return CauHinhDieuKhien.Binding.SHOOT;
            default:throw new IllegalArgumentException("Ô gán phím không hợp lệ: "+id);
        }
    }
    /** Kết thúc trạng thái nhấn Enter/Space để nút trở lại hình thức bình thường. */
    @Override public void keyReleased(KeyEvent e){
        if(e.getKeyCode()==KeyEvent.VK_ENTER||e.getKeyCode()==KeyEvent.VK_SPACE){
            pressedOption=-1;
            repaint();
        }
    }
    @Override public void keyTyped(KeyEvent e){}
    /** Cho bộ điều khiển biết khi nào người chơi đã yêu cầu bắt đầu ván. */
    public boolean isStartGame(){return presenter.isStartGame();}
    /** Xóa cờ bắt đầu sau khi bộ điều khiển đã chuyển sang màn gameplay. */
    public void resetStartGame(){presenter.resetStartGame();}
}
