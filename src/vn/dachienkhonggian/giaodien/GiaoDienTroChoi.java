package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.dieuphoi.*;
import vn.dachienkhonggian.mohinh.*;

import vn.dachienkhonggian.dieukhien.CauHinhUngDung;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import java.lang.management.ManagementFactory;

/** Thành phần Swing vẽ màn đấu, HUD, hiệu ứng và nhận thao tác người chơi. */
public class GiaoDienTroChoi extends JPanel implements ActionListener, KeyListener {
    // Presenter là nguồn trạng thái duy nhất; timer Swing gọi update theo nhịp.
    private final TrinhDieuPhoiTroChoi presenter;
    private Runnable cursorStateChangeAction;
    private Timer timer;
    private static final int WORLD_W=CauHinhUngDung.WINDOW_WIDTH, WORLD_H=CauHinhUngDung.WINDOW_HEIGHT;
    private static final int HUD_H=CauHinhUngDung.HUD_HEIGHT;
    private final ThanhHudTroChoi hud = new ThanhHudTroChoi();
    private final Layout layout = new Layout();
    private long simulationRemainder;
    private static final Rectangle RESUME = new Rectangle(442,382,184,52);
    private static final Rectangle PAUSE_MENU = new Rectangle(654,382,184,52);
    private static final Rectangle REPLAY = new Rectangle(432,566,192,51);
    private static final Rectangle RESULTS_MENU = new Rectangle(652,566,192,51);
    private static final Color OVERLAY = new Color(0,5,25,155);
    private static final Color GRID_FILL = new Color(255,115,80,32);
    private static final Color GRID_LINE = new Color(255,209,150,160);
    private final QuanLyBackground environment=new QuanLyBackground(WORLD_W,WORLD_H);
    private long lastPulseNanos;
    private boolean windowFocused=true;
    // Trạng thái tương tác của hai nút trong lớp phủ tạm dừng.
    private int hoverPauseButton=-1;
    private int pressedPauseButton=-1;
    private static final Font FONT_PAUSE_TITLE=new Font("Dialog",Font.BOLD,34);
    private static final Font FONT_PAUSE_TEXT=new Font("Dialog",Font.PLAIN,15);
    private static final Font FONT_OVERLAY_MEDIUM=new Font("Dialog",Font.BOLD,17);
    private static final Font FONT_GAME_OVER_TITLE=new Font("Dialog",Font.BOLD,38);
    private long perfWindowStart=System.nanoTime();
    private int perfFrameCount;
    private int perfPulseCount;
    private int perfStepCount;
    private long perfDroppedNanos;
    private long perfUpdateTotalNanos;
    private long perfPaintTotalNanos;
    private long perfMaxUpdateNanos;
    private long perfMaxPaintNanos;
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
        resetEnvironment();
        startGameTimer();
    }

    /** Đăng ký bàn phím, chuột và vùng nút kỹ năng/tạm dừng. */
    private void setupView(){
        setPreferredSize(new Dimension(WORLD_W,WORLD_H+HUD_H));
        setBackground(ThanhHudTroChoi.BACKGROUND);
        setFocusable(true);
        addKeyListener(this);
        MouseAdapter mouse=new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int x=layout.x(e.getX()), y=layout.y(e.getY());
                if(presenter.isPaused()||presenter.isGameOver()){
                    pressedPauseButton=e.getButton()==MouseEvent.BUTTON1?overlayAction(x,y):0;
                    repaint();
                    return;
                }
                if(y<0){
                    int skill=hud.skillAt(x,y+HUD_H);
                    if(skill>0 && e.getButton()==MouseEvent.BUTTON1)presenter.kichHoatKyNang(skill);
                    return;
                }
                if(inBattle(x,y)){
                    placeShipAtMouse(e.getX(),e.getY());
                    presenter.onMousePressed(e.getButton());
                }
            }
            @Override public void mouseReleased(MouseEvent e){
                presenter.onMouseReleased(e.getButton());
                if(e.getButton()!=MouseEvent.BUTTON1 || pressedPauseButton<=0)return;
                int selection=overlayAction(layout.x(e.getX()),layout.y(e.getY()));
                if(selection==pressedPauseButton){
                    if(selection==2)presenter.onReturnToMenu();
                    else if(presenter.isGameOver())presenter.restartGame();
                    else togglePauseFromView();
                    notifyCursorStateChange();
                }
                pressedPauseButton=0;
                repaint();
            }
            @Override public void mouseExited(MouseEvent e){
                placeShipAtMouse(e.getX(),e.getY());
                hoverPauseButton=0;
                repaint();
            }
            @Override public void mouseEntered(MouseEvent e){moveMouse(e);}
            @Override public void mouseMoved(MouseEvent e){moveMouse(e);}
            @Override public void mouseDragged(MouseEvent e){moveMouse(e);}
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addComponentListener(new ComponentAdapter(){
            @Override public void componentResized(ComponentEvent e){syncMousePosition();}
        });
    }

    private void moveMouse(MouseEvent event){
        placeShipAtMouse(event.getX(),event.getY());
        int x=layout.x(event.getX()), y=layout.y(event.getY());
        int next=overlayAction(x,y);
        if(next!=hoverPauseButton){
            hoverPauseButton=next;
            repaint();
        }
    }

    private void placeShipAtMouse(int x,int y){
        if(!isRunning())return;
        layout.refresh();
        if(layout.scale>0 && presenter.setMousePosition(layout.worldX(x),layout.worldY(y)))repaint();
    }

    private void syncMousePosition(){
        if(!isShowing() || !isRunning() || !CauHinhDieuKhien.getInstance().isMouseMovement())return;
        Point mouse=getMousePosition();
        if(mouse!=null)placeShipAtMouse(mouse.x,mouse.y);
    }

    /** Giữ bước va chạm hiện tại hoàn tất trước khi đồng bộ vị trí sau hồi sinh. */
    public void syncMousePositionAfterRespawn(){
        if(CauHinhDieuKhien.getInstance().isMouseMovement())SwingUtilities.invokeLater(this::syncMousePosition);
    }

    private boolean inBattle(int x,int y){
        return x>=0 && y>=0 && x<WORLD_W && y<WORLD_H;
    }

    private int overlayAction(int x,int y){
        if(presenter.isPaused())
            return RESUME.contains(x,y)?1:PAUSE_MENU.contains(x,y)?2:0;
        if(presenter.isGameOver())
            return REPLAY.contains(x,y)?1:RESULTS_MENU.contains(x,y)?2:0;
        return 0;
    }

    private final class Layout {
        private int width=-1,height=-1,left,top,battleWidth,battleHeight;
        private double scale;

        void refresh(){
            if(width==getWidth() && height==getHeight())return;
            width=getWidth();
            height=getHeight();
            scale=Math.min(width/(double)WORLD_W,height/(double)(WORLD_H+HUD_H));
            battleWidth=(int)Math.floor(WORLD_W*scale);
            top=(int)Math.floor(HUD_H*scale);
            battleHeight=(int)Math.floor(WORLD_H*scale);
            left=(width-battleWidth)/2;
        }

        double worldX(int x){return (x-left)/scale;}
        double worldY(int y){return (y-top)/scale;}
        int x(int x){refresh();return (int)Math.floor(worldX(x));}
        int y(int y){refresh();return (int)Math.floor(worldY(y));}
    }

    private void togglePauseFromView(){
        boolean wasPaused=presenter.isPaused();
        presenter.togglePause();
        if(wasPaused!=presenter.isPaused()){
            resetSimulationPulse();
            syncMousePosition();
            notifyCursorStateChange();
        }
    }

    private void notifyCursorStateChange(){
        if(cursorStateChangeAction!=null)cursorStateChangeAction.run();
    }

    public void setCursorStateChangeAction(Runnable action){cursorStateChangeAction=action;}

    /** Tạo nhịp cập nhật Swing cho game. */
    private void startGameTimer(){ timer=new Timer(CauHinhUngDung.GAME_TIMER_DELAY,this); timer.start(); }

    /** Đặt lại cảnh biển và mốc thời gian khi bắt đầu ván mới. */
    public void resetEnvironment(){
        environment.reset();
        hoverPauseButton=0;
        pressedPauseButton=0;
        resetSimulationPulse();
        syncMousePosition();
    }

    public void setWindowFocused(boolean focused){
        if(windowFocused==focused)return;
        windowFocused=focused;
        presenter.clearHeldInput();
        resetSimulationPulse();
        if(focused)syncMousePosition();
    }

    private void resetSimulationPulse(){
        simulationRemainder=0;
        lastPulseNanos=System.nanoTime();
    }
    /** Cập nhật trạng thái game rồi yêu cầu vẽ lại một khung hình. */
    @Override public void actionPerformed(ActionEvent e){
        long start=System.nanoTime();
        long deltaNanos=start-lastPulseNanos;
        lastPulseNanos=start;
        if(!isRunning())return;
        advanceSimulation(deltaNanos);
        if(presenter.isGameOver())notifyCursorStateChange();
        long elapsed=System.nanoTime()-start;
        perfPulseCount++;
        perfUpdateTotalNanos+=elapsed;
        perfMaxUpdateNanos=Math.max(perfMaxUpdateNanos,elapsed);
        repaint();
    }

    private void advanceSimulation(long deltaNanos){
        if(!isRunning() || deltaNanos<=0)return;
        long step=CauHinhUngDung.NANOS_PER_SECOND;
        int hz=CauHinhUngDung.SIMULATION_HZ;
        long maxDelta=(step*CauHinhUngDung.MAX_CATCH_UP_STEPS+hz-1)/hz;
        long elapsed=Math.min(deltaNanos,maxDelta);
        perfDroppedNanos+=deltaNanos-elapsed;
        // Mỗi nano giây thêm 60 đơn vị, mỗi bước tiêu thụ đúng một tỷ đơn vị.
        simulationRemainder+=elapsed*hz;
        int stepsRemaining=CauHinhUngDung.MAX_CATCH_UP_STEPS;
        while(simulationRemainder>=step && stepsRemaining>0 && isRunning()){
            simulationRemainder-=step;
            stepsRemaining--;
            presenter.update();
            environment.update(CauHinhUngDung.SIMULATION_STEP_SECONDS);
            perfStepCount++;
            perfObjectsTotalNanos+=presenter.getLastObjectsUpdateNanos();
            perfCollisionTotalNanos+=presenter.getLastCollisionUpdateNanos();
            perfEffectsTotalNanos+=presenter.getLastEffectsUpdateNanos();
        }
    }

    private boolean isRunning(){
        return windowFocused&&!presenter.isPaused()&&!presenter.isGameOver()&&!presenter.shouldReturnToMenu();
    }

    @Override protected void paintComponent(Graphics g){
        long start=System.nanoTime();
        super.paintComponent(g);
        layout.refresh();
        if(layout.scale<=0)return;
        Graphics2D headers=(Graphics2D)g.create();
        headers.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        headers.setColor(ThanhHudTroChoi.BACKGROUND);
        headers.fillRect(0,0,getWidth(),layout.top);
        headers.clipRect(layout.left,0,layout.battleWidth,layout.top);
        headers.translate(layout.left,0);
        headers.scale(layout.scale,layout.scale);
        hud.draw(headers,presenter);
        headers.dispose();

        Graphics2D battle=(Graphics2D)g.create(layout.left,layout.top,layout.battleWidth,layout.battleHeight);
        environment.drawBackground(battle,layout.battleWidth,layout.battleHeight);
        battle.scale(layout.scale,layout.scale);
        drawGame(battle);
        battle.dispose();
        long elapsed=System.nanoTime()-start;
        perfPaintTotalNanos+=elapsed;
        perfMaxPaintNanos=Math.max(perfMaxPaintNanos,elapsed);
        perfFrameCount++;
        logPerformancePeriodically();
    }

    /** Vẽ môi trường, vật thể gameplay, hiệu ứng và các lớp HUD/overlay. */
    private void drawGame(Graphics2D g2){
        environment.drawWater(g2,CauHinhDieuKhien.getInstance().getChatLuong());
        drawBossGridWarning(g2);
        for(VatPham v:presenter.getVatPhams())v.draw(g2);
        for(DanNguoiChoi b:presenter.getBullets())b.draw(g2);
        for(KyNangCao k:presenter.getClawSkills())k.draw(g2);
        for(DanKeDich b:presenter.getEnemyBullets())b.draw(g2);
        for(KeDich e:presenter.getEnemies())e.draw(g2);
        if(presenter.getBossCuoi()!=null) presenter.getBossCuoi().draw(g2);
        if(presenter.getLives()>0){
            presenter.getPlayer().draw(g2,CauHinhDieuKhien.getInstance().isMouseMovement());
        }
        for(HieuUng e:presenter.getEffects())e.draw(g2);

        if(presenter.isPaused()) drawPauseOverlay(g2);
        if(presenter.isGameOver())drawResults(g2);
    }

    /** Tô các đường đạn thẳng, chừa khoảng trống giữa các cột có đạn. */
    private void drawBossGridWarning(Graphics2D g){
        for(var shot:presenter.getBossGridWarning()){
            g.setColor(GRID_FILL);
            g.fillRect(Math.max(0,shot.x()-22),shot.y(),shot.x()==0?22:44,WORLD_H-shot.y());
            g.setColor(GRID_LINE);
            g.drawLine(shot.x(),shot.y(),shot.x(),WORLD_H);
            g.drawOval(shot.x()-9,shot.y()-9,18,18);
        }
    }

    private static final Color HUD_BACKGROUND=new Color(4,21,38,224);
    private static final Color HUD_BORDER=new Color(103,206,210);
    private static final BasicStroke HUD_STROKE=new BasicStroke(1.2f);


    /** Vẽ nền HUD bán trong suốt và viền màu theo nội dung của từng bảng. */
    private void hudPanel(Graphics2D g,int x,int y,int w,int h,Color border){
        g.setColor(HUD_BACKGROUND);g.fillRoundRect(x,y,w,h,15,15);
        g.setColor(border);g.setStroke(HUD_STROKE);g.drawRoundRect(x,y,w,h,15,15);
    }

    /** Che màn chơi và trình bày lựa chọn tiếp tục/thoát khi tạm dừng. */
    private void drawPauseOverlay(Graphics2D g){
        g.setColor(new Color(0,5,25,145));g.fillRect(0,0,WORLD_W,WORLD_H);

        int x=400,y=238,w=480,h=250;
        hudPanel(g,x,y,w,h,HUD_BORDER);

        g.setColor(new Color(130,235,255));g.setFont(FONT_PAUSE_TITLE);
        centerText(g,"TẠM DỪNG",WORLD_W/2,300);
        g.setColor(new Color(105,220,255,170));g.setStroke(new BasicStroke(1.2f));
        g.drawLine(505,318,775,318);
        g.setColor(new Color(224,246,255));g.setFont(FONT_PAUSE_TEXT);
        centerText(g,"P hoặc ESC để tiếp tục",WORLD_W/2,351);

        drawPauseButton(g,RESUME,"TIẾP TỤC",hoverPauseButton==1,pressedPauseButton==1);
        drawPauseButton(g,PAUSE_MENU,"VỀ MENU",hoverPauseButton==2,pressedPauseButton==2);
    }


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
        g.setColor(Color.WHITE);g.setFont(FONT_PAUSE_TEXT);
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
        double ups=perfStepCount/elapsedSeconds;
        double avgUpdateMs=perfPulseCount==0?0.0:(perfUpdateTotalNanos/1_000_000.0/perfPulseCount);
        double avgPaintMs=perfFrameCount==0?0.0:(perfPaintTotalNanos/1_000_000.0/perfFrameCount);
        double avgObjectsMs=perfStepCount==0?0.0:(perfObjectsTotalNanos/1_000_000.0/perfStepCount);
        double avgCollisionMs=perfStepCount==0?0.0:(perfCollisionTotalNanos/1_000_000.0/perfStepCount);
        double avgEffectsMs=perfStepCount==0?0.0:(perfEffectsTotalNanos/1_000_000.0/perfStepCount);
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
            "PERF level=%d fps=%.1f ups=%.1f discarded=%.1fms updateAvg=%.3fms updateMax=%.3fms objectsAvg=%.3fms collisionAvg=%.3fms effectsAvg=%.3fms paintAvg=%.3fms paintMax=%.3fms heapUsed=%dMB objects=e%d/bP%d/bE%d/p%d/v%d/effect%d/claw%d boss=%s gcCountDelta=%d gcTimeDelta=%dms%n",
            presenter.getLevel(),fps,ups,perfDroppedNanos/1_000_000.0,avgUpdateMs,perfMaxUpdateNanos/1_000_000.0,avgObjectsMs,avgCollisionMs,avgEffectsMs,
            avgPaintMs,perfMaxPaintNanos/1_000_000.0,usedMb,
            presenter.getEnemies().size(),presenter.getBullets().size(),presenter.getEnemyBullets().size(),
            presenter.getPlayer()==null?0:1,presenter.getVatPhams().size(),presenter.getEffects().size(),
            presenter.getClawSkills().size(),presenter.getBossCuoi()==null?"no":"yes",gcCountDelta,gcTimeDelta);
        perfWindowStart=now;perfFrameCount=0;perfUpdateTotalNanos=0;perfPaintTotalNanos=0;
        perfPulseCount=0;perfStepCount=0;perfDroppedNanos=0;
        perfObjectsTotalNanos=0;perfCollisionTotalNanos=0;perfEffectsTotalNanos=0;
        perfMaxUpdateNanos=0;perfMaxPaintNanos=0;
    }

    /** Bảng tổng kết duy nhất cho cả chiến thắng lẫn hết mạng. */
    private void drawResults(Graphics2D g){
        boolean victory=presenter.isChienThang();
        g.setColor(OVERLAY);g.fillRect(0,0,WORLD_W,WORLD_H);
        hudPanel(g,376,110,528,529,victory?new Color(126,230,221):new Color(233,111,153));
        g.setColor(victory?new Color(255,220,95):new Color(255,130,171));
        g.setFont(FONT_GAME_OVER_TITLE);
        centerText(g,victory?"CHIẾN THẮNG!":"HẾT MẠNG!",WORLD_W/2,170);
        long seconds=presenter.getRoundSeconds();
        drawResult(g,"Tổng điểm",String.format("%,d",presenter.getScore()),223);
        drawResult(g,"Cấp độ",presenter.getLevel()+" / "+CauHinhUngDung.TOTAL_LEVELS,262);
        drawResult(g,"Quái đã tiêu diệt",""+presenter.getSoQuaiChet(),301);
        drawResult(g,"Thời gian chiến đấu",String.format("%d:%02d",seconds/60,seconds%60),340);
        drawResult(g,"Số lần mất mạng",""+presenter.getSoLanChet(),379);
        drawResult(g,"Vật phẩm đã nhặt",""+presenter.getCollectedItems(),418);
        drawResult(g,"Kỹ năng đã dùng",""+presenter.getUsedSkills(),457);
        drawResult(g,"Cá Vua Biển Sâu",victory?"Đã đánh bại":"Chưa đánh bại",496);
        if(presenter.getLocalBest()>0)drawResult(g,"Kỷ lục trên máy",String.format("%,d",presenter.getLocalBest()),535);
        drawPauseButton(g,REPLAY,"CHƠI LẠI  ·  R",hoverPauseButton==1,pressedPauseButton==1);
        drawPauseButton(g,RESULTS_MENU,"VỀ MENU  ·  M",hoverPauseButton==2,pressedPauseButton==2);
    }

    private void drawResult(Graphics2D g,String label,String value,int y){
        g.setFont(FONT_OVERLAY_MEDIUM);
        g.setColor(new Color(170,211,229));
        g.drawString(label,432,y);
        g.setColor(Color.WHITE);
        g.drawString(value,844-g.getFontMetrics().stringWidth(value),y);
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
    public void showHighScoreSuccess(){SwingUtilities.invokeLater(()->PopupTroChoi.thongBao(this,"Thành công","Lưu bảng xếp hạng thành công!"));}
    public void showHighScoreLỗi(){SwingUtilities.invokeLater(()->PopupTroChoi.thongBao(this,"Lỗi","Lỗi khi lưu bảng xếp hạng. Vui lòng thử lại."));}
    @Override public void keyPressed(KeyEvent e){
        boolean wasPaused=presenter.isPaused();
        boolean wasGameOver=presenter.isGameOver();
        presenter.onKeyPressed(e.getKeyCode());
        if(wasPaused!=presenter.isPaused()||wasGameOver!=presenter.isGameOver()){
            resetSimulationPulse();
            syncMousePosition();
            notifyCursorStateChange();
            repaint();
        }
    }
    @Override public void keyReleased(KeyEvent e){presenter.onKeyReleased(e.getKeyCode());}
    @Override public void keyTyped(KeyEvent e){}
    public TrinhDieuPhoiTroChoi getPresenter(){return presenter;}
}
