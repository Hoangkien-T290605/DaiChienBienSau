package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.dieuphoi.*;
import vn.dachienkhonggian.mohinh.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.lang.management.ManagementFactory;
import java.awt.image.BufferedImage;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;

/** Thành phần Swing vẽ màn đấu, HUD, hiệu ứng và nhận thao tác người chơi. */
public class GiaoDienTroChoi extends JPanel implements ActionListener, KeyListener {
    // Presenter là nguồn trạng thái duy nhất; timer Swing gọi update theo nhịp.
    private final TrinhDieuPhoiTroChoi presenter;
    private Timer timer;
    private static final int WORLD_W=1280, WORLD_H=720, DELAY=16;
    // Ảnh nền gốc và bản cover cache theo kích thước panel hiện tại.
    private final BufferedImage backgroundImage=TaiNguyenAnh.get("Background.png");
    private BufferedImage scaledBackground;
    private int scaledBackgroundWidth=-1,scaledBackgroundHeight=-1;
    // Bộ đếm khung dùng cho tia sáng và bong bóng nền, không ảnh hưởng vật lý game.
    private int bgFrame=0;
    // Trạng thái tương tác của hai nút trong lớp phủ tạm dừng.
    private int hoverPauseButton=-1;
    private int pressedPauseButton=-1;
    private static final Font FONT_HUD_SMALL=new Font("Dialog",Font.BOLD,18);
    private static final Font FONT_HUD_LARGE=new Font("Dialog",Font.BOLD,24);
    private static final Font FONT_HUD_MEDIUM=new Font("Dialog",Font.BOLD,15);
    private static final Font FONT_SKILL_COUNT=new Font("Dialog",Font.BOLD,11);
    private static final Font FONT_SKILL_LABEL=new Font("Dialog",Font.BOLD,10);
    private static final Font FONT_SKILL_TIME=new Font("Dialog",Font.BOLD,9);
    private static final Font FONT_PAUSE_TITLE=new Font("Dialog",Font.BOLD,34);
    private static final Font FONT_PAUSE_TEXT=new Font("Dialog",Font.PLAIN,15);
    private static final Font FONT_OVERLAY_LARGE=new Font("Dialog",Font.BOLD,40);
    private static final Font FONT_OVERLAY_MEDIUM=new Font("Dialog",Font.BOLD,17);
    private static final Font FONT_OVERLAY_SMALL=new Font("Dialog",Font.PLAIN,14);
    private static final Font FONT_GAME_OVER_TITLE=new Font("Dialog",Font.BOLD,38);
    private long perfWindowStart=System.nanoTime();
    private int perfFrameCount;
    private long perfUpdateTotalNanos;
    private long perfPaintTotalNanos;
    private long perfMaxUpdateNanos;
    private long perfMaxPaintNanos;
    private long perfLastLogMs;
    private long perfObjectsTotalNanos;
    private long perfCollisionTotalNanos;
    private long perfEffectsTotalNanos;
    private long perfGcTimePeriodMs;
    private long perfGcCountPeriod;

    /** Khởi tạo presenter, bố trí sự kiện đầu vào và chạy timer màn chơi. */
    public GiaoDienTroChoi(){
        setupView();
        presenter=new TrinhDieuPhoiTroChoi();
        presenter.setView(this);
        startGameTimer();
    }

    /** Đăng ký bàn phím, chuột và vùng nút kỹ năng/tạm dừng. */
    private void setupView(){
        setPreferredSize(new Dimension(WORLD_W,WORLD_H));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
        updateMouseCursor();
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int[] p = toWorld(e.getX(), e.getY());
                if (p == null) return;
                presenter.onMousePressed(e.getButton());
                if(presenter.isPaused()){
                    Rectangle resume=getPauseResumeButton();
                    Rectangle exit=getPauseExitButton();
                    if(resume.contains(p[0],p[1])){
                        pressedPauseButton=1;
                        presenter.onKeyPressed(KeyEvent.VK_P);
                        pressedPauseButton=-1;
                    }else if(exit.contains(p[0],p[1])){
                        pressedPauseButton=2;
                        repaint();
                        presenter.onReturnToMenu();
                        pressedPauseButton=-1;
                    }

                    requestFocusInWindow();
                    return;
                }
                if (distance(p[0], p[1], 1100, 665) <= 34) presenter.kichHoatKyNang(1);
                else if (distance(p[0], p[1], 1170, 665) <= 34) presenter.kichHoatKyNang(2);
                else if (distance(p[0], p[1], 1240, 665) <= 34) presenter.kichHoatKyNang(3);
                requestFocusInWindow();
            }
            @Override public void mouseReleased(MouseEvent e){presenter.onMouseReleased(e.getButton());}
            @Override public void mouseExited(MouseEvent e){hoverPauseButton=-1;repaint();}
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e){
                int[] p=toWorld(e.getX(),e.getY());
                if(p!=null)presenter.setMousePosition(p[0],p[1]);
                int oldHover=hoverPauseButton;
                hoverPauseButton=-1;
                if(p!=null&&presenter.isPaused()){
                    if(getPauseResumeButton().contains(p[0],p[1]))hoverPauseButton=1;
                    else if(getPauseExitButton().contains(p[0],p[1]))hoverPauseButton=2;
                }
                if(oldHover!=hoverPauseButton)repaint();
            }
            @Override public void mouseDragged(MouseEvent e){
                int[] p=toWorld(e.getX(),e.getY());
                if(p!=null)presenter.setMousePosition(p[0],p[1]);
            }
        });
    }

    private void updateMouseCursor(){
        if(CauHinhDieuKhien.getInstance().isMouseMovement()){
            BufferedImage cursorImage=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
            setCursor(Toolkit.getDefaultToolkit().createCustomCursor(cursorImage,new Point(0,0),"hidden"));
        }else{
            setCursor(Cursor.getDefaultCursor());
        }
    }

    /** Tạo nhịp cập nhật Swing cho game. */
    private void startGameTimer(){ timer=new Timer(DELAY,this); timer.start(); }
    /** Cập nhật trạng thái game rồi yêu cầu vẽ lại một khung hình. */
    @Override public void actionPerformed(ActionEvent e){
        long start=System.nanoTime();
        bgFrame++;
        presenter.update();
        long elapsed=System.nanoTime()-start;
        perfUpdateTotalNanos+=elapsed;
        perfObjectsTotalNanos+=presenter.getLastObjectsUpdateNanos();
        perfCollisionTotalNanos+=presenter.getLastCollisionUpdateNanos();
        perfEffectsTotalNanos+=presenter.getLastEffectsUpdateNanos();
        perfMaxUpdateNanos=Math.max(perfMaxUpdateNanos,elapsed);
        repaint();
    }

    /** Vẽ nền cache ở kích thước panel rồi đặt gameplay vào hệ tọa độ chuẩn. */
    @Override protected void paintComponent(Graphics g){
        long start=System.nanoTime();
        super.paintComponent(g);
        Graphics2D g2=(Graphics2D)g;
        AffineTransform oldTransform=g2.getTransform();
        drawBackground(g2);
        double sx=getWidth()/(double)WORLD_W, sy=getHeight()/(double)WORLD_H;
        double scale=Math.min(sx,sy);
        int ox=(int)((getWidth()-WORLD_W*scale)/2);
        int oy=(int)((getHeight()-WORLD_H*scale)/2);
        g2.translate(ox,oy); g2.scale(scale,scale);
        drawGame(g2);
        g2.setTransform(oldTransform);
        long elapsed=System.nanoTime()-start;
        perfPaintTotalNanos+=elapsed;
        perfMaxPaintNanos=Math.max(perfMaxPaintNanos,elapsed);
        perfFrameCount++;
        logPerformancePeriodically();
    }

    /** Vẽ môi trường, vật thể gameplay, hiệu ứng và các lớp HUD/overlay. */
    private void drawGame(Graphics2D g2){
        drawSunRays(g2);
        drawBubbles(g2);
        for(VatPham v:presenter.getVatPhams())v.draw(g2);
        for(DanNguoiChoi b:presenter.getBullets())b.draw(g2);
        for(KyNangCao k:presenter.getClawSkills())k.draw(g2);
        for(DanKeDich b:presenter.getEnemyBullets())b.draw(g2);
        for(KeDich e:presenter.getEnemies())e.draw(g2);
        if(presenter.getBossCuoi()!=null) presenter.getBossCuoi().draw(g2);
        if(presenter.getLives()>0){
            // Đặt lại trạng thái vết cào theo thời gian thực để hiệu ứng tự tắt khi hết hạn,
            // kể cả khi ván đang tạm dừng hoặc đã kết thúc.
            presenter.getPlayer().setGoldScratch(presenter.isGoldClawEffectActive());
            presenter.getPlayer().draw(g2);
        }
        for(HieuUng e:presenter.getEffects())e.draw(g2);
        drawHUD(g2);
        if(presenter.isPaused()) drawPauseOverlay(g2);
        if(presenter.isGameOver()) {
            if(presenter.isChienThang()) drawVictory(g2); else drawGameOver(g2);
        }
    }

    /** Tạo ảnh nền cover khi kích thước panel đổi; các khung khác chỉ blit cache. */
    private void drawBackground(Graphics2D g){
        int width=getWidth(),height=getHeight();
        if(width<=0||height<=0)return;
        if(scaledBackground==null||scaledBackgroundWidth!=width||scaledBackgroundHeight!=height){
            double scale=Math.max(width/(double)backgroundImage.getWidth(),height/(double)backgroundImage.getHeight());
            int imageWidth=(int)Math.ceil(backgroundImage.getWidth()*scale);
            int imageHeight=(int)Math.ceil(backgroundImage.getHeight()*scale);
            BufferedImage scaled=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
            Graphics2D imageGraphics=scaled.createGraphics();
            imageGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            imageGraphics.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
            imageGraphics.drawImage(backgroundImage,(width-imageWidth)/2,(height-imageHeight)/2,imageWidth,imageHeight,null);
            imageGraphics.dispose();
            scaledBackground=scaled;
            scaledBackgroundWidth=width;
            scaledBackgroundHeight=height;
        }
        g.drawImage(scaledBackground,0,0,null);
    }

    /** Vẽ các tia nền chuyển động phía sau vật thể gameplay. */
    private void drawSunRays(Graphics2D g){
        Composite oldComposite=g.getComposite();g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,0.10f));g.setColor(new Color(95,220,255));
        for(int i=0;i<7;i++){
            int x=90+i*190-(bgFrame/18)%180;
            g.fillPolygon(new int[]{x,x+22,x+180,x+110},new int[]{0,0,WORLD_H,WORLD_H},4);
        }
        g.setComposite(oldComposite);
    }

    /** Vẽ các bong bóng nền theo khung hoạt ảnh hiện tại. */
    private void drawBubbles(Graphics2D g){
        for(int i=0;i<26;i++){
            int x=(i*97+bgFrame/3)%WORLD_W;
            int y=70+((i*131-bgFrame/4)%560+560)%560;
            int s=3+i%7;
            g.setColor(new Color(180,245,255,65));
            g.drawOval(x,y,s,s);
        }
    }

    /** Vẽ mạng, điểm, cấp, trạng thái Boss và các nút kỹ năng. */
    private void drawHUD(Graphics2D g){
        // HUD mỏng, chỉ chiếm vùng biên; không che khu vực bắn.
        hudPanel(g,22,18,250,62,new Color(55,170,255));
        TaiNguyenAnh.draw(g,"player.png",34,24,52,41);
        g.setColor(Color.WHITE); g.setFont(FONT_HUD_SMALL);
        g.drawString("× "+presenter.getLives(),94,48);
        g.setColor(new Color(255,220,95));
        g.drawString("★ "+String.format("%,d",presenter.getScore()),155,48);

        hudPanel(g,515,18,250,58,new Color(75,185,255));
        g.setColor(Color.WHITE); g.setFont(FONT_HUD_LARGE);
        String lv="CẤP "+presenter.getLevel();
        g.drawString(lv,592,55);

        hudPanel(g,1000,18,258,58,presenter.getBossCuoi()!=null?new Color(205,75,255):new Color(75,160,255));
        g.setColor(Color.WHITE); g.setFont(FONT_HUD_MEDIUM);
        if(presenter.getBossCuoi()!=null){
            g.setColor(new Color(255,120,205));
            g.drawString("CÁ VUA BIỂN SÂU • P"+presenter.getBossCuoi().getAttackPhase(),1022,43);
            int x=1024,y=53,w=205;
            g.setColor(new Color(25,10,50));g.fillRoundRect(x,y,w,8,8,8);
            double ratio=presenter.getBossCuoi().getMau()/(double)presenter.getBossCuoi().getMauToiDa();
            g.setColor(new Color(255,70,110));g.fillRoundRect(x,y,(int)(w*ratio),8,8,8);
        }else{
            g.drawString("ĐẠI CHIẾN BIỂN SÂU",1050,52);
        }

        // Thanh kỹ năng gọn ở góc dưới bên phải; không còn bảng hướng dẫn góc trái.
        drawSkillButton(g,1100,665,1,"skill_shield.png","KHIÊN");
        drawSkillButton(g,1170,665,2,"skill_speed.png","TỐC");
        drawSkillButton(g,1240,665,3,"skill_claw.png","CÀO");
    }

    /** Vẽ lượt dùng, vòng hồi chiêu và nhãn của một kỹ năng trên HUD. */
    private void drawSkillButton(Graphics2D g,int cx,int cy,int skill,String asset,String label){
        int r=27;boolean ready=presenter.skillReady(skill);long remain=presenter.getSkillCooldownRemaining(skill);
        long cd=skill==1?60000L:skill==2?45000L:20000L;
        g.setColor(new Color(3,18,52,225));g.fillOval(cx-r,cy-r,r*2,r*2);
        g.setColor(ready?new Color(75,210,255,235):new Color(95,120,155,190));g.setStroke(new BasicStroke(2.2f));g.drawOval(cx-r,cy-r,r*2,r*2);
        TaiNguyenAnh.draw(g,asset,cx-18,cy-18,36,36);
        if(!ready){g.setColor(new Color(5,10,28,175));g.fillArc(cx-r,cy-r,r*2,r*2,90,-(int)(360.0*remain/cd));}
        int charges=presenter.getSkillCharges(skill);
        if(charges==0){g.setColor(new Color(4,8,22,135));g.fillOval(cx-r,cy-r,r*2,r*2);}
        g.setColor(new Color(255,195,55));g.fillOval(cx+12,cy-27,19,19);
        g.setColor(new Color(30,20,55));g.setFont(FONT_SKILL_COUNT);
        String count=Integer.toString(charges);FontMetrics fm=g.getFontMetrics();g.drawString(count,cx+21-fm.stringWidth(count)/2,cy-13);
        g.setColor(Color.WHITE);g.setFont(FONT_SKILL_LABEL);fm=g.getFontMetrics();g.drawString(label,cx-fm.stringWidth(label)/2,cy+43);
        if(!ready){g.setFont(FONT_SKILL_TIME);String sec=String.format("%.0f",remain/1000.0);fm=g.getFontMetrics();g.drawString(sec,cx-fm.stringWidth(sec)/2,cy+3);}
    }

    /** Tính khoảng cách giữa điểm chuột và tâm nút kỹ năng dạng tròn. */
    private double distance(int x1,int y1,int x2,int y2){return Math.hypot(x1-x2,y1-y2);}

    /** Đổi tọa độ chuột về thế giới 1280×720 sau khi tính vùng letterbox. */
    private int[] toWorld(int mx,int my){
        double sx=getWidth()/(double)WORLD_W, sy=getHeight()/(double)WORLD_H;
        double scale=Math.min(sx,sy);
        int ox=(int)((getWidth()-WORLD_W*scale)/2);
        int oy=(int)((getHeight()-WORLD_H*scale)/2);
        if(mx<ox||my<oy||mx>ox+WORLD_W*scale||my>oy+WORLD_H*scale)return null;
        return new int[]{(int)((mx-ox)/scale),(int)((my-oy)/scale)};
    }

    /** Vẽ nền HUD bán trong suốt và viền màu theo nội dung của từng bảng. */
    private void hudPanel(Graphics2D g,int x,int y,int w,int h,Color border){
        g.setColor(new Color(2,16,50,180));g.fillRoundRect(x,y,w,h,15,15);
        g.setColor(border);g.setStroke(new BasicStroke(1.8f));g.drawRoundRect(x,y,w,h,15,15);
    }

    /** Che màn chơi và trình bày lựa chọn tiếp tục/thoát khi tạm dừng. */
    private void drawPauseOverlay(Graphics2D g){
        g.setColor(new Color(0,5,25,145));g.fillRect(0,0,WORLD_W,WORLD_H);

        int x=400,y=238,w=480,h=250;
        g.setColor(new Color(35,180,255,42));g.setStroke(new BasicStroke(12f));
        g.drawRoundRect(x+4,y+4,w-8,h-8,34,34);
        g.setColor(new Color(0,5,22,150));g.fillRoundRect(x+8,y+12,w,h,34,34);
        g.setPaint(new GradientPaint(x,y,new Color(4,35,78,246),x,y+h,new Color(1,13,43,248)));
        g.fillRoundRect(x,y,w,h,34,34);
        g.setColor(new Color(50,205,255,95));g.setStroke(new BasicStroke(7f));
        g.drawRoundRect(x+2,y+2,w-4,h-4,34,34);
        g.setColor(new Color(125,235,255,235));g.setStroke(new BasicStroke(2.2f));
        g.drawRoundRect(x+2,y+2,w-4,h-4,34,34);
        g.setColor(new Color(170,245,255,75));g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(x+9,y+9,w-18,h-18,27,27);

        g.setColor(new Color(130,235,255));g.setFont(FONT_PAUSE_TITLE);
        centerText(g,"TẠM DỪNG",WORLD_W/2,300);
        g.setColor(new Color(105,220,255,170));g.setStroke(new BasicStroke(1.2f));
        g.drawLine(505,318,775,318);
        g.setColor(new Color(224,246,255));g.setFont(FONT_PAUSE_TEXT);
        centerText(g,"P hoặc ESC để tiếp tục",WORLD_W/2,351);

        drawPauseButton(g,getPauseResumeButton(),"TIẾP TỤC",hoverPauseButton==1,pressedPauseButton==1);
        drawPauseButton(g,getPauseExitButton(),"THOÁT GAME",hoverPauseButton==2,pressedPauseButton==2);
    }

    /** Tọa độ nút tiếp tục/thoát được dùng chung bởi vẽ và hit-test chuột. */
    private Rectangle getPauseResumeButton(){return new Rectangle(442,382,184,52);}
    private Rectangle getPauseExitButton(){return new Rectangle(654,382,184,52);}

    private void drawPauseButton(Graphics2D g,Rectangle r,String text,boolean hover,boolean pressed){
        boolean emphasized=hover||pressed;
        g.setColor(new Color(0,8,28,155));g.fillRoundRect(r.x,r.y+4,r.width,r.height,17,17);
        g.setColor(new Color(65,220,255,emphasized?95:30));
        g.setStroke(new BasicStroke(emphasized?8f:3f));g.drawRoundRect(r.x,r.y,r.width,r.height,17,17);
        Color top=pressed?new Color(20,116,170,250):hover?new Color(14,101,158,245):new Color(5,39,86,236);
        Color bottom=pressed?new Color(4,51,100,250):new Color(2,20,56,245);
        g.setPaint(new GradientPaint(r.x,r.y,top,r.x,r.y+r.height,bottom));
        g.fillRoundRect(r.x,r.y,r.width,r.height,17,17);
        g.setColor(emphasized?new Color(157,246,255):new Color(74,190,245,225));
        g.setStroke(new BasicStroke(emphasized?2.6f:1.6f));g.drawRoundRect(r.x,r.y,r.width,r.height,17,17);
        g.setColor(Color.WHITE);g.setFont(FONT_HUD_MEDIUM);
        FontMetrics fm=g.getFontMetrics();
        g.drawString(text,r.x+(r.width-fm.stringWidth(text))/2,r.y+(r.height-fm.getHeight()/2)/2+fm.getAscent()-2);
    }

    /** Vẽ chuỗi theo tâm ngang trong hệ tọa độ chuẩn của màn chơi. */
    private void centerText(Graphics2D g,String text,int centerX,int baselineY){
        FontMetrics fm=g.getFontMetrics();
        g.drawString(text,centerX-fm.stringWidth(text)/2,baselineY);
    }

    /** Dừng nhịp cập nhật khi màn chơi bị gỡ hoặc ứng dụng kết thúc. */
    public void stopGameTimer(){if(timer!=null)timer.stop();}

    /** Ghi snapshot hiệu năng định kỳ để phát hiện khung chậm và GC mà không ghi từng frame. */
    private void logPerformancePeriodically(){
        long now=System.nanoTime();
        double elapsedSeconds=(now-perfWindowStart)/1_000_000_000.0;
        if(elapsedSeconds<10.0)return;
        double fps=perfFrameCount/elapsedSeconds;
        double avgUpdateMs=perfFrameCount==0?0.0:(perfUpdateTotalNanos/1_000_000.0/perfFrameCount);
        double avgPaintMs=perfFrameCount==0?0.0:(perfPaintTotalNanos/1_000_000.0/perfFrameCount);
        double avgObjectsMs=perfFrameCount==0?0.0:(perfObjectsTotalNanos/1_000_000.0/perfFrameCount);
        double avgCollisionMs=perfFrameCount==0?0.0:(perfCollisionTotalNanos/1_000_000.0/perfFrameCount);
        double avgEffectsMs=perfFrameCount==0?0.0:(perfEffectsTotalNanos/1_000_000.0/perfFrameCount);
        Runtime runtime=Runtime.getRuntime();
        long usedMb=(runtime.totalMemory()-runtime.freeMemory())/1048576L;
        long gcCount=ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b->b.getCollectionCount()<0?0:b.getCollectionCount()).sum();
        long gcTime=ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b->b.getCollectionTime()<0?0:b.getCollectionTime()).sum();
        if(perfGcCountPeriod==0&&perfGcTimePeriodMs==0){perfGcCountPeriod=gcCount;perfGcTimePeriodMs=gcTime;}
        long gcCountDelta=gcCount-perfGcCountPeriod;
        long gcTimeDelta=gcTime-perfGcTimePeriodMs;
        perfGcCountPeriod=gcCount;
        perfGcTimePeriodMs=gcTime;
        System.out.printf(
            "PERF level=%d fps=%.1f updateAvg=%.3fms updateMax=%.3fms objectsAvg=%.3fms collisionAvg=%.3fms effectsAvg=%.3fms paintAvg=%.3fms paintMax=%.3fms heapUsed=%dMB objects=e%d/bP%d/bE%d/p%d/v%d/effect%d/claw%d boss=%s gcCountDelta=%d gcTimeDelta=%dms%n",
            presenter.getLevel(),fps,avgUpdateMs,perfMaxUpdateNanos/1_000_000.0,avgObjectsMs,avgCollisionMs,avgEffectsMs,
            avgPaintMs,perfMaxPaintNanos/1_000_000.0,usedMb,
            presenter.getEnemies().size(),presenter.getBullets().size(),presenter.getEnemyBullets().size(),
            presenter.getPlayer()==null?0:1,presenter.getVatPhams().size(),presenter.getEffects().size(),
            presenter.getClawSkills().size(),presenter.getBossCuoi()==null?"no":"yes",gcCountDelta,gcTimeDelta);
        perfWindowStart=now;perfFrameCount=0;perfUpdateTotalNanos=0;perfPaintTotalNanos=0;
        perfObjectsTotalNanos=0;perfCollisionTotalNanos=0;perfEffectsTotalNanos=0;
        perfMaxUpdateNanos=0;perfMaxPaintNanos=0;
    }

    /** Trình bày trạng thái thắng và phím chơi lại/quay về menu. */
    private void drawVictory(Graphics2D g){
        g.setColor(new Color(0,5,25,150));g.fillRect(0,0,WORLD_W,WORLD_H);
        hudPanel(g,370,220,540,250,new Color(160,80,255));
        g.setColor(new Color(255,220,95));g.setFont(FONT_OVERLAY_LARGE);g.drawString("CHIẾN THẮNG!",500,285);
        g.setColor(Color.WHITE);g.setFont(FONT_OVERLAY_MEDIUM);
        g.drawString("Bạn đã đánh bại Cá Vua Biển Sâu",490,325);
        g.drawString("Tổng điểm: "+String.format("%,d",presenter.getScore()),540,357);
        g.setFont(FONT_OVERLAY_SMALL);g.drawString("R: Chơi lại     M: Về menu",535,410);
    }

    /** Trình bày trạng thái hết mạng và các lựa chọn tiếp theo. */
    private void drawGameOver(Graphics2D g){
        g.setColor(new Color(0,5,25,155));g.fillRect(0,0,WORLD_W,WORLD_H);
        hudPanel(g,390,225,500,235,new Color(255,75,155));
        g.setColor(new Color(255,95,155));g.setFont(FONT_GAME_OVER_TITLE);g.drawString("HẾT MẠNG!",540,290);
        g.setColor(Color.WHITE);g.setFont(FONT_OVERLAY_MEDIUM);
        g.drawString("Điểm: "+String.format("%,d",presenter.getScore()),565,330);
        g.drawString("Cấp độ: "+presenter.getLevel(),555,360);
        g.setColor(new Color(120,225,255));g.drawString("R: Chơi lại     M: Về menu",540,410);
    }

    /** Hiện hộp thoại lưu tên nếu kết quả đủ điều kiện vào bảng xếp hạng. */
    public void showHighScoreDialog(int score,int level){
        SwingUtilities.invokeLater(()->{
            JFrame parent=(JFrame)SwingUtilities.getWindowAncestor(this);
            HopThoaiNhapTen d=new HopThoaiNhapTen(parent,score,level);
            d.setVisible(true);
            if(d.wasSubmitted()) presenter.onHighScoreSubmitted(d.getPlayerName(),score,level);
        });
    }
    /** Báo kết quả lưu điểm trên Event Dispatch Thread của Swing. */
    public void showHighScoreSuccess(){SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(this,"Lưu bảng xếp hạng thành công!","Thành công",JOptionPane.INFORMATION_MESSAGE));}
    public void showHighScoreLỗi(){SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(this,"Lỗi khi lưu bảng xếp hạng. Vui lòng thử lại.","Lỗi",JOptionPane.ERROR_MESSAGE));}
    @Override public void keyPressed(KeyEvent e){presenter.onKeyPressed(e.getKeyCode());}
    @Override public void keyReleased(KeyEvent e){presenter.onKeyReleased(e.getKeyCode());}
    @Override public void keyTyped(KeyEvent e){}
    public TrinhDieuPhoiTroChoi getPresenter(){return presenter;}
}
