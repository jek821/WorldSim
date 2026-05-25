import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public enum EntityType {
    BASIC("assets/stickman.png", 1, 2, 10, 1.0);

    public final String imagePath;
    public final int widthTiles;
    public final int heightTiles;
    public final int health;
    public final double speed;
    private BufferedImage cachedImage;

    EntityType(String imagePath, int widthTiles, int heightTiles, int health, double speed) {
        this.imagePath = imagePath;
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
        this.health = health;
        this.speed = speed;
    }

    public BufferedImage LoadImage() throws IOException {
        if (cachedImage == null) {
            cachedImage = ImageIO.read(new File(imagePath));
            if (cachedImage == null) throw new IOException("Could not read image: " + imagePath);
        }
        return cachedImage;
    }
}


