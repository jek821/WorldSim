public class GameEntity {
    private double tileX;
    private double tileY;
    private final int width;
    private final int height;
    private final int id;
    private final EntityType entityType;

    protected GameEntity(EntityType entityType, double tileX, double tileY, int width, int height, int id) {
        this.tileX = tileX;
        this.tileY = tileY;
        this.width = width;
        this.height = height;
        this.id = id;
        this.entityType = entityType;
    }

    public double getTileX() {
        return tileX;
    }

    public double getTileY() {
        return tileY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getId() { return id; }

    public EntityType getEntityType() {
        return this.entityType;
    }

    protected void setTilePosition(double tileX, double tileY) {
        this.tileX = tileX;
        this.tileY = tileY;
    }
}
