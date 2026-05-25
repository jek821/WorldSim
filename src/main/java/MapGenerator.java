import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

public class MapGenerator extends JPanel {

    // -------------------------------------------------------------------------
    // Tile types
    // -------------------------------------------------------------------------
    public enum TileType {
        DEEP_WATER, SHALLOW_WATER, SAND, LAND, FOREST, HILL, MOUNTAIN, SNOW
    }

    // -------------------------------------------------------------------------
    // Perlin Noise
    // -------------------------------------------------------------------------
    public static class PerlinNoise {
        private final int[] perm = new int[512];

        public PerlinNoise(long seed) {
            int[] p = new int[256];
            for (int i = 0; i < 256; i++) p[i] = i;
            java.util.Random rng = new java.util.Random(seed);
            for (int i = 255; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                int tmp = p[i]; p[i] = p[j]; p[j] = tmp;
            }
            for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
        }

        private double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }
        private double lerp(double a, double b, double t) { return a + t * (b - a); }

        private double grad(int hash, double x, double y) {
            switch (hash & 3) {
                case 0: return  x + y;
                case 1: return -x + y;
                case 2: return  x - y;
                default: return -x - y;
            }
        }

        public double noise(double x, double y) {
            int xi = (int) Math.floor(x) & 255;
            int yi = (int) Math.floor(y) & 255;
            double xf = x - Math.floor(x);
            double yf = y - Math.floor(y);
            double u = fade(xf), v = fade(yf);
            int aa = perm[perm[xi    ] + yi    ];
            int ab = perm[perm[xi    ] + yi + 1];
            int ba = perm[perm[xi + 1] + yi    ];
            int bb = perm[perm[xi + 1] + yi + 1];
            return lerp(
                    lerp(grad(aa, xf,     yf    ), grad(ba, xf - 1, yf    ), u),
                    lerp(grad(ab, xf,     yf - 1), grad(bb, xf - 1, yf - 1), u),
                    v
            );
        }

        public double octaveNoise(double x, double y, int octaves, double frequency, double persistence) {
            double value = 0, amplitude = 1.0, maxValue = 0;
            for (int i = 0; i < octaves; i++) {
                value    += noise(x * frequency, y * frequency) * amplitude;
                maxValue += amplitude;
                amplitude *= persistence;
                frequency *= 2;
            }
            return value / maxValue;
        }
    }

    // -------------------------------------------------------------------------
    // Tile — static helpers only, data lives in World
    // -------------------------------------------------------------------------
    public static class Tile {
        public static TileType typeFromHeight(float h) {
            if (h < -0.35f) return TileType.DEEP_WATER;
            if (h < -0.10f) return TileType.SHALLOW_WATER;
            if (h <  0.00f) return TileType.SAND;
            if (h <  0.30f) return TileType.LAND;
            if (h <  0.50f) return TileType.FOREST;
            if (h <  0.70f) return TileType.HILL;
            if (h <  0.85f) return TileType.MOUNTAIN;
            return TileType.SNOW;
        }

        public static Color colorForType(TileType t) {
            switch (t) {
                case DEEP_WATER:    return new Color( 30,  80, 160);
                case SHALLOW_WATER: return new Color( 60, 130, 200);
                case SAND:          return new Color(220, 200, 140);
                case LAND:          return new Color( 90, 160,  70);
                case FOREST:        return new Color( 50, 110,  50);
                case HILL:          return new Color(130, 110,  80);
                case MOUNTAIN:      return new Color(140, 130, 120);
                case SNOW:          return new Color(230, 235, 240);
                default:            return Color.BLACK;
            }
        }

        public static String describeType(TileType t) {
            switch (t) {
                case DEEP_WATER:    return "Deep Water";
                case SHALLOW_WATER: return "Shallow Water";
                case SAND:          return "Beach / Sand";
                case LAND:          return "Grassland";
                case FOREST:        return "Forest";
                case HILL:          return "Hills";
                case MOUNTAIN:      return "Mountains";
                case SNOW:          return "Snow / Peak";
                default:            return "Unknown";
            }
        }
    }

    // -------------------------------------------------------------------------
    // Renderer state
    // -------------------------------------------------------------------------
    int TILE_SIZE = 1;

    World         world;
    BufferedImage terrainImage;

    double  camX = 0, camY = 0;
    double  zoom = 1.0;

    int     mouseX, mouseY;
    int     dragStartX, dragStartY;
    double  camStartX, camStartY;
    boolean dragging = false;

    javax.swing.Timer resizeTimer = null;

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------
    MapGenerator(World world) {
        this.world = world;
        setBackground(Color.BLACK);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (resizeTimer != null && resizeTimer.isRunning()) resizeTimer.stop();
                resizeTimer = new javax.swing.Timer(150, evt -> {
                    int w = getWidth();
                    int h = getHeight();
                    if (w > 0 && h > 0) {
                        TILE_SIZE = Math.min(w / world.width, h / world.height);
                        if (TILE_SIZE < 1) TILE_SIZE = 1;
                        camX = 0; camY = 0; zoom = 1.0;
                        buildTerrainImage();
                        clampCamera();
                        repaint();
                    }
                });
                resizeTimer.setRepeats(false);
                resizeTimer.start();
            }
        });

        buildTerrainImage();
        setupInput();

        new Timer(16, e -> {
            List<DynamicGameEntity> entities = world.getDynamicEntities();
            for (DynamicGameEntity dynamicEntity : entities) {
                if (dynamicEntity.moving){
                    dynamicEntity.updatePosition();
                }

            }
            repaint();
        }).start();


    }

    // -------------------------------------------------------------------------
    // Build terrain image from world data
    // -------------------------------------------------------------------------
    void buildTerrainImage() {
        int imgW = Math.max(1, world.width  * TILE_SIZE);
        int imgH = Math.max(1, world.height * TILE_SIZE);
        terrainImage = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = terrainImage.createGraphics();

        for (int x = 0; x < world.width; x++) {
            for (int y = 0; y < world.height; y++) {
                g.setColor(Tile.colorForType(world.getTileType(x, y)));
                g.fillRect(x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
        g.dispose();
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------
    void setupInput() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                mouseX = e.getX(); mouseY = e.getY();
                repaint();
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (dragging) {
                    camX = camStartX - (e.getX() - dragStartX) / zoom;
                    camY = camStartY - (e.getY() - dragStartY) / zoom;
                    clampCamera();
                    mouseX = e.getX(); mouseY = e.getY();
                    repaint();
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                dragging = true;
                dragStartX = e.getX(); dragStartY = e.getY();
                camStartX = camX; camStartY = camY;
            }
            @Override public void mouseReleased(MouseEvent e) { dragging = false; }
        });

        addMouseWheelListener(e -> {
            double factor = e.getWheelRotation() < 0 ? 1.1 : 0.9;
            zoom = Math.max(getMinimumZoom(), Math.min(zoom * factor, 8.0));
            clampCamera();
            repaint();
        });

        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_R) {
                    MapGenerator.this.world = World.create(world.width, world.height);
                    buildTerrainImage();
                    clampCamera();
                    repaint();
                }
            }
        });
    }

    // -------------------------------------------------------------------------
    // Rendering
    // -------------------------------------------------------------------------
    @Override
    protected void paintComponent(Graphics g2d) {
        super.paintComponent(g2d);
        Graphics2D g = (Graphics2D) g2d;

        // world space
        g.scale(zoom, zoom);
        g.translate(-camX, -camY);

        g.drawImage(terrainImage, 0, 0, null);

        // static entities - bottom-left anchored, scaled to tile size
        Rectangle viewBounds = getViewBounds();
        for (StaticGameEntity entity : world.getStaticEntities()) {
            try {
                drawEntity(g, entity, viewBounds);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        // dynamic entities use the same anchor, but can move at fractional tile positions.
        for (DynamicGameEntity entity : world.getDynamicEntities()) {
            try {
                drawEntity(g, entity, viewBounds);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        // screen space
        g.setTransform(new java.awt.geom.AffineTransform());
        drawHUD(g);
    }


    double getMinimumZoom() {
        if (terrainImage == null || getWidth() <= 0 || getHeight() <= 0) return 1.0;

        double minZoomX = getWidth() / (double) terrainImage.getWidth();
        double minZoomY = getHeight() / (double) terrainImage.getHeight();
        return Math.min(1.0, Math.min(minZoomX, minZoomY));
    }

    void clampCamera() {
        if (terrainImage == null) return;

        double minZoom = getMinimumZoom();
        if (zoom < minZoom) zoom = minZoom;

        double visibleWorldWidth = getWidth() / zoom;
        double visibleWorldHeight = getHeight() / zoom;

        if (visibleWorldWidth >= terrainImage.getWidth()) {
            camX = (terrainImage.getWidth() - visibleWorldWidth) / 2.0;
        } else {
            camX = Math.max(0, Math.min(camX, terrainImage.getWidth() - visibleWorldWidth));
        }

        if (visibleWorldHeight >= terrainImage.getHeight()) {
            camY = (terrainImage.getHeight() - visibleWorldHeight) / 2.0;
        } else {
            camY = Math.max(0, Math.min(camY, terrainImage.getHeight() - visibleWorldHeight));
        }
    }

    Rectangle getViewBounds() {
        int left = (int) Math.floor(camX);
        int top = (int) Math.floor(camY);
        int width = (int) Math.ceil(getWidth() / zoom);
        int height = (int) Math.ceil(getHeight() / zoom);
        return new Rectangle(left, top, width, height);
    }

    void drawEntity(Graphics2D g, GameEntity entity, Rectangle viewBounds) throws IOException {
        int entityWidthPx = entity.getWidth() * TILE_SIZE;
        int entityHeightPx = entity.getHeight() * TILE_SIZE;
        int px = (int) Math.round(entity.getTileX() * TILE_SIZE);
        int py = (int) Math.round(entity.getTileY() * TILE_SIZE) - entityHeightPx + TILE_SIZE;

        if (px + entityWidthPx < viewBounds.x || px > viewBounds.x + viewBounds.width ||
                py + entityHeightPx < viewBounds.y || py > viewBounds.y + viewBounds.height) {
            return;
        }

        g.drawImage(entity.getEntityType().LoadImage(), px, py, entityWidthPx, entityHeightPx, null);
    }

    void drawHUD(Graphics2D g) {
        if (TILE_SIZE < 1) return;

        int tileX = (int)((mouseX / zoom) + camX) / TILE_SIZE;
        int tileY = (int)((mouseY / zoom) + camY) / TILE_SIZE;

        if (tileX < 0 || tileX >= world.width || tileY < 0 || tileY >= world.height) return;

        TileType type   = world.getTileType(tileX, tileY);
        float    height = world.getHeight(tileX, tileY);

        int hx = mouseX + 14, hy = mouseY + 14;
        int hw = 170,         hh = 70;

        if (hx + hw > getWidth())  hx = mouseX - hw - 4;
        if (hy + hh > getHeight()) hy = mouseY - hh - 4;

        g.setColor(new Color(10, 10, 20, 200));
        g.fillRoundRect(hx, hy, hw, hh, 8, 8);
        g.setColor(new Color(180, 180, 200));
        g.drawRoundRect(hx, hy, hw, hh, 8, 8);

        g.setFont(new Font("Monospaced", Font.BOLD, 12));
        g.setColor(Color.WHITE);
        g.drawString(Tile.describeType(type), hx + 10, hy + 20);

        g.setFont(new Font("Monospaced", Font.PLAIN, 11));
        g.setColor(new Color(180, 220, 255));
        g.drawString(String.format("Height: %.3f", height),          hx + 10, hy + 38);
        g.drawString(String.format("Tile:   %d, %d", tileX, tileY), hx + 10, hy + 54);
    }

    // -------------------------------------------------------------------------
    // Entry point
    // -------------------------------------------------------------------------
    public static void runMap(World world) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Perlin Terrain");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

            MapGenerator panel = new MapGenerator(world);
            frame.add(panel);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}
