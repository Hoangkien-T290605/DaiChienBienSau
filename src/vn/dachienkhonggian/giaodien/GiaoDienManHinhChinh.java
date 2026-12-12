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
    private boolean showingReference, showingAchievements;
    private final BachKhoaBienSau encyclopedia=new BachKhoaBienSau();
    private int referenceHover=-1, referencePress=-1;
    private boolean referenceDragging;
    private vn.dachienkhonggian.luutru.kho.KhoThanhTuu.TienTrinh achievements;

    // Hệ tọa độ thiết kế chuẩn; nội dung được co giãn đồng đều theo panel thực tế.
    private static final int W=1280,H=720;
    private static final int BUTTON_X=420, BUTTON_Y=300;
    private static final int BUTTON_WIDTH=440, BUTTON_HEIGHT=54, BUTTON_STEP=66;
    private static final Color MENU_CYAN=new Color(118,232,221);
    private static final Color MENU_BORDER=new Color(82,160,177);
    private static final Rectangle REFERENCE_BACK=new Rectangle(495,616,290,48);
    private static final int REFERENCE_BACK_ACTION=BachKhoaBienSau.TABS.size();
    private static final CauHinhDieuKhien.ChatLuong[] QUALITIES=CauHinhDieuKhien.ChatLuong.values();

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
                        playUiClick();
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
                if(showingReference){
                    if(e.getButton()!=MouseEvent.BUTTON1)return;
                    referencePress=referenceAction(point);
                    referenceDragging=!showingAchievements && encyclopedia.scrollbarContains(point[0],point[1]);
                    if(referenceDragging){
                        encyclopedia.positionScrollbar(point[1]);
                    }
                    repaint();
                    return;
                }
                if(!showingMainMenu)return;
                for(int i=0;i<presenter.getMenuOptions().length;i++){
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
                if(showingReference && e.getButton()==MouseEvent.BUTTON1){
                    int down=referencePress;
                    referencePress=-1;
                    referenceDragging=false;
                    int up=referenceAction(toWorld(e.getX(),e.getY()));
                    if(down>=0 && down==up){
                        playUiClick();
                        if(up==REFERENCE_BACK_ACTION)showMainMenu();
                        else encyclopedia.select(up);
                    }
                    repaint();
                    return;
                }
                int option=armedOption;
                armedOption=-1;
                pressedOption=-1;
                repaint();
                int[] point=toWorld(e.getX(),e.getY());
                if(option>=0&&point!=null&&menuOptionBounds(option).contains(point[0],point[1])){
                    playUiClick();
                    dispatchKey(KeyEvent.VK_ENTER);
                }
            }
            @Override public void mouseExited(MouseEvent e){
                if(showingReference){
                    referenceHover=-1;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }
        });
        addMouseMotionListener(new MouseAdapter(){
            @Override public void mouseMoved(MouseEvent e){
                int[] point=toWorld(e.getX(),e.getY());
                if(showingReference){
                    int next=referenceAction(point);
                    if(next!=referenceHover){
                        referenceHover=next;
                        setCursor(Cursor.getPredefinedCursor(next>=0?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));
                        repaint();
                    }
                    return;
                }
                int next=-1;
                if(point!=null&&showingMainMenu){
                    for(int i=0;i<presenter.getMenuOptions().length;i++)if(menuOptionBounds(i).contains(point[0],point[1])){next=i;break;}
                }
                if(next!=hoveredOption){
                    hoveredOption=next;
                    setCursor(Cursor.getPredefinedCursor(next>=0?Cursor.HAND_CURSOR:Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }
            @Override public void mouseDragged(MouseEvent e){
                if(!showingReference || !referenceDragging)return;
                int[] point=toWorld(e.getX(),e.getY());
                if(point!=null){
                    encyclopedia.positionScrollbar(point[1]);
                    repaint();
                }
            }
        });
        addMouseWheelListener(e->{
            if(!showingReference || showingAchievements)return;
            int[] point=toWorld(e.getX(),e.getY());
            if(point!=null && encyclopedia.contains(point[0],point[1])){
                encyclopedia.scrollBy((int)Math.round(e.getPreciseWheelRotation()*66));
                repaint();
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
        else if(showingReference)drawReference(g2);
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


    /** Vẽ các lựa chọn menu bằng cùng kiểu nút góc cắt. */
    private void drawMainMenu(Graphics2D g){
        String[] options=presenter.getMenuOptions();
        int selected=presenter.getSelectedOption();
        for(int i=0;i<options.length;i++){
            drawMenuButton(g,i,menuOptionBounds(i),options[i],i==selected,i==hoveredOption,i==pressedOption);
        }
    }

    /** Vẽ nút theo cùng một bảng màu; nút bắt đầu sáng hơn các mục phụ. */
    private void drawMenuButton(Graphics2D g,int index,Rectangle bounds,String label,
            boolean selected,boolean hovered,boolean pressed){
        Graphics2D button=(Graphics2D)g.create();
        if(pressed)button.translate(0,2);
        boolean active=selected||hovered;
        boolean primary=index==0;
        Shape silhouette=buttonShape(bounds);
        button.setColor(new Color(1,12,27,180));
        button.fill(buttonShape(new Rectangle(bounds.x,bounds.y+4,bounds.width,bounds.height)));
        Color top=primary?(active?new Color(31,124,132):new Color(22,96,108))
                :(active?new Color(19,68,91):new Color(12,44,65));
        Color bottom=primary?new Color(10,59,76):new Color(5,25,43);
        button.setPaint(new GradientPaint(0,bounds.y,top,0,bounds.y+bounds.height,bottom));
        button.fill(silhouette);
        button.setColor(active||primary?MENU_CYAN:MENU_BORDER);
        button.setStroke(new BasicStroke(active?2f:1f));
        button.draw(silhouette);
        if(selected)button.fillRoundRect(bounds.x+19,bounds.y+17,4,20,4,4);
        if(pressed){
            button.setColor(new Color(255,255,255,28));
            button.fill(silhouette);
        }
        button.setColor(new Color(239,252,253));
        button.setFont(new Font("Dialog",Font.BOLD,primary?21:18));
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
        drawSubScreenTitle(g,"BẢNG XẾP HẠNG",42,82);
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
        panel(g,485,597,310,34);
        g.setColor(new Color(190,240,255));
        center(g,"ESC để quay lại menu chính",W/2,620);
    }

    /** Render the settings screen with only implemented display/control actions. */
    private void drawSettingsScreen(Graphics2D g){
        drawSubScreenTitle(g,"CÀI ĐẶT",40,82);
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

        CauHinhDieuKhien audio=CauHinhDieuKhien.getInstance();
        g.setColor(new Color(120,230,255));g.setFont(new Font("Dialog",Font.BOLD,19));
        g.drawString("ÂM THANH",110,390);
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,15));
        g.drawString("BẬT/TẮT",110,426);
        drawToggle(g,290,402,audio.isAudioEnabled(),true);
        g.drawString("NHẠC NỀN  "+audio.getMusicVolume()+"%",110,474);
        drawActionButton(g,290,452,48,36,"-");
        drawActionButton(g,348,452,48,36,"+");
        g.drawString("HIỆU ỨNG  "+audio.getEffectsVolume()+"%",110,528);
        drawActionButton(g,290,506,48,36,"-");
        drawActionButton(g,348,506,48,36,"+");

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
        g.setColor(MENU_CYAN);
        g.setFont(new Font("Dialog",Font.BOLD,19));
        g.drawString("CHẤT LƯỢNG ĐỒ HỌA",650,405);
        for(int i=0;i<QUALITIES.length;i++){
            Rectangle bounds=qualityBounds(i);
            String label=(QUALITIES[i]==audio.getChatLuong()?"✓ ":"")+QUALITIES[i].label;
            drawActionButton(g,bounds.x,bounds.y,bounds.width,bounds.height,label);
        }

        drawActionButton(g,495,520,290,48,"QUAY LẠI");
    }

    /** Render the dedicated two-column control remapping screen. */
    private void drawControlsScreen(Graphics2D g){
        drawSubScreenTitle(g,"ĐIỀU CHỈNH ĐIỀU KHIỂN",38,70);
        panel(g,70,92,1140,525);
        CauHinhDieuKhien c=CauHinhDieuKhien.getInstance();

        drawControlSection(g,90,110,520,175,"TẤN CÔNG",new Color(255,190,115));
        g.setColor(Color.WHITE);g.setFont(new Font("Dialog",Font.PLAIN,17));
        g.drawString("GÁN PHÍM BẮN",115,195);
        drawBindingButton(g,350,164,220,42,10,c.getShootBindingText());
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
            g.setColor(new Color(12,57,76,240));g.fillRoundRect(x,y,w,h,12,12);
            g.setColor(MENU_CYAN);
        }
        g.drawRoundRect(x,y,w,h,12,12);
        g.setColor(waiting?new Color(4,21,38):Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,13));
        center(g,waiting?"NHẤN PHÍM...":label,x+w/2,y+h/2+5);
    }

    private void drawActionButton(Graphics2D g,int x,int y,int w,int h,String label){
        drawActionButton(g,x,y,w,h,label,false,false,false);
    }

    private void drawActionButton(Graphics2D g,int x,int y,int w,int h,String label,
                                  boolean active,boolean hovered,boolean pressed){
        if(pressed)y+=2;
        Polygon button=new Polygon(
                new int[]{x+12,x+w-12,x+w,x+w,x+w-12,x+12,x,x},
                new int[]{y,y,y+12,y+h-12,y+h,y+h,y+h-12,y+12},8);
        g.setColor(active?new Color(23,89,104):hovered?new Color(19,72,92):new Color(12,57,76,240));
        g.fill(button);
        g.setColor(active||hovered?MENU_CYAN.brighter():MENU_CYAN);g.draw(button);
        g.setColor(active?MENU_CYAN:Color.WHITE);g.setFont(new Font("Dialog",Font.BOLD,13));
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

    private void showBindingError(String conflict){
        String message=conflict.startsWith("Phím này")||conflict.startsWith("Chỉ hỗ trợ")
                ? "Không thể gán: "+conflict+"."
                : "Phím đã được sử dụng bởi "+conflict+". Vui lòng chọn phím khác.";
        PopupTroChoi.thongBao(this,"Không thể gán phím",message);
    }

    private void panel(Graphics2D g,int x,int y,int w,int h){
        Polygon frame=new Polygon(
                new int[]{x+22,x+w-22,x+w,x+w,x+w-22,x+22,x,x},
                new int[]{y,y,y+22,y+h-22,y+h,y+h,y+h-22,y+22},8);
        g.setColor(new Color(5,25,43,239));g.fill(frame);
        g.setColor(MENU_BORDER);g.setStroke(new BasicStroke(2));g.draw(frame);
    }

    private void drawSubScreenTitle(Graphics2D g,String title,int size,int baseline){
        g.setFont(new Font("Dialog",Font.BOLD,size));
        int width=g.getFontMetrics().stringWidth(title)+58;
        panel(g,(W-width)/2,baseline-43,width,58);
        g.setColor(Color.WHITE);
        center(g,title,W/2,baseline);
    }

    private void handleSettingsClick(int x,int y){
        if(new Rectangle(290,164,194,36).contains(x,y)){
            playUiClick();
            if(toggleFullscreenAction!=null)toggleFullscreenAction.run();
            repaint();
            return;
        }
        CauHinhDieuKhien audio=CauHinhDieuKhien.getInstance();
        for(int i=0;i<QUALITIES.length;i++){
            if(qualityBounds(i).contains(x,y)){
                audio.setChatLuong(QUALITIES[i]);
                audio.save();
                playUiClick();
                repaint();
                return;
            }
        }
        if(new Rectangle(290,402,194,36).contains(x,y)){
            playUiClick();
            audio.setAudioEnabled(!audio.isAudioEnabled());
            audio.save();
            vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance().applyConfig();
            if(audio.isAudioEnabled())vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance().playMusic(
                    vn.dachienkhonggian.dieukhien.QuanLyAmThanh.AmThanh.MUSIC_MENU);
            repaint();return;
        }
        if(new Rectangle(290,452,48,36).contains(x,y)){playUiClick();audio.setMusicVolume(audio.getMusicVolume()-10);audio.save();vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance().applyConfig();repaint();return;}
        if(new Rectangle(348,452,48,36).contains(x,y)){playUiClick();audio.setMusicVolume(audio.getMusicVolume()+10);audio.save();vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance().applyConfig();repaint();return;}
        if(new Rectangle(290,506,48,36).contains(x,y)){playUiClick();audio.setEffectsVolume(audio.getEffectsVolume()-10);audio.save();vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance().applyConfig();repaint();return;}
        if(new Rectangle(348,506,48,36).contains(x,y)){playUiClick();audio.setEffectsVolume(audio.getEffectsVolume()+10);audio.save();vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance().applyConfig();repaint();return;}
        if(new Rectangle(110,315,250,46).contains(x,y)){playUiClick();showControlScreen();return;}
        if(new Rectangle(495,520,290,48).contains(x,y)){playUiClick();showMainMenu();return;}
    }

    private void handleControlClick(int x,int y){
        CauHinhDieuKhien c=CauHinhDieuKhien.getInstance();
        if(new Rectangle(350,164,220,42).contains(x,y)){playUiClick();waitingControl=10;repaint();return;}
        if(new Rectangle(350,226,194,36).contains(x,y)){playUiClick();c.setAutoShoot(!c.isAutoShoot());c.save();repaint();return;}
        if(new Rectangle(950,160,190,40).contains(x,y)){playUiClick();waitingControl=4;repaint();return;}
        if(new Rectangle(950,206,190,40).contains(x,y)){playUiClick();waitingControl=5;repaint();return;}
        if(new Rectangle(950,252,190,40).contains(x,y)){playUiClick();waitingControl=6;repaint();return;}
        if(new Rectangle(190,360,150,40).contains(x,y)){playUiClick();waitingControl=0;repaint();return;}
        if(new Rectangle(440,360,150,40).contains(x,y)){playUiClick();waitingControl=1;repaint();return;}
        if(new Rectangle(190,420,150,40).contains(x,y)){playUiClick();waitingControl=2;repaint();return;}
        if(new Rectangle(440,420,150,40).contains(x,y)){playUiClick();waitingControl=3;repaint();return;}
        if(new Rectangle(950,393,194,36).contains(x,y)){playUiClick();c.setMouseMovement(!c.isMouseMovement());c.save();repaint();return;}
        if(new Rectangle(375,545,250,48).contains(x,y)){playUiClick();c.restoreDefaults();waitingControl=-1;repaint();return;}
        if(new Rectangle(655,545,250,48).contains(x,y)){playUiClick();showSettingsScreen();repaint();return;}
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
        showingReference=false;
        setCursor(Cursor.getDefaultCursor());
        repaint();
    }

    private Rectangle qualityBounds(int index){return new Rectangle(650+174*index,420,152,40);}

    private Rectangle referenceTabBounds(int index){return new Rectangle(112+265*index,108,246,36);}

    private int referenceAction(int[] point){
        if(point==null)return -1;
        if(REFERENCE_BACK.contains(point[0],point[1]))return REFERENCE_BACK_ACTION;
        if(!showingAchievements){
            for(int i=0;i<BachKhoaBienSau.TABS.size();i++)
                if(referenceTabBounds(i).contains(point[0],point[1]))return i;
        }
        return -1;
    }

    public void showReference(boolean achievementsPage){
        showingMainMenu=false;
        showingReference=true;
        showingAchievements=achievementsPage;
        referenceHover=-1;
        referencePress=-1;
        referenceDragging=false;
        if(!achievementsPage)encyclopedia.select(0);
        setCursor(Cursor.getDefaultCursor());
        if(achievementsPage){
            try { achievements=vn.dachienkhonggian.luutru.kho.KhoThanhTuu.doc(); }
            catch(java.sql.SQLException e){achievements=null;System.err.println("Không thể đọc thành tựu: "+e.getMessage());}
        }
        repaint();
    }

    private void drawReference(Graphics2D g){
        drawSubScreenTitle(g,showingAchievements?"THÀNH TỰU":"BÁCH KHOA BIỂN SÂU",38,82);
        panel(g,70,100,1140,495);
        if(showingAchievements){
            drawAchievements(g);
        }else{
            g.setColor(new Color(4,20,32,245));
            g.fillRoundRect(82,150,1126,438,16,16);
            for(int i=0;i<BachKhoaBienSau.TABS.size();i++){
                Rectangle tab=referenceTabBounds(i);
                drawActionButton(g,tab.x,tab.y,tab.width,tab.height,BachKhoaBienSau.TABS.get(i),
                        i==encyclopedia.tab(),i==referenceHover,i==referencePress);
            }
            encyclopedia.draw(g);
        }
        drawActionButton(g,REFERENCE_BACK.x,REFERENCE_BACK.y,REFERENCE_BACK.width,REFERENCE_BACK.height,
                "QUAY LẠI",false,referenceHover==REFERENCE_BACK_ACTION,referencePress==REFERENCE_BACK_ACTION);
    }

    private void drawAchievements(Graphics2D g){
        g.setFont(new Font("Dialog",Font.BOLD,18));
        if(achievements==null){
            g.setColor(Color.WHITE);
            g.drawString("Chưa đọc được tiến trình thành tựu.",138,162);
            return;
        }
        achievement(g,0,"Thợ săn biển sâu",achievements.quai(),100);
        achievement(g,1,"Thu thập vật phẩm",achievements.vatPham(),30);
        achievement(g,2,"Đánh bại Cá Vua và hoàn thành 10 cấp",achievements.thang(),1);
        achievement(g,3,"Hoàn thành một cấp không trúng đòn",achievements.capSach(),1);
        achievement(g,4,"Chiến thắng khi còn một mạng",achievements.motMang()?1:0,1);
        achievement(g,5,"Chiến thắng nhiều ván",achievements.thang(),5);
        g.setColor(MENU_CYAN);
        g.drawString("Kỷ lục trên máy  "+achievements.kyLuc(),138,554);
    }

    private void achievement(Graphics2D g,int index,String title,long progress,int target){
        int y=160+62*index;
        g.setColor(progress>=target?MENU_CYAN:Color.WHITE);
        g.drawString(title,138,y);
        g.drawString(progress>=target?"ĐÃ ĐẠT":progress+" / "+target,970,y);
        g.setColor(new Color(33,74,94));
        g.fillRect(138,y+11,993,4);
        g.setColor(MENU_BORDER);
        g.fillRect(138,y+11,(int)(993*Math.min(progress/(double)target,1)),4);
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
        if(showingReference){
            int key=e.getKeyCode();
            if(key==KeyEvent.VK_ESCAPE || key==KeyEvent.VK_BACK_SPACE){
                showMainMenu();
            }else if(!showingAchievements){
                switch(key){
                    case KeyEvent.VK_LEFT -> encyclopedia.select(encyclopedia.tab()-1);
                    case KeyEvent.VK_RIGHT -> encyclopedia.select(encyclopedia.tab()+1);
                    case KeyEvent.VK_UP -> encyclopedia.scrollBy(-50);
                    case KeyEvent.VK_DOWN -> encyclopedia.scrollBy(50);
                    case KeyEvent.VK_PAGE_UP -> encyclopedia.scrollBy(-396);
                    case KeyEvent.VK_PAGE_DOWN -> encyclopedia.scrollBy(396);
                    case KeyEvent.VK_HOME -> encyclopedia.scrollToEnd(false);
                    case KeyEvent.VK_END -> encyclopedia.scrollToEnd(true);
                    default -> { return; }
                }
                repaint();
            }
            return;
        }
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
            playUiClick();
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

    private void playUiClick(){
        vn.dachienkhonggian.dieukhien.QuanLyAmThanh.getInstance()
                .playEffect(vn.dachienkhonggian.dieukhien.QuanLyAmThanh.AmThanh.UI_CLICK);
    }
}
