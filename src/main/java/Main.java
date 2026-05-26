import java.awt.*;
import java.io.IOException;
import java.util.Random;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        System.out.println("PID: " + ProcessHandle.current().pid());
        System.out.println("Attach VisualVM, then press Enter...");
        System.in.read();
        World world;

        if (args.length > 0) {
            world = World.load(args[0]);
        } else {
            world = World.create(1920, 1080);
            world.save("saves/world1.bin");
        }



        Random rand = new Random();

            int num_trees = 1000;
            EntityType treeType = EntityType.TREE;
            List<Point> grassTiles = world.getGrasslandTilesForEntity(treeType);
            for (int i = 0; i < num_trees; i++) {
                int randomIndex = rand.nextInt(grassTiles.size());
                Point randTile = grassTiles.get(randomIndex);
                world.placeStaticEntity(treeType, randTile.x, randTile.y);
            }

        int num_men = 5;



        // place a stickman - 2 tiles wide, 5 tiles tall, anchored at bottom-left
        for (int i = 0; i < num_men; i++){
            int randomX = rand.nextInt(1918);
            int randomY = 5 + rand.nextInt(1073);
            world.createUnit(EntityType.BASIC, 100, 80, 2, 5, 100, 1);
            world.startMovingEntity(i, randomX, randomY);
        }

        MapGenerator.runMap(world);
    }
}
