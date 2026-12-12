package vn.dachienkhonggian.giaodien;

import vn.dachienkhonggian.dieukhien.CauHinhUngDung;
import vn.dachienkhonggian.dieukhien.CauHinhDieuKhien.ChatLuong;
import vn.dachienkhonggian.mohinh.TaiNguyenAnh;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Nền cuộn và các hiệu ứng trang trí phía sau vật thể gameplay. */
final class QuanLyBackground {
    private static final int SEAM_OVERLAP = 192;
    private static final long RESIZE_SETTLE_NANOS = 150_000_000L;
    private static final int SCALE_PIXELS_PER_FRAME = 220_000;
    private static final BufferedImage TILE = createTile(TaiNguyenAnh.readOriginal("Backgroud_cuon.png"));
    private static final BufferedImage LIGHT = createWaterLight();
    private static final Color BUBBLE = new Color(178, 230, 244, 52);
    private static final Color PLANKTON = new Color(152, 215, 224, 36);
    private static final int LIGHT_WIDTH = 276;
    private static final int LIGHT_HEIGHT = 128;
    private static final int PARTICLE_MARGIN = 16;

    private record Particle(double x, double y, double speed, double phase, int size) {}

    private final int worldWidth;
    private final int worldHeight;
    private final Particle[] bubbles = new Particle[16];
    private final Particle[] plankton = new Particle[24];
    // Lưu vị trí theo pixel ảnh nguồn để giữ nguyên pha khi đổi kích thước cửa sổ.
    private double offset;
    private double elapsedSeconds;
    private BufferedImage scaledTile;
    private int scaledRows;
    private int pendingWidth;
    private long resizeNanos;

    QuanLyBackground(int worldWidth, int worldHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        Random random = new Random(136);
        for (int i = 0; i < bubbles.length; i++) {
            bubbles[i] = createParticle(random, -random.nextDouble(12, 28), random.nextInt(4, 12));
        }
        for (int i = 0; i < plankton.length; i++) {
            plankton[i] = createParticle(random, random.nextDouble(4, 11), random.nextInt(1, 3));
        }
    }

    private Particle createParticle(Random random, double speed, int size) {
        return new Particle(random.nextDouble(24, worldWidth - 24), random.nextDouble(worldHeight),
                speed, random.nextDouble(2 * Math.PI), size);
    }

    void reset() {
        offset = 0;
        elapsedSeconds = 0;
    }

    void update(double deltaSeconds) {
        double sourcePixelsPerDesignPixel = TILE.getWidth() / (double) worldWidth;
        offset = (offset + deltaSeconds * CauHinhUngDung.BACKGROUND_SCROLL_PX_PER_SECOND
                * sourcePixelsPerDesignPixel) % TILE.getHeight();
        elapsedSeconds += deltaSeconds;
    }

    void drawBackground(Graphics2D g, int width, int height) {
        if (width <= 0 || height <= 0) return;
        BufferedImage tile = tileForWidth(width);
        int period = tileHeight(width);
        int y = (int) Math.round(offset * period / TILE.getHeight()) % period;
        if (y > 0) y -= period;
        if (tile.getWidth() == width) {
            for (; y < height; y += period) {
                g.drawImage(tile, 0, y, null);
            }
        } else {
            // Khi kéo cửa sổ, dùng ảnh có sẵn cho tới khi kích thước ổn định.
            Graphics2D resized = (Graphics2D) g.create();
            resized.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (; y < height; y += period) {
                resized.drawImage(tile, 0, y, width, period, null);
            }
            resized.dispose();
        }
    }

    private static int tileHeight(int width) {
        return Math.max(1, (int) Math.round(width * (TILE.getHeight() / (double) TILE.getWidth())));
    }

    private BufferedImage tileForWidth(int width) {
        if (width == TILE.getWidth()) return TILE;
        boolean matchingWidth = scaledTile != null && scaledTile.getWidth() == width;
        if (matchingWidth && scaledRows == scaledTile.getHeight()) return scaledTile;
        long now = System.nanoTime();
        if (pendingWidth != width) {
            pendingWidth = width;
            resizeNanos = now;
        }
        if (now - resizeNanos < RESIZE_SETTLE_NANOS) return TILE;

        int height = tileHeight(width);
        if (!matchingWidth) {
            scaledTile = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            scaledRows = 0;
        }
        // Ảnh rất dài ở fullscreen. Chia việc nội suy qua nhiều khung EDT.
        int rows = Math.min(height - scaledRows, Math.max(1, SCALE_PIXELS_PER_FRAME / width));
        Graphics2D g = scaledTile.createGraphics();
        g.clipRect(0, scaledRows, width, rows);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(TILE, 0, 0, width, height, null);
        g.dispose();
        scaledRows += rows;
        return scaledRows == height ? scaledTile : TILE;
    }

    private static BufferedImage createTile(BufferedImage source) {
        int width = source.getWidth();
        int period = source.getHeight() - SEAM_OVERLAP;
        BufferedImage tile = new BufferedImage(width, period, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = tile.createGraphics();
        g.drawImage(source, 0, 0, null);
        g.dispose();

        // Ghép dải cuối vào dải đầu. Hai đầu dải nối tiếp các hàng gốc liền kề.
        int[] top = new int[width];
        int[] bottom = new int[width];
        for (int y = 0; y < SEAM_OVERLAP; y++) {
            source.getRGB(0, y, width, 1, top, 0, width);
            source.getRGB(0, period + y, width, 1, bottom, 0, width);
            double t = y / (double) (SEAM_OVERLAP - 1);
            double alpha = t * t * (3 - 2 * t);
            for (int x = 0; x < width; x++) {
                top[x] = blend(bottom[x], top[x], alpha);
            }
            tile.setRGB(0, y, width, 1, top, 0, width);
        }
        return tile;
    }

    private static int blend(int bottom, int top, double alpha) {
        int rgb = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int start = (bottom >> shift) & 255;
            int end = (top >> shift) & 255;
            rgb |= ((int) Math.round(start + (end - start) * alpha)) << shift;
        }
        return rgb;
    }

    private static BufferedImage createWaterLight() {
        int size = LIGHT_HEIGHT;
        BufferedImage light = new BufferedImage(LIGHT_WIDTH, LIGHT_HEIGHT, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = light.createGraphics();
        g.scale(LIGHT_WIDTH / (double) size, 1);
        g.setPaint(new RadialGradientPaint(size / 2f, size / 2f, size / 2f,
                new float[]{0f, .45f, 1f},
                new Color[]{new Color(132, 234, 249, 19), new Color(96, 210, 240, 9), new Color(96, 210, 240, 0)}));
        g.fillRect(0, 0, size, size);
        g.dispose();
        return light;
    }

    void drawWater(Graphics2D g, ChatLuong quality) {
        for (int i = 0; i < quality.lights; i++) {
            double phase = elapsedSeconds * (.14 + i * .035) + i * 2.3;
            int x = (int) (worldWidth * (.18 + i * .27) + 72 * Math.sin(phase));
            int y = (int) (worldHeight * (.2 + i * .24) + 55 * Math.cos(phase));
            g.drawImage(LIGHT, x - LIGHT_WIDTH / 2, y - LIGHT_HEIGHT / 2, null);
        }
        g.setColor(PLANKTON);
        drawParticles(g, plankton, quality.plankton, false);
        g.setColor(BUBBLE);
        drawParticles(g, bubbles, quality.bubbles, true);
    }

    private void drawParticles(Graphics2D g, Particle[] particles, int count, boolean rising) {
        int travel = worldHeight + 2 * PARTICLE_MARGIN;
        for (int i=0;i<count;i++) {
            Particle p=particles[i];
            double drift = Math.sin(elapsedSeconds * (rising ? 1.1 : .45) + p.phase());
            int x = (int) Math.round(p.x() + drift * (rising ? 9 : 18));
            double position = p.y() + elapsedSeconds * p.speed() + PARTICLE_MARGIN;
            int y = (int) Math.floor(position - travel * Math.floor(position / travel)) - PARTICLE_MARGIN;
            if (rising) g.drawOval(x, y, p.size(), p.size());
            else g.fillOval(x, y, p.size(), p.size());
        }
    }
}
