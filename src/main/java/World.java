import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

public class World {

    public int id_counter = -1;

    // -------------------------------------------------------------------------
    // World data
    // -------------------------------------------------------------------------
    public final int width;
    public final int height;
    public final long seed;

    private final float[][] heights;
    private final List<StaticGameEntity> staticEntities = new ArrayList<>();
    private final List<DynamicGameEntity> dynamicEntities = new ArrayList<>();

    private final List<Point> grassLandTiles = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Private constructor
    // -------------------------------------------------------------------------
    private World(int width, int height, long seed, float[][] heights) {
        this.width = width;
        this.height = height;
        this.seed = seed;
        this.heights = heights;

        for (int x = 0; x < width; x++){
            for(int y = 0; y < height; y++){
                MapGenerator.TileType tile = MapGenerator.Tile.typeFromHeight(heights[x][y]);
                switch (tile){
                    case MapGenerator.TileType.LAND:
                        grassLandTiles.add(new Point(x, y));
                        break;

                }

            }
        }
    }

    // -------------------------------------------------------------------------
    // Factory - generate a new world
    // -------------------------------------------------------------------------
    public static World create(int width, int height) {
        return create(width, height, System.currentTimeMillis());
    }

    public static World create(int width, int height, long seed) {
        System.out.println("Generating world (seed=" + seed + ")...");
        MapGenerator.PerlinNoise noise = new MapGenerator.PerlinNoise(seed);
        float[][] heights = new float[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                heights[x][y] = (float) noise.octaveNoise(x, y, 6, 0.005, 0.55);
            }
        }

        System.out.println("World generated.");
        return new World(width, height, seed, heights);
    }

    // -------------------------------------------------------------------------
    // Factory - load from file
    // -------------------------------------------------------------------------
    public static World load(String filePath) throws IOException {
        System.out.println("Loading world from: " + filePath);

        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(filePath)))) {

            long seed = in.readLong();
            int width = in.readInt();
            int height = in.readInt();

            float[][] heights = new float[width][height];
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    heights[x][y] = in.readFloat();
                }
            }

            World world = new World(width, height, seed, heights);

            int staticEntityCount = in.readInt();
            for (int i = 0; i < staticEntityCount; i++) {
                EntityType entityType = EntityType.valueOf(in.readUTF());
                int tileX = in.readInt();
                int tileY = in.readInt();
                int widthTiles = in.readInt();
                int heightTiles = in.readInt();
                try {
                    world.placeStaticEntity(entityType, tileX, tileY, widthTiles, heightTiles);
                } catch (IOException e) {
                    System.err.println("Warning: could not reload static entity '" + entityType + "': " + e.getMessage());
                }
            }

            System.out.println("World loaded (" + width + "x" + height + ", " + staticEntityCount + " static entities).");
            return world;
        }
    }

    // -------------------------------------------------------------------------
    // Save to file
    // -------------------------------------------------------------------------
    public void save(String filePath) throws IOException {
        System.out.println("Saving world to: " + filePath);

        File file = new File(filePath);
        if (file.getParentFile() != null) file.getParentFile().mkdirs();

        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(filePath)))) {

            out.writeLong(seed);
            out.writeInt(width);
            out.writeInt(height);

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    out.writeFloat(heights[x][y]);
                }
            }

            out.writeInt(staticEntities.size());
            for (StaticGameEntity entity : staticEntities) {
                out.writeUTF(entity.getEntityType().name());
                out.writeInt((int) entity.getTileX());
                out.writeInt((int) entity.getTileY());
                out.writeInt(entity.getWidth());
                out.writeInt(entity.getHeight());
            }
        }

        System.out.println("World saved.");
    }

    // -------------------------------------------------------------------------
    // API - place a static entity at a tile coordinate (bottom-left anchor)
    // -------------------------------------------------------------------------
    public void placeStaticEntity(EntityType entityType, int tileX, int tileY, int widthTiles, int heightTiles) throws IOException {
        validateEntityBounds(tileX, tileY, widthTiles, heightTiles, "Static entity");
        id_counter++;
        staticEntities.add(new StaticGameEntity(entityType, tileX, tileY, widthTiles, heightTiles, id_counter));
    }

    public void placeStaticEntity(EntityType entityType, int tileX, int tileY) throws IOException {
        placeStaticEntity(entityType, tileX, tileY, entityType.widthTiles, entityType.heightTiles);
    }

    public void createUnit(EntityType unitType, double tileX, double tileY, int widthTiles, int heightTiles, int health, double speed) throws IOException {
        validateEntityBounds(tileX, tileY, widthTiles, heightTiles, "Unit");
        id_counter++;
        Unit unit = new Unit(unitType, tileX, tileY, widthTiles, heightTiles, health, id_counter);
        unit.setSpeed(speed);
        dynamicEntities.add(unit);
    }



    public boolean isEntityInBounds(double tileX, double tileY, int widthTiles, int heightTiles) {
        return tileX >= 0 &&
                tileX + widthTiles <= width &&
                tileY - heightTiles + 1 >= 0 &&
                tileY < height;
    }

    public boolean isEntityOnTileType(double tileX, double tileY, int widthTiles, int heightTiles, MapGenerator.TileType tileType) {
        if (!isEntityInBounds(tileX, tileY, widthTiles, heightTiles)) {
            return false;
        }

        int left = (int) tileX;
        int right = left + widthTiles;
        int top = (int) tileY - heightTiles + 1;
        int bottom = (int) tileY;

        for (int x = left; x < right; x++) {
            for (int y = top; y <= bottom; y++) {
                if (getTileType(x, y) != tileType) {
                    return false;
                }
            }
        }

        return true;
    }

    public List<Point> getGrasslandTilesForEntity(int widthTiles, int heightTiles) {
        List<Point> validTiles = new ArrayList<>();

        for (Point tile : grassLandTiles) {
            if (isEntityOnTileType(tile.x, tile.y, widthTiles, heightTiles, MapGenerator.TileType.LAND)) {
                validTiles.add(tile);
            }
        }

        return validTiles;
    }

    public List<Point> getGrasslandTilesForEntity(EntityType entityType) {
        return getGrasslandTilesForEntity(entityType.widthTiles, entityType.heightTiles);
    }

    public void validateEntityBounds(double tileX, double tileY, int widthTiles, int heightTiles, String entityType) {
        if (!isEntityInBounds(tileX, tileY, widthTiles, heightTiles)) {
            throw new IllegalArgumentException(
                    entityType + " at (" + tileX + ", " + tileY + ") with size " + widthTiles + "x" + heightTiles + " is out of bounds.");
        }
    }

    // -------------------------------------------------------------------------
    // API - query tile data
    // -------------------------------------------------------------------------
    public float getHeight(int tileX, int tileY) {
        return heights[tileX][tileY];
    }

    public MapGenerator.TileType getTileType(int tileX, int tileY) {
        return MapGenerator.Tile.typeFromHeight(heights[tileX][tileY]);
    }

    public List<StaticGameEntity> getStaticEntities() {
        return staticEntities;
    }

    public List<StaticGameEntity> getAssets() {
        return getStaticEntities();
    }

    public List<DynamicGameEntity> getDynamicEntities() {
        return dynamicEntities;
    }


    public List<Point> getGrasslandTiles() {
        return grassLandTiles;
    }



    public void startMovingEntity(int id, int targetX, int targetY){
        DynamicGameEntity entity = dynamicEntities.get(id);
        validateEntityBounds(targetX, targetY, entity.getWidth(), entity.getHeight(), "dynamicEntity");
        entity.setMoveTarget(targetX, targetY);
    }









}

