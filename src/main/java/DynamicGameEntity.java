public class DynamicGameEntity extends GameEntity {

    public boolean moving;
    public double speed;
    public int targetX;
    public int targetY;

    public DynamicGameEntity(EntityType entityType, double tileX, double tileY, int width, int height, int id) {
        super(entityType, tileX, tileY, width, height, id);
        this.moving = false;
    }

    public void setSpeed(double speed) { this.speed = speed; }

    public void moveTo(double tileX, double tileY) {
        setTilePosition(tileX, tileY);
    }

    public void moveBy(double deltaX, double deltaY) {
        moveTo(getTileX() + deltaX, getTileY() + deltaY);
    }

    public void updatePosition(){
        if (this.moving){
            double dx = targetX - this.getTileX();
            double dy = targetY - this.getTileY();

            double distance = Math.sqrt(dx*dx + dy*dy);

            if (distance <= speed) {
                this.moveTo(targetX, targetY);
                this.moving = false;
            }else{
                double xMovement = dx / distance * speed;
                double yMovement = dy / distance * speed;

                this.moveBy(xMovement, yMovement);
            }

        }
    }

    public void setMoveTarget(int x, int y){
        this.targetX = x;
        this.targetY = y;
        this.moving = true;
    }
}
