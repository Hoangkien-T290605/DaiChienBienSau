package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.mohinh.DiemCao;
import vn.dachienkhonggian.dieuphoi.TrinhDieuPhoiManHinhChinh;
import vn.dachienkhonggian.mohinh.TaiNguyenAnh;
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
    private boolean showingMainMenu=true, showingHighScores=false;
    private List<DiemCao> highScores;
    // Timer chỉ phục vụ nhịp sáng menu và lớp phủ chuyển trang; được dừng khi rời màn hình.
    private Timer animationTimer;
    private final BufferedImage menuBackground=TaiNguyenAnh.get("Backgroud_Modau.png");
    // Chỉ số mục đang rê chuột, nhấn chuột hoặc được giữ để hoàn tất thao tác nhấn-thả.
    private int hoveredOption=-1;
    private int pressedOption=-1;
    private int armedOption=-1;
    private int transitionAlpha=180;
    private float glowPulse;
    private Runnable exitGameAction;

    // Hệ tọa độ thiết kế chuẩn; nội dung được co giãn đồng đều theo panel thực tế.
    private static final int W=1280,H=720;
    private static final int BUTTON_X=420, BUTTON_Y=310;
    private static final int BUTTON_WIDTH=440, BUTTON_HEIGHT=48, BUTTON_STEP=58;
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
        startAnimation();
    }

    /** Đặt kích thước chuẩn, nhận phím và gắn tương tác chuột cho các nút. */
    private void setupView(){
        setPreferredSize(new Dimension(W,H));
        setBackground(new Color(2,12,42));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(new MouseAdapter(){
            @Override public void mousePressed(MouseEvent e){
                if(!showingMainMenu)return;
                requestFocusInWindow();
                int[] point=toWorld(e.getX(),e.getY());
                if(point==null)return;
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

    /**
     * Cập nhật nhịp sáng rất nhẹ khi có mục được rê/chọn và giảm dần lớp phủ
     * chuyển cảnh; timer không chạy mô phỏng gameplay.
     */
    private void startAnimation(){
        animationTimer=new Timer(40,e->{
            boolean needsRepaint=false;
            if(transitionAlpha>0){
                transitionAlpha=Math.max(0,transitionAlpha-24);
                needsRepaint=true;
            }
                if(showingMainMenu&&(hoveredOption>=0||presenter.getSelectedOption()>=0)){
                    glowPulse=(float)(0.5+0.5*Math.sin(System.nanoTime()/2_600_000_000.0));
                needsRepaint=true;
            }
            if(needsRepaint)repaint();
        });
        animationTimer.start();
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
        else drawInstructionsScreen(g2);
        if(transitionAlpha>0)g2.setColor(new Color(0,5,25,transitionAlpha));
        if(transitionAlpha>0)g2.fillRect(0,0,W,H);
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


    /** Vẽ bốn nút viên nang và khung phím; logo/chiến cơ giữ nguyên trong ảnh nền. */
    private void drawMainMenu(Graphics2D g){
        String[] options=presenter.getMenuOptions();
        int selected=presenter.getSelectedOption();
        for(int i=0;i<options.length;i++){
            drawMenuButton(g,i,menuOptionBounds(i),options[i],i==selected,i==hoveredOption,i==pressedOption);
        }

        g.setColor(new Color(2,15,45,210));g.fillRoundRect(420,637,440,55,18,18);
        g.setColor(new Color(100,205,255,210));g.drawRoundRect(420,637,440,55,18,18);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,13));
        center(g,"↑ ↓ Chọn     ENTER / SPACE Bắt đầu",W/2,660);
        center(g,"ESC Quay lại",W/2,680);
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
        int pulse=active?(int)(7+9*glowPulse):0;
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
        return new RoundRectangle2D.Double(bounds.x,bounds.y,bounds.width,bounds.height,
                bounds.height,bounds.height);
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

    /** Vẽ hướng dẫn điều khiển và mục tiêu chơi hiện tại. */
    private void drawInstructionsScreen(Graphics2D g){
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,40));center(g,"HƯỚNG DẪN CHƠI",W/2,80);
        panel(g,300,112,680,475);
        g.setColor(new Color(120,230,255));g.setFont(new Font("Dialog",Font.BOLD,19));g.drawString("ĐIỀU KHIỂN",345,155);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,16));
        g.drawString("Mũi tên   Di chuyển chiến cơ mèo",365,195);
        g.drawString("SPACE   Bắn thường",365,230);
        g.drawString("Q       Khiên     W       Tốc độ     E       Cào",365,265);
        g.drawString("P / ESC   Tạm dừng",365,300);
        g.setColor(new Color(255,100,180));g.setFont(new Font("Dialog",Font.BOLD,19));g.drawString("MỤC TIÊU",345,350);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,16));
        g.drawString("• Đánh bại quái biển theo từng cấp độ",365,390);
        g.drawString("• Nhặt vật phẩm để nâng cấp chiến cơ",365,425);
        g.drawString("• Vật phẩm đang rơi vẫn được giữ khi sang cấp",365,460);
        g.drawString("• Vượt 10 cấp và hạ Cá Vua Biển Sâu",365,495);
        g.drawString("• Né các đòn tấn công đặc trưng của từng quái",365,530);
        g.setColor(new Color(255,220,95));g.setFont(new Font("Dialog",Font.BOLD,14));
        center(g,"ESC để quay lại menu chính",W/2,570);
    }

    private void panel(Graphics2D g,int x,int y,int w,int h){
        g.setColor(new Color(3,25,62,225));g.fillRoundRect(x,y,w,h,25,25);
        g.setColor(new Color(80,190,255));g.setStroke(new BasicStroke(2));g.drawRoundRect(x,y,w,h,25,25);
    }

    /** Yêu cầu Swing vẽ lại để phản ánh mục được chọn mới. */
    public void updateSelectedOption(int selectedOption){repaint();}
    /** Bắt đầu hiệu ứng mờ ngắn khi đổi giữa các trang menu. */
    private void beginTransition(){transitionAlpha=180;repaint();}
    /** Chuyển về menu chính và phát lớp phủ chuyển cảnh ngắn. */
    public void showMainMenu(){showingMainMenu=true;showingHighScores=false;beginTransition();}
    /** Lưu danh sách cần vẽ rồi chuyển sang bảng xếp hạng. */
    public void showHighScoresScreen(List<DiemCao> scores){highScores=scores;showingMainMenu=false;showingHighScores=true;beginTransition();}
    /** Chuyển sang trang hướng dẫn; trạng thái trang được xác định bởi hai cờ còn lại. */
    public void showInstructionsScreen(){showingMainMenu=false;showingHighScores=false;beginTransition();}
    /** Dừng timer khi menu bị thay thế hoặc ứng dụng đóng. */
    public void stopAnimation(){if(animationTimer!=null)animationTimer.stop();}
    /** Chuyển phím cho presenter và thực thi lệnh thoát nếu được chọn. */
    private void dispatchKey(int keyCode){
        presenter.onKeyPressed(keyCode);
        if(presenter.isExitGame()&&exitGameAction!=null)exitGameAction.run();
    }

    /** Gắn hành động đóng ứng dụng do bộ điều khiển cửa sổ cung cấp. */
    public void setExitGameAction(Runnable action){exitGameAction=action;}
    /** Cập nhật trạng thái nhấn rồi chuyển phím cho presenter để xử lý chức năng. */
    @Override public void keyPressed(KeyEvent e){
        if(e.getKeyCode()==KeyEvent.VK_ENTER||e.getKeyCode()==KeyEvent.VK_SPACE){
            pressedOption=presenter.getSelectedOption();
            repaint();
        }
        dispatchKey(e.getKeyCode());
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
