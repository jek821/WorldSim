public class Unit extends DynamicGameEntity {
    private int UnitID;
    private int health;
//    private Item[] inventory;

    public Unit(EntityType entityType, double tileX, double tileY, int width, int height, int health, int id) {
        super(entityType, tileX, tileY, width, height, id);
        this.health = health;

//        this.inventory = new Item[0];
    }


    public int getHealth() {
        return health;
    }

    public void setHealth(int health) {
        this.health = health;
    }

//    public Item[] getInventory() {
//        return inventory;
//    }
//
//    public void setInventory(Item[] inventory) {
//        this.inventory = inventory;
//    }
}
